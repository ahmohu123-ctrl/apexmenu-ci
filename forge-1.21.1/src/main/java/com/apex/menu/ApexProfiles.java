package com.apex.menu;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class ApexProfiles {
   private ApexProfiles() {
   }

   public static Path dir() {
      return ApexConfig.dir().resolve("apexmenu-profiles");
   }

   public static List<String> list() {
      ArrayList<String> var0 = new ArrayList<String>();
      Path var1 = dir();
      if (!Files.isDirectory(var1)) {
         return var0;
      } else {
         try (DirectoryStream<Path> var2 = Files.newDirectoryStream(var1, "*.json")) {
            for (Path var4 : var2) {
               String var5 = var4.getFileName().toString();
               var0.add(var5.substring(0, var5.length() - 5));
            }
         } catch (IOException var8) {
         }

         var0.sort(String::compareTo);
         return var0;
      }
   }

   public static void save(String var0) {
      try {
         Path var1 = dir();
         Files.createDirectories(var1);
         ApexConfig var2 = new ApexConfig();
         var2.values.putAll(ApexMenu.config.values);
         var2.saveTo(var1.resolve(var0 + ".json"));
      } catch (Exception var3) {
      }
   }

   public static void load(String var0) {
      try {
         ApexConfig var1 = ApexConfig.loadFrom(dir().resolve(var0 + ".json"));
         if (var1 != null) {
            ApexMenu.config.values.clear();
            ApexMenu.config.values.putAll(var1.values);
            ApexMenu.config.save();
            ApexMenu.applyRuntimeSettings();
         }
      } catch (Exception var2) {
      }
   }
}
