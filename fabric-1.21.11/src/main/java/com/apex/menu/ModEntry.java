package com.apex.menu;

import java.nio.file.Path;

public class ModEntry {
   public final String fileName;
   public final String name;
   public final String version;
   public final boolean enabled;
   public final Path path;
   public final long size;
   public final String id;
   public final String description;
   public final String category;

   public ModEntry(String var1, String var2, String var3, boolean var4, Path var5, long var6) {
      this(var1, var2, var3, var4, var5, var6, null, null);
   }

   public ModEntry(String var1, String var2, String var3, boolean var4, Path var5, long var6, String var8, String var9) {
      this.fileName = var1;
      this.name = var2;
      this.version = var3;
      this.enabled = var4;
      this.path = var5;
      this.size = var6;
      this.id = var8;
      this.description = var9;
      this.category = Categories.of(var2, var8, var9);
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
