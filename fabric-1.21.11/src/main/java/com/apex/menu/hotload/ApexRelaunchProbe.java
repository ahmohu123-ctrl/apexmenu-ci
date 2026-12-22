package com.apex.menu.hotload;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;

/**
 * Exercises the real handover in a real client so the relaunch can be timed.
 *
 * <p>Only when {@code -Dapexmenu.relaunchprobe=true} is set, and only once the
 * player is actually in a world: it writes the same request the install screen
 * writes, saves, and quits - the exact code path a finished install takes. The
 * launcher then does its half, and both sides print their timestamps.
 */
public final class ApexRelaunchProbe implements ClientModInitializer {
   @Override
   public void onInitializeClient() {
      if (!"true".equals(System.getProperty("apexmenu.relaunchprobe"))) {
         return;
      }
      Thread thread = new Thread(() -> {
         try {
            Minecraft client = Minecraft.getInstance();
            for (int i = 0; i < 240 && client.player == null; i++) {
               Thread.sleep(500L);
            }
            if (client.player == null) {
               System.out.println("[apex-relaunch-probe] no world was joined, so there is nothing to return to");
               return;
            }
            System.out.println("[apex-relaunch-probe] in world, writing the request in 3s");
            Thread.sleep(3000L);
            String world = ApexRelaunch.currentWorld(client);
            long at = System.currentTimeMillis();
            boolean written = ApexRelaunch.writeRequest(client, "relaunch probe");
            System.out.println("[apex-relaunch-probe] request written=" + written + " world='" + world + "' at=" + at);
            if (written) {
               client.execute(() -> ApexRelaunch.saveAndQuit(client));
            }
         } catch (Throwable t) {
            System.out.println("[apex-relaunch-probe] failed: " + t);
         }
      }, "apex-relaunch-probe");
      thread.setDaemon(true);
      thread.start();
   }
}
