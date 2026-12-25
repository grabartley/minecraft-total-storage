package com.grahambartley.totalstorage.screenhandler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.totalstorage.tag.NetworkTagSet;
import com.grahambartley.totalstorage.terminal.TerminalSettings;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class TerminalOpenDataTest {

  private static final BlockPos SOMEWHERE = new BlockPos(12, 64, -30);

  @ParameterizedTest
  @CsvSource({
    "-40, " + TerminalSettings.MIN_RADIUS,
    "0, " + TerminalSettings.MIN_RADIUS,
    "8, 8",
    "10000, " + TerminalSettings.MAX_RADIUS
  })
  void aRadiusOutsideWhatATerminalCanReachIsClampedRatherThanTrusted(int given, int expected) {
    assertEquals(expected, data(given).radius());
  }

  @Test
  void aPayloadWithNoPermissionGrantsTheLesserOne() {
    TerminalOpenData data = new TerminalOpenData(SOMEWHERE, 8, null, NetworkTagSet.defaults());

    assertEquals(TerminalPermission.USE, data.permission());
    assertFalse(data.mayAdminister());
  }

  @Test
  void aPayloadWithNoTagSetStillCarriesThePresets() {
    TerminalOpenData data = new TerminalOpenData(SOMEWHERE, 8, TerminalPermission.USE, null);

    assertEquals(NetworkTagSet.defaults(), data.tags());
    assertFalse(data.tags().all().isEmpty());
  }

  @Test
  void aPayloadNamingNoTerminalIsRefusedOutright() {
    assertThrows(
        NullPointerException.class,
        () -> new TerminalOpenData(null, 8, TerminalPermission.USE, NetworkTagSet.defaults()));
  }

  @Test
  void theTerminalPositionIsCopiedSoItCannotBeMovedUnderTheScreen() {
    BlockPos.Mutable moving = new BlockPos.Mutable(1, 2, 3);
    TerminalOpenData data =
        new TerminalOpenData(moving, 8, TerminalPermission.USE, NetworkTagSet.defaults());

    moving.set(90, 90, 90);

    assertEquals(new BlockPos(1, 2, 3), data.terminal());
  }

  @Test
  void aPlayerGivenTheAdministerPermissionMayAdminister() {
    assertTrue(
        new TerminalOpenData(SOMEWHERE, 8, TerminalPermission.ADMINISTER, NetworkTagSet.defaults())
            .mayAdminister());
  }

  private static TerminalOpenData data(int radius) {
    return new TerminalOpenData(
        SOMEWHERE, radius, TerminalPermission.USE, NetworkTagSet.defaults());
  }

  static List<TerminalOpenData> wireCases() {
    return List.of(
        new TerminalOpenData(SOMEWHERE, 8, TerminalPermission.USE, NetworkTagSet.defaults()),
        new TerminalOpenData(
            new BlockPos(-30000000, -64, 29999999),
            32,
            TerminalPermission.ADMINISTER,
            NetworkTagSet.defaults()),
        new TerminalOpenData(
            SOMEWHERE,
            1,
            TerminalPermission.ADMINISTER,
            NetworkTagSet.defaults()
                .withCustomTag("ores", "Ores")
                .withItem("ores", "minecraft:raw_iron")));
  }

  @ParameterizedTest
  @MethodSource("wireCases")
  void everyFieldSurvivesTheWireUnchanged(TerminalOpenData data) {
    RegistryByteBuf buffer = buffer();

    TerminalOpenData.CODEC.encode(buffer, data);

    assertEquals(data, TerminalOpenData.CODEC.decode(buffer));
  }

  @ParameterizedTest
  @MethodSource("wireCases")
  void decodingConsumesExactlyWhatEncodingWrote(TerminalOpenData data) {
    RegistryByteBuf buffer = buffer();

    TerminalOpenData.CODEC.encode(buffer, data);
    TerminalOpenData.CODEC.decode(buffer);

    assertEquals(0, buffer.readableBytes());
  }

  @Test
  void aPermissionThisBuildDoesNotKnowDecodesAsTheLesserOne() {
    RegistryByteBuf buffer = forged("superuser");

    assertEquals(TerminalPermission.USE, TerminalOpenData.CODEC.decode(buffer).permission());
  }

  @Test
  void aRadiusForgedAboveWhatATerminalCanReachIsClampedOnArrival() {
    RegistryByteBuf buffer = forged("use", 9999);

    assertEquals(TerminalSettings.MAX_RADIUS, TerminalOpenData.CODEC.decode(buffer).radius());
  }

  @Test
  void theOpenPayloadIsTheSameSizeForEveryTerminalConfiguredTheSameWay() {
    RegistryByteBuf near = buffer();
    RegistryByteBuf far = buffer();

    TerminalOpenData.CODEC.encode(
        near, new TerminalOpenData(SOMEWHERE, 4, TerminalPermission.USE, NetworkTagSet.defaults()));
    TerminalOpenData.CODEC.encode(
        far, new TerminalOpenData(SOMEWHERE, 4, TerminalPermission.USE, NetworkTagSet.defaults()));

    assertEquals(near.readableBytes(), far.readableBytes());
  }

  private static RegistryByteBuf buffer() {
    return new RegistryByteBuf(Unpooled.buffer(), null);
  }

  private static RegistryByteBuf forged(String permission) {
    return forged(permission, 8);
  }

  private static RegistryByteBuf forged(String permission, int radius) {
    RegistryByteBuf buffer = buffer();
    buffer.writeBlockPos(SOMEWHERE);
    buffer.writeVarInt(radius);
    buffer.writeString(permission);
    buffer.writeCollection(List.<String>of(), PacketByteBuf::writeString);
    return buffer;
  }
}
