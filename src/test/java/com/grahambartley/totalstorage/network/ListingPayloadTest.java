package com.grahambartley.totalstorage.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.listing.ListingPage;
import com.grahambartley.totalstorage.listing.ListingRow;
import com.grahambartley.totalstorage.listing.ListingStatus;
import com.grahambartley.totalstorage.listing.ListingWindow;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.item.Items;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrap.class)
class ListingPayloadTest {
  private static final int SYNC_ID = 4;

  static List<ListingPage<ItemVariant>> pages() {
    return List.of(
        new ListingPage<>(
            9L,
            ListingStatus.LIVE,
            72,
            5000,
            List.of(
                new ListingRow<>(ItemVariant.of(Items.DIAMOND), 4096L, 7),
                new ListingRow<>(ItemVariant.of(Items.OAK_LOG), 1L, 1))),
        new ListingPage<>(2L, ListingStatus.NO_RESULTS, 0, 0, List.of()),
        ListingPage.offline(3L));
  }

  @ParameterizedTest
  @MethodSource("pages")
  void aPageArrivesAsItWasSentWithNothingLeftOver(ListingPage<ItemVariant> page) {
    ListingPayload sent = new ListingPayload(SYNC_ID, page);
    RegistryByteBuf buffer = buffer();

    ListingPayload.CODEC.encode(buffer, sent);

    assertEquals(sent, ListingPayload.CODEC.decode(buffer));
    assertEquals(0, buffer.readableBytes());
  }

  @ParameterizedTest
  @ValueSource(ints = {ListingWindow.MAX_LENGTH + 1, -1})
  void aPacketClaimingARowCountNoPageCanHaveIsRefused(int rows) {
    RegistryByteBuf buffer = buffer();
    buffer.writeVarInt(SYNC_ID);
    buffer.writeVarLong(1L);
    buffer.writeEnumConstant(ListingStatus.LIVE);
    buffer.writeVarInt(0);
    buffer.writeVarInt(0);
    buffer.writeVarInt(rows);

    assertThrows(IllegalArgumentException.class, () -> ListingPayload.CODEC.decode(buffer));
  }

  private static RegistryByteBuf buffer() {
    return new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.of(Registries.REGISTRIES));
  }
}
