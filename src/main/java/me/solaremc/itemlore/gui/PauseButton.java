package me.solaremc.itemlore.gui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class PauseButton {
   private static final int SIZE = 20;
   private static final int GAP = 4;
   private static Button button;
   private static ItemStack icon;

   private PauseButton() {
   }

   public static Button create(Screen screen) {
      if (!(screen instanceof PauseScreen)) {
         return null;
      } else if (button != null && screen.children().contains(button)) {
         return null;
      } else {
         int x = 6;
         int y = screen.height - 26;
         Map<Integer, List<AbstractWidget>> rows = new HashMap<>();

         for (GuiEventListener c : screen.children()) {
            if (c instanceof AbstractWidget w && w.visible && w.getWidth() == 20 && w.getHeight() == 20) {
               rows.computeIfAbsent(w.getY(), k -> new ArrayList<>()).add(w);
            }
         }

         List<AbstractWidget> best = null;

         for (List<AbstractWidget> row : rows.values()) {
            if (row.size() >= 2 && (best == null || row.size() > best.size())) {
               best = row;
            }
         }

         if (best != null) {
            int minLeft = Integer.MAX_VALUE;
            int maxRight = Integer.MIN_VALUE;

            for (AbstractWidget w : best) {
               minLeft = Math.min(minLeft, w.getX());
               maxRight = Math.max(maxRight, w.getX() + w.getWidth());
            }

            int shift = 0;
            if (Math.abs((minLeft + maxRight) / 2 - screen.width / 2) <= 3) {
               shift = 12;

               for (AbstractWidget w : best) {
                  w.setX(w.getX() - shift);
               }
            }

            x = maxRight - shift + 4;
            y = best.get(0).getY();
         }

         button = Button.builder(Component.empty(), b -> Minecraft.getInstance().setScreenAndShow(new LoreMenuScreen(screen)))
            .bounds(x, y, 20, 20)
            .tooltip(Tooltip.create(Component.literal("ItemLore Settings")))
            .build();
         return button;
      }
   }

   public static void drawIcon(Screen screen, GuiGraphicsExtractor g) {
      if (button != null && screen.children().contains(button)) {
         if (icon == null) {
            icon = new ItemStack(Items.NAME_TAG);
         }

         g.item(icon, button.getX() + 2, button.getY() + 2);
      }
   }
}
