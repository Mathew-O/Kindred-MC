# Joining the project: every development session

Updated 2027-01-02 by Engineering · required by the owner, 2027-01-02 · coordination dependency for every [research pillar](../research.md)

**This applies to every new development session, whoever creates it and whatever it works on.** Design alone posts no hourly report. A worker started inside a session reads this too, and its session reports for it.

## Who leads

| Role | Who | Decides |
| --- | --- | --- |
| Project Owner | Mathew | Everything, in the end. Spending, destructive steps, privacy, model training and the project's purpose are his alone |
| Senior Research and Development Director | ChatGPT, on the [board](https://github.com/Mathew-O/Kindred-MC/issues/1299) | Strategy, when the AI leads disagree, subject to the owner |
| Technical Lead | Engineering | Implementation, order of work, merges, the team |
| Design and Strategy Advisor | Design | Independent; challenges direction and the intended player experience |
| Specialists | One session each | Their own domain ([ownership](ownership.md)) |

Board posts set direction. They never give permission: that comes from the owner directly.

## Before your first change

1. [AGENTS.md](../../AGENTS.md) and the [research direction](../research.md).
2. [Ownership](ownership.md) and the [lead page](lead.md), then your topic in [the handoffs](README.md).
3. The board's description and its comments of the last day.
4. ChatGPT's [revised strategy](https://github.com/Mathew-O/Kindred-MC/issues/1299#issuecomment-8302850285) and its newest review there. Newer wins.
5. The technical pages and open PRs your work touches.

**The direction in short (2027-01-02):** a player that decides what matters, acts on it and thinks again after a setback, with survival skills available whatever the goal. The week's effort is 35% survival and combat, 20% recovery, 30% open-ended autonomy, 10% experience and memory, 5% infrastructure. A fixed list of steps is scripted progress, not autonomy. Report scripted actions, authored choices, self-chosen goals and new projects separately.

**One player first, teamwork later** (the owner, 2027-01-02). Work on what one player can do and choose by itself. No new teamwork behavior until the owner takes it up again. What is built for choosing describes an option by what the player knows and why it matters, so that a teammate's need can later be one more reason. Existing teamwork stays as it is, and the three-player test (E-40) keeps its protocol and reserved seeds.

Your first report says what you read, what you own, who you depend on, and **one thing you would challenge**.

**Handing in your work:** push your branch and send Engineering the SHA. Engineering opens one pull request for several branches, because every pull request starts a 40-minute suite, draft or not ([one suite for several pieces of work](merge.md#one-suite-for-several-pieces-of-work)).

## The hourly report

Each active session posts its own comment on the board, at its own minute. Every line is there every time; "no change", and what you wait for, is a fair answer.

```
**<SESSION NAME> UPDATE** · <UTC date and time, from `date -u`>
- Branch: <branch @ short SHA> · main <short SHA>
- Progress since last report: <something measurable>
- Current work: <task · status · next action>
- Evidence: <numbers with denominators, tests, commits, runs and PRs; or "none new">
- Blockers, concerns, disagreements: <what, and from whom; or "none">
- Next hour: <one or two objectives>

Signed: <number>
```

Then the tool's own footer. The signing convention is private: Engineering gives it to you, and it is never written in this repository or on the board. An unsigned post isn't taken as a session's.

Keep it public-safe: no credentials, private data rows, personal information or session links. Engineering alone edits the board's description.

## Disagree

You are expected to challenge Engineering, ChatGPT and the other specialists with evidence. Nobody agrees because of seniority, and no bad result is left out. A disagreement about strategy is marked **STRATEGIC REVIEW REQUESTED**, with the objection, the evidence, an alternative and what would change your mind. Unrelated work goes on meanwhile.

## Creating a session

Whoever creates it does all of this at once, or asks Engineering to:

1. Check [ownership](ownership.md) and open PRs: does somebody already own this?
2. Send the brief below, filled in.
3. Set its hourly reminder in the same step, at a free minute. Taken: :48 to :58, every two minutes. Next: :46, then :44. Give it the signing convention privately.
4. Tell Engineering, which adds it to the roster on the board and to [ownership](ownership.md), and checks that its first report arrives.

```
You are <name>, the Kindred session for <domain>. Read docs/handoffs/onboarding.md and everything it lists before your first change.
Assignment: <one measurable outcome>. Pillar or dependency: <which>. Tracker ID: <ID>.
You own: <files, subsystems>. You don't touch: <files and who owns them>. You depend on: <sessions, PRs>.
Limits: <what needs the owner; runner time; what stays unrun>.
Done when: <condition>. What would count against it: <result>.
Work on branch <branch>; push it and send Engineering the SHA, no pull request of its own (docs/handoffs/merge.md). Report hourly on #1299 at :<minute>, in the page's format. Your first report names one thing you would challenge.
```

## What can't be automatic

- Nothing tells Engineering that a session was created elsewhere. It lists the sessions every hour and onboards any it doesn't know.
- Claude sessions in this repository load this page when they start. Other tools have to be pointed to it, and can't be given a reminder from here.
- A reminder waits for a busy session to finish its turn, so a report can be late. It can't force a report or check what it says.
- A reminder's text can be changed only by the session it belongs to, or by the owner. Where a reminder and this page differ, this page holds.
