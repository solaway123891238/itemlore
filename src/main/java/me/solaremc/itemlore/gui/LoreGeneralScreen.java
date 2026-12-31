package me.solaremc.itemlore.gui;

import java.util.List;
import me.solaremc.itemlore.LoreConfig;
import me.solaremc.itemlore.LoreTextures;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class LoreGeneralScreen extends Screen {
   private final Screen parent;

   public LoreGeneralScreen(Screen parent) {
      super(Component.literal("ItemLore General"));
      this.parent = parent;
   }

   private Component masterLabel() {
      return Component.literal("Rules: " + (LoreConfig.globalEnabled() ? "ON" : "OFF"));
   }

   private List<String> ruleIds() {
      return LoreTextures.rules().stream().map(LoreTextures.Rule::id).toList();
   }

   private boolean allDisabled() {
      List<String> ids = this.ruleIds();
      return !ids.isEmpty() && ids.stream().noneMatch(LoreConfig::enabled);
   }

   private Component serverPackLabel() {
      return Component.literal("Ignore server resource packs: " + (LoreConfig.bypassServerResourcePacks() ? "ON" : "OFF"));
   }

   private Component disableAllLabel() {
      return Component.literal("Disable all rules: " + (this.allDisabled() ? "ON" : "OFF"));
   }

   protected void init() {
      int w = 200;
      int h = 20;
      int gap = 4;
      int cx = this.width / 2;
      int y = this.height / 4 + 10;
      this.addRenderableWidget(Button.builder(this.masterLabel(), b -> {
         LoreConfig.setGlobal(!LoreConfig.globalEnabled());
         b.setMessage(this.masterLabel());
      }).bounds(cx - w / 2, y, w, h).build());
      this.addRenderableWidget(Button.builder(this.disableAllLabel(), b -> {
         LoreConfig.setAll(this.ruleIds(), this.allDisabled());
         b.setMessage(this.disableAllLabel());
      }).bounds(cx - w / 2, y + h + gap, w, h).build());
      this.addRenderableWidget(
         Button.builder(Component.literal("Reload rules from packs"), b -> LoreTextures.reload()).bounds(cx - w / 2, y + 2 * (h + gap), w, h).build()
      );
      this.addRenderableWidget(Button.builder(this.serverPackLabel(), b -> {
         LoreConfig.setBypassServerResourcePacks(!LoreConfig.bypassServerResourcePacks());
         b.setMessage(this.serverPackLabel());
      }).bounds(cx - w / 2, y + 3 * (h + gap), w, h).build());
      this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose()).bounds(cx - 50, y + 4 * (h + gap) + 14, 100, h).build());
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
      super.extractRenderState(g, mouseX, mouseY, delta);
      g.centeredText(this.font, this.title, this.width / 2, this.height / 4 - 10, -1);
   }

   public void onClose() {
      this.minecraft.setScreenAndShow(this.parent);
   }
}
