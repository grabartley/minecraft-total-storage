# ADR 0052: A key yields to a more specific one

- **Status:** Accepted
- **Date:** 2026-12-25

## Context

Minecraft keeps one binding per key. When two mods pick the same key, only one of them hears it in the world, and the controls screen marks both in red. Deposit all, quick stack and sort use `R`, `V` and `B`, which are popular keys.

The shared `controls` module lets bindings share a key. Each binding says when it applies, and the binding with the narrowest conditions gets the press.

Deposit all works only in the terminal. Quick stack works in the player inventory and with no screen open. Sort works in every container screen and with no screen open.

## Decision

Every binding is registered through `Controls`, with these conditions:

| Binding | Applies |
|---|---|
| Deposit all | In the terminal |
| Quick stack | In the world or in the player inventory, and again in the player inventory alone |
| Sort | In the world or in any container screen, and again in any container screen alone |

Quick stack and sort each have two sets of conditions:

- The first is one `anyOf` condition that covers the world and the screen. A key that another mod registers through `controls` with `inWorld()` is narrower, so it gets the press in the world.
- The second is the screen alone. It is narrower than a key that applies in every screen, such as a talk key with `screen(Screen.class)`, so quick stack and sort keep the press in their screens. With the first set alone those two would tie.

One set for the world alone and one for the screen alone was rejected. In the world the binding would be exactly as narrow as the other mod's key. That is a tie: both keys show in red, and which one works depends on the order Minecraft holds them in.

Registering with no conditions was rejected too. The binding would then lose its own screens to any key that applies in every screen, and tie with every vanilla key a player moves onto it.

## Consequences

Deposit all, quick stack and sort work in their screens beside any other mod, unless that mod claims the same key for the same screen or a narrower one, or its conditions tie with ours, as a key that depends only on the held item does. No code names another mod.

Accepted drawback: when another mod registers `V` or `B` through `controls` for the world, quick stack or sort needs a screen open, the inventory button or its command, until the player picks another key.

Accepted drawback: a key with no conditions does not work where one of ours applies on the same key: in the terminal on `R`, in the world and the inventory on `V`, and in the world and every container screen on `B`. The controls screen does not mark it, because ours are narrower. That covers every vanilla key a player moves there and every key from a mod that does not use `controls`. The player has to pick another key for one of them.

Accepted drawback: the controls screen marks quick stack or sort in red beside a key that applies in every screen, because their first sets of conditions tie. Quick stack and sort still get the press in their screens.

Accepted drawback: if a player puts deposit all and sort on one key, deposit all gets it in the terminal and sort gets it everywhere else, and the controls screen does not mark them.
