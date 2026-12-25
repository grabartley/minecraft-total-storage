package com.grahambartley.totalstorage.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryByteBuf;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class FuzzySearchPayloadTest {
  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void theWantedStateSurvivesTheWireAndNothingElseIsSent(boolean enabled) {
    final RegistryByteBuf buffer = new RegistryByteBuf(Unpooled.buffer(), null);

    FuzzySearchPayload.CODEC.encode(buffer, new FuzzySearchPayload(enabled));

    assertEquals(enabled, FuzzySearchPayload.CODEC.decode(buffer).enabled());
    assertEquals(0, buffer.readableBytes());
  }
}
