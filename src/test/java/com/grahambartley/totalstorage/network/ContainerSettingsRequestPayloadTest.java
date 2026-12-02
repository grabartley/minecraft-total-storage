package com.grahambartley.totalstorage.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryByteBuf;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ContainerSettingsRequestPayloadTest {
  @ParameterizedTest
  @ValueSource(ints = {0, 1, 99})
  void theScreenItNamesSurvivesTheWireWithNothingLeftOver(int syncId) {
    RegistryByteBuf buffer = new RegistryByteBuf(Unpooled.buffer(), null);

    ContainerSettingsRequestPayload.CODEC.encode(
        buffer, new ContainerSettingsRequestPayload(syncId));

    assertEquals(syncId, ContainerSettingsRequestPayload.CODEC.decode(buffer).syncId());
    assertEquals(0, buffer.readableBytes());
  }
}
