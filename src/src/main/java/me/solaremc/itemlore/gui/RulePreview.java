package me.solaremc.itemlore.gui;

import java.util.HashMap;
import java.util.Map;
import me.solaremc.itemlore.LoreTextures;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

public final class RulePreview {
   private static final Map<String, RulePreview.Preview> CACHE = new HashMap<>();

   private RulePreview() {
   }

   public static void clear() {
      CACHE.clear();
   }

   public static RulePreview.Preview get(LoreTextures.Rule r) {
      String key = r.id() + "|" + r.model() + "|" + r.armor();
      RulePreview.Preview p = CACHE.get(key);
      if (p == null) {
         p = build(r);
         CACHE.put(key, p);
      }

      return p;
   }

   private static RulePreview.Preview build(LoreTextures.Rule r) {
      boolean armor = r.armor() != null;
      ItemStack base = baseItem(r, armor).getDefaultInstance();
      ItemStack replaced = base.copy();
      if (r.model() != null) {
         replaced.set(DataComponents.ITEM_MODEL, r.model());
      }

      ArmorStand stand = null;
      Minecraft mc = Minecraft.getInstance();
      Equippable eq = (Equippable)base.get(DataComponents.EQUIPPABLE);
      if (armor && eq != null && mc.level != null) {
         ItemStack worn = base.copy();
         worn.set(DataComponents.EQUIPPABLE, Equippable.builder(eq.slot()).setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, r.armor())).build());
         stand = new ArmorStand(mc.level, 0.0, 0.0, 0.0);
         stand.setId(-1000 - CACHE.size());
         stand.setItemSlot(eq.slot(), worn);
      }

      return new RulePreview.Preview(base, replaced, stand);
   }

   private static Item baseItem(LoreTextures.Rule r, boolean wantEquippable) {
      for (Item item : BuiltInRegistries.ITEM) {
         if (item != Items.AIR) {
            String id = BuiltInRegistries.ITEM.getKey(item).toString();
            if (r.item().matcher(id).matches()) {
               if (!wantEquippable) {
                  return item;
               }

               if (item.getDefaultInstance().get(DataComponents.EQUIPPABLE) != null) {
                  return item;
               }
            }
         }
      }

      return wantEquippable ? Items.DIAMOND_CHESTPLATE : Items.PAPER;
   }

   public record Preview(ItemStack original, ItemStack replaced, ArmorStand stand) {
   }
}
