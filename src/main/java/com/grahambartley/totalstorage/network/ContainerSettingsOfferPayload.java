package com.grahambartley.totalstorage.network;

import com.grahambartley.totalstorage.TotalStorage;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record ContainerSettingsOfferPayload(int syncId) implements CustomPayload {
  public static final CustomPayload.Id<ContainerSettingsOfferPayload> ID =
      new CustomPayload.Id<>(Identifier.of(TotalStorage.MOD_ID, "container_settings_offer"));
  public static final PacketCodec<RegistryByteBuf, ContainerSettingsOfferPayload> CODEC =
      PacketCodecs.VAR_INT
          .xmap(ContainerSettingsOfferPayload::new, ContainerSettingsOfferPayload::syncId)
          .cast();

  @Override
  public CustomPayload.Id<ContainerSettingsOfferPayload> getId() {
    return ID;
  }
}
