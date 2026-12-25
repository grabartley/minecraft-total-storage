# ADR 0051: Settings live on the shared config module

- **Status:** Accepted
- **Date:** 2026-12-25

## Context

[ADR 0019](0019-settings-are-described-once.md) described each setting once and built the commands and the screen from that description. The file handling, sync, commands and screen that read it were this mod's own. Every other mod needs the same parts, and players and operators expect one mod's settings to look and work like another's.

The shared `config` module provides all of them from one `ConfigSpec`. Worlds and game folders already hold this mod's settings files, and operators already use its commands, so neither can change shape.

## Decision

`TotalStorageConfig` declares every setting, with its default, bounds and unit, in one `ConfigSpec`. The module owns the files, the sync, the commands and the screen. Game code reads a value with `WorldSettings`, the client reads the server's values with `SyncedSettings`, and a player's own options come from `ClientSettings`.

The spec keeps the file paths and the flat JSON keys, and asks for the `list`, `get`, `set` and `reset` commands under `/totalstorage config` and `/ts config`.

`HandTypedValues` reads files that carry no schema version. Those files were read loosely: `"24"` and `"Owner"` counted, and a true or false setting was on for `true` in any case and off for anything else, such as `0` or `"off"`. The module accepts only the exact JSON type and lower-case names, so the reader turns each value into the one it stood for before the module checks it. Loosening the module for every mod was rejected, because its files are written by the module and are always exact.

Container eligibility overrides are a setting like the rest: a map of block ids to true or false. `config eligibility` stays as a short way to change one block at a time, and edits the same setting.

A listener on one setting replaces a listener on the whole config. Networks are walked again only when the maximum radius or the eligibility overrides change.

## Consequences

A setting added to the spec appears in the file, the commands, tab completion, the sync and the screen at once.

Accepted drawback: commands need permission level 2 in singleplayer too, so the owner of a world with cheats off changes settings on the screen.

Accepted drawback: loose values count only until the file carries a schema version, which it gains the first time it is loaded. After that, a value typed by hand needs the exact type and spelling, or it falls back to the default. A number out of range still moves to the nearest bound, and an unusable block override is dropped on its own.

Accepted drawback: a setting's name is part of the command, so it has to be typed in its exact case. A true or false value has to be typed in lower case for the same reason. Tab completion offers both.

Accepted drawback: a change to the module reaches this mod only when it takes a newer release of it.
