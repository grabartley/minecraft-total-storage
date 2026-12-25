package com.grahambartley.totalstorage.command;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonElement;
import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.mojang.serialization.JsonOps;
import java.util.stream.Stream;
import net.minecraft.text.Text;
import net.minecraft.text.TextCodecs;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@ExtendWith(MinecraftBootstrap.class)
class CommandMessagesTest {
  private static final Identifier BARREL = Identifier.ofVanilla("barrel");

  @ParameterizedTest
  @MethodSource("eligibilityLines")
  void anEligibilityLineReachesThePlayerWithItsBlockNamed(Text line, String expected) {
    final JsonElement sent =
        TextCodecs.CODEC.encodeStart(JsonOps.INSTANCE, line).getOrThrow(AssertionError::new);
    final Text received =
        TextCodecs.CODEC.parse(JsonOps.INSTANCE, sent).getOrThrow(AssertionError::new);

    assertEquals(expected, received.getString());
  }

  private static Stream<Arguments> eligibilityLines() {
    return Stream.of(
        Arguments.of(
            CommandMessages.eligibilityLine(BARREL, true), "minecraft:barrel is forced eligible"),
        Arguments.of(
            CommandMessages.eligibilityLine(BARREL, false),
            "minecraft:barrel is forced ineligible"),
        Arguments.of(
            CommandMessages.eligibilitySet(BARREL, true), "Forced minecraft:barrel eligible"),
        Arguments.of(
            CommandMessages.eligibilityCleared(BARREL),
            "Stopped forcing eligibility for minecraft:barrel"),
        Arguments.of(
            CommandMessages.eligibilityNotOverridden(BARREL),
            "Nothing was forcing eligibility for minecraft:barrel"));
  }
}
