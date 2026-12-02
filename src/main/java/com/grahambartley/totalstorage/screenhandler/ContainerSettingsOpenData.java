package com.grahambartley.totalstorage.screenhandler;

import java.util.Objects;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.util.math.BlockPos;

public record ContainerSettingsOpenData(BlockPos terminal, BlockPos container) {
  public static final PacketCodec<RegistryByteBuf, ContainerSettingsOpenData> CODEC =
      PacketCodec.tuple(
          BlockPos.PACKET_CODEC,
          ContainerSettingsOpenData::terminal,
          BlockPos.PACKET_CODEC,
          ContainerSettingsOpenData::container,
          ContainerSettingsOpenData::new);

  public ContainerSettingsOpenData {
    terminal = Objects.requireNonNull(terminal, "terminal").toImmutable();
    container = Objects.requireNonNull(container, "container").toImmutable();
  }
}
