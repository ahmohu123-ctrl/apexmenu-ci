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

public final class ModsFolder {
   private ModsFolder() {
   }

   public static Path dir() {
      return FabricLoader.getInstance().getGameDir().resolve("mods");
   }

   public static List<ModEntry> scan() {
      ArrayList<ModEntry> var0 = new ArrayList<ModEntry>();
      Path var1 = dir();
      if (!Files.isDirectory(var1)) {
         return var0;
      } else {
         try (DirectoryStream<Path> var2 = Files.newDirectoryStream(var1)) {
            for (Path var4 : var2) {
               String var5 = var4.getFileName().toString();
               boolean var6;
               if (var5.endsWith(".jar.disabled")) {
                  var6 = false;
                  String var7 = var5.substring(0, var5.length() - 9);
               } else {
                  if (!var5.endsWith(".jar")) {
                     continue;
                  }

                  var6 = true;
               }

               String var23 = null;
               String var8 = null;

               try (ZipFile var9 = new ZipFile(var4.toFile())) {
                  ZipEntry var10 = var9.getEntry("fabric.mod.json");
                  if (var10 != null) {
                     try (InputStreamReader var11 = new InputStreamReader(var9.getInputStream(var10), StandardCharsets.UTF_8)) {
                        JsonObject var12 = JsonParser.parseReader(var11).getAsJsonObject();
                        if (var12.has("name")) {
                           var23 = var12.get("name").getAsString();
                        }

                        if (var12.has("version")) {
                           var8 = var12.get("version").getAsString();
                        }
                     }
                  }

                  // A Forge or NeoForge jar has no fabric.mod.json, so this used to list
                  // the player's mods with no name and no version at all.
                  if (var23 == null) {
                     String[] var25 = tomlMeta(var9);
                     if (var25[0] != null) {
                        var23 = var25[0];
                     }
                     if (var8 == null) {
                        var8 = var25[1];
                     }
                  }
               } catch (Exception var20) {
                  System.err.println("[apex-mods] could not read the jar " + var5 + ": " + var20);
               }

               long var24 = 0L;

               try {
                  var24 = Files.size(var4);
               } catch (Exception var15) {
               }

               var0.add(new ModEntry(var5, var23, var8, var6, var4, var24));
            }
         } catch (Exception var22) {
         }

         var0.sort(Comparator.comparing(var0x -> var0x.label().toLowerCase()));
         return var0;
      }
   }

   public static boolean toggle(ModEntry var0) {
      try {
         Path var1 = var0.path;
         String var2 = var1.getFileName().toString();
         Path var3;
         if (var2.endsWith(".jar.disabled")) {
            var3 = var1.resolveSibling(var2.substring(0, var2.length() - 9));
         } else {
            var3 = var1.resolveSibling(var2 + ".disabled");
         }

         if (Files.exists(var3)) {
            return false;
         } else {
            Files.move(var1, var3);
            return true;
         }
      } catch (Exception var4) {
         return false;
      }
   }

   public static void openFolder() {
      try {
         Path var0 = dir();
         Files.createDirectories(var0);
         Desktop.getDesktop().open(var0.toFile());
      } catch (Throwable var1) {
      }
   }

   /** Forge and NeoForge jars carry their name and version in a toml, not in JSON. */
   private static String[] tomlMeta(ZipFile var0) {
      String[] var1 = new String[2];
      String[] var2 = new String[]{"META-INF/neoforge.mods.toml", "META-INF/mods.toml"};

      for (String var3 : var2) {
         ZipEntry var4 = var0.getEntry(var3);
         if (var4 == null) {
            continue;
         }

         try (java.io.InputStream var5 = var0.getInputStream(var4)) {
            String var6 = new String(var5.readAllBytes(), StandardCharsets.UTF_8);
            var1[0] = tomlValue(var6, "displayName");
            if (var1[0] == null) {
               var1[0] = tomlValue(var6, "modId");
            }
            String var7 = tomlValue(var6, "version");
            if (var7 != null && !var7.contains("${")) {
               var1[1] = var7;
            }
            return var1;
         } catch (Exception var9) {
            System.err.println("[apex-mods] could not read " + var3 + " in " + var0.getName() + ": " + var9);
         }
      }

      return var1;
   }

   private static String tomlValue(String var0, String var1) {
      java.util.regex.Matcher var2 = java.util.regex.Pattern
         .compile("(?m)^\\s*" + var1 + "\\s*=\\s*\"([^\"]*)\"")
         .matcher(var0);
      return var2.find() ? var2.group(1) : null;
   }
}
