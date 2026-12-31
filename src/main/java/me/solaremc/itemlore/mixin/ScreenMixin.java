package me.solaremc.itemlore.mixin;

import me.solaremc.itemlore.gui.PauseButton;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Screen.class})
public abstract class ScreenMixin {
   @Shadow
   protected abstract <T extends GuiEventListener & Renderable & NarratableEntry> T addRenderableWidget(T var1);

   @Inject(
      method = {"extractRenderState"},
      at = {@At("TAIL")}
   )
   private void itemlore$pauseButton(GuiGraphicsExtractor g, int mx, int my, float delta, CallbackInfo ci) {
      Screen self = (Screen)(Object)this;
      Button title = me.solaremc.itemlore.gui.TitleButtons.create(self);
      if (title != null) {
         this.addRenderableWidget(title);
      }
      me.solaremc.itemlore.gui.TitleButtons.draw(self, g);
      Button b = PauseButton.create(self);
      if (b != null) {
         this.addRenderableWidget(b);
      }

      PauseButton.drawIcon(self, g);
   }
}
