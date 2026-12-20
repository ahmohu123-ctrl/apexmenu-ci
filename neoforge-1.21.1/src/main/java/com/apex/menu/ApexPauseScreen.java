package com.apex.menu;

import com.apex.menu.ui.ApexButton;
import com.apex.menu.ui.Draw;
import com.apex.menu.ui.Ease;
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
      this.pw = 272;
      this.ph = 236;
      this.px = (this.width - this.pw) / 2;
      this.py = (this.height - this.ph) / 2;
      int var1 = this.px + 22;
      int var2 = this.pw - 44;
      int var3 = this.py + 58;
      byte var4 = 20;
      byte var5 = 6;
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
   }

   @Override
   public void renderBackground(GuiGraphics var1, int mouseX, int mouseY, float partialTick) {
      super.renderBackground(var1, mouseX, mouseY, partialTick);
      var1.fill(0, 0, this.width, this.height, -2013265920);
   }

   @Override
   public void render(GuiGraphics var1, int mouseX, int mouseY, float partialTick) {
      float var2 = Ease.outCubic(Math.min(1.0F, (float)(System.nanoTime() - this.openNanos) / 1.8E8F));
      float var3 = this.px + this.pw / 2.0F;
      float var4 = this.py + this.ph / 2.0F;
      var1.pose().pushPose();
      float var5 = 0.94F + 0.06F * var2;
      var1.pose().translate(var3, var4, 0.0F);
      var1.pose().scale(var5, var5, 1.0F);
      var1.pose().translate(-var3, -var4, 0.0F);
      Draw.roundedRect(var1, this.px + 2, this.py + 6, this.pw - 4, this.ph - 2, 10, 1426063360);
      Draw.roundedRect(var1, this.px, this.py, this.pw, this.ph, 8, -16446968);
      Draw.roundedRectGradient(var1, this.px, this.py, this.pw, this.ph, 8, Theme.withAlpha(-301264369, var2), Theme.withAlpha(-234419447, var2));
      Draw.roundedRect(var1, this.px + 1, this.py + 1, this.pw - 2, 1, 0, Theme.withAlpha(872415231, var2));
      Draw.roundedBorder(var1, this.px, this.py, this.pw, this.ph, 8, Theme.withAlpha(-14339541, var2));
      Draw.roundedBorder(var1, this.px - 1, this.py - 1, this.pw + 2, this.ph + 2, 9, Theme.withAlpha(575987834, var2));
      int var6 = this.px + this.pw / 2;
      var1.fill(this.px + 20, this.py + 50, this.px + this.pw - 20, this.py + 51, Theme.withAlpha(-14339541, 0.8F));
      super.render(var1, mouseX, mouseY, partialTick);
      Draw.triangle(var1, var6 - 46, this.py + 16, 16, -11214726);
      var1.pose().pushPose();
      var1.pose().translate(var6 - 26, this.py + 14, 0.0F);
      var1.pose().scale(1.35F, 1.35F, 1.0F);
      Draw.text(var1, this.font, "APEX", 0, 0, -1379860);
      var1.pose().popPose();
      Draw.text(var1, this.font, "CLIENT", var6 - 26 + (int)(this.font.width("APEX") * 1.35F) + 6, this.py + 14, -7891572);
      Draw.textCentered(var1, this.font, "v1.1.0", var6, this.py + 36, -10720670);
      Minecraft var7 = Minecraft.getInstance();
      String var8 = "Apex Client v1.1.0  |  " + (var7.hasSingleplayerServer() ? "Singleplayer" : (var7.level != null ? "Multiplayer" : "Main Menu"));
      Draw.textCentered(var1, this.font, Draw.truncate(this.font, var8, this.pw - 30), var6, this.py + this.ph - 18, -10720670);
      if (lanStatus != null && System.currentTimeMillis() - lanStatusAt < 8000L) {
         Draw.textCentered(var1, this.font, Draw.truncate(this.font, lanStatus, this.pw - 30), var6, this.py + this.ph - 32,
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
