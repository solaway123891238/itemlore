package me.solaremc.itemlore.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.solaremc.itemlore.LoreTextures;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({ItemModelResolver.class})
public abstract class ItemModelResolverMixin {
   @WrapOperation(
      method = {"appendItemLayers"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/item/ItemStack;get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;"
      )}
   )
   private Object itemlore$model(ItemStack stack, DataComponentType<?> type, Operation<Object> original) {
      if (type == DataComponents.ITEM_MODEL) {
         Identifier id = LoreTextures.itemModel(stack);
         if (id != null) {
            return id;
         } else {
            Object own = original.call(new Object[]{stack, type});
            return own instanceof Identifier cur ? LoreTextures.fallbackItemModel(stack, cur) : own;
         }
      } else {
         return original.call(new Object[]{stack, type});
      }
   }
}
