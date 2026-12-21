package com.apex.menu;

import com.apex.menu.mods.Modrinth;
import com.apex.menu.ui.Draw;
import com.apex.menu.ui.Ease;
import com.apex.menu.ui.Sfx;
import com.apex.menu.ui.Theme;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Download Mods: browse Modrinth and install straight into this instance's mods folder.
 * The list is filtered by Modrinth to the running loader and game version, so a mod with no
 * matching build is never shown. Nothing here touches the network except api.modrinth.com.
 */
public class ApexDownloadScreen extends Screen {
   private final Screen parent;
   private final long openNanos = System.nanoTime();
   private String query = "";
   private boolean searchFocused = true;
   private long lastTypedNanos;
   private String searchedFor = null;
   private List<Modrinth.Entry> results = new ArrayList<Modrinth.Entry>();
   private List<String> installed = new ArrayList<String>();
   private String status = "Loading Modrinth...";
   private boolean offline;
   private boolean restartNeeded;
   private int scroll;
   private int px;
   private int py;
   private int pw = 690;
   private int ph = 336;
   private final Map<String, Float> bar = new HashMap<String, Float>();
   private String activeFile = null;
   private float activeTarget;
   private long activeDone;
   private long activeTotal;
   private int busy;
   private int hovered = -1;
   private float uiScale = 1.0F;
   private boolean bgPainted;

   public ApexDownloadScreen(Screen var1) {
      super(Component.literal("DOWNLOAD MODS"));
      this.parent = var1;
   }

   @Override
   protected void init() {
      float var0s = Math.min(1.0F, Math.min((this.width - 24.0F) / (float)this.pw, (this.height - 16.0F) / (float)this.ph));
      this.uiScale = var0s;
      this.px = (int)((this.width / var0s - this.pw) / 2.0F);
      this.py = (int)((this.height / var0s - this.ph) / 2.0F);
      Sfx.open();
      this.reloadInstalled();
      this.search("");
   }

   private void reloadInstalled() {
      try {
         this.installed = new ArrayList<String>(Modrinth.installedIds());
      } catch (Throwable var2) {
         this.installed = new ArrayList<String>();
      }
   }

   private void search(final String var1) {
      this.searchedFor = var1;
      this.status = "Searching Modrinth...";
      this.offline = false;
      Thread var2 = new Thread(() -> {
         try {
            List<Modrinth.Entry> var3 = Modrinth.search(var1);
            Minecraft.getInstance().execute(() -> {
               this.results = var3;
               this.scroll = 0;
               this.status = var3.isEmpty() ? "Nothing found for " + Modrinth.loaderId() + " " + Modrinth.gameVersion() : "";
            });
         } catch (Throwable var4) {
            Minecraft.getInstance().execute(() -> {
               this.offline = true;
               this.status = "No connection to Modrinth. The rest of the menu still works.";
            });
         }
      }, "apex-modrinth-search");
      var2.setDaemon(true);
      var2.start();
   }

   private void install(final Modrinth.Entry var1) {
      if (this.installed.contains(var1.slug.toLowerCase(Locale.ROOT)) || this.installed.contains(var1.id.toLowerCase(Locale.ROOT))) {
         this.status = var1.title + " is already installed";
         Sfx.toggle(false);
         return;
      }

      this.busy++;
      this.status = "Installing " + var1.title + "...";
      Sfx.click();
      Thread var2 = new Thread(() -> {
         try {
            List<String> var3 = Modrinth.install(var1.id, new Modrinth.Progress() {
               @Override
               public void begin(String var1x, long var2x) {
                  Minecraft.getInstance().execute(() -> {
                     ApexDownloadScreen.this.activeFile = var1x;
                     ApexDownloadScreen.this.activeDone = 0L;
                     ApexDownloadScreen.this.activeTotal = var2x;
                     ApexDownloadScreen.this.activeTarget = 0.0F;
                     ApexDownloadScreen.this.bar.put(var1x, 0.0F);
                  });
               }

               @Override
               public void progress(String var1x, long var2x, long var3x) {
                  Minecraft.getInstance().execute(() -> {
                     ApexDownloadScreen.this.activeFile = var1x;
                     ApexDownloadScreen.this.activeDone = var2x;
                     ApexDownloadScreen.this.activeTotal = var3x;
                     ApexDownloadScreen.this.activeTarget = var3x > 0L ? Math.min(1.0F, (float)var2x / (float)var3x) : 0.0F;
                  });
               }
            });
            Minecraft.getInstance().execute(() -> {
               this.busy--;
               this.activeFile = null;
               this.activeTarget = 0.0F;
               this.reloadInstalled();
               // the download is not the install: the jar has to become a mod the
               // game is running, now. ApexHotLoad says which of those happened,
               // and only the ones that cannot come up live ask for a restart.
               StringBuilder said = new StringBuilder();
               boolean anyNeedsRestart = false;
               java.nio.file.Path dir = ModsFolder.dir();
               for (java.nio.file.Path p : Modrinth.INSTALLED_PATHS) {
                  com.apex.menu.hotload.ApexHotLoad.Result r = com.apex.menu.hotload.ApexHotLoad.add(p, dir);
                  if (said.length() > 0) said.append("  |  ");
                  said.append(r.line());
                  if (!r.ok()) anyNeedsRestart = true;
                  System.out.println("[apex-hotload] " + r.line());
               }
               this.restartNeeded = anyNeedsRestart;
               String var2x = said.length() > 0 ? said.toString() : (var3.isEmpty() ? "nothing to do" : String.join(", ", var3));
               this.status = var1.title + ": " + Draw.truncate(Minecraft.getInstance().font, var2x, this.pw - 40);
               Sfx.toggle(true);
            });
         } catch (Throwable var5) {
            Minecraft.getInstance().execute(() -> {
               this.busy--;
               this.activeFile = null;
               this.activeTarget = 0.0F;
               String var2x = var5.getMessage() == null ? var5.getClass().getSimpleName() : var5.getMessage();
               this.status = var1.title + " failed: " + var2x;
            });
         }
      }, "apex-modrinth-install");
      var2.setDaemon(true);
      var2.start();
   }

   @Override
   public void renderBackground(GuiGraphics var1, int mouseX, int mouseY, float partialTick) {
      if (this.bgPainted) {
         return;
      }

      this.bgPainted = true;
      if (ApexMenu.config.bool("cosm.blur", true)) {
         if (com.apex.menu.ui.Blur.once()) {
            super.renderBackground(var1, mouseX, mouseY, partialTick);
         }
      }

   }

   @Override
   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      var1.pose().pushMatrix();
      var1.pose().scale(this.uiScale, this.uiScale);
      this.bgPainted = false;
      this.renderBackground(var1, var2, var3, var4);
      var2 = (int)(var2 / this.uiScale);
      var3 = (int)(var3 / this.uiScale);
      long var5 = System.nanoTime();
      float var7 = Ease.outCubic(Math.min(1.0F, (float)(var5 - this.openNanos) / 1.8E8F));
      float var8 = 0.96F + 0.04F * var7;
      var1.pose().pushMatrix();
      var1.pose().translate(this.px + this.pw / 2.0F, this.py + this.ph / 2.0F);
      var1.pose().scale(var8, var8);
      var1.pose().translate(-(this.px + this.pw / 2.0F), -(this.py + this.ph / 2.0F));
      Draw.roundedRectGradient(var1, this.px, this.py, this.pw, this.ph, 8, Theme.withAlpha(0xFF12141A, 0.82F * var7), Theme.withAlpha(0xFF12141A, 0.70F * var7));
      Draw.roundedBorder(var1, this.px, this.py, this.pw, this.ph, 8, Theme.withAlpha(Theme.BORDER, var7));
      Draw.roundedRect(var1, this.px + 1, this.py + 1, this.pw - 2, 1, 0, Theme.withAlpha(587202559, var7));
      Draw.triangle(var1, this.px + 16, this.py + 11, 13, Theme.withAlpha(Theme.ACCENT, var7));
      Draw.text(var1, this.font, "DOWNLOAD MODS", this.px + 34, this.py + 14, Theme.withAlpha(Theme.TEXT, var7));
      String var9 = Modrinth.loaderId() + " " + Modrinth.gameVersion();
      Draw.textRight(var1, this.font, var9, this.px + this.pw - 14, this.py + 14, Theme.withAlpha(-10720670, var7));
      int var10 = this.px + 14;
      int var11 = this.py + 32;
      int var12 = this.pw - 28;
      Draw.roundedRect(var1, var10, var11, var12, 18, 4, Theme.mix(1292769042, -1977866208, this.searchFocused ? 1.0F : 0.0F));
      Draw.roundedBorder(var1, var10, var11, var12, 18, 4, this.searchFocused ? Theme.ACCENT_DIM : Theme.withAlpha(Theme.BORDER, 0.8F));
      String var13 = this.query.isEmpty() ? "Search Modrinth..." : this.query;
      Draw.text(var1, this.font, Draw.truncate(this.font, var13, var12 - 16), var10 + 7, var11 + 5, this.query.isEmpty() ? -10720670 : Theme.TEXT);
      if (this.searchFocused && (var5 - this.lastTypedNanos) / 500000000L % 2L == 0L) {
         int var14 = this.query.isEmpty() ? 0 : this.font.width(this.query);
         var1.fill(var10 + 7 + var14, var11 + 4, var10 + 8 + var14, var11 + 14, Theme.ACCENT);
      }

      int var27 = this.py + 56;
      int var15 = this.ph - 56 - 30;
      int var16 = 22;
      this.hovered = -1;
      int var17 = var27 - this.scroll;

      for (int var18 = 0; var18 < this.results.size(); var18++) {
         Modrinth.Entry var19 = this.results.get(var18);
         int var20 = var17 + var18 * var16;
         if (var20 + var16 < var27 || var20 > var27 + var15) {
            continue;
         }

         boolean var21 = var2 >= var10 && var2 < var10 + var12 && var3 >= var20 && var3 < var20 + var16 - 2;
         if (var21) {
            this.hovered = var18;
         }

         float var22 = Ease.clamp(((float)(var5 - this.openNanos) / 1.0E9F - var18 * 0.02F) / 0.16F, 0.0F, 1.0F);
         var22 = var22 * var22 * (3.0F - 2.0F * var22);
         int var23 = (int)((1.0F - var22) * 8.0F);
         boolean var24 = this.installed.contains(var19.slug.toLowerCase(Locale.ROOT)) || this.installed.contains(var19.id.toLowerCase(Locale.ROOT));
         int var25 = var24 ? Theme.withAlpha(-11214726, 0.16F * var22) : Theme.withAlpha(0xFF0E1014, (var21 ? 0.34F : 0.22F) * var22);
         Draw.roundedRect(var1, var10, var20 + var23, var12, var16 - 2, 3, var25);
         if (var21) {
            Draw.roundedBorder(var1, var10, var20 + var23, var12, var16 - 2, 3, Theme.withAlpha(Theme.ACCENT_DIM, 0.8F * var22));
         }

         Draw.text(var1, this.font, Draw.truncate(this.font, var19.title, 220), var10 + 6, var20 + 6 + var23, Theme.withAlpha(Theme.TEXT, var22));
         Draw.text(var1, this.font, Draw.truncate(this.font, var19.description, var12 - 320), var10 + 232, var20 + 6 + var23, Theme.withAlpha(-10720670, var22));
         String var26 = var24 ? "INSTALLED" : String.format(Locale.ROOT, "%,d", var19.downloads);
         Draw.textRight(var1, this.font, var26, var10 + var12 - 6, var20 + 6 + var23, var24 ? Theme.ACCENT : Theme.withAlpha(-10720670, var22));
      }

      int var28 = this.py + this.ph - 24;
      Draw.roundedRect(var1, this.px + 14, var28 - 4, this.pw - 28, 1, 0, Theme.withAlpha(Theme.BORDER, 0.6F * var7));
      if (this.activeFile != null) {
         float var29 = this.bar.getOrDefault(this.activeFile, 0.0F);
         float var30 = Ease.approach(var29, this.activeTarget, 0.05F, 0.10F);
         this.bar.put(this.activeFile, var30);
         int var31 = this.px + 14;
         int var32 = var28 + 2;
         int var33 = this.pw - 28;
         Draw.roundedRect(var1, var31, var32, var33, 6, 3, Theme.withAlpha(0xFF0E1014, 0.5F));
         Draw.roundedRect(var1, var31, var32, Math.max(2, (int)(var33 * var30)), 6, 3, Theme.ACCENT);
         String var34 = Draw.truncate(this.font, this.activeFile, 260) + "  " + (int)(var30 * 100.0F) + "%";
         Draw.text(var1, this.font, var34, var31, var32 - 12, Theme.TEXT);
      } else {
         Draw.text(var1, this.font, Draw.truncate(this.font, this.status, this.pw - 40), this.px + 14, var28, this.offline ? -4173750 : -10720670);
      }

      if (this.restartNeeded) {
         // the mods that could not come up live need a restart, and the player should
         // not have to find the world again afterwards: this button writes the world
         // down, closes the game, and the launcher opens it straight back
         int bw = 118;
         int bx = this.px + this.pw - 14 - bw;
         int by = var28 - 4;
         boolean hot = var2 >= bx && var2 < bx + bw && var3 >= by && var3 < by + 17;
         Draw.roundedRect(var1, bx, by, bw, 17, 3, Theme.withAlpha(Theme.ACCENT, hot ? 0.30F : 0.16F));
         Draw.roundedBorder(var1, bx, by, bw, 17, 3, Theme.withAlpha(Theme.ACCENT_DIM, 0.9F));
         String label = "Restart now";
         Draw.text(var1, this.font, label, bx + (bw - this.font.width(label)) / 2, by + 5, Theme.TEXT);
         String note = Draw.truncate(this.font, "Needs a restart - back into your world", this.pw - 40 - bw - 10);
         Draw.text(var1, this.font, note, this.px + 14, var28, Theme.ACCENT);
      }

      var1.pose().popMatrix();
      super.render(var1, var2, var3, var4);
   
      var1.pose().popMatrix();
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent apexClick, boolean apexDoubled) {
      double var1 = apexClick.x();
      double var3 = apexClick.y();
      int var5 = apexClick.button();
      var1 = var1 / this.uiScale;
      var3 = var3 / this.uiScale;
      int var6 = this.px + 14;
      int var7 = this.py + 32;
      if (var1 >= var6 && var1 < var6 + this.pw - 28 && var3 >= var7 && var3 < var7 + 18) {
         this.searchFocused = true;
         this.lastTypedNanos = System.nanoTime();
         Sfx.click();
         return true;
      }

      this.searchFocused = false;
      if (this.restartNeeded && var5 == 0) {
         int bw = 118;
         int bx = this.px + this.pw - 14 - bw;
         int by = this.py + this.ph - 24 - 4;
         if (var1 >= bx && var1 < bx + bw && var3 >= by && var3 < by + 17) {
            Sfx.click();
            String world = com.apex.menu.hotload.ApexRelaunch.currentWorld(Minecraft.getInstance());
            if (world.isEmpty()) {
               this.status = "Open a world first - the restart goes straight back into it";
            } else if (!com.apex.menu.hotload.ApexRelaunch.writeRequest(Minecraft.getInstance(), "restart to load a mod")) {
               this.status = "Could not write the restart request";
            } else {
               this.status = "Restarting into " + world + "...";
               Thread quit = new Thread(() -> {
                  try {
                     Thread.sleep(600L);
                  } catch (InterruptedException ignored) {
                     Thread.currentThread().interrupt();
                  }
                  Minecraft.getInstance().execute(() -> com.apex.menu.hotload.ApexRelaunch.saveAndQuit(Minecraft.getInstance()));
               }, "apex-relaunch-quit");
               quit.setDaemon(true);
               quit.start();
            }
            return true;
         }
      }
      if (var5 == 0 && this.hovered >= 0 && this.hovered < this.results.size()) { // the API says which button; 0 alone was dead here
         this.install(this.results.get(this.hovered));
         return true;
      } else {
         return super.mouseClicked(apexClick, apexDoubled);
      }
   }

   @Override
   public boolean mouseScrolled(double var1, double var3, double var5, double scrollY) {
      int var7 = Math.max(0, this.results.size() * 22 - (this.ph - 86));
      this.scroll = (int)Ease.clamp((float)this.scroll - (float)scrollY * 22.0F, 0.0F, (float)var7);
      return true;
   }

   @Override
   public boolean charTyped(CharacterEvent apexChar) {
      char var1 = (char)apexChar.codepoint();
      int var2 = 0;
      if (!this.searchFocused) {
         return super.charTyped(apexChar);
      } else {
         if (var1 >= ' ' && var1 != 127 && this.query.length() < 40) {
            this.query = this.query + var1;
            this.lastTypedNanos = System.nanoTime();
         }

         return true;
      }
   }

   @Override
   public boolean keyPressed(KeyEvent apexKey) {
      int var1 = apexKey.key();
      int var2 = 0;
      int var3 = apexKey.modifiers();
      if (this.searchFocused) {
         if (var1 == 259 && !this.query.isEmpty()) {
            this.query = this.query.substring(0, this.query.length() - 1);
            this.lastTypedNanos = System.nanoTime();
            return true;
         }

         if (var1 == 257) {
            this.search(this.query);
            Sfx.tab();
            return true;
         }
      }

      return super.keyPressed(apexKey);
   }

   @Override
   public void tick() {
      if (this.searchFocused && this.query != null && !this.query.equals(this.searchedFor) && System.nanoTime() - this.lastTypedNanos > 700000000L && !this.query.isEmpty()) {
         this.search(this.query);
      }
   }

   @Override
   public void onClose() {
      Sfx.close();
      Minecraft.getInstance().setScreen(this.parent);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
