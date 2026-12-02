package com.grahambartley.totalstorage.screenhandler;

import com.grahambartley.totalstorage.ModScreenHandlers;
import com.grahambartley.totalstorage.access.TerminalAccessControl;
import com.grahambartley.totalstorage.terminal.TerminalAddress;
import java.util.Objects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public class ContainerSettingsScreenHandler extends ScreenHandler implements TerminalSettingsHost {
  private final ContainerSettingsOpenData data;
  private final TerminalSettingsState settings;
  private final TerminalTagState tags = new TerminalTagState();

  public ContainerSettingsScreenHandler(
      int syncId, PlayerInventory playerInventory, ContainerSettingsOpenData data) {
    super(ModScreenHandlers.CONTAINER_SETTINGS, syncId);
    this.data = Objects.requireNonNull(data, "data");
    this.settings = TerminalSettingsState.focusedOn(data.container());
  }

  @Override
  public int syncId() {
    return syncId;
  }

  @Override
  public BlockPos terminal() {
    return data.terminal();
  }

  public BlockPos container() {
    return data.container();
  }

  @Override
  public TerminalSettingsState settings() {
    return settings;
  }

  @Override
  public TerminalTagState tags() {
    return tags;
  }

  @Override
  public boolean canUse(PlayerEntity player) {
    if (player == null) {
      return false;
    }
    if (!(player.getWorld() instanceof ServerWorld world)) {
      return true;
    }
    return player.canInteractWithBlockAt(data.container(), REACH)
        && ContainerSettingsOpener.offerFor(world, data.terminal(), data.container(), player)
            .isOffered();
  }

  @Override
  public ItemStack quickMove(PlayerEntity player, int index) {
    return ItemStack.EMPTY;
  }

  @Override
  public void onClosed(PlayerEntity player) {
    super.onClosed(player);
    if (player != null && player.getWorld() instanceof ServerWorld world) {
      TerminalAccessControl.viewers()
          .closed(TerminalAddress.of(world, data.terminal()), player.getUuid());
    }
  }
}
