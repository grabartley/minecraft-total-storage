package com.grahambartley.totalstorage.lock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

  @ParameterizedTest(name = "button {0}, alt={1}: {2}")
  @CsvSource({
    LEFT_BUTTON + ", true, true",
    LEFT_BUTTON + ", false, false",
    RIGHT_BUTTON + ", true, false",
    RIGHT_BUTTON + ", false, false",
    MIDDLE_BUTTON + ", true, false",
    MIDDLE_BUTTON + ", false, false",
    "3, true, false",
    "3, false, false",
    "4, true, false",
    "4, false, false"
  })
  void onlyAltWithTheLeftButtonTogglesALock(int button, boolean altDown, boolean toggles) {
    assertEquals(toggles, LockedSlotState.isLockToggle(button, altDown));
  }

  @ParameterizedTest(name = "slot {0}: {1}")
  @CsvSource({
    "0, true",
    "8, true",
    "9, true",
    "35, true",
    "36, false",
    "37, false",
    "38, false",
    "39, false",
    "40, false"
  })
  void onlyTheMainInventoryIsLockableAndNotArmourOrTheOffhand(int index, boolean lockable) {
    assertEquals(lockable, LockedSlotState.isLockable(new Slot(PLAYER_INVENTORY, index, 0, 0)));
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
