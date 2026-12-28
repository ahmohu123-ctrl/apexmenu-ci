package com.apex.menu;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

/**
 * Restarting the client so a mod change takes effect, and coming back into the same world.
 *
 * The game cannot reload jars under itself, so a changed jar needs a new process. The world
 * the player was in is named on the new process's command line, and the same line is written
 * to a marker file so a launcher can pick the restart up if it starts the game itself.
 */
public final class ApexRelaunch {

   private ApexRelaunch() {
   }

   /** The singleplayer world the player is in, or null when they are on a server or a menu. */
   public static String currentWorld() {
      try {
         Minecraft client = Minecraft.getInstance();
         Object server = client.getSingleplayerServer();
         if (server == null) {
            return null;
         }
         Object data = server.getClass().getMethod("getWorldData").invoke(server);
         Object name = data.getClass().getMethod("getLevelName").invoke(data);
         return name == null ? null : String.valueOf(name);
      } catch (Throwable ignored) {
         return null;
      }
   }

   /** Starts a new client on the same install, back into {@code world} when it is known. */
   public static boolean restart(String world) {
      try {
         Path marker = FabricLoader.getInstance().getGameDir().resolve("aclinte-relaunch.txt");
         Files.writeString(marker, world == null ? "" : world);

         ProcessHandle self = ProcessHandle.current();
         String java = self.info().command().orElse(null);
         if (java == null) {
            System.err.println("[aclinte] no java command to relaunch with");
            return false;
         }
         List<String> command = new ArrayList<>();
         command.add(java);
         self.info().arguments().ifPresent(args -> {
            for (String arg : args) {
               if (!arg.startsWith("--quickPlay")) {
                  command.add(arg);
               }
            }
         });
         if (world != null && !world.isBlank()) {
            command.add("--quickPlaySingleplayer");
            command.add(world);
         }
         new ProcessBuilder(command).inheritIO().start();
         Minecraft client = Minecraft.getInstance();
         client.stop();
         return true;
      } catch (Exception e) {
         System.err.println("[aclinte] could not relaunch: " + e);
         return false;
      }
   }
}
