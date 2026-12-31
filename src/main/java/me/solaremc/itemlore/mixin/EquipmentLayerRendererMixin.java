package me.solaremc.itemlore.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import me.solaremc.itemlore.LoreTextures;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin({EquipmentLayerRenderer.class})
public abstract class EquipmentLayerRendererMixin {
   @ModifyVariable(
      method = {"renderLayers"},
      at = {@At("HEAD")},
      argsOnly = true
   )
   private ResourceKey<EquipmentAsset> itemlore$asset(ResourceKey<EquipmentAsset> original, @Local(argsOnly = true) ItemStack stack) {
      Identifier id = LoreTextures.armorAsset(stack);
      return id != null ? ResourceKey.create(EquipmentAssets.ROOT_ID, id) : LoreTextures.fallbackArmor(stack, original);
   }
}
