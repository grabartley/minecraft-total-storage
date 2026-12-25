package com.grahambartley.totalstorage.lock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.screen.slot.Slot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;

@ExtendWith(MinecraftBootstrap.class)
class LockedSlotStateTest {
  private static final Inventory PLAYER_INVENTORY = mock(PlayerInventory.class);
  private static final Inventory CHEST = mock(SimpleInventory.class);
  private static final int LEFT_BUTTON = 0;
  private static final int RIGHT_BUTTON = 1;
  private static final int MIDDLE_BUTTON = 2;

  @Test
  void altWithTheLeftButtonTogglesALock() {
    assertTrue(LockedSlotState.isLockToggle(LEFT_BUTTON, true));
  }

  @Test
  void aPlainLeftClickStillMovesItems() {
    assertFalse(LockedSlotState.isLockToggle(LEFT_BUTTON, false));
  }

  @ParameterizedTest
  @ValueSource(ints = {RIGHT_BUTTON, MIDDLE_BUTTON, 3, 4})
  void noOtherButtonTogglesALockEvenWithAltHeld(int button) {
    assertFalse(LockedSlotState.isLockToggle(button, true));
  }

  @ParameterizedTest
  @ValueSource(ints = {RIGHT_BUTTON, MIDDLE_BUTTON, 3, 4})
  void everyOtherButtonKeepsItsVanillaMeaning(int button) {
    assertFalse(LockedSlotState.isLockToggle(button, false));
  }

  @ParameterizedTest
  @ValueSource(ints = {0, 8, 9, 35})
  void aMainInventorySlotIsLockable(int index) {
    Slot slot = new Slot(PLAYER_INVENTORY, index, 0, 0);

    assertTrue(LockedSlotState.isLockable(slot));
  }

  @ParameterizedTest
  @ValueSource(ints = {36, 37, 38, 39, 40})
  void armourAndOffhandSlotsAreNotLockable(int index) {
    Slot slot = new Slot(PLAYER_INVENTORY, index, 0, 0);

    assertFalse(LockedSlotState.isLockable(slot));
  }

  @ParameterizedTest
  @ValueSource(ints = {0, 9, 26})
  void aContainerSlotIsNotLockableEvenAtALockableIndex(int index) {
    Slot slot = new Slot(CHEST, index, 0, 0);

    assertFalse(LockedSlotState.isLockable(slot));
  }

  @Test
  void anAbsentSlotIsNotLockable() {
    assertFalse(LockedSlotState.isLockable(null));
  }

  @ParameterizedTest(name = "alt={0} locked={1}")
  @CsvSource({
    "true, true, true",
    "true, false, false",
    "false, true, false",
    "false, false, false"
  })
  void aLockIsOnlyExplainedOnALockedSlotWhileAltIsHeld(
      boolean altDown, boolean locked, boolean explained) {
    final MinecraftClient client = mock(MinecraftClient.class);
    client.player = mock(ClientPlayerEntity.class);
    when(client.player.getAttachedOrElse(LockedSlotsAttachment.TYPE, LockedSlots.empty()))
        .thenReturn(locked ? LockedSlots.of(List.of(9)) : LockedSlots.empty());

    try (MockedStatic<MinecraftClient> running = mockStatic(MinecraftClient.class)) {
      running.when(MinecraftClient::getInstance).thenReturn(client);

      assertEquals(
          explained, LockedSlotState.explainsLock(new Slot(PLAYER_INVENTORY, 9, 0, 0), altDown));
    }
  }
}
