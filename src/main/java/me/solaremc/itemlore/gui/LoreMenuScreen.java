package me.solaremc.itemlore.gui;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import me.solaremc.itemlore.LoreConfig;
import me.solaremc.itemlore.LoreTextures;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.network.chat.Component;

public class LoreMenuScreen extends Screen {
   private static final String[] TABS = {"Packs", "Servers", "General", "GitHub"};

   private record Row(String title, String detail, boolean on, Runnable toggle, Runnable open) {}

   private final Screen parent;
   private final Ui ui = new Ui();
   private int tab = 0, scroll = 0, left, top, w, h;
   private String typed = "";

   public LoreMenuScreen(Screen parent) {
      super(Component.literal("ItemLore"));
      this.parent = parent;
   }

   protected void init() {
      this.w = Math.min(420, this.width - 16);
      this.h = Math.min(300, this.height - 16);
      this.left = (this.width - this.w) / 2;
      this.top = (this.height - this.h) / 2;
      if (this.tab == 1 || this.tab == 3) {
         if (this.tab == 3 && this.typed.isEmpty()) this.typed = Updater.repo();
         EditBox box = new EditBox(this.font, this.left + 12, this.top + 58, this.w - 92, 20,
            Component.literal(this.tab == 1 ? "Server address" : "owner/repo"));
         box.setMaxLength(100);
         box.setValue(this.typed);
         box.setResponder(text -> this.typed = text);
         this.addRenderableWidget(box);
      }
   }

   private void show(int newTab) {
      LoreMenuScreen next = new LoreMenuScreen(this.parent);
      next.tab = newTab;
      this.minecraft.setScreenAndShow(next);
   }

   private List<Row> rows() {
      List<Row> out = new ArrayList<>();
      if (this.tab == 0) {
         Map<String, List<String>> packs = new LinkedHashMap<>();
         for (LoreTextures.Rule r : LoreTextures.rules()) {
            packs.computeIfAbsent(r.pack(), k -> new ArrayList<>()).add(r.id());
         }
         packs.forEach((pack, ids) -> {
            long on = ids.stream().filter(LoreConfig::enabled).count();
            out.add(new Row(RuleUi.packName(pack), ids.size() + " rules, " + on + " enabled", on == ids.size(),
               () -> LoreConfig.setAll(ids, on != ids.size()),
               () -> this.minecraft.setScreenAndShow(new LoreRulesScreen(this, pack))));
         });
      } else if (this.tab == 1) {
         Map<String, String> servers = new LinkedHashMap<>();
         if (!LoreConfig.currentServer().isEmpty()) servers.put(LoreConfig.currentServer(), "Last joined");
         ServerList saved = new ServerList(Minecraft.getInstance());
         saved.load();
         for (int i = 0; i < saved.size(); i++) {
            ServerData data = saved.get(i);
            servers.putIfAbsent(LoreConfig.normalize(data.ip), data.name);
         }
         for (String address : LoreConfig.bypassServers()) servers.putIfAbsent(address, "Added by you");
         servers.forEach((address, name) -> {
            boolean off = LoreConfig.bypassServers().contains(address);
            out.add(new Row(address, name + (off ? " - pack OFF" : " - pack allowed"), off,
               () -> LoreConfig.setServerBypass(address, !off), null));
         });
      }
      return out;
   }

   private void row(int y, Row row) {
      int x = this.left + 12, rw = this.w - 24;
      this.ui.round(x, y, rw, 28, this.ui.over(x, y, rw, 28) ? Ui.HOVER : Ui.CARD);
      this.ui.text(this.font.plainSubstrByWidth(row.title(), rw - 48), x + 8, y + 5, Ui.TEXT);
      this.ui.text(this.font.plainSubstrByWidth(row.detail(), rw - 48), x + 8, y + 16, Ui.DIM);
      this.ui.toggle(x + rw - 34, y + 8, row.on(), row.toggle());
      this.ui.click(x, y, rw - 40, 28, row.open() != null ? row.open() : row.toggle());
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
      this.ui.begin(g, this.font, mouseX, mouseY);
      this.ui.round(this.left, this.top, this.w, this.h, Ui.BG);
      this.ui.text("ItemLore", this.left + 12, this.top + 12, Ui.TEXT);
      this.ui.button(this.left + this.w - 30, this.top + 6, 22, "x", false, this::onClose);
      this.ui.button(this.left + this.w - 104, this.top + 6, 70, "Inspector", false,
         () -> this.minecraft.setScreenAndShow(new LoreInspectorScreen(this)));
      int tabWidth = (this.w - 24) / TABS.length;
      for (int i = 0; i < TABS.length; i++) {
         int index = i;
         this.ui.button(this.left + 12 + i * tabWidth, this.top + 30, tabWidth - 4, TABS[i], this.tab == i, () -> show(index));
      }

      int listTop = this.top + 58;
      if (this.tab == 1) {
         this.ui.button(this.left + this.w - 74, this.top + 58, 62, "Add", true, () -> {
            String address = LoreConfig.normalize(this.typed);
            if (address.matches("[a-z0-9_.:\\[\\]-]+")) {
               LoreConfig.setServerBypass(address, true);
               show(1);
            }
         });
         row(this.top + 84, new Row("All servers", "Skip every server's pack", LoreConfig.bypassAllServers(),
            () -> LoreConfig.setBypassServerResourcePacks(!LoreConfig.bypassAllServers()), null));
         listTop = this.top + 116;
      }

      if (this.tab == 2) {
         List<String> ids = LoreTextures.rules().stream().map(r -> r.id()).toList();
         boolean allOff = !ids.isEmpty() && ids.stream().noneMatch(LoreConfig::enabled);
         row(listTop, new Row("Rules", "Master switch for lore textures", LoreConfig.globalEnabled(),
            () -> LoreConfig.setGlobal(!LoreConfig.globalEnabled()), null));
         row(listTop + 32, new Row("Disable all rules", "Turns off each rule one by one", allOff,
            () -> LoreConfig.setAll(ids, allOff), null));
         this.ui.button(this.left + 12, listTop + 68, this.w - 24, "Reload rules from packs", false, () -> LoreTextures.reload());
      } else if (this.tab == 3) {
         this.ui.button(this.left + this.w - 74, this.top + 58, 62, "Check", true, () -> Updater.check(this.typed));
         this.ui.text(this.font.plainSubstrByWidth(Updater.status(), this.w - 28), this.left + 14, this.top + 88, Ui.DIM);
         this.ui.text("Auto update on startup", this.left + 14, this.top + 112, Ui.TEXT);
         this.ui.toggle(this.left + this.w - 40, this.top + 110, Updater.auto(), () -> Updater.setAuto(!Updater.auto()));
      } else {
         List<Row> list = rows();
         int visible = Math.max(1, (this.top + this.h - 16 - listTop) / 32);
         this.scroll = Math.max(0, Math.min(this.scroll, list.size() - visible));
         for (int i = 0; i < visible && this.scroll + i < list.size(); i++) row(listTop + i * 32, list.get(this.scroll + i));
         if (list.isEmpty()) this.ui.text(this.tab == 0 ? "No rules found in your resource packs" : "No saved servers", this.left + 14, listTop + 6, Ui.DIM);
         if (this.tab == 1) this.ui.text("On = skip pack. Applies next join.", this.left + 12, this.top + this.h - 12, Ui.DIM);
      }
      super.extractRenderState(g, mouseX, mouseY, delta);
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (this.ui.press(event.x(), event.y())) return true;
      return super.mouseClicked(event, doubleClick);
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      this.scroll -= (int) Math.signum(scrollY);
      return true;
   }

   public void onClose() {
      this.minecraft.setScreenAndShow(this.parent);
   }
}
