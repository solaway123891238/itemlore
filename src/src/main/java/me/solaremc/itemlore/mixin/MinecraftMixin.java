package me.solaremc.itemlore.mixin;

import me.solaremc.itemlore.LoreTextures;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Minecraft.class})
public abstract class MinecraftMixin {
   @Shadow
   public ClientLevel level;

   @Inject(
      method = {"tick"},
      at = {@At("HEAD")},
      require = 0
   )
   private void itemlore$trackHeldTridents(CallbackInfo ci) {
      if (this.level != null) {
         for (Player p : this.level.players()) {
            ItemStack main = p.getMainHandItem();
            if (main.is(Items.TRIDENT)) {
               LoreTextures.trackHeld(p.getUUID(), main);
            } else {
               ItemStack off = p.getOffhandItem();
               if (off.is(Items.TRIDENT)) {
                  LoreTextures.trackHeld(p.getUUID(), off);
               }
            }
         }
      }
   }
}
