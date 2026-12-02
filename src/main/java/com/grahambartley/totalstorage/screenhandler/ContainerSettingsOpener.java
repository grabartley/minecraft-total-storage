package com.grahambartley.totalstorage.screenhandler;

import com.grahambartley.totalstorage.access.TerminalAccessControl;
import com.grahambartley.totalstorage.access.TerminalAdmin;
import com.grahambartley.totalstorage.claim.ContainerOwnership;
import com.grahambartley.totalstorage.network.ContainerSettingsOfferPayload;
import com.grahambartley.totalstorage.network.ContainerSettingsRequestPayload;
import com.grahambartley.totalstorage.terminal.TerminalAddress;
import com.grahambartley.totalstorage.terminal.TerminalNetworks;
import java.util.Optional;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class ContainerSettingsOpener {
  private ContainerSettingsOpener() {}

  public static boolean offer(ServerPlayerEntity player) {
    final int syncId = player.currentScreenHandler.syncId;
    if (!offerBehind(player, syncId).isOffered()
        || !ServerPlayNetworking.canSend(player, ContainerSettingsOfferPayload.ID)) {
      return false;
    }
    ServerPlayNetworking.send(player, new ContainerSettingsOfferPayload(syncId));
    return true;
  }

  public static ContainerSettingsOffer open(
      ServerPlayerEntity player, ContainerSettingsRequestPayload payload) {
    final ContainerSettingsOpenData target = targetBehind(player, payload.syncId()).orElse(null);
    final ContainerSettingsOffer offer = offerFor(player, target);
    offer.refusal().ifPresent(message -> player.sendMessage(message, true));
    if (!offer.isOffered()
        || player.openHandledScreen(new ContainerSettingsScreenFactory(target)).isEmpty()) {
      return offer;
    }
    TerminalAccessControl.viewers()
        .opened(TerminalAddress.of(player.getWorld(), target.terminal()), player.getUuid());
    return offer;
  }

  public static ContainerSettingsOffer offerBehind(ServerPlayerEntity player, int syncId) {
    return offerFor(player, targetBehind(player, syncId).orElse(null));
  }

  public static ContainerSettingsOffer offerFor(
      ServerWorld world, BlockPos terminal, BlockPos container, PlayerEntity player) {
    return ContainerSettingsOffer.of(
        isInItsRunningNetwork(world, terminal, container)
            && TerminalOpenGuard.check(world, terminal, player).allowed(),
        TerminalAdmin.mayAdminister(world, terminal, player));
  }

  private static ContainerSettingsOffer offerFor(
      ServerPlayerEntity player, ContainerSettingsOpenData target) {
    return target == null
        ? ContainerSettingsOffer.NO_NETWORK
        : offerFor(player.getServerWorld(), target.terminal(), target.container(), player);
  }

  private static Optional<ContainerSettingsOpenData> targetBehind(
      ServerPlayerEntity player, int syncId) {
    final ScreenHandler open = player.currentScreenHandler;
    if (open == null || open.syncId != syncId) {
      return Optional.empty();
    }
    final ServerWorld world = player.getServerWorld();
    for (final BlockPos viewed : ViewedInventories.containersOf(open.slots)) {
      final BlockPos terminal = ContainerOwnership.ownerOf(world, viewed).orElse(null);
      if (terminal != null && isInItsRunningNetwork(world, terminal, viewed)) {
        return Optional.of(new ContainerSettingsOpenData(terminal, viewed));
      }
    }
    return Optional.empty();
  }

  private static boolean isInItsRunningNetwork(
      ServerWorld world, BlockPos terminal, BlockPos container) {
    return TerminalNetworks.power()
        .network(world, terminal)
        .map(network -> network.reaches(container))
        .orElse(false);
  }
}
