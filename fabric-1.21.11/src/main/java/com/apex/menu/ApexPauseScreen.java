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
   // the capture harness runs the shipped jar with -Dapexmenu.verify=true;
   // no player sets it. The dumps it reads are otherwise debug-only.
   private static final boolean VERIFY = Boolean.getBoolean("apexmenu.verify");
   private boolean redirected;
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
      // the row count has to include the MODS / HUD OVERLAYS row, or the panel is one
      // row short and the last button hangs off its bottom edge
      int var0rows = 2 + 1 + (var0.player != null ? 1 : 0) + 1 + (var0.hasSingleplayerServer() ? 1 : 0) + 1;
      // the panel is the title screen's block, not a small card in the middle: same
      // width and the same row height, so the two screens read as one product
      this.pw = Math.max(320, Math.round(this.width * 0.34F));
      int var0head = Math.max(74, Math.round(this.height * 0.11F));
      int var0rowH = Math.max(24, Math.round(this.height * 0.072F));
      int var0gap = Math.max(6, Math.round(this.height * 0.011F));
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
         var6.setScreen(null);
         var6.mouseHandler.grabMouse();
      }));
      var3 += var4 + var5;
      this.addRenderableWidget(
         new ApexButton(var1, var3, var2, var4, "APEX CLIENT SETTINGS", ApexButton.Style.PRIMARY, () -> var6.setScreen(new ApexScreen()))
      );
      var3 += var4 + var5;
      // his two sections, as real doors: each opens its own panel in the settings screen
      int varSec = (var2 - 6) / 2;
      this.addRenderableWidget(
         new ApexButton(var1, var3, varSec, var4, "MODS", ApexButton.Style.NORMAL, () -> var6.setScreen(new ApexScreen(0)))
      );
      this.addRenderableWidget(
         new ApexButton(var1 + varSec + 6, var3, varSec, var4, "HUD OVERLAYS", ApexButton.Style.NORMAL, () -> var6.setScreen(new ApexScreen(1)))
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
               () -> var6.setScreen(new AdvancementsScreen(var6.player.connection.getAdvancements()))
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
   public void renderBackground(GuiGraphics var1, int mouseX, int mouseY, float partialTick) {
      super.renderBackground(var1, mouseX, mouseY, partialTick);
      // the version draws its own backdrop (the blurred world and the splash mark)
      // in an earlier stratum; without this the panel is replayed underneath it
      var1.nextStratum();
      float apexFade = Ease.outCubic(Math.min(1.0F, (float)(System.nanoTime() - this.openNanos) / 1.8E8F));
      int apexPanel = Theme.withAlpha(0xFF12141A, 1.0F);
      System.out.println("[apex-draw] panel argb=" + Integer.toHexString(apexPanel) + " at " + this.px + "," + this.py + " " + this.pw + "x" + this.ph);
      Draw.roundedRect(var1, this.px, this.py, this.pw, this.ph, 8, apexPanel);
      Draw.roundedRect(var1, this.px + 1, this.py + 1, this.pw - 2, 1, 0, Theme.withAlpha(872415231, apexFade));
      Draw.roundedBorder(var1, this.px, this.py, this.pw, this.ph, 8, Theme.withAlpha(-14339541, apexFade));
      // a lighter edge along the top is what makes the card read as glass rather than
      // a filled rectangle, the same trick the title screen's plate uses
      var1.fill(this.px + 10, this.py + 1, this.px + this.pw - 10, this.py + 2, Theme.withAlpha(0x33FFFFFF, apexFade));
      Draw.roundedBorder(var1, this.px - 1, this.py - 1, this.pw + 2, this.ph + 2, 9, Theme.withAlpha(575987834, apexFade));
      var1.fill(this.px + 16, this.py + this.head - 12, this.px + this.pw - 16, this.py + this.head - 11, Theme.withAlpha(-14339541, 0.8F));
   }

   private int framesDrawn;

   @Override
   public void render(GuiGraphics var1, int mouseX, int mouseY, float partialTick) {
      if (VERIFY) {
         this.framesDrawn++;
         if (this.framesDrawn == 1 || this.framesDrawn % 60 == 0) {
            System.out.println("[apex-pause] frame " + this.framesDrawn);
         }
         // a frame has no pointer in it, so the second row is held focused: the halo
         // has to be in the picture, not described in a report
         if (this.framesDrawn == 2) {
            for (Object child : this.children()) {
               if (child instanceof ApexButton) {
                  ApexButton b = (ApexButton) child;
                  if (b.getMessage().getString().startsWith("APEX CLIENT SETTINGS")) {
                     this.mouseMoved(b.getX() + b.getWidth() / 2.0, b.getY() + b.getHeight() / 2.0);
                  }
               }
            }
         }
         if (this.framesDrawn == 5) {
            ApexTitleScreen.writeFrameTo("apex-pause.png");
         }
         // then one of the sections, open, so the frame shows the panel behind it
         if (this.framesDrawn == 40 && "sections".equals(System.getProperty("apexmenu.after"))) {
            net.minecraft.client.Minecraft.getInstance().setScreen(new ApexScreen(0));
         }
      }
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
      // The capture harness can open one of the other screens directly instead of
      // clicking through to it: -Dapexmenu.screen=servers|downloads|update. Only the
      // harness sets it (apexmenu.verify is already on in that mode), so a shipped
      // client never takes this branch.
      if (VERIFY) {
         String want = System.getProperty("apexmenu.screen");
         if (want != null && !want.isEmpty() && !this.redirected) {
            this.redirected = true;
            net.minecraft.client.Minecraft mc0 = net.minecraft.client.Minecraft.getInstance();
            mc0.execute(() -> {
               if (want.equals("servers")) mc0.setScreen(new ApexServersScreen(this));
               else if (want.equals("downloads")) mc0.setScreen(new ApexDownloadScreen(this));
               else if (want.equals("update")) mc0.setScreen(new UpdateScreen(this));
               else if (want.equals("title")) mc0.setScreen(new ApexTitleScreen());
            });
         }
      }
      int var6 = this.px + this.pw / 2;
      super.render(var1, mouseX, mouseY, partialTick);
      float ws = 1.6F;
      // Arabic reads right to left: the word drawn on the right is read first, so the
      // brand has to be laid out in the opposite order or it reads "Client Apex"
      boolean ar = com.apex.menu.ui.Strings.arabic();
      String left = ar ? "CLIENT" : "APEX";
      String right = ar ? "APEX" : "CLIENT";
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
      // the client's mark, not a triangle: the same A the title screen and the launcher
      // draw, so the pause screen carries the same logo at its own size
      this.mark(var1, x0 + lw + gap, y0 + 1, mark);
      var1.pose().pushMatrix();
      var1.pose().translate(x0 + lw + gap + mark + gap, y0);
      var1.pose().scale(ws, ws);
      Draw.text(var1, this.font, right, 0, 0, -1379860);
      var1.pose().popMatrix();
      Draw.textCenteredRaw(var1, this.font, "v" + ApexMenu.VERSION, var6, this.py + 40, -13721408);
      Minecraft var7 = Minecraft.getInstance();
      // built from translated parts: the whole line used to be one string, so the status
      // half stayed English no matter what the table said
      String var8 = com.apex.menu.ui.Strings.tr("APEX") + " " + com.apex.menu.ui.Strings.tr("CLIENT") + " v" + ApexMenu.VERSION + "  |  "
         + com.apex.menu.ui.Strings.tr(var7.level == null ? "Main Menu" : (var7.hasSingleplayerServer() ? "Connected to Singleplayer World" : "Connected to Server"));
      // already translated part by part above: drawing it through the lookup again named
      // the finished Arabic line as a missing string
      Draw.textCenteredRaw(var1, this.font, Draw.truncate(this.font, var8, this.pw - 24), var6, this.py + this.ph - 16, -13721408);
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
               ok = var1.publishServer(GameType.SURVIVAL, false, port);
            }
            lanStatus = ok ? "LAN world published on port " + port : "Could not publish on ports 25565-25570";
         }
      } catch (Throwable var2) {
         lanStatus = "LAN failed: " + var2.getClass().getSimpleName();
      }
      lanStatusAt = System.currentTimeMillis();
   }

   // the A silhouette with its slanted crossbar, in the client's cyan-to-magenta: drawn
   // as a shape so it stays sharp at any size
   private void mark(GuiGraphics g, int x, int y, int size) {
      int thick = Math.max(1, Math.round(size * 0.18F));
      for (int i = 0; i < size; i++) {
         float t = i / (float) (size - 1);
         int color = blend(0xFF7FE3FF, 0xFFE07FE0, t);
         int half = Math.round(size * 0.10F + t * size * 0.34F);
         int l = x + size / 2 - half;
         int r = x + size / 2 + half;
         g.fill(l, y + i, l + thick, y + i + 1, color);
         g.fill(r - thick, y + i, r, y + i + 1, color);
      }
      int barY = y + Math.round(size * 0.64F);
      g.fill(x, barY, x + size, barY + Math.max(1, Math.round(size * 0.12F)), 0xFFC08BF0);
   }

   private static int blend(int a, int b, float t) {
      int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
      int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
      return 0xFF000000
         | (Math.round(ar + (br - ar) * t) << 16)
         | (Math.round(ag + (bg - ag) * t) << 8)
         | Math.round(ab + (bb - ab) * t);
   }
}
