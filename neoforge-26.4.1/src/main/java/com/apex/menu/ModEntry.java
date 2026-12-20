package com.apex.menu;

import java.nio.file.Path;

public class ModEntry {
   public final String fileName;
   public final String name;
   public final String version;
   public final boolean enabled;
   public final Path path;
   public final long size;

   public ModEntry(String var1, String var2, String var3, boolean var4, Path var5, long var6) {
      this.fileName = var1;
      this.name = var2;
      this.version = var3;
      this.enabled = var4;
      this.path = var5;
      this.size = var6;
   }

   public String label() {
      return this.name != null && !this.name.isBlank() ? this.name : stripSuffix(this.fileName);
   }

   private static String stripSuffix(String var0) {
      if (var0.endsWith(".disabled")) {
         var0 = var0.substring(0, var0.length() - 9);
      }

      if (var0.endsWith(".jar")) {
         var0 = var0.substring(0, var0.length() - 4);
      }

      return var0;
   }
}
