package com.grahambartley.totalstorage.sort;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.lock.LockedSlots;
import java.util.List;
import java.util.function.Function;
import java.util.stream.IntStream;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.screen.AnvilScreenHandler;
import net.minecraft.screen.BrewingStandScreenHandler;
import net.minecraft.screen.CraftingScreenHandler;
import net.minecraft.screen.EnchantmentScreenHandler;
import net.minecraft.screen.FurnaceScreenHandler;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ShulkerBoxScreenHandler;
import net.minecraft.world.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@ExtendWith(MinecraftBootstrap.class)
class SortableSlotsTest {
  private static final int SYNC_ID = 1;
  private static final int CHEST_SLOTS = 27;

  private final PlayerEntity player = mock(PlayerEntity.class);
  private PlayerInventory inventory;

  @BeforeEach
  void givePlayerAnInventory() {
    inventory = new PlayerInventory(player);
    when(player.getInventory()).thenReturn(inventory);
    when(player.getWorld()).thenReturn(mock(World.class));
  }

  private static List<Arguments> containers() {
    return List.of(
        Arguments.of(
            "a chest",
            (Opener)
                (own, held) -> GenericContainerScreenHandler.createGeneric9x3(SYNC_ID, own, held)),
        Arguments.of(
            "a shulker box",
            (Opener) (own, held) -> new ShulkerBoxScreenHandler(SYNC_ID, own, held)));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("containers")
  void aContainerOffersItsOwnSlotsAndNoneOfThePlayers(String name, Opener opener) {
    Inventory held = new SimpleInventory(CHEST_SLOTS);

    SortTarget target =
        SortableSlots.resolve(opener.open(inventory, held), player, LockedSlots.empty())
            .orElseThrow();

    assertSame(held, target.inventory());
    assertEquals(IntStream.range(0, CHEST_SLOTS).boxed().toList(), target.indices());
  }

  private static List<Named<Function<PlayerInventory, ScreenHandler>>> screensThatRefuse() {
    return List.of(
        Named.of("crafting table", own -> new CraftingScreenHandler(SYNC_ID, own)),
        Named.of("furnace", own -> new FurnaceScreenHandler(SYNC_ID, own)),
        Named.of("anvil", own -> new AnvilScreenHandler(SYNC_ID, own)),
        Named.of("brewing stand", own -> new BrewingStandScreenHandler(SYNC_ID, own)),
        Named.of("enchanting table", own -> new EnchantmentScreenHandler(SYNC_ID, own)));
  }

  @ParameterizedTest
  @MethodSource("screensThatRefuse")
  void aScreenWhoseSlotsMeanSomethingOffersNothing(
      Function<PlayerInventory, ScreenHandler> screen) {
    assertTrue(
        SortableSlots.resolve(screen.apply(inventory), player, LockedSlots.empty()).isEmpty());
  }

  @Test
  void theInventoryScreenOffersTheMainInventoryWithoutHotbarArmourOrOffhand() {
    SortTarget target =
        SortableSlots.resolve(ownScreen(), player, LockedSlots.empty()).orElseThrow();

    assertSame(inventory, target.inventory());
    assertEquals(IntStream.rangeClosed(9, 35).boxed().toList(), target.indices());
  }

  @Test
  void lockedSlotsAreLeftOutOfTheInventory() {
    List<Integer> locked = List.of(9, 20, 35);

    SortTarget target =
        SortableSlots.resolve(ownScreen(), player, LockedSlots.of(locked)).orElseThrow();

    assertEquals(
        IntStream.rangeClosed(9, 35).boxed().filter(index -> !locked.contains(index)).toList(),
        target.indices());
  }

  @Test
  void aMissingScreenOrPlayerOffersNothing() {
    assertTrue(SortableSlots.resolve(null, player, LockedSlots.empty()).isEmpty());
    assertTrue(SortableSlots.resolve(ownScreen(), null, LockedSlots.empty()).isEmpty());
  }

  private ScreenHandler ownScreen() {
    return new PlayerScreenHandler(inventory, true, player);
  }

  @FunctionalInterface
  private interface Opener {
    ScreenHandler open(PlayerInventory own, Inventory held);
  }
}
