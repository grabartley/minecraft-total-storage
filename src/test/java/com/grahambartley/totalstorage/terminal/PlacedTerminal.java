package com.grahambartley.totalstorage.terminal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import com.grahambartley.shared.config.api.WorldSettings;
import com.grahambartley.totalstorage.access.TerminalAccessControl;
import com.grahambartley.totalstorage.access.TerminalAccessService;
import com.grahambartley.totalstorage.block.TerminalBlock;
import com.grahambartley.totalstorage.block.entity.TerminalBlockEntity;
import com.grahambartley.totalstorage.config.TerminalAccessMode;
import com.grahambartley.totalstorage.config.TotalStorageConfig;
import com.grahambartley.totalstorage.lifecycle.NetworkMembership;
import com.grahambartley.totalstorage.operation.OperationGuards;
import com.grahambartley.totalstorage.screenhandler.TerminalSettingsHost;
import com.grahambartley.totalstorage.screenhandler.TerminalSettingsState;
import com.grahambartley.totalstorage.storage.ScanRegion;
import com.grahambartley.totalstorage.storage.StorageOrigin;
import com.mojang.authlib.GameProfile;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.UnaryOperator;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.UserCache;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.mockito.MockedStatic;

public final class PlacedTerminal implements AutoCloseable {
  public static final RegistryKey<World> OVERWORLD =
      RegistryKey.of(RegistryKeys.WORLD, Identifier.ofVanilla("overworld"));
  public static final BlockPos TERMINAL = new BlockPos(3, 64, 3);
  public static final BlockPos CONTAINER = new BlockPos(4, 64, 3);
  public static final BlockPos OTHER_CONTAINER = new BlockPos(6, 64, 3);
  public static final BlockPos OUT_OF_REACH = new BlockPos(40, 64, 3);
  public static final BlockPos NO_TERMINAL = new BlockPos(3, 70, 3);
  public static final TerminalAddress ADDRESS = new TerminalAddress(OVERWORLD, TERMINAL);
  public static final int SERVER_MAXIMUM = 16;
  public static final int SYNC_ID = 7;

  private static final int RADIUS = 8;

  private final ServerWorld world = mock(ServerWorld.class);
  private final MinecraftServer server = mock(MinecraftServer.class);
  private final PlayerManager online = mock(PlayerManager.class);
  private final UserCache known = mock(UserCache.class);
  private final TerminalBlockEntity terminal = mock(TerminalBlockEntity.class);
  private final NetworkMembership network = mock(NetworkMembership.class);
  private final Set<UUID> players = new HashSet<>();
  private final MockedStatic<WorldSettings> settings = mockStatic(WorldSettings.class);
  private final MockedStatic<ServerPlayNetworking> packets = mockStatic(ServerPlayNetworking.class);
  private final MockedStatic<NetworkMembership> scans = mockStatic(NetworkMembership.class);

  private final ServerPlayerEntity owner;
  private final ServerPlayerEntity guest;
  private final ServerPlayerEntity stranger;

  public PlacedTerminal() {
    when(server.getPlayerManager()).thenReturn(online);
    when(server.getUserCache()).thenReturn(known);
    when(known.findByName(anyString())).thenReturn(Optional.empty());
    when(known.getByUuid(any())).thenReturn(Optional.empty());
    when(world.getServer()).thenReturn(server);
    when(world.getRegistryKey()).thenReturn(OVERWORLD);
    when(world.getBlockEntity(TERMINAL)).thenReturn(terminal);
    when(world.isChunkLoaded(any(BlockPos.class))).thenReturn(true);
    when(world.isInBuildLimit(any())).thenReturn(true);
    when(world.getBlockState(any())).thenReturn(Blocks.AIR.getDefaultState());
    powered(true);
    serverMaximum(SERVER_MAXIMUM);
    settings
        .when(() -> WorldSettings.value(TotalStorageConfig.EXPENSIVE_OPERATION_COOLDOWN_TICKS))
        .thenReturn(10);
    doAnswer(
            call -> {
              final TerminalSettings updated = call.getArgument(0);
              when(terminal.settings()).thenReturn(updated);
              return null;
            })
        .when(terminal)
        .setSettings(any());
    doAnswer(
            call -> {
              final UnaryOperator<TerminalSettings> change = call.getArgument(0);
              terminal.setSettings(change.apply(terminal.settings()));
              return null;
            })
        .when(terminal)
        .updateSettings(any());
    startNetwork();
    owner = player("Owner");
    guest = player("Guest");
    stranger = player("Stranger");
    configure(
        fresh ->
            fresh
                .withRadius(RADIUS)
                .withOwner(owner.getUuid())
                .withAccessMode(TerminalAccessMode.TRUSTED)
                .withTrusted(guest.getUuid()));
  }

  public void startNetwork() {
    final Map<BlockPos, StorageOrigin> held = new LinkedHashMap<>();
    for (final BlockPos container : List.of(CONTAINER, OTHER_CONTAINER)) {
      held.put(container, new StorageOrigin(OVERWORLD, container));
      when(network.reaches(container)).thenReturn(true);
    }
    when(network.containersByPosition()).thenReturn(held);
    when(network.containers()).thenReturn(List.copyOf(held.values()));
    when(network.region()).thenReturn(new ScanRegion(TERMINAL, RADIUS));
    scans.when(() -> NetworkMembership.around(any(), any())).thenReturn(network);
    TerminalNetworks.registry().activate(ADDRESS, network);
  }

  public ServerPlayerEntity player(String name) {
    final UUID id = UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8));
    final GameProfile profile = new GameProfile(id, name);
    final ServerPlayerEntity player = mock(ServerPlayerEntity.class);
    when(player.getUuid()).thenReturn(id);
    when(player.getGameProfile()).thenReturn(profile);
    when(player.getName()).thenReturn(Text.literal(name));
    when(player.getWorld()).thenReturn(world);
    when(player.getServerWorld()).thenReturn(world);
    when(player.getServer()).thenReturn(server);
    when(online.getPlayer(id)).thenReturn(player);
    when(known.findByName(name)).thenReturn(Optional.of(profile));
    when(known.getByUuid(id)).thenReturn(Optional.of(profile));
    players.add(id);
    return player;
  }

  public ServerPlayerEntity operator() {
    final ServerPlayerEntity operator = player("Operator");
    final GameProfile profile = operator.getGameProfile();
    when(server.getPermissionLevel(profile)).thenReturn(TerminalAccessService.OPERATOR_LEVEL);
    return operator;
  }

  public TerminalSettingsState opens(ServerPlayerEntity player) {
    return shows(player, new TerminalSettingsState());
  }

  public TerminalSettingsState opensCardOn(BlockPos container, ServerPlayerEntity player) {
    return shows(player, TerminalSettingsState.focusedOn(container));
  }

  private static TerminalSettingsState shows(
      ServerPlayerEntity player, TerminalSettingsState panel) {
    final ScreenHandler screen =
        mock(ScreenHandler.class, withSettings().extraInterfaces(TerminalSettingsHost.class));
    final TerminalSettingsHost host = (TerminalSettingsHost) screen;
    when(host.syncId()).thenReturn(SYNC_ID);
    when(host.terminal()).thenReturn(TERMINAL);
    when(host.settings()).thenReturn(panel);
    player.currentScreenHandler = screen;
    TerminalAccessControl.viewers().opened(ADDRESS, player.getUuid());
    return panel;
  }

  public void configure(UnaryOperator<TerminalSettings> change) {
    final TerminalSettings before =
        terminal.settings() == null ? TerminalSettings.defaults() : terminal.settings();
    final TerminalSettings after = change.apply(before);
    when(terminal.settings()).thenReturn(after);
  }

  public void powered(boolean powered) {
    final BlockState state = mock(BlockState.class);
    when(state.contains(TerminalBlock.POWERED)).thenReturn(true);
    when(state.get(TerminalBlock.POWERED)).thenReturn(powered);
    when(world.getBlockState(TERMINAL)).thenReturn(state);
  }

  public void serverMaximum(int blocks) {
    settings
        .when(() -> WorldSettings.value(TotalStorageConfig.MAX_TERMINAL_RADIUS))
        .thenReturn(blocks);
  }

  public void defaultAccessMode(TerminalAccessMode mode) {
    settings
        .when(() -> WorldSettings.value(TotalStorageConfig.DEFAULT_TERMINAL_ACCESS_MODE))
        .thenReturn(mode);
  }

  public void stopNetwork() {
    TerminalNetworks.registry().clear();
  }

  public ServerWorld world() {
    return world;
  }

  public MinecraftServer server() {
    return server;
  }

  public NetworkMembership network() {
    return network;
  }

  public TerminalSettings settings() {
    return terminal.settings();
  }

  public ServerPlayerEntity owner() {
    return owner;
  }

  public ServerPlayerEntity guest() {
    return guest;
  }

  public ServerPlayerEntity stranger() {
    return stranger;
  }

  public MockedStatic<ServerPlayNetworking> packets() {
    return packets;
  }

  public void assertNothingWritten() {
    verify(terminal, never()).setSettings(any());
  }

  public void assertScans(int expected) {
    scans.verify(() -> NetworkMembership.around(any(), any()), times(expected));
  }

  @Override
  public void close() {
    players.forEach(TerminalAccessControl.viewers()::closedEverything);
    TerminalNetworks.registry().clear();
    OperationGuards.cooldowns().clear();
    scans.close();
    packets.close();
    settings.close();
  }
}
