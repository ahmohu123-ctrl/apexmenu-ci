package com.apex.menu;

import com.apex.menu.ui.Draw;
import com.apex.menu.ui.Ease;
import com.apex.menu.ui.Theme;
import java.awt.Desktop;
import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

public class UpdateScreen extends Screen {

   private boolean stamped;
   private final Screen parent;
   private ApexUpdater.Info info;
   private boolean loading = true;
   private boolean restartAfter = true;
   private String status = "";
   private long openNanos;
   private long lastNanos;
   private float scroll;
   private float scrollTarget;
   private final Map<String, Float> anim = new HashMap<>();
   private final Map<String, Long> press = new HashMap<>();
   private final List<UpdateScreen.Hit> hits = new ArrayList<>();
   private GuiGraphics gfx;
   private int gfxMouseX;
   private int gfxMouseY;
   private int px;
   private int py;
   private int pw;
   private int ph;
   private int bx;
   private int bw;

   public UpdateScreen(Screen var1) {
      super(Component.literal("APEX UPDATE"));
      this.parent = var1;
   }

   @Override
   protected void init() {
      this.openNanos = System.nanoTime();
      this.lastNanos = 0L;
      this.computeLayout();
      Thread var1 = new Thread(() -> {
         ApexUpdater.Info var1x = ApexUpdater.check();
         Minecraft.getInstance().execute(() -> {
            this.info = var1x;
            this.loading = false;
         });
      }, "apex-update-check");
      var1.setDaemon(true);
      var1.start();
   }

   private void computeLayout() {
      this.pw = Math.min(this.width - 12, 420);
      this.ph = Math.min(this.height - 12, 300);
      this.px = (this.width - this.pw) / 2;
      this.py = (this.height - this.ph) / 2;
      this.bx = this.px + 10;
      this.bw = this.pw - 20;
   }

   @Override
   public void renderBackground(GuiGraphics var1, int mouseX, int mouseY, float partialTick) {
      super.renderBackground(var1, mouseX, mouseY, partialTick);
      var1.fill(0, 0, this.width, this.height, 1996488704);
   }

   @Override
   public void render(GuiGraphics var1, int mouseX, int mouseY, float partialTick) {
      if (!this.stamped) {
         this.stamped = true;
         // the capture harness reads this to tie a frame to the jar it came from
         System.out.println("[APEX LAYOUT] screen=update build=" + com.apex.menu.ApexMenu.BUILD);
      }
      long var2 = System.nanoTime();
      float var4 = this.lastNanos == 0L ? 0.016F : Math.min(0.05F, (float)(var2 - this.lastNanos) / 1.0E9F);
      this.lastNanos = var2;
      this.computeLayout();
      this.gfx = var1;
      this.gfxMouseX = mouseX;
      this.gfxMouseY = mouseY;
      this.hits.clear();
      float var5 = Ease.outCubic(Math.min(1.0F, (float)(var2 - this.openNanos) / 2.0E8F));
      var1.pose().pushMatrix();
      float var6 = 0.97F + 0.03F * var5;
      float var7 = this.px + this.pw / 2.0F;
      float var8 = this.py + this.ph / 2.0F;
      var1.pose().translate(var7, var8);
      var1.pose().scale(var6, var6);
      var1.pose().translate(-var7, -var8);
      Draw.roundedRect(var1, this.px + 1, this.py + 4, this.pw, this.ph, 9, 1426063360);
      Draw.roundedRect(var1, this.px, this.py, this.pw, this.ph, 9, -16446968);
      Draw.roundedRectGradient(var1, this.px, this.py, this.pw, this.ph, 9, -234221812, -234419704);
      Draw.roundedBorder(var1, this.px, this.py, this.pw, this.ph, 9, -14339541);
      Draw.roundedRectGradient(var1, this.px + 1, this.py + 1, this.pw - 2, 34, 8, -267109845, -234220528);
      Draw.triangle(var1, this.px + 16, this.py + 11, 14, Theme.ACCENT);
      // Arabic reads from the right, so the brand is laid out in the opposite order
      // or it reads "Client Apex" - the same fix the pause screen needed
      boolean ar = com.apex.menu.ui.Strings.arabic();
      Draw.text(var1, this.font, ar ? "CLIENT" : "APEX", this.px + 28, this.py + 14, -1379860);
      Draw.text(var1, this.font, ar ? "APEX" : "CLIENT", this.px + 30 + this.font.width("APEX "), this.py + 14, -7891572);
      this.downloadIcon(var1, this.px + this.pw - 30, this.py + 11);
      var1.fill(this.px + 1, this.py + 34, this.px + this.pw - 1, this.py + 35, Theme.withAlpha(-14339541, 0.9F));
      ApexUpdater.Info var9 = this.info;
      boolean var10 = var9 != null && (var9.newer || ApexMenu.config.bool("update.preview", false));
      String var11 = var10 ? (var9.version.equals(ApexMenu.VERSION) ? "1.2.0" : var9.version) : ApexMenu.VERSION;
      String var12 = var10 ? "New Update Available! (v" + var11 + ")" : "You're up to date (v" + ApexMenu.VERSION + ")";
      Draw.text(var1, this.font, Draw.truncate(this.font, var12, this.bw - 4), this.bx, this.py + 44, -1379860);
      String var13 = this.loading
         ? "Checking for updates..."
         : (
            var10
               ? "A new version of Apex Client is ready to download and install."
               : (var9 != null && !var9.error.isEmpty() ? var9.error + " - showing the installed build." : "Apex Client is on the newest build.")
         );
      Draw.text(var1, this.font, Draw.truncate(this.font, var13, this.bw - 4), this.bx, this.py + 58, -7891572);
      String currentLine = "Current Version: v" + ApexMenu.VERSION;
      Draw.text(var1, this.font, currentLine, this.bx, this.py + 72, -10720670);
      int var14 = this.font.width(currentLine);
      var1.fill(this.bx + var14 + 8, this.py + 76, this.bx + var14 + 16, this.py + 77, -10720670);
      var1.fill(this.bx + var14 + 16, this.py + 74, this.bx + var14 + 18, this.py + 79, -10720670);
      Draw.text(
         var1, this.font, "New Version: v" + var11 + (var10 ? " (Recommended)" : ""), this.bx + var14 + 22, this.py + 72, var10 ? Theme.ACCENT : -10720670
      );
      // built from two translated parts: the whole line used to go through the table
      // once, so the prefix matched and the tail ("not published") stayed English
      String sizeText = var9 != null && !var9.size.isEmpty() ? var9.size : com.apex.menu.ui.Strings.tr("not published");
      Draw.text(var1, this.font, "Release size: " + sizeText, this.bx, this.py + 84, -10720670);
      int var15 = this.py + 96;
      int var16 = this.ph - (var15 - this.py) - 60;
      Draw.roundedRect(var1, this.bx, var15, this.bw, var16, 5, 1712329745);
      Draw.roundedBorder(var1, this.bx, var15, this.bw, var16, 5, Theme.withAlpha(-14339541, 0.8F));
      Draw.text(var1, this.font, "WHAT'S NEW IN v" + var11, this.bx + 8, var15 + 7, -7891572);
      java.util.List<String> var17 = var9 != null ? var9.changelog : new java.util.ArrayList<String>();
      int var18 = var15 + 20;
      int var19 = var16 - 26;
      byte var20 = 11;
      int var21 = var17.size() * var20;
      float var22 = Math.max(0, var21 - var19);
      this.scrollTarget = Ease.clamp(this.scrollTarget, 0.0F, var22);
      var1.enableScissor(this.bx + 2, var18, this.bx + this.bw - 2, var18 + var19);
      int var23 = var18 - Math.round(this.scroll);

      for (String var25 : var17) {
         if (var23 >= var18 && var23 + var20 <= var18 + var19) {
            var1.fill(this.bx + 9, var23 + 4, this.bx + 12, var23 + 7, Theme.ACCENT);
            Draw.text(var1, this.font, Draw.truncate(this.font, var25, this.bw - 30), this.bx + 18, var23 + 2, -7891572);
         }

         var23 += var20;
      }

      var1.disableScissor();
      if (var22 > 0.5F) {
         int var30 = Math.max(12, (int)(var19 * ((float)var19 / var21)));
         int var32 = var18 + (int)((var19 - var30) * (this.scroll / var22));
         Draw.roundedRect(var1, this.bx + this.bw - 4, var32, 2, var30, 1, Theme.withAlpha(Theme.ACCENT_DIM, 0.9F));
      }

      int var31 = var15 + var16 + 8;
      Draw.text(var1, this.font, var10 ? "Ready to Download" : "No download needed", this.bx, var31, -10720670);
      int var33 = this.bw - 104;
      Draw.roundedRect(var1, this.bx, var31 + 12, var33, 6, 3, 872415231);
      // the bar is a download that is happening. With nothing to download it used to be
      // drawn full green next to "No download needed", which reads as a finished download
      // that never happened - a full bar at zero, the same class as the memory bar.
      float var26 = var10 ? 0.0F : 0.0F;
      if (var10 && var26 > 0.0F) {
         Draw.roundedRect(var1, this.bx, var31 + 12, Math.max(2, Math.round(var33 * var26)), 6, 3, Theme.ACCENT);
      }

      this.button(var1, var10 ? "Update Now" : "Re-check", this.bx + var33 + 8, var31 + 6, 96, 18, true, "update", () -> {
         if (var10) {
            ApexUpdater.Info var2x = this.info;
            if (var2x != null && !var2x.url.isEmpty()) {
               try {
                  Desktop.getDesktop().browse(URI.create(var2x.url));
                  this.status = "Opened the download page in your browser";
               } catch (Throwable var4x) {
                  this.status = "Could not open a browser - download: " + var2x.url;
               }
            } else {
               this.status = "No download source published yet";
            }
         } else {
            this.loading = true;
            this.info = null;
            this.init();
         }
      });
      int var27 = var31 + 26;
      byte var28 = 10;
      Draw.roundedRect(var1, this.bx, var27, var28, var28, 2, this.restartAfter ? Theme.ACCENT : 0);
      Draw.roundedBorder(var1, this.bx, var27, var28, var28, 2, Theme.withAlpha(-14339541, 1.0F));
      if (this.restartAfter) {
         var1.fill(this.bx + 2, var27 + 5, this.bx + 4, var27 + 7, -16052467);
         var1.fill(this.bx + 4, var27 + 3, this.bx + 8, var27 + 6, -16052467);
      }

      Draw.text(var1, this.font, Draw.truncate(this.font, "Restart after update", this.pw - 245), this.bx + 15, var27 + 1, -7891572);
      this.hits.add(new UpdateScreen.Hit(this.bx - 2, var27 - 2, this.bw - 90, var28 + 4, () -> {
         this.restartAfter = !this.restartAfter;
         this.click();
      }));
      int var29 = var27 - 4;
      this.button(var1, "Remind Me Later", this.px + this.pw - 12 - 100 - 8 - 86, var29, 86, 16, false, "later", this::onClose);
      this.button(var1, "Release Notes", this.px + this.pw - 12 - 100, var29, 100, 16, false, "notes", () -> {
         this.scrollTarget = 0.0F;
         this.status = var10 ? "Release notes are in the box above" : "This build: v" + ApexMenu.VERSION;
      });
      if (!this.status.isEmpty()) {
         Draw.text(var1, this.font, Draw.truncate(this.font, this.status, this.bw), this.bx, var29 + 4, -10720670);
      }

      var1.pose().popMatrix();
      this.scroll = Ease.lerp(this.scroll, this.scrollTarget, Math.min(1.0F, var4 * 18.0F));
   }

   private void downloadIcon(GuiGraphics var1, int var2, int var3) {
      var1.fill(var2 + 5, var3, var2 + 7, var3 + 7, Theme.ACCENT);
      var1.fill(var2 + 2, var3 + 5, var2 + 10, var3 + 7, Theme.ACCENT);
      var1.fill(var2 + 4, var3 + 7, var2 + 8, var3 + 9, Theme.ACCENT);
      var1.fill(var2 + 5, var3 + 9, var2 + 7, var3 + 10, Theme.ACCENT);
      var1.fill(var2 + 1, var3 + 11, var2 + 11, var3 + 12, Theme.ACCENT);
   }

   private void button(GuiGraphics var1, String var2, int var3, int var4, int var5, int var6, boolean var7, String var8, Runnable var9) {
      boolean var10 = this.isHover(var3, var4, var5, var6);
      float var11 = Ease.approach(this.anim.getOrDefault("b" + var8, 0.0F), var10 ? 1.0F : 0.0F, 0.016F, 0.15F);
      this.anim.put("b" + var8, var11);
      int var12 = var4 + (this.isPressed(var8) ? 1 : 0);
      if (var7) {
         Draw.roundedRectGradient(var1, var3, var12, var5, var6, 4, Theme.mix(-15304369, -14698377, var11), Theme.mix(-15836101, -15300774, var11));
         Draw.roundedBorder(var1, var3, var12, var5, var6, 4, Theme.withAlpha(Theme.ACCENT, 0.9F));
      } else {
         Draw.roundedRect(var1, var3, var12, var5, var6, 4, Theme.mix(1712331029, -1725747160, var11));
         Draw.roundedBorder(var1, var3, var12, var5, var6, 4, Theme.withAlpha(-14339541, 0.9F));
      }

      Draw.textCentered(var1, this.font, Draw.truncate(this.font, var2, var5 - 6), var3 + var5 / 2, var12 + (var6 - 8) / 2, var7 ? -1379860 : -7891572);
      this.hits.add(new UpdateScreen.Hit(var3, var4, var5, var6, () -> {
         this.press(var8);
         this.click();
         var9.run();
      }));
   }

   private boolean isHover(int var1, int var2, int var3, int var4) {
      if (this.gfx == null) {
         return false;
      } else {
         int var5 = this.gfxMouseX;
         int var6 = this.gfxMouseY;
         return var5 >= var1 && var5 < var1 + var3 && var6 >= var2 && var6 < var2 + var4;
      }
   }

   private void press(String var1) {
      this.press.put(var1, System.nanoTime());
   }

   private boolean isPressed(String var1) {
      Long var2 = this.press.get(var1);
      return var2 != null && System.nanoTime() - var2 < 110000000L;
   }

   private void click() {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent var1, boolean var2) {
      if (var1.button() == 0 || var1.button() == 1) {
         for (int var3 = this.hits.size() - 1; var3 >= 0; var3--) {
            UpdateScreen.Hit var4 = this.hits.get(var3);
            if (var1.x() >= var4.x && var1.x() < var4.x + var4.w && var1.y() >= var4.y && var1.y() < var4.y + var4.h) {
               var4.action.run();
               return true;
            }
         }
      }

      return super.mouseClicked(var1, var2);
   }

   @Override
   public boolean mouseScrolled(double var1, double var3, double var5, double var7) {
      this.scrollTarget = Ease.clamp(this.scrollTarget - (float)var7 * 16.0F, 0.0F, 100000.0F);
      return true;
   }

   @Override
   public boolean charTyped(CharacterEvent var1) {
      return true;
   }

   @Override
   public boolean keyPressed(KeyEvent var1) {
      if (var1.key() == 256) {
         this.onClose();
         return true;
      } else {
         return super.keyPressed(var1);
      }
   }

   @Override
   public void onClose() {
      Minecraft.getInstance().setScreen(this.parent);
   }

   @Override
   public boolean isPauseScreen() {
      return true;
   }

   private static final class Hit {
      final int x;
      final int y;
      final int w;
      final int h;
      final Runnable action;

      Hit(int var1, int var2, int var3, int var4, Runnable var5) {
         this.x = var1;
         this.y = var2;
         this.w = var3;
         this.h = var4;
         this.action = var5;
      }
   }
}
