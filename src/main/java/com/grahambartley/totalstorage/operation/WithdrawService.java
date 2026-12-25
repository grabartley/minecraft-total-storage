package com.grahambartley.totalstorage.operation;

import com.grahambartley.totalstorage.network.WithdrawRequestPayload;
import com.grahambartley.totalstorage.transaction.OperationResult;
import com.grahambartley.totalstorage.transaction.StorageTransfers;
import java.util.List;
import java.util.Objects;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.server.network.ServerPlayerEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class WithdrawService {
  private static final Logger LOGGER = LoggerFactory.getLogger(WithdrawService.class);

  private final LiveStorages live;

  public WithdrawService() {
    this(new LiveStorages());
  }

  public WithdrawService(LiveStorages live) {
    this.live = Objects.requireNonNull(live, "live");
  }

  public WithdrawOutcome withdraw(ServerPlayerEntity player, WithdrawRequestPayload payload) {
    if (payload == null) {
      return report(player, WithdrawOutcome.refused());
    }
    final TerminalOperationContext context =
        TerminalOperationContext.open(player, payload.syncId()).orElse(null);
    if (context == null) {
      return report(player, WithdrawOutcome.refused());
    }
    return report(player, take(context, payload));
  }

  private WithdrawOutcome take(TerminalOperationContext context, WithdrawRequestPayload payload) {
    final ItemVariant variant = payload.variant();
    final long wanted =
        WithdrawAmount.resolve(
            payload.amount(), variant.toStack().getMaxCount(), payload.destination());
    if (wanted <= 0L) {
      return WithdrawOutcome.nothingMoved(0L, ShortfallCause.NO_STOCK);
    }
    final List<Storage<ItemVariant>> from = holding(context, variant);
    final WithdrawOutcome outcome =
        from.isEmpty()
            ? WithdrawOutcome.nothingMoved(wanted, ShortfallCause.NO_STOCK)
            : gather(
                context, variant, wanted, destinationFor(context, payload.destination()), from);
    if (outcome.result() == WithdrawResult.NOTHING_AVAILABLE) {
      LOGGER.debug(
          "The network at {} offered {} but held none of it when asked for {}",
          context.terminal(),
          variant,
          wanted);
    }
    return outcome;
  }

  private List<Storage<ItemVariant>> holding(
      TerminalOperationContext context, ItemVariant variant) {
    if (variant.isBlank()) {
      return List.of();
    }
    return context
        .network()
        .index()
        .entry(variant)
        .map(entry -> live.of(context.world(), entry.origins()))
        .orElseGet(List::of);
  }

  private WithdrawOutcome gather(
      TerminalOperationContext context,
      ItemVariant variant,
      long wanted,
      Storage<ItemVariant> to,
      List<Storage<ItemVariant>> from) {
    final WithdrawOutcome[] settled = {
      WithdrawOutcome.nothingMoved(wanted, ShortfallCause.NO_STOCK)
    };
    NetworkMutation.run(
        context,
        transaction -> {
          final long moved = StorageTransfers.gather(from, to, variant, wanted, transaction);
          if (moved >= wanted) {
            settled[0] = WithdrawOutcome.filled(wanted);
            return OperationResult.committed(moved);
          }
          final ShortfallCause cause =
              StorageTransfers.holdsAny(from, variant, wanted - moved, transaction)
                  ? ShortfallCause.NO_ROOM
                  : ShortfallCause.NO_STOCK;
          if (moved > 0L) {
            settled[0] = WithdrawOutcome.partial(wanted, moved, cause);
            return OperationResult.committed(moved);
          }
          settled[0] = WithdrawOutcome.nothingMoved(wanted, cause);
          return OperationResult.rolledBack("nothing could be taken");
        });
    return settled[0];
  }

  private static Storage<ItemVariant> destinationFor(
      TerminalOperationContext context, WithdrawDestination destination) {
    return destination.holdsOneStackOnly()
        ? new CursorStorage(context.handler())
        : PlayerSlots.unlockedStorage(context.player());
  }

  private static WithdrawOutcome report(ServerPlayerEntity player, WithdrawOutcome outcome) {
    if (player == null) {
      return outcome;
    }
    OperationMessages.forWithdrawal(outcome)
        .ifPresent(
            message ->
                TerminalNotice.report(
                    player,
                    OperationMessages.toneOf(outcome.result()),
                    OperationMessages.headlineForWithdrawal(outcome).orElse(message),
                    message));
    TerminalResync.of(player);
    return outcome;
  }
}
