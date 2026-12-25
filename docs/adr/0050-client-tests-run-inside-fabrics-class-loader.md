# ADR 0050: Client tests run inside Fabric's class loader

- **Status:** Accepted
- **Date:** 2026-12-25

## Context

The shared build plugin starts `test` through Fabric Loader JUnit and `clientTest` on plain JUnit. It also puts the client's compile-only jars on the `clientTest` runtime path.

Two client tests, for locked slots and container outlines, need the game's registries. Yarn's names split some of Minecraft's packages, so starting the registries on plain JUnit fails with an `IllegalAccessError`. Fabric Loader repairs that access, but it treats every jar on the path as a mod, and EMI's API-only jar lists mixins it does not contain. With that jar present, no client test starts.

## Decision

`build.gradle` sets up `clientTest` for this mod. It inherits the dependencies of `test`, which brings in Fabric Loader JUnit at the version the plugin picks, and its runtime path leaves out the compile-only jars.

Widening `setRegistryKey` and letting the later `VerifyError` pass was rejected. It ships an access change to players for the sake of a test, and hides a failed start.

## Consequences

Client tests can use vanilla items, blocks and registries, the same as `test`.

Accepted drawbacks: a change to the plugin's `clientTest` runtime path does not reach this mod, and a client test cannot load a class from the JEI or EMI API. If the plugin starts client tests through Fabric Loader itself, this setup should be deleted.
