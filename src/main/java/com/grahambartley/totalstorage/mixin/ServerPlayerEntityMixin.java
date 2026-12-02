package com.grahambartley.totalstorage.mixin;

import com.grahambartley.totalstorage.screenhandler.ContainerSettingsOpener;
import java.util.OptionalInt;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerEntity.class)
public abstract class ServerPlayerEntityMixin {
  @Inject(method = "openHandledScreen", at = @At("RETURN"))
  private void totalStorage$offerContainerSettings(
      NamedScreenHandlerFactory factory, CallbackInfoReturnable<OptionalInt> cir) {
    if (cir.getReturnValue().isPresent()) {
      ContainerSettingsOpener.offer((ServerPlayerEntity) (Object) this);
    }
  }
}
