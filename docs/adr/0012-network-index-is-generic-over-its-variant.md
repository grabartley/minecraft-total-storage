# ADR 0012: The network index is generic over its variant type

- **Status:** Accepted
- **Date:** 2026-08-22

## Context

ADR 0001 makes `ItemVariant` the index key, and the engineering standards require that logic worth testing has no Minecraft dependency. Those two pull in opposite directions here, because `ItemVariant` cannot be used until the game's registries are running.

Its class initialiser builds a codec against `Registries`, which throws `Not bootstrapped` in a plain JVM. Mockito has to initialise the interface to instrument it, so mocking it fails the same way. Tests that need a mocked server world start the registries with `MinecraftBootstrap`, on top of `fabric-loader-junit`, which applies the access widening that bootstrapping needs. Every run of those tests then has to start part of the game first.

An index typed directly on `ItemVariant` would put that start-up in front of every test of aggregation, count arithmetic, and ordering stability, and each of them would have to build real items to make a point about numbers.

## Decision

`NetworkIndex`, `NetworkIndexEntry`, and `NetworkIndexBuilder` are generic over the variant type. They are used exclusively as `NetworkIndex<ItemVariant>` in production. The ordering takes a sort key function rather than reaching for the registry itself.

In the index package only `ContainerContentsReader`, `ItemVariantSortKey` and the factory method `NetworkIndexSession.forWorld` name `ItemVariant`. They hold no logic beyond reading storage views, looking up a registry identifier and wiring the two together, and they are covered by gametests.

## Consequences

Aggregation, saturation, query behaviour, and ordering stability are unit tested against plain values, which is where the bugs that matter live: an inverted filter, a wrapped count, an unstable comparator that makes the grid reshuffle between openings. None of that needs a server, so the feedback loop is a second rather than a minute.

The seam is also where the reuse is. Sorting, filtering, and deposit routing all read the index, and none of them need a variant type to reason about totals and origins.

Accepted drawbacks: a type parameter that production never varies is a small ongoing "why is this generic" tax on every reader, which is what this record exists to answer. The split also means the game-touching half is proven only by gametests, so a mistake in reading storage views surfaces later in the loop than a mistake in aggregation does.
