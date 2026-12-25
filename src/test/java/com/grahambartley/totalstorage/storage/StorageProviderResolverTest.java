package com.grahambartley.totalstorage.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import java.util.OptionalInt;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.PistonBlockEntity;
import net.minecraft.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

@ExtendWith(MinecraftBootstrap.class)
class StorageProviderResolverTest {
  private static final RegistryKey<World> OVERWORLD =
      RegistryKey.of(RegistryKeys.WORLD, Identifier.of("minecraft", "overworld"));
  private static final RegistryKey<World> NETHER =
      RegistryKey.of(RegistryKeys.WORLD, Identifier.of("minecraft", "the_nether"));
  private static final BlockPos POS = new BlockPos(12, 70, -3);

  private World world;

  @BeforeEach
  void setUp() {
    world = mock(World.class);
    when(world.getRegistryKey()).thenReturn(OVERWORLD);
  }

  private static StorageProviderResolver resolverFinding(Storage<ItemVariant> storage) {
    return new StorageProviderResolver((w, p) -> storage);
  }

  @Test
  void aPositionWithNoContainerResolvesToNothing() {
    StorageProviderResolver resolver = resolverFinding(null);

    assertTrue(resolver.resolve(world, POS).isEmpty());
  }

  @Test
  void aResolvedContainerCarriesItsWorldPositionAsOrigin() {
    StorageProvider provider =
        resolverFinding(new FakeSlottedStorage(27)).resolve(world, POS).orElseThrow();

    assertEquals(new StorageOrigin(OVERWORLD, POS), provider.origin());
  }

  @Test
  void aResolvedContainerExposesItsSlotCount() {
    StorageProvider provider =
        resolverFinding(new FakeSlottedStorage(27)).resolve(world, POS).orElseThrow();

    assertEquals(OptionalInt.of(27), provider.slotCount());
  }

  @Test
  void aThirdPartyContainerWithoutSlotsStillResolves() {
    FakeModdedStorage modded = new FakeModdedStorage();

    StorageProvider provider = resolverFinding(modded).resolve(world, POS).orElseThrow();

    assertSame(modded, provider.storage());
    assertEquals(OptionalInt.empty(), provider.slotCount());
  }

  @Test
  void resolvingWithoutARoleUsesTheDefault() {
    StorageProvider provider =
        resolverFinding(new FakeSlottedStorage(27)).resolve(world, POS).orElseThrow();

    assertEquals(ContainerRole.DEFAULT, provider.role());
  }

  @ParameterizedTest
  @EnumSource(ContainerRole.class)
  void resolvingWithARoleKeepsIt(ContainerRole role) {
    StorageProvider provider =
        resolverFinding(new FakeSlottedStorage(27)).resolve(world, POS, role).orElseThrow();

    assertEquals(role, provider.role());
  }

  @Test
  void aMutableScanCursorDoesNotLeakIntoTheOrigin() {
    BlockPos.Mutable cursor = new BlockPos.Mutable(12, 70, -3);
    StorageProvider provider =
        resolverFinding(new FakeSlottedStorage(27)).resolve(world, cursor).orElseThrow();

    cursor.set(0, 0, 0);

    assertEquals(new StorageOrigin(OVERWORLD, POS), provider.origin());
  }

  @Test
  void revalidatingReplacesTheStorageHeldFromAnEarlierTick() {
    FakeSlottedStorage stale = new FakeSlottedStorage(27);
    FakeSlottedStorage fresh = new FakeSlottedStorage(54);
    AtomicReference<Storage<ItemVariant>> next = new AtomicReference<>(stale);
    StorageProviderResolver resolver = new StorageProviderResolver((w, p) -> next.get());
    StorageProvider held = resolver.resolve(world, POS).orElseThrow();

    next.set(fresh);
    StorageProvider revalidated = resolver.resolve(world, held.origin(), held.role()).orElseThrow();

    assertSame(fresh, revalidated.storage());
  }

  @Test
  void revalidatingKeepsTheRole() {
    StorageProviderResolver resolver = resolverFinding(new FakeSlottedStorage(27));
    StorageProvider held = resolver.resolve(world, POS, ContainerRole.EXCLUDED).orElseThrow();

    assertEquals(
        ContainerRole.EXCLUDED,
        resolver.resolve(world, held.origin(), held.role()).orElseThrow().role());
  }

  @Test
  void revalidatingAContainerThatIsGoneResolvesToNothing() {
    AtomicReference<Storage<ItemVariant>> next = new AtomicReference<>(new FakeSlottedStorage(27));
    StorageProviderResolver resolver = new StorageProviderResolver((w, p) -> next.get());
    StorageProvider held = resolver.resolve(world, POS).orElseThrow();

    next.set(null);

    assertTrue(resolver.resolve(world, held.origin(), held.role()).isEmpty());
  }

  @Test
  void revalidatingAgainstADifferentWorldResolvesToNothing() {
    StorageProviderResolver resolver = resolverFinding(new FakeSlottedStorage(27));
    StorageProvider held = resolver.resolve(world, POS).orElseThrow();
    World otherWorld = mock(World.class);
    when(otherWorld.getRegistryKey()).thenReturn(NETHER);

    assertTrue(resolver.resolve(otherWorld, held.origin(), held.role()).isEmpty());
  }

  static Stream<Arguments> blockEntities() {
    return Stream.of(
        Arguments.of("a chest", new ChestBlockEntity(POS, Blocks.CHEST.getDefaultState()), true),
        Arguments.of("a barrel", new BarrelBlockEntity(POS, Blocks.BARREL.getDefaultState()), true),
        Arguments.of(
            "a shulker box",
            new ShulkerBoxBlockEntity(POS, Blocks.SHULKER_BOX.getDefaultState()),
            true),
        Arguments.of("a sign", new SignBlockEntity(POS, Blocks.OAK_SIGN.getDefaultState()), false),
        Arguments.of(
            "a moving piston",
            new PistonBlockEntity(POS, Blocks.MOVING_PISTON.getDefaultState()),
            false),
        Arguments.of("nothing", null, false));
  }

  @ParameterizedTest(name = "{0}: {2}")
  @MethodSource("blockEntities")
  void onlyABlockEntityWithSomewhereToPutItemsMayHoldThem(
      String name, BlockEntity blockEntity, boolean expected) {
    assertEquals(expected, StorageProviderResolver.mayHoldItems(blockEntity));
  }

  static Stream<Arguments> missingArguments() {
    return Stream.of(
        missing("world", () -> resolverFinding(null).resolve(null, POS)),
        missing("position", () -> resolverFinding(null).resolve(mock(World.class), null)),
        missing("role", () -> resolverFinding(null).resolve(mock(World.class), POS, null)),
        missing("lookup", () -> new StorageProviderResolver(null)));
  }

  private static Arguments missing(String argument, Executable call) {
    return Arguments.of(argument, call);
  }

  @ParameterizedTest(name = "no {0}")
  @MethodSource("missingArguments")
  void aMissingArgumentIsRefused(String argument, Executable call) {
    assertThrows(NullPointerException.class, call);
  }
}
