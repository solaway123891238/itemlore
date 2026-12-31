package me.solaremc.itemlore.gui;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import me.solaremc.itemlore.LoreConfig;
import me.solaremc.itemlore.LoreTextures;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class LorePackScreen extends Screen {
   private static final int ROW_H = 40;
   private final Screen parent;
   private int scroll = 0;

   public LorePackScreen(Screen parent) {
      super(Component.literal("ItemLore Rules"));
      this.parent = parent;
   }

   private int listW() {
      return Math.min(420, this.width - 20);
   }

   private int listX() {
      return (this.width - this.listW()) / 2;
   }

   private int listY() {
      return 36;
   }

   private int listH() {
      return this.height - 36 - 34;
   }

   private List<LorePackScreen.Entry> entries() {
      Map<String, int[]> m = new LinkedHashMap<>();
      int total = 0;
      int en = 0;

      for (LoreTextures.Rule r : LoreTextures.rules()) {
         int[] a = m.computeIfAbsent(r.pack(), k -> new int[2]);
         a[0]++;
         total++;
         if (LoreConfig.enabled(r.id())) {
            a[1]++;
            en++;
         }
      }

      List<LorePackScreen.Entry> out = new ArrayList<>();
      if (m.size() > 1) {
         out.add(new LorePackScreen.Entry(null, total, en));
      }

      m.forEach((k, ax) -> out.add(new LorePackScreen.Entry(k, ax[0], ax[1])));
      return out;
   }

   private static List<String> idsOf(String pack) {
      List<String> ids = new ArrayList<>();

      for (LoreTextures.Rule r : LoreTextures.rules()) {
         if (pack == null || r.pack().equals(pack)) {
            ids.add(r.id());
         }
      }

      return ids;
   }

   private int switchX() {
      return this.listX() + this.listW() - 31;
   }

   protected void init() {
      this.addRenderableWidget(Button.builder(Component.literal("Back"), b -> this.onClose()).bounds(this.width / 2 - 50, this.height - 28, 100, 20).build());
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (super.mouseClicked(event, doubleClick)) {
         return true;
      } else {
         double mx = event.x();
         double my = event.y();
         if (!(mx < this.listX()) && !(mx >= this.listX() + this.listW()) && !(my < this.listY()) && !(my >= this.listY() + this.listH())) {
            List<LorePackScreen.Entry> list = this.entries();
            int idx = (int)((my - this.listY() + this.scroll) / 40.0);
            if (idx >= 0 && idx < list.size()) {
               LorePackScreen.Entry e = list.get(idx);
               int ry = this.listY() + idx * 40 - this.scroll;
               if (RuleUi.hitSwitch(this.switchX(), ry + 20 - 6, mx, my)) {
                  LoreConfig.setAll(idsOf(e.pack()), e.enabled() != e.total());
               } else {
                  this.minecraft.setScreenAndShow(new LoreRulesScreen(this, e.pack()));
               }

               return true;
            } else {
               return false;
            }
         } else {
            return false;
         }
      }
   }

   public boolean mouseScrolled(double mx, double my, double sx, double sy) {
      int max = Math.max(0, this.entries().size() * 40 - this.listH());
      this.scroll = Math.max(0, Math.min(max, this.scroll - (int)(sy * 18.0)));
      return true;
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
      super.extractRenderState(g, mouseX, mouseY, delta);
      g.centeredText(this.font, Component.literal("ItemLore Rules - choose a pack"), this.width / 2, 14, -1);
      int x = this.listX();
      int y = this.listY();
      int w = this.listW();
      int h = this.listH();
      g.fill(x, y, x + w, y + h, -1442840576);
      List<LorePackScreen.Entry> list = this.entries();
      if (list.isEmpty()) {
         g.centeredText(this.font, Component.literal("No rules found."), this.width / 2, y + 20, -43691);
         g.centeredText(this.font, Component.literal("Add assets/itemlore/lore_textures.json to a resource pack."), this.width / 2, y + 34, -5592406);
      } else {
         g.enableScissor(x, y, x + w, y + h);

         for (int i = 0; i < list.size(); i++) {
            LorePackScreen.Entry e = list.get(i);
            int ry = y + i * 40 - this.scroll;
            if (ry + 40 >= y && ry <= y + h) {
               boolean allOn = e.enabled() == e.total();
               boolean hover = mouseX >= x && mouseX < x + w && mouseY >= ry && mouseY < ry + 40;
               boolean hoverSwitch = RuleUi.hitSwitch(this.switchX(), ry + 20 - 6, mouseX, mouseY);
               int bg = allOn ? 1075859488 : (e.enabled() == 0 ? 1078992928 : 1079005216);
               g.fill(x + 1, ry + 1, x + w - 1, ry + 40 - 1, hover ? bg | 805306368 : bg);
               g.fill(x + w - 62, ry + 3, x + w - 62 + 1, ry + 40 - 3, 1442840575);
               int tw = w - 62 - 16;
               g.text(this.font, this.font.plainSubstrByWidth(RuleUi.packName(e.pack()), tw), x + 8, ry + 6, -1);
               g.text(this.font, e.total() + " rules  -  " + e.enabled() + " enabled", x + 8, ry + 18, -5592406);
               g.text(this.font, "Click to view rules >", x + 8, ry + 29, -7829249);
               RuleUi.drawSwitch(g, this.font, this.switchX(), ry + 20 - 6, allOn, hoverSwitch);
            }
         }

         g.disableScissor();
      }
   }

   public void onClose() {
      this.minecraft.setScreenAndShow(this.parent);
   }

   private record Entry(String pack, int total, int enabled) {
   }
}
