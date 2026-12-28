package com.apex.menu;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.Desktop;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.fabricmc.loader.api.FabricLoader;

/**
 * The instance's own mods folder. A disabled mod is a jar that is not in it: it sits in
 * mods-disabled next door, so the loader cannot pick it up on the next start, and the
 * player can put it back with one click. Jars the player disabled before this existed
 * carry the .jar.disabled suffix in place and are read as disabled too.
 */
public final class ModsFolder {
   private ModsFolder() {
   }

   public static Path dir() {
      return FabricLoader.getInstance().getGameDir().resolve("mods");
   }

   public static Path disabledDir() {
      return FabricLoader.getInstance().getGameDir().resolve("mods-disabled");
   }

   public static List<ModEntry> scan() {
      ArrayList<ModEntry> out = new ArrayList<>();
      collect(dir(), true, out);
      collect(disabledDir(), false, out);
      out.sort(Comparator.comparing(m -> m.label().toLowerCase()));
      return out;
   }

   private static void collect(Path folder, boolean enabled, List<ModEntry> out) {
      if (!Files.isDirectory(folder)) {
         return;
      }
      try (DirectoryStream<Path> stream = Files.newDirectoryStream(folder)) {
         for (Path file : stream) {
            String fileName = file.getFileName().toString();
            boolean live = enabled;
            if (fileName.endsWith(".jar.disabled")) {
               live = false;
            } else if (!fileName.endsWith(".jar")) {
               continue;
            }
            String name = null;
            String version = null;
            String id = null;
            String description = null;

            try (ZipFile zip = new ZipFile(file.toFile())) {
               ZipEntry entry = zip.getEntry("fabric.mod.json");
               if (entry != null) {
                  try (InputStreamReader reader = new InputStreamReader(zip.getInputStream(entry), StandardCharsets.UTF_8)) {
                     JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                     if (json.has("name")) {
                        name = json.get("name").getAsString();
                     }
                     if (json.has("version")) {
                        version = json.get("version").getAsString();
                     }
                     if (json.has("id")) {
                        id = json.get("id").getAsString();
                     }
                     if (json.has("description")) {
                        description = json.get("description").getAsString();
                     }
                  }
               }

               // A Forge or NeoForge jar has no fabric.mod.json, so this used to list
               // the player's mods with no name and no version at all.
               if (name == null || description == null) {
                  String[] meta = tomlMeta(zip);
                  if (name == null) {
                     name = meta[0];
                  }
                  if (version == null) {
                     version = meta[1];
                  }
                  if (description == null) {
                     description = meta[2];
                  }
                  if (id == null) {
                     id = meta[3];
                  }
               }
            } catch (Exception e) {
               System.err.println("[apex-mods] could not read the jar " + fileName + ": " + e);
            }

            long size = 0L;
            try {
               size = Files.size(file);
            } catch (Exception ignored) {
            }

            out.add(new ModEntry(fileName, name, version, live, file, size, id, description));
         }
      } catch (Exception e) {
         System.err.println("[apex-mods] could not read " + folder + ": " + e);
      }
   }

   /** Moves the jar out of the load path, or back into it. Returns the state it ended in. */
   public static boolean setEnabled(ModEntry entry, boolean wanted) {
      try {
         String fileName = entry.path.getFileName().toString();
         String base = fileName.endsWith(".disabled")
            ? fileName.substring(0, fileName.length() - 9)
            : fileName;

         if (wanted) {
            Path target = dir().resolve(base);
            Files.createDirectories(dir());
            if (Files.exists(target)) {
               return entry.enabled;
            }
            Files.move(entry.path, target);
            return true;
         }

         Path target = disabledDir().resolve(base);
         Files.createDirectories(disabledDir());
         if (Files.exists(target)) {
            return entry.enabled;
         }
         Files.move(entry.path, target);
         return false;
      } catch (Exception e) {
         System.err.println("[apex-mods] could not move " + entry.path + ": " + e);
         return entry.enabled;
      }
   }

   public static boolean toggle(ModEntry entry) {
      return setEnabled(entry, !entry.enabled);
   }

   public static void openFolder() {
      try {
         Path folder = dir();
         Files.createDirectories(folder);
         Desktop.getDesktop().open(folder.toFile());
      } catch (Throwable ignored) {
      }
   }

   /** Forge and NeoForge jars carry their name and version in a toml, not in JSON. */
   private static String[] tomlMeta(ZipFile zip) {
      String[] out = new String[4];
      String[] candidates = {"META-INF/neoforge.mods.toml", "META-INF/mods.toml"};

      for (String candidate : candidates) {
         ZipEntry entry = zip.getEntry(candidate);
         if (entry == null) {
            continue;
         }
         try (java.io.InputStream in = zip.getInputStream(entry)) {
            String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            out[0] = tomlValue(text, "displayName");
            out[3] = tomlValue(text, "modId");
            if (out[0] == null) {
               out[0] = out[3];
            }
            String version = tomlValue(text, "version");
            if (version != null && !version.contains("${")) {
               out[1] = version;
            }
            out[2] = tomlValue(text, "description");
            return out;
         } catch (Exception e) {
            System.err.println("[apex-mods] could not read " + candidate + " in " + zip.getName() + ": " + e);
         }
      }

      return out;
   }

   private static String tomlValue(String text, String key) {
      java.util.regex.Matcher matcher = java.util.regex.Pattern
         .compile("(?m)^\\s*" + key + "\\s*=\\s*\"([^\"]*)\"")
         .matcher(text);
      return matcher.find() ? matcher.group(1) : null;
   }
}
