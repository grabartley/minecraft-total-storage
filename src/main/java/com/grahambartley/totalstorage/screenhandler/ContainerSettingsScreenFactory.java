package com.grahambartley.totalstorage.screenhandler;

import java.util.Objects;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public record ContainerSettingsScreenFactory(ContainerSettingsOpenData data)
    implements ExtendedScreenHandlerFactory<ContainerSettingsOpenData> {
  public ContainerSettingsScreenFactory {
    Objects.requireNonNull(data, "data");
  }

  @Override
  public Text getDisplayName() {
    return Text.empty();
  }

  @Override
  public ScreenHandler createMenu(int syncId, PlayerInventory inventory, PlayerEntity player) {
    return new ContainerSettingsScreenHandler(syncId, inventory, data);
  }

  @Override
  public ContainerSettingsOpenData getScreenOpeningData(ServerPlayerEntity player) {
    return data;
  }
}
