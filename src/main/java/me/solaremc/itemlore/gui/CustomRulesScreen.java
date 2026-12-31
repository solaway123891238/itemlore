package me.solaremc.itemlore.gui;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import java.util.List;
import me.solaremc.itemlore.LoreTextures;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;

/** Lists your own rules and has a small form to make a new one. */
public class CustomRulesScreen extends Screen {
   private final Screen parent;
   private final Ui ui = new Ui();
   private boolean creating;
   private int left, top, w, h, scroll, pick;
   private String item = "*", name = "", lore = "", message = "";

   public CustomRulesScreen(Screen parent) {
      super(Component.literal("My Rules"));
      this.parent = parent;
   }

   /** Opens straight on the new rule form, filled in from an item. */
   static CustomRulesScreen forItem(Screen parent, ItemStack stack) {
      CustomRulesScreen screen = new CustomRulesScreen(parent);
      screen.creating = true;
      screen.fill(stack);
      return screen;
   }

   private String shown = "";
   private boolean previewOk;
   private static final Identifier PREVIEW = Identifier.fromNamespaceAndPath("itemlore", "preview");

   private void preview(GuiGraphicsExtractor g, String png, int x, int y) {
      if (!png.equals(this.shown)) {
         this.shown = png;
         try (java.io.InputStream in = java.nio.file.Files.newInputStream(CustomPack.TEXTURES.resolve(png))) {
            this.minecraft.getTextureManager().register(PREVIEW, new DynamicTexture(() -> "itemlore preview", NativeImage.read(in)));
            this.previewOk = true;
         } catch (Exception e) {
            this.previewOk = false;
         }
      }
      if (this.previewOk) g.blit(RenderPipelines.GUI_TEXTURED, PREVIEW, x, y, 0.0F, 0.0F, 24, 24, 24, 24);
   }

   protected void init() {
      this.w = Math.min(420, this.width - 16);
      this.h = Math.min(240, this.height - 16);
      this.left = (this.width - this.w) / 2;
      this.top = (this.height - this.h) / 2;
      if (this.creating) {
         box(46, "Item", this.item, t -> this.item = t);
         box(72, "Name contains", this.name, t -> this.name = t);
         box(98, "Lore contains", this.lore, t -> this.lore = t);
      }
   }

   private void box(int y, String label, String value, java.util.function.Consumer<String> set) {
      EditBox box = new EditBox(this.font, this.left + 100, this.top + y, this.w - 112, 20, Component.literal(label));
      box.setMaxLength(200);
      box.setValue(value);
      box.setResponder(set);
      this.addRenderableWidget(box);
   }

   private void mode(boolean create) {
      this.creating = create;
      this.message = "";
      this.rebuildWidgets();
   }

   private void fromHand() {
      ItemStack stack = this.minecraft.player == null ? ItemStack.EMPTY : this.minecraft.player.getMainHandItem();
      if (stack.isEmpty()) {
         this.message = "Hold an item first";
         return;
      }
      fill(stack);
      this.rebuildWidgets();
   }

   private void fill(ItemStack stack) {
      if (stack.isEmpty()) return;
      this.item = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
      this.name = LoreTextures.nameText(stack);
      this.lore = LoreTextures.loreText(stack).lines().filter(l -> !l.isBlank()).findFirst().orElse("");
      this.message = "";
   }

   private void save(List<String> textures) {
      if (textures.isEmpty()) {
         this.message = "Add a PNG to the folder first";
      } else if (this.name.isBlank() && this.lore.isBlank()) {
         this.message = "Fill in a name or lore to match";
      } else {
         try {
            CustomPack.add(this.item, this.name, this.lore, textures.get(this.pick % textures.size()));
            mode(false);
            CustomPack.apply();
         } catch (Exception e) {
            this.message = "Could not save: " + e.getMessage();
         }
      }
   }

   private void delete(int index) {
      try {
         CustomPack.remove(index);
         CustomPack.apply();
      } catch (Exception e) {
         this.message = "Could not delete: " + e.getMessage();
      }
   }

   private static String field(JsonObject o, String key) {
      return o.has(key) ? o.get(key).getAsString() : "";
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
      this.ui.begin(g, this.font, mouseX, mouseY);
      this.ui.round(this.left, this.top, this.w, this.h, Ui.BG);
      this.ui.text(this.creating ? "New rule" : "Rules", this.left + 12, this.top + 12, Ui.TEXT);
      this.ui.divider(this.left + 12, this.top + 30, this.w - 24);
      this.ui.button(this.left + this.w - 34, this.top + 6, 22, "x", false,
         () -> { if (this.creating) mode(false); else onClose(); });
      int bottom = this.top + this.h - 30, half = (this.w - 30) / 2;

      if (this.creating) {
         List<String> textures = CustomPack.textures();
         this.ui.text("Item", this.left + 12, this.top + 52, Ui.TEXT);
         this.ui.text("Name has", this.left + 12, this.top + 78, Ui.TEXT);
         this.ui.text("Lore has", this.left + 12, this.top + 104, Ui.TEXT);
         String chosen = textures.isEmpty() ? "No PNG files yet" : textures.get(this.pick % textures.size());
         this.ui.round(this.left + 12, this.top + 122, 28, 28, Ui.CARD);
         if (!textures.isEmpty()) preview(g, chosen, this.left + 14, this.top + 124);
         this.ui.button(this.left + 46, this.top + 126, this.w - 58,
            this.font.plainSubstrByWidth("Texture: " + chosen, this.w - 74), false, () -> this.pick++);
         this.ui.button(this.left + 12, this.top + 154, half, "Use held item", false, this::fromHand);
         this.ui.button(this.left + 18 + half, this.top + 154, half, "Open folder", false,
            () -> Util.getPlatform().openPath(CustomPack.TEXTURES));
         this.ui.button(this.left + 12, bottom, this.w - 24, "Save rule", true, () -> save(textures));
         this.ui.text(this.message, this.left + 12, bottom - 14, Ui.DIM);
      } else {
         try {
            List<JsonObject> rules = CustomPack.rules();
            this.ui.button(this.left + 12, this.top + 36, this.w - 24,
               this.font.plainSubstrByWidth("Pack: " + CustomPack.target, this.w - 40), false,
               () -> { CustomPack.nextPack(); this.scroll = 0; this.message = ""; });
            int visible = Math.max(1, (this.h - 106) / 32);
            this.scroll = Math.max(0, Math.min(this.scroll, rules.size() - visible));
            for (int i = 0; i < visible && this.scroll + i < rules.size(); i++) {
               JsonObject r = rules.get(this.scroll + i);
               int y = this.top + 62 + i * 32;
               int index = this.scroll + i;
               this.ui.round(this.left + 12, y, this.w - 24, 28, Ui.CARD);
               String match = (field(r, "name_contains") + " " + field(r, "lore_contains")).trim();
               this.ui.text(this.font.plainSubstrByWidth(match, this.w - 70), this.left + 20, y + 5, Ui.TEXT);
               this.ui.text(this.font.plainSubstrByWidth(field(r, "item") + " > " + field(r, "texture"), this.w - 70),
                  this.left + 20, y + 16, Ui.DIM);
               this.ui.button(this.left + this.w - 40, y + 4, 22, "x", false, () -> delete(index));
            }
            if (rules.isEmpty()) this.ui.text("No rules yet", this.left + 14, this.top + 68, Ui.DIM);
         } catch (Exception e) {
            this.message = e.getMessage();
         }
         this.ui.button(this.left + 12, bottom, this.w - 24, "+ New rule", false, () -> mode(true));
         this.ui.text(this.message, this.left + 12, bottom - 14, Ui.DIM);
      }
      super.extractRenderState(g, mouseX, mouseY, delta);
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (event.button() == 0 && this.ui.press(event.x(), event.y())) return true;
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
