package me.solaremc.itemlore.gui;

import java.util.regex.Pattern;
import me.solaremc.itemlore.LoreTextures;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

public final class RuleUi {
   public static final int ROW_H = 44;
   public static final int PREVIEW_W = 98;
   public static final int SWITCH_W = 62;
   private static final Pattern ARMOR_RE = Pattern.compile("helmet|chestplate|leggings|boots|elytra");
   private static final Pattern TOOLS_RE = Pattern.compile(
      "sword|axe|pickaxe|shovel|hoe|spear|mace|trident|bow|crossbow|fishing_rod|shears|flint_and_steel|brush"
   );

   private RuleUi() {
   }

   public static RuleUi.Cat category(LoreTextures.Rule r) {
      String glob = r.itemGlob().toLowerCase();
      if (r.armor() != null || ARMOR_RE.matcher(glob).find()) {
         return RuleUi.Cat.ARMOR;
      } else {
         return TOOLS_RE.matcher(glob).find() ? RuleUi.Cat.TOOLS : RuleUi.Cat.MISC;
      }
   }

   public static String packName(String pack) {
      if (pack == null) {
         return "All packs";
      } else {
         return pack.startsWith("file/") ? pack.substring(5) : pack;
      }
   }

   public static String haystack(LoreTextures.Rule r) {
      return (r.id() + " " + r.itemGlob() + " " + r.lore() + " " + r.name() + " " + r.model() + " " + r.armor() + " " + r.thrown()).toLowerCase();
   }

   public static void drawSwitch(GuiGraphicsExtractor g, Font font, int cx, int cy, boolean on, boolean hover) {
      int x = cx - 17;
      g.fill(x, cy - 8, x + 34, cy + 8, on ? 0xC0223054 : 0xC01B1C21);
      int edge = on || hover ? 0xFF4A6BC0 : 0xFF3A3D45;
      g.fill(x, cy - 8, x + 34, cy - 7, edge);
      g.fill(x, cy + 7, x + 34, cy + 8, edge);
      g.fill(x, cy - 7, x + 1, cy + 7, edge);
      g.fill(x + 33, cy - 7, x + 34, cy + 7, edge);
      String label = Ui.small(on ? "on" : "off");
      g.text(font, label, cx - font.width(label) / 2, cy - 4, on ? 0xFF86A8F0 : 0xFF9A9DA8);
   }

   public static boolean hitSwitch(int cx, int cy, double mx, double my) {
      return mx >= cx - 19 && mx <= cx + 19 && my >= cy - 9 && my <= cy + 20;
   }

   public static void drawPreview(GuiGraphicsExtractor g, Font font, LoreTextures.Rule r, int x, int ry, int mouseX, int mouseY, boolean fullyVisible) {
      RulePreview.Preview pv = RulePreview.get(r);
      g.item(pv.original(), x + 4, ry + 14);
      g.text(font, "->", x + 23, ry + 18, -5592406);
      g.item(pv.replaced(), x + 38, ry + 14);
      if (pv.stand() != null && fullyVisible) {
         InventoryScreen.extractEntityInInventoryFollowsMouse(g, x + 58, ry + 2, x + 92, ry + 44 - 2, 14, 0.0625F, mouseX, mouseY, pv.stand());
      }
   }

   public static void drawDividers(GuiGraphicsExtractor g, int x, int w, int ry) {
      g.fill(x + 98, ry + 3, x + 98 + 1, ry + 44 - 3, 1442840575);
      g.fill(x + w - 62, ry + 3, x + w - 62 + 1, ry + 44 - 3, 1442840575);
   }

   public static enum Cat {
      ALL("All"),
      ARMOR("Armor"),
      TOOLS("Tools"),
      MISC("Misc");

      public final String label;

      private Cat(String label) {
         this.label = label;
      }
   }
}
