package me.solaremc.itemlore.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import me.solaremc.itemlore.LoreConfig;
import me.solaremc.itemlore.LoreTextures;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class LoreRulesScreen extends Screen {
   private static final int ROW_H = 44;
   private final Screen parent;
   private final String pack;
   private RuleUi.Cat cat = RuleUi.Cat.ALL;
   private String query = "";
   private int scroll = 0;
   private EditBox search;
   private final Ui ui = new Ui();
   private boolean dragging;

   private void drag(double mouseY) {
      int max = Math.max(0, this.visible().size() * 44 - this.listH());
      int thumb = Math.max(16, this.listH() * this.listH() / Math.max(1, this.visible().size() * 44));
      double at = (mouseY - this.listY() - thumb / 2.0) / Math.max(1, this.listH() - thumb);
      this.scroll = (int) Math.max(0, Math.min(max, at * max));
   }

   public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
      if (!this.dragging) return super.mouseDragged(event, dx, dy);
      drag(event.y());
      return true;
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      this.dragging = false;
      return super.mouseReleased(event);
   }

   private static String pretty(String id) {
      return id.substring(Math.max(id.lastIndexOf('/'), id.lastIndexOf(':')) + 1).replace('_', ' ');
   }

   public LoreRulesScreen(Screen parent, String pack) {
      super(Component.literal("ItemLore Rules"));
      this.parent = parent;
      this.pack = pack;
   }

   private int listW() {
      return Math.min(440, this.width - 20);
   }

   private int listX() {
      return (this.width - this.listW()) / 2;
   }

   private int listY() {
      return 78;
   }

   private int listH() {
      return this.height - 78 - 10;
   }

   private int switchX() {
      return this.listX() + this.listW() - 31;
   }

   private List<LoreTextures.Rule> inPack() {
      List<LoreTextures.Rule> out = new ArrayList<>();

      for (LoreTextures.Rule r : LoreTextures.rules()) {
         if (this.pack == null || r.pack().equals(this.pack)) {
            out.add(r);
         }
      }

      return out;
   }

   private List<LoreTextures.Rule> visible() {
      String[] words = this.query.isEmpty() ? new String[0] : this.query.split("\\s+");
      List<LoreTextures.Rule> out = new ArrayList<>();

      label41:
      for (LoreTextures.Rule r : this.inPack()) {
         if (this.cat == RuleUi.Cat.ALL || RuleUi.category(r) == this.cat) {
            if (words.length > 0) {
               String hay = RuleUi.haystack(r);

               for (String w : words) {
                  if (!hay.contains(w)) {
                     continue label41;
                  }
               }
            }

            out.add(r);
         }
      }

      return out;
   }

   private static List<String> ids(List<LoreTextures.Rule> rules) {
      List<String> ids = new ArrayList<>();

      for (LoreTextures.Rule r : rules) {
         ids.add(r.id());
      }

      return ids;
   }

   protected void init() {
      RulePreview.clear();
      this.search = new EditBox(this.font, this.listX() + 6, 57, this.listW() - 152, 12, Component.literal("Search"));
      this.search.setBordered(false);
      this.search.setHint(Component.literal("Search rules..."));
      this.search.setValue(this.query);
      this.search.setResponder(s -> {
         this.query = s.toLowerCase(Locale.ROOT).trim();
         this.scroll = 0;
      });
      this.addRenderableWidget(this.search);
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (event.x() >= this.listX() + this.listW() - 8 && event.x() <= this.listX() + this.listW() + 2
            && event.y() >= this.listY() && event.y() < this.listY() + this.listH()) {
         this.dragging = true;
         drag(event.y());
         return true;
      }
      if (this.ui.press(event.x(), event.y()) || super.mouseClicked(event, doubleClick)) {
         return true;
      } else {
         double mx = event.x();
         double my = event.y();
         if (!(mx < this.listX()) && !(mx >= this.listX() + this.listW()) && !(my < this.listY()) && !(my >= this.listY() + this.listH())) {
            List<LoreTextures.Rule> rows = this.visible();
            int idx = (int)((my - this.listY() + this.scroll) / 44.0);
            if (idx >= 0 && idx < rows.size()) {
               int ry = this.listY() + idx * 44 - this.scroll;
               if (RuleUi.hitSwitch(this.switchX(), ry + 22 - 6, mx, my)) {
                  String id = rows.get(idx).id();
                  LoreConfig.set(id, !LoreConfig.enabled(id));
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
      int max = Math.max(0, this.visible().size() * 44 - this.listH());
      this.scroll = Math.max(0, Math.min(max, this.scroll - (int)(sy * 18.0)));
      return true;
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
      int x = this.listX();
      int y = this.listY();
      int w = this.listW();
      int h = this.listH();
      this.ui.begin(g, this.font, mouseX, mouseY);
      this.ui.round(x - 6, 2, w + 12, this.height - 4, Ui.BG);
      this.ui.text("Rules - " + RuleUi.packName(this.pack), x + 2, 9, Ui.TEXT);
      this.ui.button(x + w - 50, 3, 50, "Back", false, this::onClose);
      this.ui.button(x + w - 134, 3, 80, "+ New rule", true,
         () -> this.minecraft.setScreenAndShow(CustomRulesScreen.forItem(this, net.minecraft.world.item.ItemStack.EMPTY)));

      List<LoreTextures.Rule> all = this.inPack();
      RuleUi.Cat[] cats = RuleUi.Cat.values();
      int tabW = (w - 4 * (cats.length - 1)) / cats.length;
      for (int i = 0; i < cats.length; i++) {
         RuleUi.Cat c = cats[i];
         long count = all.stream().filter(r -> c == RuleUi.Cat.ALL || RuleUi.category(r) == c).count();
         this.ui.button(x + i * (tabW + 4), 25, tabW, c.label + " " + count, c == this.cat, () -> {
            this.cat = c;
            this.scroll = 0;
         });
      }
      this.ui.round(x, 51, w - 140, 20, Ui.CARD);
      this.ui.button(x + w - 136, 51, 66, "All on", false, () -> LoreConfig.setAll(ids(this.visible()), true));
      this.ui.button(x + w - 66, 51, 66, "All off", false, () -> LoreConfig.setAll(ids(this.visible()), false));
      super.extractRenderState(g, mouseX, mouseY, delta);

      List<LoreTextures.Rule> rows = this.visible();
      if (rows.isEmpty()) {
         this.ui.text("No rules match.", x + 8, y + 12, Ui.DIM);
      } else {
         int total = rows.size() * 44;
         this.scroll = Math.max(0, Math.min(Math.max(0, total - h), this.scroll));
         g.enableScissor(x, y, x + w, y + h);

         for (int i = 0; i < rows.size(); i++) {
            LoreTextures.Rule r = rows.get(i);
            int ry = y + i * 44 - this.scroll;
            if (ry + 44 >= y && ry <= y + h) {
               boolean on = LoreConfig.enabled(r.id());
               boolean hover = mouseX >= x && mouseX < x + w && mouseY >= ry && mouseY < ry + 44;
               boolean hoverSwitch = RuleUi.hitSwitch(this.switchX(), ry + 22 - 6, mouseX, mouseY);
               this.ui.round(x, ry + 2, w - 10, 40, hover ? Ui.HOVER : Ui.CARD);
               boolean fullyVisible = ry >= y && ry + 44 <= y + h;
               if (this.minecraft.level != null) RuleUi.drawPreview(g, this.font, r, x, ry, mouseX, mouseY, fullyVisible);
               int tx = x + 98 + 6;
               int tw = w - 98 - 62 - 12;
               this.ui.text(this.font.plainSubstrByWidth(pretty(r.id()), tw), tx, ry + 10, on ? Ui.TEXT : Ui.DIM);
               String need = pretty(r.itemGlob())
                  + (r.lore().isEmpty() ? "" : "  -  lore: " + r.lore())
                  + (r.name().isEmpty() ? "" : "  -  name: " + r.name());
               this.ui.text(this.font.plainSubstrByWidth(need, tw), tx, ry + 25, Ui.DIM);
               RuleUi.drawSwitch(g, this.font, this.switchX(), ry + 22 - 6, on, hoverSwitch);
            }
         }

         g.disableScissor();
         if (total > h) {
            int thumbH = Math.max(16, h * h / total);
            int thumbY = y + (int)((long)(h - thumbH) * this.scroll / (total - h));
            g.fill(x + w - 6, y, x + w, y + h, 0x80000000);
            g.fill(x + w - 6, thumbY, x + w, thumbY + thumbH, this.dragging ? 0xFF86A8F0 : 0xFF4A6BC0);
         }
      }
   }

   public void onClose() {
      this.minecraft.setScreenAndShow(this.parent);
   }
}
