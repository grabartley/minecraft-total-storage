package com.grahambartley.totalstorage.screenhandler;

import com.grahambartley.totalstorage.tag.NetworkTagPacketCodec;
import com.grahambartley.totalstorage.tag.NetworkTagSet;
import com.grahambartley.totalstorage.terminal.TerminalSettings;
import java.util.Objects;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.util.math.BlockPos;

public record TerminalOpenData(
    BlockPos terminal, int radius, TerminalPermission permission, NetworkTagSet tags) {
  public static final PacketCodec<RegistryByteBuf, TerminalOpenData> CODEC =
      PacketCodec.of(TerminalOpenData::write, TerminalOpenData::read);

  public TerminalOpenData {
    Objects.requireNonNull(terminal, "terminal");
    terminal = terminal.toImmutable();
    radius = Math.max(TerminalSettings.MIN_RADIUS, Math.min(TerminalSettings.MAX_RADIUS, radius));
    permission = permission == null ? TerminalPermission.USE : permission;
    tags = tags == null ? NetworkTagSet.defaults() : tags;
  }

  public boolean mayAdminister() {
    return permission.mayAdminister();
  }

  private static void write(TerminalOpenData data, RegistryByteBuf buf) {
    buf.writeBlockPos(data.terminal());
    buf.writeVarInt(data.radius());
    buf.writeString(data.permission().id());
    NetworkTagPacketCodec.INSTANCE.encode(buf, data.tags());
  }

  private static TerminalOpenData read(RegistryByteBuf buf) {
    final BlockPos terminal = buf.readBlockPos();
    final int radius = buf.readVarInt();
    final TerminalPermission permission =
        TerminalPermission.fromId(buf.readString()).orElse(TerminalPermission.USE);
    return new TerminalOpenData(
        terminal, radius, permission, NetworkTagPacketCodec.INSTANCE.decode(buf));
  }
}
