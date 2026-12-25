package com.grahambartley.totalstorage.tag;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Set;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.RegistryByteBuf;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class NetworkTagCodecTest {
  private static List<NetworkTagSet> roundTripCases() {
    return List.of(
        NetworkTagSet.defaults(),
        NetworkTagSet.defaults().withCustomTag("ores", "Ores"),
        NetworkTagSet.defaults()
            .withCustomTag("ores", "Ores")
            .withItem("ores", "minecraft:coal")
            .withItem("ores", "minecraft:raw_iron"),
        NetworkTagSet.defaults()
            .withCustomTag("ores")
            .withCustomTag("crops")
            .withItem("ores", "minecraft:coal")
            .withItem("crops", "minecraft:wheat"));
  }

  @ParameterizedTest
  @MethodSource("roundTripCases")
  void aTagSetSurvivesEncodingAndDecoding(NetworkTagSet original) {
    assertEquals(original, decode(encode(original)));
  }

  @Test
  void anItemCarryingSeveralTagsStillCarriesThemAllAfterAReload() {
    NetworkTagSet tags =
        NetworkTagSet.defaults()
            .withCustomTag("ores")
            .withCustomTag("smeltable")
            .withItem("ores", "minecraft:raw_iron")
            .withItem("smeltable", "minecraft:raw_iron");

    assertEquals(Set.of("ores", "smeltable"), decode(encode(tags)).tagIdsFor("minecraft:raw_iron"));
  }

  @Test
  void onlyCustomTagsAreWrittenBecausePresetsAreRebuiltOnRead() {
    JsonArray encoded = encode(NetworkTagSet.defaults().withCustomTag("ores")).getAsJsonArray();

    assertEquals(1, encoded.size());
    assertEquals("ores", encoded.get(0).getAsJsonObject().get("id").getAsString());
  }

  @Test
  void aSaveFromABuildWithoutPresetsStillDecodesToEveryPreset() {
    assertEquals(NetworkTagSet.defaults().all(), decode(new JsonArray()).all());
  }

  @Test
  void aSavedTagWithoutANameIsNamedAfterItsId() {
    JsonArray saved = new JsonArray();
    saved.add(tagJson("ores"));

    assertEquals("ores", decode(saved).byId("ores").orElseThrow().displayName());
  }

  @Test
  void aSavedTagWithABlankIdIsDroppedRatherThanLosingTheRest() {
    JsonArray saved = new JsonArray();
    saved.add(tagJson("  "));
    saved.add(tagJson("ores"));

    assertEquals(List.of(NetworkTag.custom("ores")), decode(saved).custom());
  }

  @Test
  void aSavedTagThatCollidesWithAPresetIsDroppedRatherThanShadowingIt() {
    JsonArray saved = new JsonArray();
    saved.add(tagJson(PresetTag.WOOD.id()));

    NetworkTagSet decoded = decode(saved);

    assertTrue(decoded.custom().isEmpty());
    assertTrue(decoded.byId(PresetTag.WOOD.id()).orElseThrow().immutable());
  }

  @Test
  void twoEquallyConfiguredNetworksEncodeIdenticallyWhateverOrderBuiltThem() {
    NetworkTagSet forwards =
        NetworkTagSet.defaults()
            .withCustomTag("zinc")
            .withCustomTag("alloys")
            .withItem("zinc", "b:two")
            .withItem("zinc", "a:one");
    NetworkTagSet backwards =
        NetworkTagSet.defaults()
            .withCustomTag("alloys")
            .withCustomTag("zinc")
            .withItem("zinc", "a:one")
            .withItem("zinc", "b:two");

    assertEquals(encode(forwards).toString(), encode(backwards).toString());
  }

  private static JsonObject tagJson(String id) {
    JsonObject tag = new JsonObject();
    tag.addProperty("id", id);
    return tag;
  }

  private static JsonElement encode(NetworkTagSet tags) {
    return NetworkTagCodec.CODEC.encodeStart(JsonOps.INSTANCE, tags).getOrThrow();
  }

  private static NetworkTagSet decode(JsonElement encoded) {
    return NetworkTagCodec.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();
  }

  private static List<NetworkTagSet> wireCases() {
    return List.of(
        NetworkTagSet.defaults(),
        NetworkTagSet.defaults().withCustomTag("ores", "Ores"),
        NetworkTagSet.defaults()
            .withCustomTag("ores", "Ores")
            .withCustomTag("crops", "Crops")
            .withItem("ores", "minecraft:coal")
            .withItem("ores", "minecraft:raw_iron")
            .withItem("crops", "minecraft:wheat"));
  }

  @ParameterizedTest
  @MethodSource("wireCases")
  void aTagSetSurvivesTheWireUnchanged(NetworkTagSet tags) {
    RegistryByteBuf buffer = buffer();

    NetworkTagCodec.PACKET_CODEC.encode(buffer, tags);

    assertEquals(tags, NetworkTagCodec.PACKET_CODEC.decode(buffer));
  }

  @ParameterizedTest
  @MethodSource("wireCases")
  void decodingConsumesExactlyWhatEncodingWrote(NetworkTagSet tags) {
    RegistryByteBuf buffer = buffer();

    NetworkTagCodec.PACKET_CODEC.encode(buffer, tags);
    NetworkTagCodec.PACKET_CODEC.decode(buffer);

    assertEquals(0, buffer.readableBytes());
  }

  @Test
  void aMultiTaggedItemArrivesCarryingEveryTag() {
    NetworkTagSet tags =
        NetworkTagSet.defaults()
            .withCustomTag("ores")
            .withCustomTag("smeltable")
            .withItem("ores", "minecraft:raw_iron")
            .withItem("smeltable", "minecraft:raw_iron");
    RegistryByteBuf buffer = buffer();

    NetworkTagCodec.PACKET_CODEC.encode(buffer, tags);

    assertEquals(
        Set.of("ores", "smeltable"),
        NetworkTagCodec.PACKET_CODEC.decode(buffer).tagIdsFor("minecraft:raw_iron"));
  }

  @Test
  void presetsDoNotTravelBecauseTheClientAlreadyHasThem() {
    RegistryByteBuf empty = buffer();
    RegistryByteBuf oneCustom = buffer();

    NetworkTagCodec.PACKET_CODEC.encode(empty, NetworkTagSet.defaults());
    NetworkTagCodec.PACKET_CODEC.encode(oneCustom, NetworkTagSet.defaults().withCustomTag("ores"));

    assertEquals(1, empty.readableBytes());
    assertTrue(oneCustom.readableBytes() > empty.readableBytes());
    assertEquals(NetworkTagSet.defaults().all(), NetworkTagCodec.PACKET_CODEC.decode(empty).all());
  }

  @Test
  void aTagWithABlankIdOnTheWireIsDroppedRatherThanRefusingThePacket() {
    RegistryByteBuf buffer = buffer();
    buffer.writeVarInt(2);
    writeRawTag(buffer, "   ");
    writeRawTag(buffer, "ores");

    assertEquals(
        List.of(NetworkTag.custom("ores")), NetworkTagCodec.PACKET_CODEC.decode(buffer).custom());
  }

  private static void writeRawTag(PacketByteBuf buffer, String id) {
    buffer.writeString(id);
    buffer.writeString(id);
    buffer.writeCollection(List.<String>of(), PacketByteBuf::writeString);
  }

  private static RegistryByteBuf buffer() {
    return new RegistryByteBuf(Unpooled.buffer(), null);
  }
}
