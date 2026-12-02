# ADR 0048: A container belongs to the first network that claims it

- **Status:** Accepted
- **Date:** 2026-12-02
- **Supersedes:** "a container reached by two overlapping terminals may hold a different role in each" in [ADR 0004](0004-container-roles.md), and the "Overlapping terminals" case in [ADR 0032](0032-a-commit-resyncs-everyone-who-can-see-it.md)

## Context

Radii used to overlap freely. A chest inside two powered terminals' radii was listed by both, both could take from it, and each terminal stored its own role, filter and name for it.

That worked while every setting was edited from a terminal, because the terminal in hand said which network was meant. It stops working once a container's settings can be opened from the container itself. A chest in two networks has two roles and two names, and the screen would have to ask the player which one they mean. It also made item totals misleading: two terminals each counted the same stack.

## Decision

A container belongs to at most one network at a time, and the first claim wins.

The first powered terminal whose scan reaches a free container claims it. A later terminal covering the same container skips it in its scan, so it never joins that network. Every operation already works from a network's membership, so none of them needs its own ownership check.

A claim is released when the owning terminal is broken, loses power, or has its radius changed so it no longer covers the container, and when the container itself is removed. A release makes the other running networks that reach the container rescan at once, so the handover needs no unrelated event.

Claims are saved with the world, one record per dimension, mapping a container position to its terminal's position. Chunk unload, world save and server restart do not release anything, so which terminal loads first after a restart does not matter.

Both halves of a double chest are claimed together, even when a terminal's radius only covers one half.

A terminal's stored role, filter and name for a container are left alone when it loses the claim. They apply again if it claims the container again.

There is one lookup that answers "which network owns the container at this position", and nothing else answers that question. It returns the saved owner. A caller that needs a running network asks for that terminal's network next.

## Consequences

Totals across overlapping terminals count each container once, and a container's settings have one answer.

Which terminal wins an overlap depends on which was powered first. That is easy to explain and needs no screen. A player who wants the other terminal to own a chest cuts power to the first one for a moment.

A saved claim whose terminal can no longer be found would lock its container out of every network. To avoid that, a claim is ignored when its terminal's chunk is loaded and the block there is not a powered terminal.

Accepted drawback: a world saved before this change has no claims, so each overlapped container goes to whichever terminal scans it first on the first load. The result is saved and stays stable from then on.

Accepted drawback: the player cannot choose a container's network by hand, and a terminal is not refused placement for overlapping another. Both were left out to keep the rule small.
