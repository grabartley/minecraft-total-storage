package com.grahambartley.totalstorage.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryByteBuf;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ContainerSettingsOfferPayloadTest {
  @ParameterizedTest
  @ValueSource(ints = {0, 1, 99})
  void theScreenItNamesSurvivesTheWireWithNothingLeftOver(int syncId) {
    RegistryByteBuf buffer = new RegistryByteBuf(Unpooled.buffer(), null);

    ContainerSettingsOfferPayload.CODEC.encode(buffer, new ContainerSettingsOfferPayload(syncId));

    assertEquals(syncId, ContainerSettingsOfferPayload.CODEC.decode(buffer).syncId());
    assertEquals(0, buffer.readableBytes());
  }
}
