package com.grahambartley.totalstorage.claim;

import com.grahambartley.totalstorage.TotalStorage;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.PersistentState;

public final class ContainerClaimState extends PersistentState {
  private static final String ID = TotalStorage.MOD_ID + "_container_claims";
  private static final String CLAIMS = "claims";
  private static final Type<ContainerClaimState> TYPE =
      new Type<>(ContainerClaimState::new, ContainerClaimState::fromNbt, null);

  private final ContainerClaims claims;

  public ContainerClaimState() {
    this.claims = new ContainerClaims(this::markDirty);
  }

  private ContainerClaimState(long[] packed) {
    this.claims = ContainerClaims.fromLongs(packed, this::markDirty);
  }

  public static ContainerClaims claimsIn(ServerWorld world) {
    return world.getPersistentStateManager().getOrCreate(TYPE, ID).claims;
  }

  public static ContainerClaimState fromNbt(
      NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
    return new ContainerClaimState(nbt.getLongArray(CLAIMS));
  }

  public ContainerClaims claims() {
    return claims;
  }

  @Override
  public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
    nbt.putLongArray(CLAIMS, claims.toLongs());
    return nbt;
  }
}
