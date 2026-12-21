package com.apex.menu;

import com.apex.menu.ui.ApexButton;
import com.apex.menu.ui.Draw;
import com.apex.menu.ui.Ease;
import com.apex.menu.ui.Sfx;
import com.apex.menu.ui.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import com.apex.menu.ui.Surface;
import com.apex.menu.ui.Surface26;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameType;

public class ApexPauseScreen extends Screen {
   // the capture harness runs the shipped jar with -Dapexmenu.verify=true;
   // no player sets it. The dumps it reads are otherwise debug-only.
   private static final boolean VERIFY = Boolean.getBoolean("apexmenu.verify");
   private long openNanos;
   private boolean closing;
   private long closeNanos;
   private int px;
   private int py;
   private int pw;
   private int ph;
   private int head;

   public ApexPauseScreen() {
      super(Component.literal("APEX CLIENT"));
   }

   @Override
   protected void init() {
      if (Boolean.getBoolean("apexmenu.verify")) {
         // the harness needs one line that a shipped build emits when this screen
         // opens, whatever the config says. It is not tied to DEBUG, and no player
         // sets the property, so a player's log is unchanged.
         System.out.println("[apex-screen] pause screen opened " + this.width + "x" + this.height);
      }
      this.openNanos = System.nanoTime();
      Minecraft var0 = Minecraft.getInstance();
      int var0rows = 2 + (var0.player != null ? 1 : 0) + 1 + (var0.hasSingleplayerServer() ? 1 : 0) + 1;
      this.pw = 300;
      int var0head = 70;
      int var0rowH = 22;
      int var0gap = 7;
      this.ph = var0head + var0rows * var0rowH + (var0rows - 1) * var0gap + 28;
      int var0avail = this.height - 16 - 52; // the hotbar and the hearts row are drawn in the same units

      while (this.ph > var0avail && var0rowH > 15) {
         var0rowH--;
         if (var0gap > 3 && var0rowH % 2 == 0) {
            var0gap--;
         }

         this.ph = var0head + var0rows * var0rowH + (var0rows - 1) * var0gap + 28;
      }

      if (this.ph > var0avail) {
         var0head = Math.max(52, var0head - (this.ph - var0avail));
         this.ph = var0head + var0rows * var0rowH + (var0rows - 1) * var0gap + 28;
      }

      this.head = var0head;
      this.px = (this.width - this.pw) / 2;
      this.py = Math.max(4, (this.height - this.ph) / 2);
      int var1 = this.px + 18;
      int var2 = this.pw - 36;
      int var3 = this.py + var0head;
      int var4 = var0rowH;
      int var5 = var0gap;
      Minecraft var6 = Minecraft.getInstance();
      this.addRenderableWidget(new ApexButton(var1, var3, var2, var4, "BACK TO GAME", ApexButton.Style.NORMAL, () -> {
         var6.gui.setScreen(null);
         var6.mouseHandler.grabMouse();
      }));
      var3 += var4 + var5;
      this.addRenderableWidget(
         new ApexButton(var1, var3, var2, var4, "APEX CLIENT SETTINGS", ApexButton.Style.PRIMARY, () -> var6.gui.setScreen(new ApexScreen()))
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
               () -> var6.gui.setScreen(new AdvancementsScreen(var6.player.connection.getAdvancements()))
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
               () -> var6.gui.setScreen(new StatsScreen(this, var6.player.getStats()))
            )
         );
         var3 += var4 + var5;
      }

      this.addRenderableWidget(
         new ApexButton(var1, var3, var2, var4, "OPTIONS...", ApexButton.Style.NORMAL, () -> var6.gui.setScreen(new OptionsScreen(this, var6.options)))
      );
      var3 += var4 + var5;
      if (var6.hasSingleplayerServer()) {
         this.addRenderableWidget(new ApexButton(var1, var3, var2, var4, "OPEN TO LAN", ApexButton.Style.NORMAL, () -> openToLan(var6)));
         var3 += var4 + var5;
      }

      this.addRenderableWidget(
         new ApexButton(var1, var3, var2, var4, "DISCONNECT / QUIT TO TITLE", ApexButton.Style.DANGER, () -> var6.disconnect(new TitleScreen(), false))
      );

      int var20 = 0;

      for (Object var21 : this.children()) {
         if (var21 instanceof ApexButton) {
            ((ApexButton)var21).setRevealDelay(var20++ * 30);
         }
      }

      Sfx.open();
      if (ApexMenu.DEBUG || VERIFY) System.out.println("[apex-layout] pause screen " + this.width + "x" + this.height + " panel " + this.px + "," + this.py + " " + this.pw + "x" + this.ph + " buttons=" + this.children().size());
      for (Object apexChild : this.children()) {
         if (apexChild instanceof ApexButton) {
            ApexButton apexB = (ApexButton) apexChild;
            if (ApexMenu.DEBUG || VERIFY) System.out.println("[apex-button] " + apexB.getMessage().getString() + " " + apexB.getX() + "," + apexB.getY() + " " + apexB.getWidth() + "x" + apexB.getHeight());
         }
      }
   }

   // Every button on this screen is a real widget, but a click that reaches the
   // screen is dispatched here as well: it is tested against the same rectangle
   // the button is drawn at, it is logged with the coordinates that produced it,
   // and it is the reason a press can never be swallowed silently.
   @Override
   public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent apexClick, boolean apexDoubled) {
      double mx = apexClick.x();
      double my = apexClick.y();
      // Only the real left button acts here. This handler used to ignore the
      // button entirely, so a right-click on DISCONNECT quit the world.
      if (!apexClick.isLeftMouse()) {
         return super.mouseClicked(apexClick, apexDoubled);
      }
      String hit = "none";
      for (Object child : this.children()) {
         if (child instanceof ApexButton) {
            ApexButton b = (ApexButton) child;
            if (mx >= b.getX() && mx < b.getX() + b.getWidth() && my >= b.getY() && my < b.getY() + b.getHeight()) {
               hit = b.getMessage().getString();
               System.out.println("[apex-click] x=" + (int) mx + " y=" + (int) my + " -> " + hit
                  + " rect=" + b.getX() + "," + b.getY() + "," + b.getWidth() + "x" + b.getHeight());
               b.onClick(apexClick, apexDoubled);
               return true;
            }
         }
      }
      System.out.println("[apex-click] x=" + (int) mx + " y=" + (int) my + " -> " + hit + " (screen " + this.width + "x" + this.height + ")");
      return super.mouseClicked(apexClick, apexDoubled);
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
   public void extractBackground(GuiGraphicsExtractor ext) {
      Surface var1 = new Surface26(ext);
      // The pause screen is solid: the world behind it is dimmed by vanilla and
      // then the panel covers the whole card, so nothing of the sky, the grass
      // or the footer line reads through the menu. Same geometry and the same
      // opening scale as the panel itself, so the fill moves with it.
      float var2 = Ease.outCubic(Math.min(1.0F, (float)(System.nanoTime() - this.openNanos) / 1.8E8F));
      if (this.closing) {
         var2 = 1.0F - Ease.clamp((float)(System.nanoTime() - this.closeNanos) / 1.6E8F, 0.0F, 1.0F);
      }
      float var3 = this.px + this.pw / 2.0F;
      float var4 = this.py + this.ph / 2.0F;
      var1.pose().pushMatrix();
      float var5 = 0.94F + 0.06F * var2;
      var1.pose().translate(var3, var4);
      var1.pose().scale(var5, var5);
      var1.pose().translate(-var3, -var4);
      int x1 = this.px;
      int y1 = this.py;
      int x2 = this.px + this.pw;
      int y2 = this.py + this.ph;
      // a full-screen dim of its own, so the world cannot be as bright as gameplay
      var1.fill(0, 0, this.width, this.height, 0xB4000000);
      int top = Theme.withAlpha(Theme.PANEL_TOP, 1.0F) | 0xFF000000;
      int bot = Theme.withAlpha(Theme.PANEL_BOTTOM, 1.0F) | 0xFF000000;
      var1.fillGradient(x1, y1, x2, y2, top, bot);
      var1.fill(x1, y1, x2, y1 + 1, Theme.BORDER);
      var1.fill(x1, y2 - 1, x2, y2, Theme.BORDER);
      var1.fill(x1, y1, x1 + 1, y2, Theme.BORDER);
      var1.fill(x2 - 1, y1, x2, y2, Theme.BORDER);
      var1.pose().popMatrix();
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor ext) {
      Surface var1 = new Surface26(ext);
      int mouseX = ext.mouseX();
      int mouseY = ext.mouseY();
      float partialTick = ext.partialTicks();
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
      var1.pose().pushMatrix();
      float var5 = 0.94F + 0.06F * var2;
      var1.pose().translate(var3, var4);
      var1.pose().scale(var5, var5);
      var1.pose().translate(-var3, -var4);
      int var6 = this.px + this.pw / 2;
      super.extractRenderState(ext);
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
      var1.pose().pushMatrix();
      var1.pose().translate(x0, y0);
      var1.pose().scale(ws, ws);
      Draw.text(var1, this.font, left, 0, 0, -1379860);
      var1.pose().popMatrix();
      Draw.triangle(var1, x0 + lw + gap + mark / 2, y0 + 2, mark, -11214726);
      var1.pose().pushMatrix();
      var1.pose().translate(x0 + lw + gap + mark + gap, y0);
      var1.pose().scale(ws, ws);
      Draw.text(var1, this.font, right, 0, 0, -1379860);
      var1.pose().popMatrix();
      Draw.textCentered(var1, this.font, "v" + ApexMenu.VERSION, var6, this.py + 40, -13721408);
      Minecraft var7 = Minecraft.getInstance();
      String var8 = "Apex Client v" + ApexMenu.VERSION + "  |  "
         + (var7.level == null ? "Main Menu" : (var7.hasSingleplayerServer() ? "Connected to Singleplayer World" : "Connected to Server"));
      Draw.textCentered(var1, this.font, Draw.truncate(this.font, var8, this.pw - 24), var6, this.py + this.ph - 16, -13721408);
      if (lanStatus != null && System.currentTimeMillis() - lanStatusAt < 8000L) {
         Draw.textCentered(var1, this.font, Draw.truncate(this.font, lanStatus, this.pw - 24), var6, this.py + this.ph - 30,
                 lanStatus.startsWith("LAN world") || lanStatus.startsWith("LAN sharing") ? -11214726 : -4173750);
      }
      var1.pose().popMatrix();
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
               ok = var1.publishServer(net.minecraft.server.MinecraftServer.MultiplayerScope.LAN, false, port);
            }
            lanStatus = ok ? "LAN world published on port " + port : "Could not publish on ports 25565-25570";
         }
      } catch (Throwable var2) {
         lanStatus = "LAN failed: " + var2.getClass().getSimpleName();
      }
      lanStatusAt = System.currentTimeMillis();
   }
}
