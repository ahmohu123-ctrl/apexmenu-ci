package com.apex.menu;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class ApexUpdater {
   private ApexUpdater() {
   }

   public static String feedUrl() {
      return ApexMenu.config.str("update.feed", "");
   }

   public static ApexUpdater.Info check() {
      ApexUpdater.Info var0 = new ApexUpdater.Info();

      for (String var4 : ApexMenu.CHANGELOG) {
         var0.changelog.add(var4);
      }

      String var12 = feedUrl();
      if (var12.isEmpty()) {
         // Nothing to check against: say that, instead of "you are up to date".
         var0.error = "No update feed is configured for this build";
         return var0;
      } else {
         try {
            HttpURLConnection var13 = (HttpURLConnection)URI.create(var12).toURL().openConnection();
            var13.setConnectTimeout(3000);
            var13.setReadTimeout(3000);
            var13.setRequestProperty("User-Agent", "APEX-Client/" + ApexMenu.VERSION);

            try (InputStreamReader var14 = new InputStreamReader(var13.getInputStream(), StandardCharsets.UTF_8)) {
               JsonElement var15 = JsonParser.parseReader(var14);
               if (var15.isJsonObject()) {
                  JsonObject var5 = var15.getAsJsonObject();
                  if (var5.has("version")) {
                     var0.version = var5.get("version").getAsString();
                  }

                  if (var5.has("url")) {
                     var0.url = var5.get("url").getAsString();
                  }

                  if (var5.has("size")) {
                     var0.size = var5.get("size").getAsString();
                  }

                  if (var5.has("changelog") && var5.get("changelog").isJsonArray()) {
                     var0.changelog.clear();

                     for (JsonElement var8 : var5.getAsJsonArray("changelog")) {
                        var0.changelog.add(var8.getAsString());
                     }
                  }

                  var0.newer = compare(var0.version, ApexMenu.VERSION) > 0;
               }
            }
         } catch (Exception var11) {
            var0.error = "Update check failed";
         }

         return var0;
      }
   }

   private static int compare(String var0, String var1) {
      String[] var2 = var0.split("[^0-9]");
      String[] var3 = var1.split("[^0-9]");
      int var4 = Math.max(var2.length, var3.length);

      for (int var5 = 0; var5 < var4; var5++) {
         int var6 = var5 < var2.length && !var2[var5].isEmpty() ? Integer.parseInt(var2[var5]) : 0;
         int var7 = var5 < var3.length && !var3[var5].isEmpty() ? Integer.parseInt(var3[var5]) : 0;
         if (var6 != var7) {
            return Integer.compare(var6, var7);
         }
      }

      return 0;
   }

   public static final class Info {
      public String version = ApexMenu.VERSION;
      public String url = "";
      public String size = "";
      public final List<String> changelog = new ArrayList<>();
      public String error = "";
      public boolean newer;
   }
}
