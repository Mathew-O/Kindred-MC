package dev.kindred.scheduler;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * In plain terms: the running tally of one player's play time for one day: how much it has used, which slice
 * of time is booked right now, and a counter that goes up with every change so two writers can never
 * overwrite each other. Saved to the database at every step.
 *
 * Technical: Immutable prepaid accounting. Persist each transition atomically before granting its effect.
 * chargedMillis excludes outstanding; the outstanding slice is already unavailable to another
 * reservation. Native execution must enforce both monotonic expiry and the wall-clock deadline.
 */
public record BudgetState(
        UUID companionId,
        AccountingPeriod period,
        long chargedMillis,
        long observedActiveMillis,
        long sequence,
        Optional<Reservation> outstanding) {

    public static final Duration MAX_SLICE = Duration.ofSeconds(5);
    /**
     * The least slice worth booking (F-22c101a): less affordable than this (allowance, or time to the deadline or the
     * period's end), nothing is booked, as with none. A slice must outlast its own durable write's acknowledgement, or it
     * runs out before the player may act, is settled unused, refunded and booked again for good: in e40c11 seed 202 a 2 ms
     * sliver of the day's allowance was, 31,415 times in 20 minutes. The worst acknowledgement in that console took 633 ms.
     * At most this much of a day's allowance goes unused; the limit itself is never raised.
     */
    public static final Duration MIN_BOOKABLE = Duration.ofSeconds(1);

    public BudgetState {
        Objects.requireNonNull(companionId, "companionId");
        Objects.requireNonNull(period, "period");
        Objects.requireNonNull(outstanding, "outstanding");
        if (chargedMillis < 0 || observedActiveMillis < 0 || observedActiveMillis > chargedMillis
                || sequence < 0) {
            throw new IllegalArgumentException("Invalid accounting totals or sequence");
        }
        outstanding.ifPresent(reservation -> {
            if (!period.contains(reservation.reservedAt()) || reservation.expiresAt().isAfter(period.endExclusive())) {
                throw new IllegalArgumentException("Reservation crosses its accounting period");
            }
        });
    }

    /** A fresh tally for a new day: nothing used, nothing booked. */
    public static BudgetState empty(UUID companionId, AccountingPeriod period) {
        return new BudgetState(companionId, period, 0, 0, 0, Optional.empty());
    }

    /** How much play time is left today under the given cap, counting the slice booked right now as used. */
    public Duration remainingAllowance(Duration cap) {
        long capMillis = ActivitySchedule.requirePositiveMillis(cap, "cap");
        long afterCharged = Math.max(0, capMillis - chargedMillis);
        return Duration.ofMillis(Math.max(0, afterCharged - outstanding.map(Reservation::reservedMillis).orElse(0L)));
    }

    /**
     * Returns unchanged when less than {@link #MIN_BOOKABLE} is affordable (F-22c101a), or no whole millisecond is
     * granted. hardDeadline must be the
     * current eligible interval's end; this low-level accounting method does not grant eligibility.
     */
    public BudgetState reserve(UUID id, Duration requested, Duration cap, Instant now, Instant hardDeadline) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(hardDeadline, "hardDeadline");
        if (outstanding.isPresent()) {
            throw new IllegalStateException("Reconcile the outstanding reservation before reserving again");
        }
        long requestedMillis = ActivitySchedule.requirePositiveMillis(requested, "requested");
        if (!period.contains(now)) {
            return this;
        }
        Instant deadline = hardDeadline.isBefore(period.endExclusive()) ? hardDeadline : period.endExclusive();
        long availableMillis = Math.max(0, Duration.between(now, deadline).toMillis());
        long affordable = Math.min(remainingAllowance(cap).toMillis(), availableMillis);
        if (affordable < MIN_BOOKABLE.toMillis()) {
            return this;
        }
        long grant = Math.min(Math.min(requestedMillis, MAX_SLICE.toMillis()), affordable);
        if (grant == 0) {
            return this;
        }
        return new BudgetState(companionId, period, chargedMillis, observedActiveMillis, nextSequence(),
                Optional.of(new Reservation(id, grant, now, now.plusMillis(grant))));
    }

    /** Reconcile actual active time measured monotonically. Unused prepaid time becomes available. */
    public BudgetState settle(UUID id, Duration observedActive) {
        Reservation reservation = requireReservation(id);
        Objects.requireNonNull(observedActive, "observedActive");
        long actual = observedActive.toMillis();
        if (observedActive.isNegative() || actual > reservation.reservedMillis()
                || !observedActive.equals(Duration.ofMillis(actual))) {
            throw new IllegalArgumentException("Observed duration must be whole milliseconds within the reserved slice");
        }
        return new BudgetState(companionId, period, Math.addExact(chargedMillis, actual),
                Math.addExact(observedActiveMillis, actual), nextSequence(), Optional.empty());
    }

    /** Reconciliation and replacement must be saved in ONE persistence transaction. */
    public BudgetState renew(UUID previousId, Duration observedActive, UUID nextId, Duration requested,
                             Duration cap, Instant now, Instant hardDeadline) {
        if (Objects.requireNonNull(nextId, "nextId").equals(previousId)) {
            throw new IllegalArgumentException("Renewal requires a fresh reservation identity");
        }
        return settle(previousId, observedActive).reserve(nextId, requested, cap, now, hardDeadline);
    }

    /** Idempotent after the resulting state is persisted. Unobserved crash time is never invented. */
    public BudgetState recoverAfterCrash() {
        if (outstanding.isEmpty()) {
            return this;
        }
        return new BudgetState(companionId, period,
                Math.addExact(chargedMillis, outstanding.orElseThrow().reservedMillis()),
                observedActiveMillis, nextSequence(), Optional.empty());
    }

    /** The booked slice with this id, or an error if there is none or it is a different one. */
    private Reservation requireReservation(UUID id) {
        Reservation reservation = outstanding.orElseThrow(() -> new IllegalStateException("No outstanding reservation"));
        if (!reservation.id().equals(id)) {
            throw new IllegalStateException("Stale reservation identity");
        }
        return reservation;
    }

    /** The next value of the change counter. */
    private long nextSequence() {
        return Math.incrementExact(sequence);
    }
}
