package com.apex.menu.hotload;

import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Waits until the world is up, then loads whatever jar the file
 * run/apex-hotload.txt points at, and says in chat what happened.
 *
 * <p>This exists so a run can prove the bridge end to end: the jar is not in
 * mods/ at launch, the game is already running when it is added, and the chat
 * line is the bridge's own report - LOADED with the entrypoints it started, or
 * the reason it could not. With {@code -Dapexmenu.verify.handover=true} it then
 * takes the same handover a finished install takes, through
 * {@link ApexRelaunch#handover}, so the restart path is the shipped one.
 */
public final class ApexHotLoadProbe implements ClientModInitializer {
   @Override
   public void onInitializeClient() {
      // this class is in the shipped jar's entrypoints so a run can use it, and it
      // does nothing at all unless the run asked for the probe: no thread, no file
      // read, no work in a player's game
      if (!"true".equals(System.getProperty("apexmenu.verify"))) {
         return;
      }
      final boolean handover = "true".equals(System.getProperty("apexmenu.verify.handover"));
      Thread thread = new Thread(() -> {
         try {
            Path request = Path.of("apex-hotload.txt");
            for (int i = 0; i < 120 && !Files.isRegularFile(request); i++) {
               Thread.sleep(1000L);
            }
            if (!Files.isRegularFile(request)) {
               return;
            }
            Minecraft client = Minecraft.getInstance();
            // the install screen is opened from inside a world, so wait for the
            // player before installing: a handover with no world has nothing to
            // come back to
            for (int i = 0; i < 240 && client.player == null; i++) {
               Thread.sleep(500L);
            }
            if (client.player == null) {
               System.out.println("[APEX HOTLOAD] no world was joined, so nothing was installed");
               return;
            }
            Thread.sleep(3000L);
            System.out.println("[APEX AGENT] " + ApexAgent.status());
            Path jar = Path.of(Files.readString(request).trim());
            Path mods = Path.of("mods");
            ApexHotLoad.Result result = ApexHotLoad.add(jar, mods);
            // one install, one handover: leaving the request behind would install the
            // same jar again on the next launch and hand over a second time
            try {
               Files.deleteIfExists(request);
            } catch (Throwable ignored) {
            }
            String line = "[APEX HOTLOAD] " + result.line();
            System.out.println(line);
            client.execute(() -> {
               if (client.player != null) {
                  client.player.displayClientMessage(Component.literal(line), false);
               }
            });
            if (handover && !result.ok()) {
               System.out.println("[APEX HOTLOAD] this jar cannot come up live, handing over like a finished install");
               ApexRelaunch.handover(client, "finish installing a mod");
            }
         } catch (Throwable t) {
            System.out.println("[APEX HOTLOAD] probe failed: " + t);
         }
      }, "apex-hotload-probe");
      thread.setDaemon(true);
      thread.start();
   }
}
