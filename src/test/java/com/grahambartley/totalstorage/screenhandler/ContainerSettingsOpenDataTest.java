package com.grahambartley.totalstorage.screenhandler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.netty.buffer.Unpooled;
import java.util.stream.Stream;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ContainerSettingsOpenDataTest {
  static Stream<Arguments> places() {
    return Stream.of(
        Arguments.of(new BlockPos(12, 64, -30), new BlockPos(14, 64, -30)),
        Arguments.of(new BlockPos(-30000000, -64, 29999999), new BlockPos(0, 319, 0)));
  }

  @ParameterizedTest
  @MethodSource("places")
  void theTerminalAndContainerSurviveTheWireWithNothingLeftOver(
      BlockPos terminal, BlockPos container) {
    RegistryByteBuf buffer = new RegistryByteBuf(Unpooled.buffer(), null);
    ContainerSettingsOpenData data = new ContainerSettingsOpenData(terminal, container);

    ContainerSettingsOpenData.CODEC.encode(buffer, data);

    assertEquals(data, ContainerSettingsOpenData.CODEC.decode(buffer));
    assertEquals(0, buffer.readableBytes());
  }

  @Test
  void bothPlacesAreRequired() {
    assertThrows(
        NullPointerException.class, () -> new ContainerSettingsOpenData(null, BlockPos.ORIGIN));
    assertThrows(
        NullPointerException.class, () -> new ContainerSettingsOpenData(BlockPos.ORIGIN, null));
  }
}
