# ADR 0049: One container card, two ways in

- **Status:** Accepted
- **Date:** 2026-12-02

## Context

A container's network settings are its role, its tag filter and its name. They could only be edited from the terminal's Containers tab, where the row carried a role control and two modifier clicks that opened a rename prompt and a tag prompt.

Players set up a chest while standing at the chest. Walking to the terminal to find its row is the slow way round, and [ADR 0048](0048-a-container-belongs-to-the-first-network-that-claims-it.md) made the direct way possible: a container now has one owning network, so the game knows which settings are meant.

The risk in adding a second way in is a second implementation. Two sets of payloads, or two drawings of the tag checklist, drift apart the first time one of them gains a setting.

## Decision

There is one container card, and it is the only place rename and tag choice are drawn. It opens two ways: from a container's row on the terminal's Containers tab, and as its own screen from a button on the container's screen.

The screen opened from a container is a real screen handler bound to one terminal and one container. Because it has a sync id, the role, filter and name payloads, the three services and the assignment writer are reused unchanged. Every settings edit resolves its terminal through one interface that both handlers implement, so no edit path asks which screen it came from.

The card reads the same synced settings and tag views as the terminal. The card's handler asks for a view narrowed to its one container, which is a filter on the same list, not a second view.

The server decides whether a container screen offers the button and says so when the screen opens. It checks again when the button is pressed. The client never works out network membership or permission.

Only the buttons offered on a screen take a place in the button row, so a chest in no network keeps its sort button where it was.

## Consequences

A new per-container setting is added to the card and the shared services once, and both ways in get it.

Opening the card from a chest closes the chest screen, because the game shows one handled screen at a time. Closing the card returns to the world, not to the chest.

Accepted drawback: the row on the Containers tab lost its two modifier clicks for rename and tags. They are one click further away, on the card, in exchange for being in one place.

Accepted drawback: the button reflects what was true when the container was opened. If power is cut while the chest is open, the button stays until the screen closes, and pressing it is refused with a failure line.
