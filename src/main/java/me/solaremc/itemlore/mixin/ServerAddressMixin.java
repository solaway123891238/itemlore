package me.solaremc.itemlore.mixin;

import me.solaremc.itemlore.LoreConfig;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.multiplayer.ServerData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Remembers which server is being joined, before its resource pack arrives. */
@Mixin(ConnectScreen.class)
public abstract class ServerAddressMixin {
   @ModifyVariable(method = "startConnecting", at = @At("HEAD"), argsOnly = true, require = 0)
   private static ServerData itemlore$rememberServer(ServerData data) {
      LoreConfig.setCurrentServer(data == null ? null : data.ip);
      return data;
   }
}
