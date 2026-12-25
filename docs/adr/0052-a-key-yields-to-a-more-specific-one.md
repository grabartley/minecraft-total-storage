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
| Quick stack | In the world, or in the player inventory |
| Sort | In the world, or in any container screen |

Quick stack and sort each use one `anyOf` condition. A key from another mod that applies only in the world is narrower, so it gets the press there. Quick stack and sort keep the press in their screens.

Two separate sets of conditions, one for the world and one for the screen, were rejected. In the world they would be exactly as narrow as the other mod's key. That is a tie: both keys show in red, and which one works depends on the order Minecraft holds them in.

Registering with no conditions was rejected too. The binding would then claim its key in screens where it does nothing, and tie with every vanilla key a player moves onto it.

## Consequences

Deposit all, quick stack and sort work in their screens beside any other mod, unless that mod claims the same key in the same screen. No code names another mod.

Accepted drawback: when another mod uses `V` or `B` in the world, quick stack or sort needs a screen open, the inventory button or its command, until the player picks another key.

Accepted drawback: a vanilla key that a player moves onto `V` or `B` stops working in the world, and the controls screen does not mark it, because the mod's binding is the narrower one.
