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

   /**
    * Hands the game back to the launcher: waits for the screen to finish saying what
    * happened, writes the request, then saves and quits. One code path, so the
    * install screen and a test hook cannot drift apart.
    */
   public static void handover(Minecraft client, String reason) {
      Thread handover = new Thread(() -> {
         try {
            Thread.sleep(1400L);
         } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
         }
         client.execute(() -> {
            String world = currentWorld(client);
            boolean written = writeRequest(client, reason);
            System.out.println("[apex-relaunch] request written=" + written + " world='" + world + "'");
            if (written) {
               saveAndQuit(client);
            }
         });
      }, "apex-relaunch-handover");
      handover.setDaemon(true);
      handover.start();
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

   /**
    * The folder name of the open singleplayer world, or empty when there is none.
    *
    * <p>The world path alone is not enough: it can come back as the game directory
    * itself, and a relaunch pointed at "." opens nothing. So a candidate is only
    * accepted when it names a real save under saves/, and the level's own name is
    * tried as a second candidate. Anything else is "no world", said out loud.
    */
   public static String currentWorld(Minecraft client) {
      try {
         MinecraftServer server = client.getSingleplayerServer();
         if (server == null) {
            return "";
         }
         // the game directory is not always the one holding saves/: a development
         // client keeps them one level down, and the launcher's own install keeps them
         // at the root. Both are checked, and the first that really holds the world wins.
         java.nio.file.Path[] saveDirs = new java.nio.file.Path[] {
            client.gameDirectory.toPath().resolve("saves"),
            client.gameDirectory.toPath().resolve("run").resolve("saves")
         };
         java.util.List<String> candidates = new java.util.ArrayList<>();
         try {
            java.nio.file.Path root = server.getWorldPath(LevelResource.ROOT);
            java.nio.file.Path name = root == null ? null : root.getFileName();
            if (name != null) {
               candidates.add(name.toString());
            }
         } catch (Throwable ignored) {
            // the path is one way to know; the level's name is the other
         }
         try {
            candidates.add(String.valueOf(server.getWorldData().getLevelName()));
         } catch (Throwable ignored) {
            // neither is required; an empty list means no world
         }
         for (String candidate : candidates) {
            String id = candidate == null ? "" : candidate.trim();
            if (id.isEmpty() || id.equals(".") || id.equals("..")
               || id.indexOf('/') >= 0 || id.indexOf('\\') >= 0) {
               continue;
            }
            for (java.nio.file.Path saves : saveDirs) {
               if (java.nio.file.Files.isDirectory(saves.resolve(id))) {
                  return id;
               }
            }
         }
         // Neither the path nor the level's own name is guaranteed to equal the folder
         // - a generated world can be called "world" inside a folder called something
         // else. One save on disk is unambiguous; more than one is not, and guessing
         // would put him in the wrong world.
         for (java.nio.file.Path saves : saveDirs) {
            java.util.List<String> folders = new java.util.ArrayList<>();
            try (java.util.stream.Stream<java.nio.file.Path> list = java.nio.file.Files.list(saves)) {
               list.filter(java.nio.file.Files::isDirectory)
                  .filter(d -> java.nio.file.Files.exists(d.resolve("level.dat")))
                  .forEach(d -> folders.add(d.getFileName().toString()));
            } catch (Throwable ignored) {
               // no saves here at all
            }
            if (folders.size() == 1) {
               System.out.println("[apex-relaunch] one save on disk, using it: " + folders.get(0));
               return folders.get(0);
            }
         }
         System.out.println("[apex-relaunch] the open world has no folder under " + saveDirs[0] + " or "
            + saveDirs[1] + " (tried " + candidates + ")");
         return "";
      } catch (Throwable t) {
         return "";
      }
   }
}
