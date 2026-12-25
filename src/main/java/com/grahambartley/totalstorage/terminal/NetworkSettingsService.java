package com.grahambartley.totalstorage.terminal;

import com.grahambartley.shared.config.api.WorldSettings;
import com.grahambartley.totalstorage.access.TerminalAccessRules;
import com.grahambartley.totalstorage.access.TerminalAccessService;
import com.grahambartley.totalstorage.access.TrustedPlayerNames;
import com.grahambartley.totalstorage.block.TerminalBlock;
import com.grahambartley.totalstorage.config.TotalStorageConfig;
import com.grahambartley.totalstorage.listing.ListingWindow;
import com.grahambartley.totalstorage.network.PayloadCapLog;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.block.BlockState;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class NetworkSettingsService {
  private final ContainerRoleService roles;

  public NetworkSettingsService() {
    this(new ContainerRoleService());
  }

  public NetworkSettingsService(ContainerRoleService roles) {
    this.roles = Objects.requireNonNull(roles, "roles");
  }

  public NetworkSettingsView viewFor(
      ServerPlayerEntity player, BlockPos terminal, ListingWindow page) {
    return viewFor(player, terminal, page, Optional.empty());
  }

  public NetworkSettingsView viewFor(
      ServerPlayerEntity player, BlockPos terminal, ListingWindow page, Optional<BlockPos> focus) {
    Objects.requireNonNull(terminal, "terminal");
    if (player == null || !(player.getWorld() instanceof ServerWorld world)) {
      return NetworkSettingsView.pending();
    }
    final TerminalSettings settings = TerminalLookup.settingsAt(world, terminal).orElse(null);
    if (settings == null) {
      return NetworkSettingsView.pending();
    }
    final boolean mayAdminister =
        TerminalAccessRules.mayAdminister(
            settings, player.getUuid(), TerminalAccessService.isOperator(player));
    final List<ContainerRoleEntry> all = roles.containers(world, terminal);
    final ListingWindow window = page == null ? ListingWindow.EMPTY : page;
    final int maximum = WorldSettings.value(TotalStorageConfig.MAX_TERMINAL_RADIUS);
    return NetworkSettingsView.answered(
        settings.radius(),
        TerminalRadius.effective(settings.radius(), maximum),
        maximum,
        settings.accessMode(),
        mayAdminister,
        isPowered(world, terminal),
        mayAdminister ? namesOf(world.getServer(), settings.trusted()) : List.of(),
        NetworkCapacity.of(all),
        focus.isPresent() ? 0 : window.offset(),
        all.size(),
        focus.map(container -> only(all, container)).orElseGet(() -> window.sliceOf(all)));
  }

  private static List<ContainerRoleEntry> only(List<ContainerRoleEntry> all, BlockPos container) {
    return all.stream().filter(entry -> entry.container().equals(container)).toList();
  }

  private static boolean isPowered(ServerWorld world, BlockPos terminal) {
    final BlockState state = world.getBlockState(terminal);
    return state.contains(TerminalBlock.POWERED) && state.get(TerminalBlock.POWERED);
  }

  private static List<String> namesOf(MinecraftServer server, Set<UUID> trusted) {
    final List<String> names = new ArrayList<>(trusted.size());
    for (final UUID player : trusted) {
      if (names.size() >= NetworkSettingsView.MAX_TRUSTED) {
        PayloadCapLog.reached("trusted players", NetworkSettingsView.MAX_TRUSTED, trusted.size());
        break;
      }
      names.add(TrustedPlayerNames.nameOf(server, player));
    }
    return List.copyOf(names);
  }
}
