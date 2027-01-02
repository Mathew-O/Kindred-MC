package dev.kindred.fabric;

import dev.kindred.core.SkillRunner;
import dev.kindred.core.TaskPreferences;
import dev.kindred.core.experience.ChoiceBook;
import dev.kindred.core.eval.EvalScenario;
import dev.kindred.core.experience.ExperienceEpisode;
import dev.kindred.core.experience.ExperienceEvent;
import dev.kindred.core.experience.ExperienceRecorder;
import dev.kindred.core.experience.Facts;
import dev.kindred.core.experience.Pseudonyms;
import dev.kindred.core.survival.SurvivalGoal;
import dev.kindred.core.tactics.TacticalObservation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * In plain terms: when asked to, writes down each time a player chooses to fight, back off, eat or save itself, and each
 * time it starts something else of its own: what it knew, what else it could have done, and how it went. The players
 * play the same with it or without it.
 *
 * Technical: what joins the runtime to {@link ExperienceRecorder} (F-26e), for combat and recovery skills and for the
 * starts of {@link ChoiceBook} (F-26e1). Called on
 * the server thread where a task is chosen, refused, started and ended, with what the runtime holds already: the tactical
 * observation the choice was made on, and at a skill's end the player's own health and hunger. It looks at nothing else in
 * the world, returns nothing and never throws. There is none unless {@code KINDRED_EXPERIENCE=on}.
 */
final class ExperienceTap {
    /** The skills recorded, and what each is a part of. */
    static final Set<String> COMBAT = Set.of("native_attack", "native_fight", "native_block", "native_retreat", "native_shoot"),
            RECOVERY = Set.of("native_eat", "native_clutch", "native_lava_escape");
    /** A choice refused is not written again while the same one is made again within this many ticks of the last. */
    static final int REPEAT = 20;

    /** One player's choice waiting to be carried out, the skill under way, and the last choice refused. */
    private static final class Play {
        UUID decidedTask, runningTask;
        String decidedSkill, runningSkill, refusedSkill;
        long decision, runningDecision, startedAt, refusedAt;
        /** The task that a chore's start was: its end is the chore's. */
        UUID choreTask;
        /** When its needs were last written, and when a mob was last after it (F-26e3). */
        long needsAt = -NEEDS_EVERY, threatenedAt = Long.MIN_VALUE;
    }

    private final ExperienceRecorder recorder;
    private final Pseudonyms pseudonyms;
    private final Map<UUID, Play> plays = new HashMap<>();
    private final ChoiceBook choices = new ChoiceBook();
    private long unbuilt;

    ExperienceTap(ExperienceRecorder recorder, Pseudonyms pseudonyms) {
        this.recorder = recorder;
        this.pseudonyms = pseudonyms;
    }

    /** One for a whole server's run, under its own folder. Whether anything in the run was given or set up is not known here, and is said so. */
    static ExperienceTap ofServer(MinecraftServer server, EvalScenario scenario) {
        var build = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("kindred")
                .map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse(null);
        var episode = new ExperienceEpisode("x" + Long.toString(System.currentTimeMillis(), 36) + "-" + ProcessHandle.current().pid(),
                String.valueOf(server.getSaveProperties().getGeneratorOptions().getSeed()), null, build, null, "java_native",
                scenario == null ? null : scenario.mode().name().toLowerCase(Locale.ROOT), null, ExperienceEpisode.Provenance.NATIVE, null, List.of());
        var pseudonyms = new Pseudonyms();
        return new ExperienceTap(ExperienceRecorder.open(server.getRunDirectory(), episode, pseudonyms, ExperienceRecorder.Limits.DEFAULT), pseudonyms);
    }

    /** The producer whose steps are upkeep on the way, not a thing started: eating, picking up, getting out of harm. */
    private static final String UPKEEP = "evaluateEssentialSurvivalCandidates";

    private static String producer(PlayerRuntime.NativeTaskCandidate candidate) {
        String source = candidate.source();
        int colon = source.indexOf(':');
        return colon < 0 ? source : source.substring(0, colon);
    }

    /** What the runtime knows of a choice that the candidates do not say: {@link ChoiceBook#source}'s inputs. */
    record Standing(ExperienceEvent.GoalOrigin goalFrom, Boolean asked, Set<String> open, String purpose,
                    java.util.function.Function<String, String> endOfPurpose, Facts needs, List<Facts> wants) { }

    /** How often a goal player's needs are written apart from its starts (F-26e3). */
    static final int NEEDS_EVERY = 600;

    /** The kind the chosen step belongs to, or null where it starts nothing: a reflex or upkeep. */
    static String startKind(PlayerRuntime.NativeTaskCandidate chosen) {
        if (chosen.candidate().priority() == TaskPreferences.Priority.URGENT || producer(chosen).equals(UPKEEP)) return null;
        return ChoiceBook.kindOf(producer(chosen));
    }

    /** A step chosen that is more than a reflex: written only where it begins something the player was not already at. */
    void choice(UUID player, String name, TacticalObservation seen, List<PlayerRuntime.NativeTaskCandidate> weighed,
                PlayerRuntime.NativeTaskCandidate chosen, SurvivalGoal goal, Standing standing, long tick) {
        try {
            var self = plays.computeIfAbsent(player, ignored -> new Play());
            if (standing.needs() != null && tick - self.needsAt >= NEEDS_EVERY) {
                self.needsAt = tick;
                recorder.offer(ExperienceEvent.builder(pseudonyms.actor(player, name), ExperienceEvent.Kind.CHECKPOINT, tick)
                        .privileged(Facts.builder().facts("needs", standing.needs()).build()).build());
            }
            String kind = startKind(chosen);
            if (kind == null) return;
            String purpose = kind.equals("goal:step") ? standing.purpose() : null;
            var change = choices.chose(player, kind, purpose, standing.open()).orElse(null);
            if (change == null) return;
            var actor = pseudonyms.actor(player, name);
            if (change.unseen().isPresent()) over(player, change.unseen().get(), null, null, false, tick);
            if (change.passed().isPresent()) passed(player, change.passed().get(), standing, tick);
            if (change.interrupted().isPresent()) {
                var cut = change.interrupted().get();
                recorder.offer(ExperienceEvent.builder(actor, ExperienceEvent.Kind.OUTCOME, tick).intention(cut.kind())
                        .result(ExperienceEvent.Result.CANCELLED).truncation("interrupted").outcomeOf(cut.sequence())
                        .privileged(Facts.builder().facts("choice", Facts.builder().token("by", kind).put("observed", false).build()).build()).build());
            }
            var open = new ArrayList<ExperienceEvent.Candidate>();
            var kinds = new java.util.HashSet<String>();
            var producers = new ArrayList<String>();
            for (var candidate : weighed) {
                String other = startKind(candidate);
                if (other == null || !candidate.candidate().eligibility().available()) continue;
                kinds.add(other);
                open.add(new ExperienceEvent.Candidate(other, candidate.candidate().priority().name().toLowerCase(Locale.ROOT), candidate.candidate().needScore()));
                producers.add(word(producer(candidate)));
            }
            int offered = open.size();
            if (offered > ExperienceEvent.MAX_CANDIDATES) {
                open.sort(Comparator.comparingDouble((ExperienceEvent.Candidate c) -> c.score() == null ? 0 : c.score()).reversed());
                open.subList(ExperienceEvent.MAX_CANDIDATES, open.size()).clear();
            }
            var source = ChoiceBook.source(kind, standing.goalFrom(), standing.asked(), kinds.size());
            var how = Facts.builder().token("kind", kind).token("source", source.name().toLowerCase(Locale.ROOT)).token("label_rule", ChoiceBook.RULE)
                    .token("offered_by", word(producer(chosen))).token("goal_from", standing.goalFrom().name().toLowerCase(Locale.ROOT))
                    .put("seeded", kind.equals("project:build") && Boolean.FALSE.equals(standing.asked())).put("offered", offered)
                    // The producers after the one that offered are never asked: the candidates are not all there might have been.
                    .token("others", "not_evaluated");
            if (standing.asked() == null) how.unknown("asked");
            else how.put("asked", standing.asked().booleanValue());
            if (change.resumes() > 0) how.put("resumes", change.resumes());
            if (purpose != null) how.tokenIfAny("purpose", purpose);
            if (standing.needs() != null) how.facts("needs", standing.needs());
            if (kind.startsWith("want:") && !standing.wants().isEmpty()) how.list("wants", standing.wants());
            if (source == ChoiceBook.Source.RANKED_FIRST) how.put("rank", 1).put("of", kinds.size());
            var event = ExperienceEvent.builder(actor, ExperienceEvent.Kind.DECISION, tick).intention(kind).candidates(open)
                    .privileged(Facts.builder().facts("choice", how.build()).build());
            if (seen != null) event.dimension(Facts.codeWord(seen.dimension())).observation(observed(seen));
            if (goal != null && goal != SurvivalGoal.NONE) event.goal(goal.name().toLowerCase(Locale.ROOT), source.origin());
            choices.started(player, kind, purpose, recorder.offer(event.build()).sequence());
            if (kind.startsWith("chore:")) plays.computeIfAbsent(player, ignored -> new Play()).choreTask = chosen.candidate().id();
        } catch (RuntimeException failure) {
            unbuilt(failure);
        }
    }

    /**
     * A project's own producer is done with it. {@code ending} is {@code done}, the code word for why it was given up,
     * or null where the code cannot tell; {@code observed}, whether the world was read for it.
     */
    void projectEnded(UUID player, String kind, String ending, boolean observed, long tick) {
        try {
            var open = choices.ended(player, kind).orElse(null);
            if (open == null) return;
            if (ending == null) over(player, open, null, null, false, tick);
            else if (ending.equals("done")) over(player, open, ExperienceEvent.Result.COMPLETED, null, observed, tick);
            else over(player, open, ExperienceEvent.Result.BLOCKED, ending, observed, tick);
        } catch (RuntimeException failure) {
            unbuilt(failure);
        }
    }

    /** A goal's purpose the plan has gone on from (F-26e2): set aside, gone from the plan, or only left for another. */
    private void passed(UUID player, ChoiceBook.Open open, Standing standing, long tick) {
        String end = open.purpose() == null ? null : standing.endOfPurpose().apply(open.purpose());
        if (end == null) {
            var event = ExperienceEvent.builder(pseudonyms.actor(player, null), ExperienceEvent.Kind.OUTCOME, tick).intention(open.kind())
                    .result(ExperienceEvent.Result.CANCELLED).truncation("another_step").outcomeOf(open.sequence())
                    .privileged(Facts.builder().facts("choice", Facts.builder().put("observed", false).build()).build());
            recorder.offer(event.build());
        } else if (end.equals("set_aside")) {
            over(player, open, ExperienceEvent.Result.BLOCKED, end, false, tick);
        } else {
            recorder.offer(ExperienceEvent.builder(pseudonyms.actor(player, null), ExperienceEvent.Kind.OUTCOME, tick).intention(open.kind())
                    .result(ExperienceEvent.Result.COMPLETED).outcomeOf(open.sequence())
                    .privileged(Facts.builder().facts("choice", Facts.builder().put("observed", false).token("by", end).build()).build()).build());
        }
    }

    /** The player died: whatever it was at is over. */
    void died(UUID player, long tick) {
        try {
            for (var open : choices.died(player)) over(player, open, ExperienceEvent.Result.BLOCKED, "died", true, tick);
        } catch (RuntimeException failure) {
            unbuilt(failure);
        }
    }

    private void over(UUID player, ChoiceBook.Open open, ExperienceEvent.Result result, String failure, boolean observed, long tick) {
        var how = Facts.builder().put("observed", observed);
        if (result == null) how.token("ended", "unknown");
        var event = ExperienceEvent.builder(pseudonyms.actor(player, null), ExperienceEvent.Kind.OUTCOME, tick).intention(open.kind())
                .outcomeOf(open.sequence()).privileged(Facts.builder().facts("choice", how.build()).build());
        if (result != null) event.result(result);
        if (failure != null) event.failure(failure);
        recorder.offer(event.build());
    }

    /** A method's name as a code word: {@code buildCandidates} is {@code build_candidates}. */
    private static String word(String method) {
        return Facts.codeWord(method.replaceAll("([A-Z])", "_$1").toLowerCase(Locale.ROOT));
    }

    private static boolean recorded(String skill) { return COMBAT.contains(skill) || RECOVERY.contains(skill); }

    private static List<String> tag(String skill) { return List.of(COMBAT.contains(skill) ? "combat" : "recovery"); }

    /** Whether a mob was after it within the last day, as far as its own choices show: a fight or a falling back. */
    boolean threatenedToday(UUID player, long tick) {
        var play = plays.get(player);
        return play != null && play.threatenedAt != Long.MIN_VALUE && tick - play.threatenedAt <= 24000;
    }

    /** A task chosen from those it weighed, before it is sent out. */
    void decided(UUID player, String name, TacticalObservation seen, List<PlayerRuntime.NativeTaskCandidate> weighed,
                 PlayerRuntime.NativeTaskCandidate chosen, SurvivalGoal goal, SurvivalGoal own, boolean goalChosen, long tick) {
        try {
            var play = plays.computeIfAbsent(player, ignored -> new Play());
            play.decidedTask = null;
            if (COMBAT.contains(chosen.skill())) play.threatenedAt = tick;
            if (!recorded(chosen.skill())) return;
            if (chosen.skill().equals(play.refusedSkill) && tick - play.refusedAt <= REPEAT) {
                play.refusedAt = tick;
                return;
            }
            play.refusedSkill = null;
            var event = ExperienceEvent.builder(pseudonyms.actor(player, name), ExperienceEvent.Kind.DECISION, tick)
                    .intention(chosen.skill()).skills(tag(chosen.skill()));
            if (seen != null) event.dimension(Facts.codeWord(seen.dimension())).observation(observed(seen)).privileged(unknowable(seen));
            if (goal != null && goal != SurvivalGoal.NONE) event.goal(goal.name().toLowerCase(Locale.ROOT), own != goal ? ExperienceEvent.GoalOrigin.DEFAULT
                    : goalChosen ? ExperienceEvent.GoalOrigin.ASSIGNED : ExperienceEvent.GoalOrigin.UNKNOWN);
            var open = new ArrayList<ExperienceEvent.Candidate>();
            for (var candidate : weighed) if (candidate.candidate().eligibility().available()) open.add(candidate(candidate.skill(), candidate.candidate()));
            // More than a record holds are left unknown, for some of them would read as all.
            if (open.size() <= ExperienceEvent.MAX_CANDIDATES) event.candidates(open);
            play.decision = recorder.offer(event.build()).sequence();
            play.decidedTask = chosen.candidate().id();
            play.decidedSkill = chosen.skill();
        } catch (RuntimeException failure) {
            unbuilt(failure);
        }
    }

    /** The choice last made was not carried out. */
    void refused(UUID player, long tick) {
        try {
            var play = plays.get(player);
            if (play == null || play.decidedTask == null) return;
            play.decidedTask = null;
            play.refusedSkill = play.decidedSkill;
            play.refusedAt = tick;
            recorder.offer(ExperienceEvent.builder(pseudonyms.actor(player, null), ExperienceEvent.Kind.OUTCOME, tick).intention(play.decidedSkill)
                    .skills(tag(play.decidedSkill)).result(ExperienceEvent.Result.BLOCKED).failure("not_dispatched").outcomeOf(play.decision).build());
        } catch (RuntimeException failure) {
            unbuilt(failure);
        }
    }

    /** The body took up a skill, chosen by the player itself or asked of it. */
    void started(UUID player, UUID task, String skill, long tick) {
        try {
            var play = plays.computeIfAbsent(player, ignored -> new Play());
            play.runningDecision = task.equals(play.decidedTask) && skill.equals(play.decidedSkill) ? play.decision : 0;
            play.decidedTask = null;
            play.refusedSkill = null;
            play.runningTask = task;
            play.runningSkill = skill;
            play.startedAt = tick;
        } catch (RuntimeException failure) {
            unbuilt(failure);
        }
    }

    /** The skill ended; {@code body} is the player as it then was, or null. Only its own state is read. */
    void ended(UUID player, String name, String skill, SkillRunner.State how, long tick, ServerPlayerEntity body) {
        try {
            var chore = plays.get(player);
            if (chore != null && chore.choreTask != null && chore.choreTask.equals(chore.runningTask)) {
                chore.choreTask = null;
                for (String kind : new String[]{"chore:equip", "chore:gold"}) {
                    choices.ended(player, kind).ifPresent(open -> over(player, open, how == SkillRunner.State.COMPLETED ? ExperienceEvent.Result.COMPLETED
                            : how == SkillRunner.State.CANCELLED ? ExperienceEvent.Result.CANCELLED : ExperienceEvent.Result.BLOCKED, null, false, tick));
                }
            }
            if (!recorded(skill)) return;
            var event = ExperienceEvent.builder(pseudonyms.actor(player, name), ExperienceEvent.Kind.ACTION_END, tick).executed(skill).skills(tag(skill))
                    .result(switch (how) {
                        case COMPLETED -> ExperienceEvent.Result.COMPLETED;
                        case BLOCKED -> ExperienceEvent.Result.BLOCKED;
                        case CANCELLED -> ExperienceEvent.Result.CANCELLED;
                        default -> null;
                    });
            if (body != null) event.dimension(Facts.codeWord(body.getServerWorld().getRegistryKey().getValue().toString()))
                    .observation(Facts.builder().put("health", body.getHealth()).put("food", body.getHungerManager().getFoodLevel()).build()).observesResult();
            var play = plays.get(player);
            if (play != null && play.runningTask != null && skill.equals(play.runningSkill)) {
                event.durationTicks(tick - play.startedAt);
                if (play.runningDecision > 0) event.outcomeOf(play.runningDecision);
                play.runningTask = null;
            }
            recorder.offer(event.build());
        } catch (RuntimeException failure) {
            unbuilt(failure);
        }
    }

    private static ExperienceEvent.Candidate candidate(String skill, TaskPreferences.Candidate task) {
        return new ExperienceEvent.Candidate(skill, task.priority().name().toLowerCase(Locale.ROOT), task.needScore());
    }

    /** What a player in its place could tell: itself, and the mobs it saw, their health as it believes it to be. */
    private static Facts observed(TacticalObservation seen) {
        var mobs = new ArrayList<Facts>();
        for (var mob : seen.observedMobs()) if (mob.isVisible()) mobs.add(Facts.builder().tokenIfAny("type", mob.entityType())
                .put("distance", mob.distance()).put("believed_health", mob.currentHealth()).build());
        return Facts.builder().put("observed_at", seen.tick()).put("health", seen.companionHealth()).put("max_health", seen.companionMaxHealth())
                .put("food", seen.foodLevel()).tokenIfAny("held", seen.heldItemId()).put("in_hazard", seen.isStandingInHazard())
                .put("way_out", seen.hasSafeEscapeCorridor()).list("mobs", mobs).build();
    }

    /** What its policy is given of those mobs from the server's own numbers, which no player sees: kept apart, in the same order. */
    private static Facts unknowable(TacticalObservation seen) {
        var mobs = new ArrayList<Facts>();
        for (var mob : seen.observedMobs()) if (mob.isVisible()) mobs.add(Facts.builder().put("armor", mob.armor()).put("toughness", mob.toughness())
                .put("fuse_ticks", mob.fuseTicksRemaining()).put("near_teammate", mob.nearTeammateOrShelter()).build());
        return mobs.isEmpty() ? null : Facts.builder().list("mobs", mobs).build();
    }

    private void unbuilt(RuntimeException failure) {
        if (unbuilt++ == 0) KindredMod.LOGGER.warn("An experience event could not be made; the rest are still recorded", failure);
    }

    /** Ends the recording, waiting a little for what is left to be written, and says how it went. */
    ExperienceRecorder.Summary close() {
        var summary = recorder.close(Duration.ofSeconds(10));
        KindredMod.LOGGER.info("Experience recorded: {} events written, {} lost, {} not made{}{}", summary.written(), summary.lost(), unbuilt,
                summary.finished() ? "" : "; still writing when the server stopped", summary.failure() == null ? "" : "; stopped by " + summary.failure());
        return summary;
    }
}
