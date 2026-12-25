package com.grahambartley.totalstorage.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.operation.WithdrawDestination;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.item.Items;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrap.class)
class WithdrawRequestPayloadTest {
  @ParameterizedTest
  @ValueSource(ints = {Integer.MAX_VALUE, 100_000})
  void anAmountLargerThanAnyoneCouldCarryIsClampedRatherThanRefused(int amount) {
    assertEquals(WithdrawRequestPayload.MAX_AMOUNT, WithdrawRequestPayload.boundedAmount(amount));
  }

  @ParameterizedTest
  @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
  void anAmountBelowNothingBecomesNothing(int amount) {
    assertEquals(0, WithdrawRequestPayload.boundedAmount(amount));
  }

  @ParameterizedTest
  @ValueSource(ints = {1, 64, 2000})
  void anAmountWithinBoundsIsCarriedUnchanged(int amount) {
    assertEquals(amount, WithdrawRequestPayload.boundedAmount(amount));
  }

  @Test
  void everythingARequestNamedSurvivesTheWireUnchanged() {
    RegistryByteBuf buffer =
        new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.of(Registries.REGISTRIES));
    WithdrawRequestPayload sent =
        new WithdrawRequestPayload(
            7, ItemVariant.of(Items.DIAMOND), 32, WithdrawDestination.INVENTORY);

    WithdrawRequestPayload.CODEC.encode(buffer, sent);

    assertEquals(sent, WithdrawRequestPayload.CODEC.decode(buffer));
    assertEquals(0, buffer.readableBytes());
  }
}
