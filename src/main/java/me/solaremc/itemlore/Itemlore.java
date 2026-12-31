package me.solaremc.itemlore;

import me.solaremc.itemlore.gui.Updater;
import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Itemlore implements ClientModInitializer {
   public static final String MOD_ID = "itemlore";
   public static final Logger LOGGER = LoggerFactory.getLogger("ItemLore");

   public void onInitializeClient() {
      LoreConfig.load();
      Updater.start();
      LOGGER.info("ItemLore loaded");
   }
}
