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
 * <p>This exists so a CI run can prove the bridge end to end: the jar is not in
 * mods/ at launch, the game is already running when it is added, and the chat
 * line is the bridge's own report - LOADED with the entrypoints it started, or
 * the reason it could not.
 */
public final class ApexHotLoadProbe implements ClientModInitializer {
   @Override
   public void onInitializeClient() {
      // this class is in the shipped jar's entrypoints so a CI client can use it,
      // and it does nothing at all unless the run asked for the probe: no thread,
      // no file read, no work in a player's game
      if (!"true".equals(System.getProperty("apexmenu.verify"))) {
         return;
      }
      Thread thread = new Thread(() -> {
         try {
            Path request = Path.of("apex-hotload.txt");
            for (int i = 0; i < 120 && !Files.isRegularFile(request); i++) {
               Thread.sleep(1000L);
            }
            if (!Files.isRegularFile(request)) {
               return;
            }
            Thread.sleep(8000L);
            System.out.println("[APEX AGENT] " + ApexAgent.status());
            Path jar = Path.of(Files.readString(request).trim());
            Path mods = Path.of("mods");
            ApexHotLoad.Result result = ApexHotLoad.add(jar, mods);
            String line = "[APEX HOTLOAD] " + result.line();
            System.out.println(line);
            Minecraft client = Minecraft.getInstance();
            // the world joins a few seconds after the entrypoint runs, so wait for
            // the player instead of posting into nothing
            for (int i = 0; i < 120 && client.player == null; i++) {
               Thread.sleep(500L);
            }
            client.execute(() -> {
               if (client.player != null) {
                  client.player.displayClientMessage(Component.literal(line), false);
               }
            });
         } catch (Throwable t) {
            System.out.println("[APEX HOTLOAD] probe failed: " + t);
         }
      }, "apex-hotload-probe");
      thread.setDaemon(true);
      thread.start();
   }
}
