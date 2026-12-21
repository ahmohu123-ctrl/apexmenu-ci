package com.apex.menu.hotload;

import com.google.gson.JsonObject;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Puts the player back where they were after a restart the install asked for.
 *
 * <p>The launcher cannot see which world is open, and the game cannot restart
 * itself, so the two halves meet in a file: the game writes the world it is in
 * just before it quits, and the launcher reads it and starts the game again with
 * that world on the command line. Nothing here guesses a world name.
 */
public final class ApexRelaunch {
   private ApexRelaunch() {
   }

   /** @return true when a request was written, which means the launcher can honour it */
   public static boolean writeRequest(Minecraft client, String reason) {
      try {
         // an empty world is not a failure: a mod installed from the title screen has
         // no world to come back to, and the game still has to reopen for the mod to
         // be there. The launcher reads the empty name and opens the normal screen.
         String world = currentWorld(client);
         JsonObject request = new JsonObject();
         request.addProperty("world", world);
         request.addProperty("at", System.currentTimeMillis());
         request.addProperty("reason", reason == null ? "restart to load a mod" : reason);
         Path file = client.gameDirectory.toPath().resolve("apex-relaunch.json");
         Files.writeString(file, request.toString());
         return true;
      } catch (Throwable t) {
         System.out.println("[apex-relaunch] could not write the request: " + t);
         return false;
      }
   }

   /** Saves and closes the game. Only called after the request is on disk. */
   public static void saveAndQuit(Minecraft client) {
      try {
         MinecraftServer server = client.getSingleplayerServer();
         if (server != null) {
            server.saveEverything(true, true, true);
         }
      } catch (Throwable t) {
         System.out.println("[apex-relaunch] save before quit failed: " + t);
      }
      client.stop();
   }

   /** The folder name of the open singleplayer world, or empty when there is none. */
   public static String currentWorld(Minecraft client) {
      try {
         MinecraftServer server = client.getSingleplayerServer();
         if (server == null) {
            return "";
         }
         Path root = server.getWorldPath(LevelResource.ROOT);
         Path name = root == null ? null : root.getFileName();
         return name == null ? "" : name.toString();
      } catch (Throwable t) {
         return "";
      }
   }
}
