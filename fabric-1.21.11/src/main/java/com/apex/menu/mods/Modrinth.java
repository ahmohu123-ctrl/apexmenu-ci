package com.apex.menu.mods;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * The only networked part of the mod: Modrinth over HTTPS, nothing else.
 * Everything is filtered to the running loader and the running Minecraft version before it is
 * returned, so a mod with no matching build never reaches the list.
 */
public final class Modrinth {
   private static final String API = "https://api.modrinth.com/v2";
   private static final int TIMEOUT = 8000;

   private Modrinth() {
   }

   public static String loaderId() {
      try {
         Class.forName("net.fabricmc.loader.api.FabricLoader");
         return "fabric";
      } catch (Throwable var3) {
         try {
            Class.forName("net.neoforged.fml.loading.FMLLoader");
            return "neoforge";
         } catch (Throwable var2) {
            try {
               Class.forName("net.minecraftforge.fml.loading.FMLLoader");
               return "forge";
            } catch (Throwable var1) {
               return "fabric";
            }
         }
      }
   }

   public static String gameVersion() {
      try {
         Class<?> var0 = Class.forName("net.fabricmc.loader.api.FabricLoader");
         Object var1 = var0.getMethod("getInstance").invoke(null);
         Object var2 = var1.getClass().getMethod("getModContainer", String.class).invoke(var1, "minecraft");
         Object var3 = var2.getClass().getMethod("get").invoke(var2);
         Object var4 = var3.getClass().getMethod("getMetadata").invoke(var3);
         Object var5 = var4.getClass().getMethod("getVersion").invoke(var4);
         return String.valueOf(var5.getClass().getMethod("getFriendlyString").invoke(var5));
      } catch (Throwable var10) {
         try {
            Class<?> var11 = Class.forName("net.minecraft.SharedConstants");
            Object var12 = var11.getMethod("getCurrentVersion").invoke(null);
            Object var13 = var12.getClass().getMethod("getName").invoke(var12);
            return String.valueOf(var13);
         } catch (Throwable var9) {
            return "1.20.1";
         }
      }
   }

   public static String get(String var0) throws Exception {
      HttpURLConnection var1 = (HttpURLConnection)new URL(var0).openConnection();
      var1.setConnectTimeout(TIMEOUT);
      var1.setReadTimeout(TIMEOUT);
      var1.setRequestProperty("User-Agent", "apexmenu/" + com.apex.menu.ApexMenu.VERSION + " (minecraft mod)");
      var1.setRequestProperty("Accept", "application/json");
      int var2 = var1.getResponseCode();
      if (var2 != 200) {
         throw new IllegalStateException("HTTP " + var2);
      } else {
         try (InputStream var3 = var1.getInputStream()) {
            return new String(var3.readAllBytes(), StandardCharsets.UTF_8);
         }
      }
   }

   private static String facets(String var0, String var1) {
      String var2 = "[[\"project_type:mod\"],[\"categories:" + var0 + "\"],[\"versions:" + var1 + "\"]]";
      return URLEncoder.encode(var2, StandardCharsets.UTF_8);
   }

   public static List<Entry> search(String var0) throws Exception {
      String var1 = API + "/search?limit=20&index=relevance&query=" + URLEncoder.encode(var0, StandardCharsets.UTF_8)
         + "&facets=" + facets(loaderId(), gameVersion());
      JsonObject var2 = JsonParser.parseString(get(var1)).getAsJsonObject();
      JsonArray var3 = var2.getAsJsonArray("hits");
      ArrayList<Entry> var4 = new ArrayList<Entry>();

      for (JsonElement var6 : var3) {
         JsonObject var7 = var6.getAsJsonObject();
         String var8 = str(var7, "project_id");
         String var9 = str(var7, "slug");
         String var10 = str(var7, "title");
         String var11 = str(var7, "description");
         String var12 = str(var7, "icon_url");
         long var13 = var7.has("downloads") ? var7.get("downloads").getAsLong() : 0L;
         var4.add(new Entry(var8, var9, var10, var11, var12, var13));
      }

      return var4;
   }

   private static String str(JsonObject var0, String var1) {
      return var0.has(var1) && !var0.get(var1).isJsonNull() ? var0.get(var1).getAsString() : "";
   }

   /** Newest version of a project that matches the running loader and game version, or null. */
   public static JsonObject matchingVersion(String var0) throws Exception {
      String var1 = API + "/project/" + var0 + "/version?loaders="
         + URLEncoder.encode("[\"" + loaderId() + "\"]", StandardCharsets.UTF_8)
         + "&game_versions=" + URLEncoder.encode("[\"" + gameVersion() + "\"]", StandardCharsets.UTF_8);
      JsonArray var2 = JsonParser.parseString(get(var1)).getAsJsonArray();
      return var2.size() == 0 ? null : var2.get(0).getAsJsonObject();
   }

   public static Set<String> installedIds() {
      LinkedHashSet<String> var0 = new LinkedHashSet<String>();
      Path var1 = com.apex.menu.ModsFolder.dir();
      if (!Files.isDirectory(var1)) {
         return var0;
      }

      try (var var2 = Files.newDirectoryStream(var1, "*.jar")) {
         for (Path var4 : var2) {
            try (ZipFile var5 = new ZipFile(var4.toFile())) {
               ZipEntry var6 = var5.getEntry("fabric.mod.json");
               if (var6 == null) {
                  var6 = var5.getEntry("META-INF/neoforge.mods.toml");
               }

               if (var6 == null) {
                  var6 = var5.getEntry("META-INF/mods.toml");
               }

               // fabric.mod.json is JSON; Forge and NeoForge carry a toml. The old guard
               // asked a toml to end in .json, so on those two loaders no mod was ever
               // counted as installed and every dependency was fetched again.
               if (var6 != null) {
                  try {
                     if (var6.getName().endsWith(".json")) {
                        try (InputStreamReader var7 = new InputStreamReader(var5.getInputStream(var6), StandardCharsets.UTF_8)) {
                           JsonObject var8 = JsonParser.parseReader(var7).getAsJsonObject();
                           if (var8.has("id")) {
                              var0.add(var8.get("id").getAsString().toLowerCase());
                           }
                        }
                     } else {
                        try (InputStream var7 = var5.getInputStream(var6)) {
                           String var8 = new String(var7.readAllBytes(), StandardCharsets.UTF_8);
                           java.util.regex.Matcher var9 = java.util.regex.Pattern
                              .compile("(?m)^\\s*modId\\s*=\\s*\"([^\"]+)\"")
                              .matcher(var8);
                           while (var9.find()) {
                              var0.add(var9.group(1).toLowerCase());
                           }
                        }
                     }
                  } catch (Exception var7) {
                     System.err.println("[apex-mods] could not read " + var6.getName() + " in " + var4.getFileName() + ": " + var7);
                  }
               }
            } catch (Exception var17) {
               System.err.println("[apex-mods] could not open " + var4.getFileName() + ": " + var17);
            }
         }
      } catch (Exception var19) {
         System.err.println("[apex-mods] could not list " + var1 + ": " + var19);
      }

      return var0;
   }

   /** Downloads one version file, then its required dependencies. Temp file first, move last. */
   // every jar this install touched, in the order it was touched: the in-game
   // installer hands these to ApexHotLoad, which is what makes a download run
   // without a restart
   public static final List<Path> INSTALLED_PATHS = new ArrayList<Path>();

   public static List<String> install(String var0, Progress var1) throws Exception {
      ArrayList<String> var2 = new ArrayList<String>();
      INSTALLED_PATHS.clear();
      installInto(var0, var1, var2, new LinkedHashSet<String>());
      return var2;
   }

   private static void installInto(String var0, Progress var1, List<String> var2, Set<String> var3) throws Exception {
      if (!var3.add(var0)) {
         return;
      }

      JsonObject var4 = matchingVersion(var0);
      if (var4 == null) {
         throw new IllegalStateException("no build for " + loaderId() + " " + gameVersion());
      }

      String var5 = str(var4, "version_number");
      JsonArray var6 = var4.getAsJsonArray("files");
      if (var6 == null || var6.size() == 0) {
         throw new IllegalStateException("no files");
      }

      JsonObject var7 = null;

      for (JsonElement var9 : var6) {
         JsonObject var10 = var9.getAsJsonObject();
         if (var7 == null || var10.has("primary") && var10.get("primary").getAsBoolean()) {
            var7 = var10;
         }
      }

      String var20 = str(var7, "url");
      String var21 = str(var7, "filename");
      long var11 = var7.has("size") ? var7.get("size").getAsLong() : 0L;
      Path var13 = com.apex.menu.ModsFolder.dir();
      Files.createDirectories(var13);
      Path var14 = var13.resolve(var21);
      if (!INSTALLED_PATHS.contains(var14)) INSTALLED_PATHS.add(var14);
      // A file with the right name is not the file the API is pointing at. The byte
      // count it promised is the only check there is, so an older build, or a jar cut
      // off mid-download, under that name used to be called "already installed" - and
      // the method returned right here, before it ever looked at the dependencies.
      boolean var14done = false;
      if (Files.exists(var14)) {
         long var14size = -1L;
         try {
            var14size = Files.size(var14);
         } catch (Exception var14e) {
            System.err.println("[apex-mods] could not measure " + var21 + ": " + var14e);
         }
         if (var11 > 0L && var14size == var11) {
            var14done = true;
            var2.add(var21 + " already installed");
         } else {
            var2.add(var21 + " is on disk at " + var14size + " of " + var11 + " bytes, downloading it again");
         }
      }

      if (!var14done) {
         Path var15 = var13.resolve(var21 + ".part");
         HttpURLConnection var16 = (HttpURLConnection)new URL(var20).openConnection();
         var16.setConnectTimeout(TIMEOUT);
         var16.setReadTimeout(TIMEOUT * 3);
         var16.setRequestProperty("User-Agent", "apexmenu/" + com.apex.menu.ApexMenu.VERSION + " (minecraft mod)");
         var16.setRequestProperty("Accept", "application/octet-stream");
         if (var16.getResponseCode() != 200) {
            throw new IllegalStateException("download HTTP " + var16.getResponseCode());
         } else {
            long var18 = 0L;
            try (InputStream var17 = var16.getInputStream()) {
               byte[] var19 = new byte[16384];
               var1.begin(var21, var11);
               int var22;
               while ((var22 = var17.read(var19)) > 0) {
                  Files.write(var15, java.util.Arrays.copyOf(var19, var22), java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
                  var18 += var22;
                  var1.progress(var21, var18, var11);
               }
            }

            // the byte count the API promised is the only check there is: a download
            // cut off mid-file was moved into the folder and called installed
            if (var11 > 0L && var18 != var11) {
               Files.deleteIfExists(var15);
               throw new IllegalStateException("the download stopped early (" + var18 + " of " + var11 + " bytes), so it was deleted");
            }
            Files.move(var15, var14, StandardCopyOption.REPLACE_EXISTING);
            var2.add(var21 + " installed");
         }
      }

      JsonArray var23 = var4.getAsJsonArray("dependencies");
      if (var23 != null) {
         for (JsonElement var25 : var23) {
            JsonObject var26 = var25.getAsJsonObject();
            String var27 = str(var26, "dependency_type");
            String var28 = str(var26, "project_id");
            if ("required".equals(var27) && !var28.isEmpty() && !installedIds().contains(var28.toLowerCase())) {
               installInto(var28, var1, var2, var3);
            }
         }
      }
   }

   public static final class Entry {
      public final String id;
      public final String slug;
      public final String title;
      public final String description;
      public final String icon;
      public final long downloads;

      Entry(String var1, String var2, String var3, String var4, String var5, long var6) {
         this.id = var1;
         this.slug = var2;
         this.title = var3;
         this.description = var4;
         this.icon = var5;
         this.downloads = var6;
      }
   }

   public interface Progress {
      void begin(String var1, long var2);

      void progress(String var1, long var2, long var3);
   }
}
