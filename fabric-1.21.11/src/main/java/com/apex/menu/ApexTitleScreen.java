package com.apex.menu;

import com.apex.menu.ui.Draw;
import com.apex.menu.ui.Theme;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;

/**
 * The client's own title screen.
 *
 * The layout is measured off his reference image and kept in fractions of the
 * window, so it holds its proportions at any resolution and at either GUI scale
 * instead of being a picture of a menu. Everything that changes - the version,
 * the mods count, the loader, the player name and state, the performance line -
 * is read at draw time. The background is drawn here too, never baked.
 */
public class ApexTitleScreen extends Screen {
   // measured off the reference (1344x756) and expressed as fractions so the
   // whole block scales with the window: block width .320 of the width, first
   // row top .4206 of the height, row height .0639, gap .0119, block bottom .864
   private static final float BLOCK_W = 0.3400F;
   private static final float FIRST_Y = 0.3150F;
   private static final float ROW_H = 0.0720F;
   private static final float GAP = 0.0110F;
   private static final float HALF_GAP = 0.0052F;      // 7px at the reference width
   private static final float PLATE_W = 0.1900F;
   private static final float PLATE_H = 0.0730F;
   private static final float CARD_W = 0.1410F;
   private static final float CARD_H = 0.0580F;
   // the plate used to be drawn at -4, hanging off the top edge with no top border.
   // It sits on the screen now: a plate with three sides reads as a clipped one.
   private static final int PLATE_Y = 6;

   // sampled out of the reference: plain row, highlighted row and its green rim,
   // the card, the performance pill and the text
   private static final int ROW_FILL = 0xFF292A2F;
   private static final int ROW_FILL_HOVER = 0xFF33343C;
   private static final int ROW_BORDER = 0xFF44444E;
   private static final int ROW_HI_FILL = 0xFF2A3338;
   private static final int GREEN = 0xFF52966F;
   private static final int GREEN_BRIGHT = 0xFF7FE0A6;
   private static final int CARD = 0xFF1D1D25;
   private static final int PILL = 0xFF232228;
   private static final int TEXT = 0xFFE8E8EE;
   private static final int TEXT_DIM = 0xFF9A9AA5;

   private static final String[] LABELS = {
      "SINGLEPLAYER", "MULTIPLAYER", "APEX SERVERS & REALMS",
      "MOD LIBRARY & MANAGER", "APEX CLIENT SETTINGS", "OPTIONS", "QUIT GAME"
   };
   private static final int[] ICONS = { 0, 1, 2, 3, 4, 5, 6 };

   private final List<int[]> boxes = new ArrayList<int[]>();
   private int hovered = -1;


   // ---- verify-only render counter ----------------------------------------
   // A grab used to live here. It wrote a 1440x900 PNG that was one colour - pure
   // black - and logged "[apex-shot] ... guiScale=2 window=1440x900" as if it had
   // worked. Measured against the same moment: the outside frame was the screen and
   // the in-game grab was black, so the comment that sent us inside the game had it
   // backwards. The harness takes the frame off the display now; this keeps only the
   // frame counter, which is how a frame gets tied to a build.
   private static final boolean VERIFY = Boolean.getBoolean("apexmenu.verify");
   private int framesDrawn;

   public ApexTitleScreen() {
      super(Component.literal("APEX CLIENT"));
   }

   @Override
   protected void init() {
      this.boxes.clear();
      int w = this.width;
      int h = this.height;
      // seven rows, each the full width of the block: the two half-width cards forced
      // their labels down to an ellipsis, and a menu row that ends in "..." reads as
      // broken. A full-width row holds its whole name at the size the label deserves.
      int blockW = Math.round(w * BLOCK_W);
      int x = (w - blockW) / 2;
      int y = Math.round(h * FIRST_Y);
      int rowH = Math.round(h * ROW_H);
      int gap = Math.round(h * GAP);
      for (int i = 0; i < LABELS.length; i++) {
         this.boxes.add(new int[] { x, y + i * (rowH + gap), blockW, rowH });
      }
      if (Boolean.getBoolean("apexmenu.verify")) {
         System.out.println("[apex-screen] title screen opened " + w + "x" + h + " rows=" + this.boxes.size()
            + " class=" + this.getClass().getName());
      }
   }

   // ---------------------------------------------------------------- values
   private String version() {
      return ApexMenu.VERSION;
   }

   private int modsCount() {
      try {
         return ModsFolder.scan().size();
      } catch (Throwable t) {
         return 0;
      }
   }

   private String loaderName() {
      return "Fabric 1.21.11";
   }

   private String playerName() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.getUser() == null) return "Player";
      String n = mc.getUser().getName();
      return n == null || n.isEmpty() ? "Player" : n;
   }

   private boolean online() {
      // this version's User has no type accessor; a session that is signed in
      // has a non-empty access token, and an offline one does not
      Minecraft mc = Minecraft.getInstance();
      if (mc.getUser() == null) return false;
      String token = mc.getUser().getAccessToken();
      return token != null && !token.isEmpty() && !"0".equals(token);
   }

   private String shadersLine() {
      String shaders = "None";      try {
         Class.forName("net.irisshaders.iris.Iris");
         shaders = "Iris";
      } catch (Throwable ignored) {
      }
      boolean boost = ApexMenu.config == null || ApexMenu.config.bool("perf.boost", true);
      // assembled from parts that are looked up one by one: the whole line carries a
      // value that changes (ON/OFF, the shader name), so a lookup on the whole thing
      // could only ever miss and leave the line English
      return com.apex.menu.ui.Strings.tr("Performance Boost: ") + com.apex.menu.ui.Strings.tr(boost ? "ON" : "OFF")
            + " | " + com.apex.menu.ui.Strings.tr("Loaded Shaders: ")
            // the shader loader is a name: Iris, OptiFine, none of them are ours to translate
            + ("None".equals(shaders) ? com.apex.menu.ui.Strings.tr(shaders) : shaders);
   }

   // ---------------------------------------------------------------- drawing
   // this screen paints its own backdrop; the vanilla one (the panorama) is not
   // wanted here - and drawing mine first and letting the parent paint after it
   // put the panorama straight over the menu, which is exactly what the first
   // captured frame showed
   @Override
   public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
   }

   @Override
   public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
      // a grab made inside render() catches the PREVIOUS frame, because this
      // frame's drawing is still batched: the first attempt captured the vanilla
      // panorama, and after the order fix it captured a frame that had nothing on
      // it. So the grab happens at the top of a later frame, when the frame that
      // holds the menu has been presented.
      super.render(g, mouseX, mouseY, partial);
      // the pause screen draws its panel in a new stratum in this version; doing
      // the same here is the difference between a frame that reaches the target
      // and one that never leaves the batch
      g.nextStratum();
      int w = this.width;
      int h = this.height;
      // the backdrop: sky above, ground below, drawn as bands so it stays crisp
      // at any window size instead of being a stretched screenshot
      // dark glass, the same scene the launcher and the HUD sit on: near-black with a
      // pool of light behind the block so the cards read as glass and not as paint
      g.fill(0, 0, w, h, 0xFF08090D);
      g.fillGradient(0, 0, w, h, 0xFF141826, 0xFF05060A);
      int bw0 = Math.round(w * BLOCK_W);
      int bx0 = (w - bw0) / 2;
      int by0 = Math.round(h * FIRST_Y) - 18;
      int bh0 = Math.round(h * (7 * ROW_H + 6 * GAP)) + 40;
      Draw.roundedRect(g, bx0 - 22, by0, bw0 + 44, bh0, 18, 0x12FFFFFF);
      Draw.roundedBorder(g, bx0 - 22, by0, bw0 + 44, bh0, 18, 0x16FFFFFF);

      this.plate(g, w, h);
      this.card(g, w, h, mouseX, mouseY);
      this.footer(g, w, h);

      // a frame has no pointer in it, so the verify run holds the first row focused:
      // the hover state has to be in the picture, not described in a report
      this.hovered = VERIFY ? 0 : this.hit(mouseX, mouseY);
      for (int i = 0; i < this.boxes.size() && i < LABELS.length; i++) {
         this.row(g, i, i == 0);
      }
      this.logFrame();
   }

   // One line that decides the next move: if this climbs, render() runs on the
   // presented frame and the drawing is what is lost; if it does not, the screen
   // is not being rendered at all and the mixin is the suspect.
   private void logFrame() {
      if (!VERIFY) return;
      this.framesDrawn++;
      // The capture job has no window to photograph: under Xvfb the client's window is
      // not in the X tree and a display grab comes back black, so the frame is read out
      // of the framebuffer here, once the menu has finished fading in.
      if (this.framesDrawn == 200) {
         writeFrameTo("apex-title.png");
      }
      // the harness can ask for the ESC screen instead of the title screen, so the pause
      // screen is photographed the same way: no window, no key, straight from the frame
      if (this.framesDrawn == 40 && "pause".equals(System.getProperty("apexmenu.screen"))) {
         net.minecraft.client.Minecraft.getInstance().setScreen(new ApexPauseScreen());
      }
      // and the mods panel, which is a window of its own: photographed the same way, so
      // its frame does not depend on a click that a headless run cannot make
      if (this.framesDrawn == 40 && "mods".equals(System.getProperty("apexmenu.screen"))) {
         net.minecraft.client.Minecraft.getInstance().setScreen(new ModsScreen());
      }
      // the start-up screen, once, the first time the client reaches a menu. Not under
      // the capture harness: it replaces this screen at frame 2, so the harness would
      // never reach the frame where it asks for the screen it wants to photograph -
      // which is exactly how the mods, settings and loading shots all came back as the
      // loading screen. The harness asks for the start-up screen by name instead.
      if (!VERIFY && ApexMenu.PREPARE_PENDING && this.framesDrawn == 2) {
         ApexMenu.PREPARE_PENDING = false;
         net.minecraft.client.Minecraft.getInstance().setScreen(PreparingScreen.startup());
      }
      if (this.framesDrawn == 40 && "loading".equals(System.getProperty("apexmenu.screen"))) {
         net.minecraft.client.Minecraft.getInstance().setScreen(PreparingScreen.startup());
      }
      if (this.framesDrawn == 40 && "settings".equals(System.getProperty("apexmenu.screen"))) {
         net.minecraft.client.Minecraft.getInstance().setScreen(new SettingsScreen());
      }
      if (this.framesDrawn == 1 || this.framesDrawn % 60 == 0) {
         System.out.println("[apex-render] frame " + this.framesDrawn + " screen=" + this.getClass().getSimpleName()
            + " size=" + this.width + "x" + this.height);
      }
   }

   /**
    * Write the frame the client is drawing straight out of the framebuffer. No window
    * manager, no screenshot key, no display server involved - the pixels are read where
    * they are rendered and saved as a PNG next to the game.
    */
   static void writeFrameTo(String fileName) {
      try {
         Minecraft mc = Minecraft.getInstance();
         int w = mc.getWindow().getWidth();
         int h = mc.getWindow().getHeight();
         java.nio.ByteBuffer buf = org.lwjgl.BufferUtils.createByteBuffer(w * h * 4);
         org.lwjgl.opengl.GL11.glPixelStorei(org.lwjgl.opengl.GL11.GL_PACK_ALIGNMENT, 1);
         org.lwjgl.opengl.GL11.glReadPixels(0, 0, w, h,
            org.lwjgl.opengl.GL11.GL_RGBA, org.lwjgl.opengl.GL11.GL_UNSIGNED_BYTE, buf);
         java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(w, h,
            java.awt.image.BufferedImage.TYPE_INT_ARGB);
         for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
               int i = ((h - 1 - y) * w + x) * 4;      // GL reads bottom-up
               int r = buf.get(i) & 0xFF;
               int gg = buf.get(i + 1) & 0xFF;
               int b = buf.get(i + 2) & 0xFF;
               int a = buf.get(i + 3) & 0xFF;
               img.setRGB(x, y, (a << 24) | (r << 16) | (gg << 8) | b);
            }
         }
         // an absolute path, and the path is printed: a frame that is not where the
         // harness looks must say so in the log rather than fail as a blank image
         java.io.File out = new java.io.File(mc.gameDirectory, fileName).getAbsoluteFile();
         System.out.println("[apex-shot] writing " + out.getAbsolutePath() + " from " + mc.gameDirectory.getAbsolutePath());
         javax.imageio.ImageIO.write(img, "png", out);
         System.out.println("[apex-shot] wrote " + out.getAbsolutePath() + " " + w + "x" + h);
      } catch (Throwable t) {
         System.out.println("[apex-shot] could not read the framebuffer: " + t.getClass().getName() + ": " + t.getMessage());
      }
   }

   private void plate(GuiGraphics g, int w, int h) {
      int pw = Math.round(w * 0.2700F);
      int ph = Math.round(h * 0.0960F);
      int px = (w - pw) / 2;
      Draw.roundedRect(g, px, PLATE_Y, pw, ph, 8, 0xE612151E);
      Draw.roundedBorder(g, px, PLATE_Y, pw, ph, 8, ROW_BORDER);
      int ms = Math.round(ph * 0.54F);
      int mx = px + 16;
      int my = PLATE_Y + (ph - ms) / 2;
      this.mark(g, mx, my, ms);
      int tx = mx + ms + 14;
      int centre = (PLATE_Y + ph / 2) / 2;
      g.pose().pushMatrix();
      g.pose().scale(2.0F, 2.0F);
      Draw.textRaw(g, this.font, "APEX CLIENT", tx / 2, centre - 5, TEXT);
      g.pose().popMatrix();
      String v = "v" + this.version();
      Draw.textRaw(g, this.font, v, px + pw - this.font.width(v) - 14, PLATE_Y + ph / 2 - 4, GREEN_BRIGHT);
   }

   // the mark, drawn as a shape: the A silhouette with the slanted crossbar, in the
   // same cyan-to-magenta the launcher uses. No bitmap, so it stays sharp at any size.
   private void mark(GuiGraphics g, int x, int y, int size) {
      int hh = size;
      int ww = size;
      int thick = Math.max(2, Math.round(size * 0.17F));
      for (int i = 0; i < hh; i++) {
         float t = i / (float) (hh - 1);
         int color = blend(0xFF7FE3FF, 0xFFE07FE0, t);
         int half = Math.round(ww * 0.10F + t * ww * 0.34F);
         int l = x + ww / 2 - half;
         int r = x + ww / 2 + half;
         g.fill(l, y + i, l + thick, y + i + 1, color);
         g.fill(r - thick, y + i, r, y + i + 1, color);
      }
      int barY = y + Math.round(hh * 0.64F);
      int barH = Math.max(2, Math.round(size * 0.12F));
      g.fill(x + 1, barY, x + ww - 1, barY + barH, 0xFFC08BF0);
   }

   private static int blend(int a, int b, float t) {
      int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
      int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
      int rr = Math.round(ar + (br - ar) * t);
      int gg = Math.round(ag + (bg - ag) * t);
      int bbb = Math.round(ab + (bb - ab) * t);
      return 0xFF000000 | (rr << 16) | (gg << 8) | bbb;
   }

   private void card(GuiGraphics g, int w, int h, int mouseX, int mouseY) {
      int cw = Math.round(w * CARD_W);
      // same reason as the plate: two lines of the Arabic face do not fit a height that
      // was measured for two lines of Latin, and the status line landed on the border
      int ch = Math.max(Math.round(h * CARD_H), this.font.lineHeight * 2 + 12);
      int cx = Math.round(w * 0.989F) - cw;
      int cy = Math.round(h * 0.024F);
      Draw.roundedRect(g, cx, cy, cw, ch, 4, CARD);
      Draw.roundedBorder(g, cx, cy, cw, ch, 4, ROW_BORDER);
      // the avatar slot: a plain green square with nothing in it read as a dead box, so
      // it carries the account's first letter. An offline account has no skin head to
      // draw, and a monogram says which account this is at a glance.
      int box = ch - 8;
      Draw.roundedRect(g, cx + 4, cy + 4, box, box, 3, 0xFF3B6E3F);
      String initial = this.playerName().isEmpty() ? "?" : this.playerName().substring(0, 1).toUpperCase();
      Draw.textRaw(g, this.font, initial, cx + 4 + (box - this.font.width(initial)) / 2,
         cy + 4 + (box - this.font.lineHeight) / 2, 0xFFEFFBF3);
      // the player's own name is not ours to translate, and a name is never a missing string
      Draw.textRaw(g, this.font, Draw.truncate(this.font, this.playerName(), cw - 60), cx + ch, cy + 5, TEXT);
      Draw.text(g, this.font, this.online() ? "Online" : "Offline", cx + ch, cy + 5 + this.font.lineHeight, this.online() ? GREEN_BRIGHT : TEXT_DIM);
   }

   private void footer(GuiGraphics g, int w, int h) {
      // a player name and a version are not ours to translate; the words around them are
      String left = com.apex.menu.ui.Strings.tr("Minecraft " + ApexMenu.MC)
            + " / " + com.apex.menu.ui.Strings.tr("Apex Client v" + this.version())
            + " / " + com.apex.menu.ui.Strings.tr("Not affiliated with Mojang Studios");
      Draw.textRaw(g, this.font, left, 18, h - this.font.lineHeight - 14, TEXT);
      String right = this.shadersLine();
      int tw = Draw.measureRaw(this.font, right);
      int pad = 6;
      int pillW = tw + pad * 2;
      int pillH = this.font.lineHeight + 6;
      int pillX = w - pillW - 18;
      int pillY = h - pillH - 12;
      Draw.roundedRect(g, pillX, pillY, pillW, pillH, 4, PILL);
      Draw.roundedBorder(g, pillX, pillY, pillW, pillH, 4, ROW_BORDER);
      Draw.textRaw(g, this.font, right, pillX + pad, pillY + 3, TEXT);
   }

   private void row(GuiGraphics g, int index, boolean primary) {
      int[] b = this.boxes.get(index);
      boolean hot = index == this.hovered;
      int lift = hot ? 1 : 0;
      int x = b[0];
      int y = b[1] - lift;
      int rw = b[2];
      int rh = b[3];
      if (hot) {
         // the halo is what makes the row feel alive under the pointer: a hairline
         // border alone is a strip of colour, not a card
         for (int i = 5; i >= 1; i--) {
            Draw.roundedRect(g, x - i, y - i, rw + i * 2, rh + i * 2, 7 + i, ((6 + i * 3) << 24) | 0x7FE0A6);
         }
      }
      Draw.roundedRect(g, x, y, rw, rh, 7, primary ? ROW_HI_FILL : (hot ? ROW_FILL_HOVER : ROW_FILL));
      Draw.roundedBorder(g, x, y, rw, rh, 7, primary || hot ? GREEN : ROW_BORDER);
      if (primary || hot) {
         Draw.roundedRect(g, x + 2, y + 6, 3, rh - 12, 1, GREEN_BRIGHT);
      }
      // the label is drawn larger than the vanilla face, but it has to fit: the width
      // left over after the icon decides the cut, and a cut label ends in "..." rather
      // than running into the next card
      float sc = 1.6F;
      // every label is its whole name; the clearance to the icon is part of the room
      String label = LABELS[index];
      int cx = x + rw / 2;
      int cy = y + Math.round((rh - this.font.lineHeight * sc) / 2.0F);
      g.pose().pushMatrix();
      g.pose().scale(sc, sc);
      Draw.textCentered(g, this.font, label, Math.round(cx / sc), Math.round(cy / sc), primary || hot ? GREEN_BRIGHT : TEXT);
      g.pose().popMatrix();
      g.pose().pushMatrix();
      g.pose().scale(sc, sc);
      this.icon(g, ICONS[index], Math.round((x + rw - 40) / sc), Math.round((y + rh / 2 - 5) / sc),
         primary || hot ? GREEN_BRIGHT : TEXT_DIM);
      g.pose().popMatrix();
   }

   // small glyphs, drawn so the rows read as the reference without shipping art
   private void icon(GuiGraphics g, int kind, int x, int y, int color) {
      switch (kind) {
         case 0: // cube
            g.fill(x, y + 2, x + 10, y + 10, color);
            g.fill(x + 2, y, x + 8, y + 2, color);
            break;
         case 1: // globe
            g.fill(x + 2, y, x + 8, y + 10, color);
            g.fill(x, y + 3, x + 10, y + 7, color);
            break;
         case 2: // server rack
            g.fill(x, y, x + 10, y + 3, color);
            g.fill(x, y + 5, x + 10, y + 8, color);
            break;
         case 3: // puzzle piece
            g.fill(x, y + 2, x + 10, y + 10, color);
            g.fill(x + 3, y, x + 7, y + 2, color);
            break;
         case 4: // gear
            g.fill(x + 3, y + 3, x + 7, y + 7, color);
            g.fill(x + 1, y + 1, x + 9, y + 3, color);
            g.fill(x + 1, y + 7, x + 9, y + 9, color);
            break;
         case 5: // sliders
            g.fill(x, y + 1, x + 10, y + 3, color);
            g.fill(x, y + 7, x + 10, y + 9, color);
            break;
         default: // door
            g.fill(x + 2, y, x + 8, y + 10, color);
            break;
      }
   }

   // ---------------------------------------------------------------- input
   private int hit(double mx, double my) {
      for (int i = 0; i < this.boxes.size(); i++) {
         int[] b = this.boxes.get(i);
         if (mx >= b[0] && mx <= b[0] + b[2] && my >= b[1] && my <= b[1] + b[3]) return i;
      }
      return -1;
   }

   @Override
   public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubled) {
      double mx = event.x();
      double my = event.y();
      int i = this.hit(mx, my);
      if (i < 0 || event.button() != 0) return super.mouseClicked(event, doubled);
      Minecraft mc = Minecraft.getInstance();
      switch (i) {
         case 0: mc.setScreen(new SelectWorldScreen(this)); break;
         case 1: mc.setScreen(new JoinMultiplayerScreen(this)); break;
         case 2: mc.setScreen(new ApexServersScreen(this)); break;
         case 3: mc.setScreen(new ApexDownloadScreen(this)); break;
         case 4: mc.setScreen(new ApexScreen()); break;
         case 5: mc.setScreen(new OptionsScreen(this, mc.options)); break;
         default: mc.stop(); break;
      }
      return true;
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
