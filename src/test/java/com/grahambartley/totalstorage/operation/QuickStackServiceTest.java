package com.grahambartley.totalstorage.operation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.grahambartley.shared.config.api.WorldSettings;
import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.config.TotalStorageConfig;
import com.grahambartley.totalstorage.filter.FilterCandidateFactory;
import com.grahambartley.totalstorage.lock.LockedSlots;
import com.grahambartley.totalstorage.lock.LockedSlotsAttachment;
import java.util.List;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.MockedStatic;

@ExtendWith(MinecraftBootstrap.class)
class QuickStackServiceTest {
  private static final BlockPos STANDING = new BlockPos(4, 64, 7);
  private static final int RADIUS = 8;

  private final MockedStatic<WorldSettings> settings = mockStatic(WorldSettings.class);
  private final QuickStackTargets targets = mock(QuickStackTargets.class);
  private final ServerWorld world = mock(ServerWorld.class);
  private final ServerPlayerEntity player = mock(ServerPlayerEntity.class);
  private final QuickStackService service =
      new QuickStackService(targets, new FilterCandidateFactory());
  private PlayerInventory inventory;

  @BeforeEach
  void carrySomethingToStack() {
    inventory = new PlayerInventory(player);
    inventory.setStack(3, new ItemStack(Items.COBBLESTONE, 20));
    when(player.getInventory()).thenReturn(inventory);
    when(player.getWorld()).thenReturn(world);
    when(player.getBlockPos()).thenReturn(STANDING);
    when(player.getAttachedOrElse(LockedSlotsAttachment.TYPE, LockedSlots.empty()))
        .thenReturn(LockedSlots.empty());
    settings
        .when(() -> WorldSettings.value(TotalStorageConfig.QUICK_STACK_RADIUS))
        .thenReturn(RADIUS);
  }

  @AfterEach
  void restoreSettings() {
    settings.close();
  }

  @Test
  void aPlayerWithNoContainerNearbyKeepsWhatTheyCarry() {
    allowQuickStack(true);
    when(targets.around(world, STANDING, RADIUS)).thenReturn(List.of());

    assertEquals(QuickStackResult.NOTHING_TO_STACK, service.quickStack(player).result());
    assertEquals(20, inventory.getStack(3).getCount());
  }

  @Test
  void aServerThatTurnedQuickStackOffRefusesBeforeLookingAround() {
    allowQuickStack(false);

    assertEquals(QuickStackResult.REFUSED, service.quickStack(player).result());
    verifyNoInteractions(targets);
  }

  private void allowQuickStack(boolean allowed) {
    settings
        .when(() -> WorldSettings.value(TotalStorageConfig.QUICK_STACK_ENABLED))
        .thenReturn(allowed);
  }
}
