package me.solaremc.itemlore.mixin;

import java.net.URL;
import java.util.UUID;
import me.solaremc.itemlore.LoreConfig;
import net.minecraft.client.resources.server.DownloadedPackSource;
import net.minecraft.client.resources.server.PackLoadFeedback;
import net.minecraft.client.resources.server.PackLoadFeedback.FinalResult;
import net.minecraft.client.resources.server.PackLoadFeedback.Update;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({DownloadedPackSource.class})
public abstract class DownloadedPackSourceMixin {
   @Shadow
   private PackLoadFeedback packFeedback;

   @Inject(
      method = {"pushPack"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void itemlore$skipServerPack(UUID id, URL url, String hash, CallbackInfo ci) {
      if (LoreConfig.bypassServerResourcePacks()) {
         this.packFeedback.reportUpdate(id, Update.ACCEPTED);
         this.packFeedback.reportUpdate(id, Update.DOWNLOADED);
         this.packFeedback.reportFinalResult(id, FinalResult.APPLIED);
         ci.cancel();
      }
   }
}
