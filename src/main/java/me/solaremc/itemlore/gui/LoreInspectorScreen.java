package me.solaremc.itemlore.gui;

import java.util.Comparator;
import java.util.List;
import me.solaremc.itemlore.LoreConfig;
import me.solaremc.itemlore.LoreTextures;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;

public class LoreInspectorScreen extends Screen {
   private static final EquipmentSlot[] SLOTS = new EquipmentSlot[]{
      EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
   };
   private static final int ROW_H = 44;
   private final Screen parent;
   private int slotIdx = 0;
   private int scroll = 0;
   private ItemStack stack = ItemStack.EMPTY;
   private List<LoreTextures.Check> rows = List.of();
   private ArmorStand stand;
   private final Ui ui = new Ui();
   private boolean dragging;

   public LoreInspectorScreen(Screen parent) {
      super(Component.literal("ItemLore Inspector"));
      this.parent = parent;
   }

   private int panelW() {
      return Math.min(640, this.width - 20);
   }

   private int listX() {
      return (this.width - this.panelW()) / 2;
   }

   private int listW() {
      return (this.panelW() - 8) / 2;
   }

   private int listY() {
      return 64;
   }

   private int listH() {
      return this.height - 64 - 10;
   }

   private int switchX() {
      return this.listX() + this.listW() - 37;
   }

   protected void init() {
      RulePreview.clear();
      this.refreshStack();
   }

   private static String pretty(String id) {
      return id.substring(Math.max(id.lastIndexOf('/'), id.lastIndexOf(':')) + 1).replace('_', ' ');
   }

   private void refreshStack() {
      Minecraft mc = this.minecraft;
      this.stack = mc.player == null ? ItemStack.EMPTY : mc.player.getItemBySlot(SLOTS[this.slotIdx]).copy();
      this.scroll = 0;
      this.rows = LoreTextures.diagnose(this.stack).stream().filter(LoreTextures.Check::itemOk).sorted(Comparator.comparing(c -> !c.matches())).toList();
      this.stand = null;
      Equippable eq = (Equippable)this.stack.get(DataComponents.EQUIPPABLE);
      if (eq != null && mc.level != null) {
         this.stand = new ArmorStand(mc.level, 0.0, 0.0, 0.0);
         this.stand.setId(-999);
         this.stand.setItemSlot(eq.slot(), this.stack.copy());
      }
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      double mx = event.x();
      double my = event.y();
      boolean inList = my >= this.listY() && my < this.listY() + this.listH();
      if (event.button() == 0 && inList && this.rows.size() * ROW_H > this.listH()
            && mx >= this.listX() + this.listW() - 8 && mx < this.listX() + this.listW() + 2) {
         this.dragging = true;
         this.drag(my);
         return true;
      }
      if (event.button() == 0 && this.ui.press(mx, my)) return true;
      if (inList && mx >= this.listX() && mx < this.listX() + this.listW()) {
         int idx = (int)((my - this.listY() + this.scroll) / ROW_H);
         if (idx >= 0 && idx < this.rows.size()) {
            int ry = this.listY() + idx * ROW_H - this.scroll;
            if (RuleUi.hitSwitch(this.switchX(), ry + 16, mx, my)) {
               String id = this.rows.get(idx).rule().id();
               LoreConfig.set(id, !LoreConfig.enabled(id));
            }
            return true;
         }
      }
      return super.mouseClicked(event, doubleClick);
   }

   private void drag(double mouseY) {
      int total = this.rows.size() * ROW_H;
      int max = Math.max(0, total - this.listH());
      int thumb = Math.max(16, this.listH() * this.listH() / Math.max(1, total));
      double at = (mouseY - this.listY() - thumb / 2.0) / Math.max(1, this.listH() - thumb);
      this.scroll = (int) Math.max(0, Math.min(max, at * max));
   }

   public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
      if (!this.dragging) return super.mouseDragged(event, dx, dy);
      this.drag(event.y());
      return true;
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      this.dragging = false;
      return super.mouseReleased(event);
   }

   public boolean mouseScrolled(double mx, double my, double sx, double sy) {
      int max = Math.max(0, this.rows.size() * ROW_H - this.listH());
      this.scroll = Math.max(0, Math.min(max, this.scroll - (int)(sy * 18.0)));
      return true;
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
      int x = this.listX();
      int w = this.panelW();
      int half = this.listW();
      int right = x + half + 8;
      this.ui.begin(g, this.font, mouseX, mouseY);
      this.ui.round(x - 6, 2, w + 12, this.height - 4, Ui.BG);
      this.ui.text("Inspector", x + 2, 9, Ui.TEXT);
      this.ui.button(x + w - 50, 3, 50, "Back", false, this::onClose);
      this.ui.button(x + w - 134, 3, 80, "+ New rule", true,
         () -> this.minecraft.setScreenAndShow(CustomRulesScreen.forItem(this, this.stack)));
      this.ui.button(x, 25, half, "Inspect: " + SLOTS[this.slotIdx].getName(), false, () -> {
         this.slotIdx = (this.slotIdx + 1) % SLOTS.length;
         this.refreshStack();
      });
      this.ui.button(right, 25, x + w - right, "Reload rules", false, () -> {
         LoreTextures.reload();
         this.refreshStack();
      });
      this.ui.text("Rules for this item " + this.rows.size(), x + 2, 51, Ui.TEXT);
      this.ui.round(right, this.listY() + 2, x + w - right, this.listH() - 2, Ui.CARD);
      super.extractRenderState(g, mouseX, mouseY, delta);
      this.renderRows(g, mouseX, mouseY);
      g.enableScissor(right, this.listY() + 2, x + w, this.listY() + this.listH());
      this.renderDetails(g, mouseX, mouseY, right + 8, x + w - right - 16);
      g.disableScissor();
   }

   private static String ok(boolean b) {
      return b ? "OK" : "no";
   }

   private void renderRows(GuiGraphicsExtractor g, int mouseX, int mouseY) {
      int x = this.listX();
      int y = this.listY();
      int w = this.listW();
      int h = this.listH();
      if (this.rows.isEmpty()) {
         this.ui.text(this.stack.isEmpty() ? "Nothing in this slot." : "No rules target this item.", x + 8, y + 12, Ui.DIM);
         return;
      }
      int total = this.rows.size() * ROW_H;
      this.scroll = Math.max(0, Math.min(Math.max(0, total - h), this.scroll));
      g.enableScissor(x, y, x + w, y + h);
      for (int i = 0; i < this.rows.size(); i++) {
         LoreTextures.Check c = this.rows.get(i);
         LoreTextures.Rule r = c.rule();
         int ry = y + i * ROW_H - this.scroll;
         if (ry + ROW_H < y || ry > y + h) continue;
         boolean on = LoreConfig.enabled(r.id());
         boolean hover = mouseX >= x && mouseX < x + w - 10 && mouseY >= ry && mouseY < ry + ROW_H;
         boolean hoverSwitch = RuleUi.hitSwitch(this.switchX(), ry + 16, mouseX, mouseY);
         this.ui.round(x, ry + 2, w - 10, 40, hover ? Ui.HOVER : Ui.CARD);
         boolean fullyVisible = ry >= y && ry + ROW_H <= y + h;
         RuleUi.drawPreview(g, this.font, r, x, ry, mouseX, mouseY, fullyVisible);
         int tx = x + 98 + 6;
         int tw = w - 98 - 62 - 12;
         this.ui.text(this.font.plainSubstrByWidth(pretty(r.id()), tw), tx, ry + 7, on ? Ui.TEXT : Ui.DIM);
         this.ui.text(this.font.plainSubstrByWidth("pack: " + RuleUi.packName(r.pack()), tw), tx, ry + 19, Ui.DIM);
         String res = "lore:" + ok(c.loreOk())
            + " name:" + ok(c.nameOk())
            + " model:" + (r.model() == null ? "-" : ok(c.modelExists()))
            + " armor:" + (r.armor() == null ? "-" : ok(c.armorExists()));
         g.text(this.font, this.font.plainSubstrByWidth(res, tw), tx, ry + 31, c.matches() ? Ui.ON : Ui.DIM);
         RuleUi.drawSwitch(g, this.font, this.switchX(), ry + 16, on, hoverSwitch);
      }
      g.disableScissor();
      if (total > h) {
         int thumbH = Math.max(16, h * h / total);
         int thumbY = y + (int)((long)(h - thumbH) * this.scroll / (total - h));
         g.fill(x + w - 6, y, x + w, y + h, 0x80000000);
         g.fill(x + w - 6, thumbY, x + w, thumbY + thumbH, this.dragging ? 0xFF86A8F0 : 0xFF4A6BC0);
      }
   }

   private void renderDetails(GuiGraphicsExtractor g, int mouseX, int mouseY, int x, int tw) {
      int y = this.listY() + 10;
      if (this.stack.isEmpty()) {
         g.text(this.font, "Nothing in this slot.", x, y, -1);
      } else {
         String name = LoreTextures.nameText(this.stack);
         g.text(this.font, this.font.plainSubstrByWidth("Name (as matched): " + (name.isEmpty() ? "(no custom name)" : name), tw), x, y, -1);
         y += 12;
         this.ui.text("Lore (as matched):", x, y, Ui.TEXT);
         y += 11;
         String lore = LoreTextures.loreText(this.stack);
         if (lore.isEmpty()) {
            g.text(this.font, "  (no lore)", x, y, -7829368);
            y += 11;
         } else {
            int shown = 0;

            for (String line : lore.split("\n")) {
               if (shown++ >= 6) {
                  g.text(this.font, "  ...", x, y, -7829368);
                  y += 11;
                  break;
               }

               g.text(this.font, this.font.plainSubstrByWidth("  " + line, tw), x, y, -5592406);
               y += 11;
            }
         }

         y += 4;
         LoreTextures.Rule mRule = LoreTextures.activeRule(this.stack, false);
         LoreTextures.Rule aRule = LoreTextures.activeRule(this.stack, true);
         g.text(
            this.font,
            this.font.plainSubstrByWidth("Item rule:  " + (mRule == null ? "none" : mRule.id() + " -> " + mRule.model()), tw),
            x,
            y,
            mRule == null ? -7829368 : -11141291
         );
         y += 11;
         g.text(this.font, this.font.plainSubstrByWidth("  pack: " + (mRule == null ? "-" : RuleUi.packName(mRule.pack())), tw), x, y, -7829249);
         y += 11;
         g.text(
            this.font,
            this.font.plainSubstrByWidth("Armor rule: " + (aRule == null ? "none" : aRule.id() + " -> " + aRule.armor()), tw),
            x,
            y,
            aRule == null ? -7829368 : -11141291
         );
         y += 11;
         g.text(this.font, this.font.plainSubstrByWidth("  pack: " + (aRule == null ? "-" : RuleUi.packName(aRule.pack())), tw), x, y, -7829249);
         y += 16;
         this.ui.text("Original", x, y, Ui.TEXT);
         this.ui.text("With rules", x + 90, y, Ui.TEXT);
         y += 12;
         int iy = y;
         LoreTextures.withoutOverrides(() -> g.item(this.stack, x + 10, iy));
         g.item(this.stack, x + 100, iy);
         y += 26;
         if (this.stand != null) {
            this.ui.text("Worn (entity model, rules applied)", x, y, Ui.TEXT);
            y += 10;
            InventoryScreen.extractEntityInInventoryFollowsMouse(g, x, y, x + 160, this.height - 10, 45, 0.0625F, mouseX, mouseY, this.stand);
         }
      }
   }

   public void onClose() {
      this.minecraft.setScreenAndShow(this.parent);
   }
}
