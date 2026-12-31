package me.solaremc.itemlore.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import me.solaremc.itemlore.LoreTextures;
import net.minecraft.client.renderer.entity.ThrownTridentRenderer;
import net.minecraft.client.renderer.entity.state.ThrownTridentRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ThrownTridentRenderer.class})
public abstract class ThrownTridentRendererMixin {
   @Inject(
      method = {"extractRenderState"},
      at = {@At("TAIL")},
      require = 0
   )
   private void itemlore$extract(@Coerce Object entity, @Coerce Object state, float partial, CallbackInfo ci) {
      Identifier tex = null;
      if (entity instanceof Projectile p) {
         Entity owner = p.getOwner();
         if (owner != null) {
            tex = LoreTextures.heldThrownTexture(owner.getUUID());
         }
      }

      LoreTextures.setThrownOverride(state, tex);
   }

   @WrapOperation(
      method = {"submit"},
      at = {@At(
         value = "FIELD",
         target = "Lnet/minecraft/client/renderer/entity/ThrownTridentRenderer;TRIDENT_LOCATION:Lnet/minecraft/resources/Identifier;",
         opcode = 178
      )},
      require = 0
   )
   private Identifier itemlore$texture(Operation<Identifier> original, @Local(argsOnly = true) ThrownTridentRenderState state) {
      Identifier o = LoreTextures.thrownOverride(state);
      return o != null ? o : (Identifier)original.call(new Object[0]);
   }
}
