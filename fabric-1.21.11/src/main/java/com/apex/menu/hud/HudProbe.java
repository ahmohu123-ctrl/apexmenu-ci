package com.apex.menu.hud;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;

/**
 * Opens the HUD editor in a real client and moves a block, so the snap is proved by the
 * game and not by reading the code. Only when {@code -Dapexmenu.verify.hud=true} is set;
 * a player's game never runs this.
 */
public final class HudProbe implements ClientModInitializer {
   @Override
   public void onInitializeClient() {
      if (!"true".equals(System.getProperty("apexmenu.verify.hud"))) {
         return;
      }
      Thread thread = new Thread(() -> {
         try {
            Minecraft client = Minecraft.getInstance();
            for (int i = 0; i < 240 && client.player == null; i++) {
               Thread.sleep(500L);
            }
            if (client.player == null) {
               System.out.println("[apex-hud] no world was joined, so the editor was not opened");
               return;
            }
            Thread.sleep(2500L);
            client.execute(() -> {
               HudEditor editor = new HudEditor(null);
               client.setScreen(editor);
               // the client sets the screen's size itself; ask it to lay out, then move
               editor.init(client.getWindow().getGuiScaledWidth(), client.getWindow().getGuiScaledHeight());
               editor.moveTo("fps", 101, 57);
               System.out.println("[apex-hud] editor open, grid step " + HudEditor.STEP + ", fps moved to a non-grid spot on purpose");
            });
         } catch (Throwable t) {
            System.out.println("[apex-hud] probe failed: " + t);
         }
      }, "apex-hud-probe");
      thread.setDaemon(true);
      thread.start();
   }
}
