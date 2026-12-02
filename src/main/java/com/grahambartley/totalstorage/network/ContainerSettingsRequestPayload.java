package com.grahambartley.totalstorage.network;

import com.grahambartley.totalstorage.TotalStorage;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record ContainerSettingsRequestPayload(int syncId) implements CustomPayload {
  public static final CustomPayload.Id<ContainerSettingsRequestPayload> ID =
      new CustomPayload.Id<>(Identifier.of(TotalStorage.MOD_ID, "container_settings_request"));
  public static final PacketCodec<RegistryByteBuf, ContainerSettingsRequestPayload> CODEC =
      PacketCodecs.VAR_INT
          .xmap(ContainerSettingsRequestPayload::new, ContainerSettingsRequestPayload::syncId)
          .cast();

  @Override
  public CustomPayload.Id<ContainerSettingsRequestPayload> getId() {
    return ID;
  }
}
