package me.solaremc.itemlore.gui;

import java.util.Comparator;
import java.util.List;
import me.solaremc.itemlore.LoreConfig;
import me.solaremc.itemlore.LoreTextures;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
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

   public LoreInspectorScreen(Screen parent) {
      super(Component.literal("ItemLore Inspector"));
      this.parent = parent;
   }

   private int listX() {
      return 10;
   }

   private int listW() {
      return this.width / 2 - 20;
   }

   private int listY() {
      return 52;
   }

   private int listH() {
      return this.height - 52 - 10;
   }

   private int switchX() {
      return this.listX() + this.listW() - 31;
   }

   protected void init() {
      RulePreview.clear();
      int right = this.width / 2 + 5;
      this.addRenderableWidget(Button.builder(Component.literal("Back"), b -> this.onClose()).bounds(10, 10, 60, 20).build());
      this.addRenderableWidget(Button.builder(this.slotLabel(), b -> {
         this.slotIdx = (this.slotIdx + 1) % SLOTS.length;
         b.setMessage(this.slotLabel());
         this.refreshStack();
      }).bounds(right, 10, 130, 20).build());
      this.addRenderableWidget(Button.builder(Component.literal("Reload rules"), b -> {
         LoreTextures.reload();
         this.refreshStack();
      }).bounds(right + 135, 10, 90, 20).build());
      this.addRenderableWidget(Button.builder(Component.literal("+ New rule"),
         b -> this.minecraft.setScreenAndShow(CustomRulesScreen.forItem(this, this.stack))).bounds(75, 10, 80, 20).build());
      this.refreshStack();
   }

   private Component slotLabel() {
      return Component.literal("Inspect: " + SLOTS[this.slotIdx].getName());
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
      if (super.mouseClicked(event, doubleClick)) {
         return true;
      } else {
         double mx = event.x();
         double my = event.y();
         if (!(mx < this.listX()) && !(mx >= this.listX() + this.listW()) && !(my < this.listY()) && !(my >= this.listY() + this.listH())) {
            int idx = (int)((my - this.listY() + this.scroll) / 44.0);
            if (idx >= 0 && idx < this.rows.size()) {
               int ry = this.listY() + idx * 44 - this.scroll;
               if (RuleUi.hitSwitch(this.switchX(), ry + 22 - 6, mx, my)) {
                  String id = this.rows.get(idx).rule().id();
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
      int max = Math.max(0, this.rows.size() * 44 - this.listH());
      this.scroll = Math.max(0, Math.min(max, this.scroll - (int)(sy * 18.0)));
      return true;
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
      super.extractRenderState(g, mouseX, mouseY, delta);
      g.text(this.font, "Rules that target this item (" + this.rows.size() + ")", this.listX(), 38, -171);
      this.renderRows(g, mouseX, mouseY);
      this.renderDetails(g, mouseX, mouseY);
   }

   private static String ok(boolean b) {
      return b ? "OK" : "no";
   }

   private void renderRows(GuiGraphicsExtractor g, int mouseX, int mouseY) {
      int x = this.listX();
      int y = this.listY();
      int w = this.listW();
      int h = this.listH();
      g.fill(x, y, x + w, y + h, -1442840576);
      if (this.rows.isEmpty()) {
         g.text(this.font, this.stack.isEmpty() ? "Nothing in this slot." : "No rules target this item.", x + 6, y + 6, -7829368);
      } else {
         int total = this.rows.size() * 44;
         this.scroll = Math.max(0, Math.min(Math.max(0, total - h), this.scroll));
         g.enableScissor(x, y, x + w, y + h);

         for (int i = 0; i < this.rows.size(); i++) {
            LoreTextures.Check c = this.rows.get(i);
            LoreTextures.Rule r = c.rule();
            int ry = y + i * 44 - this.scroll;
            if (ry + 44 >= y && ry <= y + h) {
               boolean on = LoreConfig.enabled(r.id());
               boolean hover = mouseX >= x && mouseX < x + w && mouseY >= ry && mouseY < ry + 44;
               boolean hoverSwitch = RuleUi.hitSwitch(this.switchX(), ry + 22 - 6, mouseX, mouseY);
               int bg = !on ? 1078992928 : (c.matches() ? 1079005216 : 1075859488);
               g.fill(x + 1, ry + 1, x + w - 1, ry + 44 - 1, hover ? bg | 805306368 : bg);
               RuleUi.drawDividers(g, x, w, ry);
               boolean fullyVisible = ry >= y && ry + 44 <= y + h;
               RuleUi.drawPreview(g, this.font, r, x, ry, mouseX, mouseY, fullyVisible);
               int tx = x + 98 + 6;
               int tw = w - 98 - 62 - 12;
               g.text(this.font, this.font.plainSubstrByWidth(r.id(), tw), tx, ry + 5, on ? -1 : -7829368);
               g.text(this.font, this.font.plainSubstrByWidth("pack: " + RuleUi.packName(r.pack()), tw), tx, ry + 17, -7829249);
               String res = "lore:"
                  + ok(c.loreOk())
                  + " name:"
                  + ok(c.nameOk())
                  + " model:"
                  + (r.model() == null ? "-" : ok(c.modelExists()))
                  + " armor:"
                  + (r.armor() == null ? "-" : ok(c.armorExists()));
               g.text(this.font, this.font.plainSubstrByWidth(res, tw), tx, ry + 29, c.matches() ? -171 : -8947849);
               RuleUi.drawSwitch(g, this.font, this.switchX(), ry + 22 - 6, on, hoverSwitch);
            }
         }

         g.disableScissor();
         if (total > h) {
            int thumbH = Math.max(16, h * h / total);
            int thumbY = y + (int)((long)(h - thumbH) * this.scroll / (total - h));
            g.fill(x + w - 3, thumbY, x + w, thumbY + thumbH, -1996488705);
         }
      }
   }

   private void renderDetails(GuiGraphicsExtractor g, int mouseX, int mouseY) {
      int x = this.width / 2 + 5;
      int y = 40;
      int tw = this.width / 2 - 20;
      if (this.stack.isEmpty()) {
         g.text(this.font, "Nothing in this slot.", x, y, -1);
      } else {
         String name = LoreTextures.nameText(this.stack);
         g.text(this.font, this.font.plainSubstrByWidth("Name (as matched): " + (name.isEmpty() ? "(no custom name)" : name), tw), x, y, -1);
         y += 12;
         g.text(this.font, "Lore (as matched):", x, y, -1);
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
         g.text(this.font, "Original", x, y, -1);
         g.text(this.font, "With rules", x + 90, y, -1);
         y += 12;
         int iy = y;
         LoreTextures.withoutOverrides(() -> g.item(this.stack, x + 10, iy));
         g.item(this.stack, x + 100, iy);
         y += 26;
         if (this.stand != null) {
            g.text(this.font, "Worn (entity model, rules applied)", x, y, -1);
            y += 10;
            InventoryScreen.extractEntityInInventoryFollowsMouse(g, x, y, x + 160, this.height - 10, 45, 0.0625F, mouseX, mouseY, this.stand);
         }
      }
   }

   public void onClose() {
      this.minecraft.setScreenAndShow(this.parent);
   }
}
