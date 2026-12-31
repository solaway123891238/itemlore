package me.solaremc.itemlore.mixin;

import me.solaremc.itemlore.LoreConfig;
import net.minecraft.client.multiplayer.ServerData.ServerPackStatus;
import net.minecraft.client.resources.server.ServerPackManager.PackPromptStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   targets = {"net.minecraft.client.gui.screens.ConnectScreen$1"}
)
public abstract class ConnectScreenMixin {
   @Inject(
      method = {"convertPackStatus"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void itemlore$allowServerPackHandlingWhenBypassed(ServerPackStatus status, CallbackInfoReturnable<PackPromptStatus> cir) {
      if (LoreConfig.bypassServerResourcePacks()) {
         cir.setReturnValue(PackPromptStatus.ALLOWED);
      }
   }
}
