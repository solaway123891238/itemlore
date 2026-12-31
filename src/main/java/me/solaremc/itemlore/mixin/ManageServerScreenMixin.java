package me.solaremc.itemlore.mixin;

import me.solaremc.itemlore.LoreConfig;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ManageServerScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Swaps vanilla's server resource pack button for one that also offers ItemLore's skip. */
@Mixin(ManageServerScreen.class)
public abstract class ManageServerScreenMixin extends Screen {
   @Shadow @Final private ServerData serverData;
   @Shadow private EditBox ipEdit;
   private int itemlore$choice = -1; // 0 prompt, 1 enabled, 2 disabled, 3 skip

   private ManageServerScreenMixin() {
      super(null);
   }

   private Component itemlore$label() {
      String[] names = {"Prompt", "Enabled", "Disabled", "Skip (ItemLore)"};
      return Component.literal("Server Resource Packs: " + names[this.itemlore$choice]);
   }

   @Inject(method = "init", at = @At("TAIL"))
   private void itemlore$replaceButton(CallbackInfo ci) {
      AbstractWidget vanilla = null;
      for (GuiEventListener child : this.children()) {
         if (child instanceof CycleButton cycle) vanilla = cycle;
      }
      if (vanilla == null) return;
      if (this.itemlore$choice < 0) {
         if (LoreConfig.bypassServers().contains(LoreConfig.normalize(this.serverData.ip))) this.itemlore$choice = 3;
         else if (this.serverData.getResourcePackStatus() == ServerData.ServerPackStatus.ENABLED) this.itemlore$choice = 1;
         else if (this.serverData.getResourcePackStatus() == ServerData.ServerPackStatus.DISABLED) this.itemlore$choice = 2;
         else this.itemlore$choice = 0;
      }
      vanilla.visible = false;
      this.addRenderableWidget(Button.builder(this.itemlore$label(), button -> {
         this.itemlore$choice = (this.itemlore$choice + 1) % 4;
         button.setMessage(this.itemlore$label());
      }).bounds(vanilla.getX(), vanilla.getY(), vanilla.getWidth(), vanilla.getHeight()).build());
   }

   // Runs when Done is pressed, before the server list is saved.
   @Inject(method = "onAdd", at = @At("HEAD"))
   private void itemlore$save(CallbackInfo ci) {
      if (this.itemlore$choice < 0) return;
      this.serverData.setResourcePackStatus(this.itemlore$choice == 1 ? ServerData.ServerPackStatus.ENABLED
         : this.itemlore$choice == 2 ? ServerData.ServerPackStatus.DISABLED : ServerData.ServerPackStatus.PROMPT);
      LoreConfig.setServerBypass(this.serverData.ip, false);
      LoreConfig.setServerBypass(this.ipEdit.getValue(), this.itemlore$choice == 3);
   }
}
