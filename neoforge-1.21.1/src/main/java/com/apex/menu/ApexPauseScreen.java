package com.apex.menu;

import com.apex.menu.ui.ApexButton;
import com.apex.menu.ui.Draw;
import com.apex.menu.ui.Ease;
import com.apex.menu.ui.Sfx;
import com.apex.menu.ui.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameType;

public class ApexPauseScreen extends Screen {
   private long openNanos;
   private boolean closing;
   private long closeNanos;
   private int px;
   private int py;
   private int pw;
   private int ph;

   public ApexPauseScreen() {
      super(Component.literal("APEX CLIENT"));
   }

   @Override
   protected void init() {
      this.openNanos = System.nanoTime();
      Minecraft var0 = Minecraft.getInstance();
      int var0rows = 2 + (var0.player != null ? 1 : 0) + 1 + (var0.hasSingleplayerServer() ? 1 : 0) + 1;
      this.pw = 300;
      this.ph = 70 + var0rows * 22 + (var0rows - 1) * 7 + 12 + 16;
      this.px = (this.width - this.pw) / 2;
      this.py = (this.height - this.ph) / 2;
      int var1 = this.px + 18;
      int var2 = this.pw - 36;
      int var3 = this.py + 70;
      byte var4 = 22;
      byte var5 = 7;
      Minecraft var6 = Minecraft.getInstance();
      this.addRenderableWidget(new ApexButton(var1, var3, var2, var4, "BACK TO GAME", ApexButton.Style.NORMAL, () -> {
         var6.setScreen(null);
         var6.mouseHandler.grabMouse();
      }));
      var3 += var4 + var5;
      this.addRenderableWidget(
         new ApexButton(var1, var3, var2, var4, "APEX CLIENT SETTINGS", ApexButton.Style.PRIMARY, () -> var6.setScreen(new ApexScreen()))
      );
      var3 += var4 + var5;
      int var7 = (var2 - 6) / 2;
      if (var6.player != null) {
         this.addRenderableWidget(
            new ApexButton(
               var1,
               var3,
               var7,
               var4,
               "ADVANCEMENTS",
               ApexButton.Style.NORMAL,
               () -> var6.setScreen(new AdvancementsScreen(var6.player.connection.getAdvancements(), this))
            )
         );
         this.addRenderableWidget(
            new ApexButton(
               var1 + var7 + 6,
               var3,
               var7,
               var4,
               "STATISTICS",
               ApexButton.Style.NORMAL,
               () -> var6.setScreen(new StatsScreen(this, var6.player.getStats()))
            )
         );
         var3 += var4 + var5;
      }

      this.addRenderableWidget(
         new ApexButton(var1, var3, var2, var4, "OPTIONS...", ApexButton.Style.NORMAL, () -> var6.setScreen(new OptionsScreen(this, var6.options)))
      );
      var3 += var4 + var5;
      if (var6.hasSingleplayerServer()) {
         this.addRenderableWidget(new ApexButton(var1, var3, var2, var4, "OPEN TO LAN", ApexButton.Style.NORMAL, () -> openToLan(var6)));
         var3 += var4 + var5;
      }

      this.addRenderableWidget(
         new ApexButton(var1, var3, var2, var4, "DISCONNECT / QUIT TO TITLE", ApexButton.Style.DANGER, () -> var6.setScreen(new TitleScreen()))
      );

      int var20 = 0;

      for (Object var21 : this.children()) {
         if (var21 instanceof ApexButton) {
            ((ApexButton)var21).setRevealDelay(var20++ * 30);
         }
      }

      Sfx.open();
   }

   @Override
   public void onClose() {
      if (!this.closing) {
         this.closing = true;
         this.closeNanos = System.nanoTime();
         Sfx.close();
      }
   }

   @Override
   public void renderBackground(GuiGraphics var1, int mouseX, int mouseY, float partialTick) {
      super.renderBackground(var1, mouseX, mouseY, partialTick);
      var1.fill(0, 0, this.width, this.height, 872415232);
   }

   @Override
   public void render(GuiGraphics var1, int mouseX, int mouseY, float partialTick) {
      float var2 = Ease.outCubic(Math.min(1.0F, (float)(System.nanoTime() - this.openNanos) / 1.8E8F));
      if (this.closing) {
         float var20 = 1.0F - Ease.clamp((float)(System.nanoTime() - this.closeNanos) / 1.6E8F, 0.0F, 1.0F);
         var2 = var20;
         if (var20 <= 0.001F) {
            super.onClose();
            return;
         }
      }
      float var3 = this.px + this.pw / 2.0F;
      float var4 = this.py + this.ph / 2.0F;
      var1.pose().pushPose();
      float var5 = 0.94F + 0.06F * var2;
      var1.pose().translate(var3, var4, 0.0F);
      var1.pose().scale(var5, var5, 1.0F);
      var1.pose().translate(-var3, -var4, 0.0F);
      Draw.roundedRect(var1, this.px + 2, this.py + 6, this.pw - 4, this.ph - 2, 10, 1426063360);
      Draw.roundedRectGradient(var1, this.px, this.py, this.pw, this.ph, 8, Theme.withAlpha(-301264369, 0.62F * var2), Theme.withAlpha(-234419447, 0.62F * var2));
      Draw.roundedRect(var1, this.px + 1, this.py + 1, this.pw - 2, 1, 0, Theme.withAlpha(872415231, var2));
      Draw.roundedBorder(var1, this.px, this.py, this.pw, this.ph, 8, Theme.withAlpha(-14339541, var2));
      Draw.roundedBorder(var1, this.px - 1, this.py - 1, this.pw + 2, this.ph + 2, 9, Theme.withAlpha(575987834, var2));
      int var6 = this.px + this.pw / 2;
      var1.fill(this.px + 16, this.py + 58, this.px + this.pw - 16, this.py + 59, Theme.withAlpha(-14339541, 0.8F));
      super.render(var1, mouseX, mouseY, partialTick);
      float ws = 1.6F;
      String left = "APEX";
      String right = "CLIENT";
      int lw = (int)(this.font.width(left) * ws);
      int rw = (int)(this.font.width(right) * ws);
      int mark = 12;
      int gap = Math.max(4, mark / 2);
      int total = lw + gap + mark + gap + rw;
      int x0 = var6 - total / 2;
      int y0 = this.py + 16;
      var1.pose().pushPose();
      var1.pose().translate(x0, y0, 0.0F);
      var1.pose().scale(ws, ws, 1.0F);
      Draw.text(var1, this.font, left, 0, 0, -1379860);
      var1.pose().popPose();
      Draw.triangle(var1, x0 + lw + gap + mark / 2, y0 + 2, mark, -11214726);
      var1.pose().pushPose();
      var1.pose().translate(x0 + lw + gap + mark + gap, y0, 0.0F);
      var1.pose().scale(ws, ws, 1.0F);
      Draw.text(var1, this.font, right, 0, 0, -1379860);
      var1.pose().popPose();
      Draw.textCentered(var1, this.font, "v" + ApexMenu.VERSION, var6, this.py + 40, -10720670);
      int gearX = this.px + 30;
      int gearY = this.py + 70 + 22 + 7 + 11;
      var1.fill(gearX - 3, gearY - 1, gearX + 3, gearY + 1, -16052467);
      var1.fill(gearX - 1, gearY - 3, gearX + 1, gearY + 3, -16052467);
      var1.fill(gearX - 4, gearY + 2, gearX - 2, gearY + 4, -16052467);
      var1.fill(gearX + 2, gearY + 2, gearX + 4, gearY + 4, -16052467);
      var1.fill(gearX - 4, gearY - 4, gearX - 2, gearY - 2, -16052467);
      var1.fill(gearX + 2, gearY - 4, gearX + 4, gearY - 2, -16052467);
      Minecraft var7 = Minecraft.getInstance();
      String var8 = "Apex Client v" + ApexMenu.VERSION + "  |  "
         + (var7.level == null ? "Main Menu" : (var7.hasSingleplayerServer() ? "Connected to Singleplayer World" : "Connected to Server"));
      Draw.textCentered(var1, this.font, Draw.truncate(this.font, var8, this.pw - 24), var6, this.py + this.ph - 21, -10720670);
      if (lanStatus != null && System.currentTimeMillis() - lanStatusAt < 8000L) {
         Draw.textCentered(var1, this.font, Draw.truncate(this.font, lanStatus, this.pw - 24), var6, this.py + this.ph - 30,
                 lanStatus.startsWith("LAN world") || lanStatus.startsWith("LAN sharing") ? -11214726 : -4173750);
      }
      var1.pose().popPose();
   }

   @Override
   public boolean isPauseScreen() {
      return true;
   }

   private static String lanStatus;
   private static long lanStatusAt;

   private static void openToLan(Minecraft var0) {
      try {
         IntegratedServer var1 = var0.getSingleplayerServer();
         if (var1 == null) {
            lanStatus = "No singleplayer world to share";
         } else if (var1.isPublished()) {
            lanStatus = "Already shared on the LAN";
         } else {
            boolean ok = false;
            int port = 25565;
            for (int i = 0; i < 6 && !ok; i++) {
               port = 25565 + i;
               ok = var1.publishServer(GameType.SURVIVAL, false, port);
            }
            lanStatus = ok ? "LAN world published on port " + port : "Could not publish on ports 25565-25570";
         }
      } catch (Throwable var2) {
         lanStatus = "LAN failed: " + var2.getClass().getSimpleName();
      }
      lanStatusAt = System.currentTimeMillis();
   }
}
