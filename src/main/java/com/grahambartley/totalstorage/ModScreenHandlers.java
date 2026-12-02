package com.grahambartley.totalstorage;

import com.grahambartley.totalstorage.screenhandler.ContainerSettingsOpenData;
import com.grahambartley.totalstorage.screenhandler.ContainerSettingsScreenHandler;
import com.grahambartley.totalstorage.screenhandler.TerminalOpenDataCodec;
import com.grahambartley.totalstorage.screenhandler.TerminalScreenHandler;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.util.Identifier;

public class ModScreenHandlers {
  public static final ScreenHandlerType<TerminalScreenHandler> TERMINAL =
      Registry.register(
          Registries.SCREEN_HANDLER,
          Identifier.of(TotalStorage.MOD_ID, "terminal"),
          new ExtendedScreenHandlerType<>(
              TerminalScreenHandler::new, TerminalOpenDataCodec.INSTANCE));

  public static final ScreenHandlerType<ContainerSettingsScreenHandler> CONTAINER_SETTINGS =
      Registry.register(
          Registries.SCREEN_HANDLER,
          Identifier.of(TotalStorage.MOD_ID, "container_settings"),
          new ExtendedScreenHandlerType<>(
              ContainerSettingsScreenHandler::new, ContainerSettingsOpenData.CODEC));

  public static void initialize() {}
}
