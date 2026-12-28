package com.apex.menu;

import com.apex.menu.ui.Draw;
import com.apex.menu.ui.Ease;
import com.apex.menu.ui.Sfx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;

/**
 * The ESC screen. Laid out from the reference he sent (1334x750), so the card, the rows,
 * the gaps and the type are fractions of the screen rather than pixels measured for one
 * window size, and the whole thing holds its proportions at any resolution and either
 * GUI scale.
 */
public class ApexPauseScreen extends Screen {
   // the harness runs the shipped jar with -Dapexmenu.verify=true; no player sets it
   private static final boolean VERIFY = Boolean.getBoolean("apexmenu.verify");

   // the name on this screen, in one place: the reference carries it in the header and
   // again in the footer, and it is the only place either one is written
   private static final String NAME = "ACLINTE";

   private static final String[] LABELS = {
      "BACK TO GAME", NAME + " SETTINGS", "MODS", "HUD OVERLAYS", "OPTIONS...", "DISCONNECT / QUIT TO TITLE"
   };
   private static final int BACK = 0;
   private static final int SETTINGS = 1;
   private static final int MODS = 2;
   private static final int HUD = 3;
   private static final int OPTIONS = 4;
   private static final int QUIT = 5;

   private static final int ROW_FILL = 0xE6242429;
   private static final int ROW_FILL_HOT = 0xF0333439;
   private static final int ROW_BORDER = 0x22FFFFFF;
   private static final int ROW_BORDER_HOT = 0x55FFFFFF;
   private static final int GREEN_TOP = 0xFF2F7D4F;
   private static final int GREEN_BOTTOM = 0xFF3A9A63;
   private static final int RED_FILL = 0xE67A2B2B;
   private static final int RED_FILL_HOT = 0xF08A3434;
   private static final int TEXT = 0xFFE8E8EE;
   private static final int TEXT_DIM = 0xFFB9B9C4;
   private static final int CYAN = 0xFF7FE3FF;

   private final List<int[]> boxes = new ArrayList<>();
   private int hovered = -1;
   private int framesDrawn;
   private long openNanos;
   private boolean redirected;
   private int px;
   private int py;
   private int pw;
   private int ph;

   // the row that opens the mods panel hands it the instance the game is already in
   public ApexPauseScreen() {
      super(Component.literal(NAME));
   }

   @Override
   protected void init() {
      this.openNanos = System.nanoTime();
      this.boxes.clear();

      this.pw = Math.round(this.width * 0.337F);
      this.ph = Math.round(this.height * 0.596F);
      this.px = (this.width - this.pw) / 2;
      this.py = (this.height - this.ph) / 2;

      int inset = Math.round(this.width * 0.0195F);
      int x = this.px + inset;
      int w = this.pw - inset * 2;
      int rowH = Math.round(this.ph * 0.098F);
      int gap = Math.round(this.ph * 0.045F);
      int y = this.py + Math.round(this.ph * 0.196F);   // under the divider

      this.boxes.add(new int[] { x, y, w, rowH, BACK });
      y += rowH + gap;
      this.boxes.add(new int[] { x, y, w, rowH, SETTINGS });
      y += rowH + gap;
      int half = (w - Math.round(w * 0.035F)) / 2;
      this.boxes.add(new int[] { x, y, half, rowH, MODS });
      this.boxes.add(new int[] { x + w - half, y, half, rowH, HUD });
      y += rowH + gap;
      this.boxes.add(new int[] { x, y, w, rowH, OPTIONS });
      y += rowH + gap;
      this.boxes.add(new int[] { x, y, w, rowH, QUIT });

      if (VERIFY) {
         System.out.println("[apex-screen] pause screen opened " + this.width + "x" + this.height
            + " rows=" + this.boxes.size() + " class=" + this.getClass().getName());
      }
      Sfx.open();
   }

   // ---------------------------------------------------------------- drawing
   @Override
   public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
      // the world behind is blurred and dimmed the way vanilla does it, so the card sits
      // on the game rather than on a flat wash
      if (com.apex.menu.ui.Blur.once()) {
         super.renderBackground(g, mouseX, mouseY, partial);
      }
   }

   @Override
   public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
      if (VERIFY) {
         this.framesDrawn++;
         // a frame has no pointer in it, so the green row is held focused in the
         // captured frame: the hover state has to be in the picture
         if (this.framesDrawn == 2) {
            this.hovered = SETTINGS;
         }
         if (this.framesDrawn == 5) {
            ApexTitleScreen.writeFrameTo("apex-pause.png");
         }
         if (this.framesDrawn == 40 && "sections".equals(System.getProperty("apexmenu.after"))) {
            Minecraft.getInstance().setScreen(new ModsScreen());
         }
      } else {
         this.hovered = this.hit(mouseX, mouseY);
      }

      float open = Ease.outCubic(Math.min(1.0F, (System.nanoTime() - this.openNanos) / 1.8E8F));

      // the card: dark translucent, a faint light border, and a soft light along the top
      Draw.roundedRect(g, this.px, this.py, this.pw, this.ph, 14, 0xE6121218);
      g.fillGradient(this.px + 1, this.py + 1, this.px + this.pw - 1, this.py + Math.round(this.ph * 0.11F),
         0x5ABFD8FF, 0x00BFD8FF);
      g.fill(this.px + 14, this.py, this.px + this.pw - 14, this.py + 1, 0x77DCEBFF);
      Draw.roundedBorder(g, this.px, this.py, this.pw, this.ph, 14, 0x33FFFFFF);

      this.header(g, open);
      this.footer(g);

      for (int[] box : this.boxes) {
         this.row(g, box, open);
      }
   }

   private void header(GuiGraphics g, float open) {
      int cx = this.px + this.pw / 2;
      int nameSize = Math.max(10, Math.round(this.height * 0.032F));
      int y = this.py + Math.round(this.ph * 0.043F);

      // the leading A is the mark, the rest of the name is white: the reference draws
      // the letter itself in the violet-to-cyan gradient rather than a glyph
      int tracking = Math.max(1, nameSize / 8);
      // the mark is the name's first letter, so it is drawn at the cap height of the
      // text beside it and sits on the same baseline, one pixel of tracking apart
      int capHeight = Math.round(nameSize * 0.78F);
      String rest = NAME.substring(1);
      int restW = this.spacedWidth(rest, nameSize, tracking);
      int markW = Math.round(capHeight * 0.86F);
      int total = markW + 1 + restW;
      int x = cx - total / 2;
      int baseline = y + nameSize - capHeight;
      this.mark(g, x, baseline, capHeight);
      this.spaced(g, rest, x + markW + 1, y, nameSize, tracking, TEXT);

      // the version under it, in light cyan
      int vSize = Math.max(7, Math.round(this.height * 0.015F));
      String version = "v" + ApexMenu.VERSION;
      this.spaced(g, version, cx - this.spacedWidth(version, vSize, 1) / 2,
         y + capHeight + Math.round(this.ph * 0.026F), vSize, 1, CYAN);

      // the divider, fading out at both ends
      int dy = this.py + Math.round(this.ph * 0.163F);
      int dx = this.px + Math.round(this.pw * 0.06F);
      int dw = this.pw - Math.round(this.pw * 0.12F);
      g.fillGradient(dx, dy, dx + dw / 2, dy + 1, 0x00FFFFFF, 0x44FFFFFF);
      g.fillGradient(dx + dw / 2, dy, dx + dw, dy + 1, 0x44FFFFFF, 0x00FFFFFF);
   }

   private void footer(GuiGraphics g) {
      int cx = this.px + this.pw / 2;
      int size = Math.max(7, Math.round(this.height * 0.015F));
      int y = this.py + this.ph - Math.round(this.ph * 0.062F);
      String left = NAME + " v" + ApexMenu.VERSION;
      String right = "Main Menu";
      int lw = this.spacedWidth(left, size, 1);
      int rw = this.spacedWidth(right, size, 1);
      int gap = Math.max(6, Math.round(this.pw * 0.02F));
      int total = lw + gap + 2 + gap + rw;
      int x = cx - total / 2;
      this.spaced(g, left, x, y, size, 1, CYAN);
      int sepX = x + lw + gap;
      g.fill(sepX, y - 1, sepX + 1, y + size + 1, 0x66FFFFFF);
      this.spaced(g, right, sepX + 2 + gap, y, size, 1, CYAN);
   }

   private void row(GuiGraphics g, int[] box, float open) {
      int index = box[4];
      int x = box[0];
      int y = box[1];
      int w = box[2];
      int h = box[3];
      boolean hot = index == this.hovered;

      // the rows arrive one after another: each has its own delay off the card's opening
      float reveal = Ease.outCubic(Math.min(1.0F, Math.max(0.0F,
         (open - index * 0.08F) / 0.6F)));
      if (reveal <= 0.01F) {
         return;
      }
      int lift = Math.round((1.0F - reveal) * 8.0F);
      y += lift;

      int fill;
      int border;
      int label;
      switch (index) {
         case SETTINGS -> {
            fill = GREEN_TOP;
            border = 0x664FC98A;
            label = 0xFFFFFFFF;
         }
         case QUIT -> {
            fill = hot ? RED_FILL_HOT : RED_FILL;
            border = 0x55E07070;
            label = TEXT;
         }
         default -> {
            fill = hot ? ROW_FILL_HOT : ROW_FILL;
            border = hot ? ROW_BORDER_HOT : ROW_BORDER;
            label = hot ? 0xFFFFFFFF : TEXT_DIM;
         }
      }

      if (index == SETTINGS) {
         Draw.roundedRectGradient(g, x, y, w, h, 8, GREEN_TOP, GREEN_BOTTOM);
      } else {
         Draw.roundedRect(g, x, y, w, h, 8, fill);
      }
      Draw.roundedBorder(g, x, y, w, h, 8, border);
      if (hot) {
         // a halo rather than a different shade: the row has to feel under the pointer
         for (int i = 3; i >= 1; i--) {
            Draw.roundedRect(g, x - i, y - i, w + i * 2, h + i * 2, 8 + i, ((4 + i * 3) << 24) | 0x9FE6B4);
         }
      }

      int icon = Math.round(h * 0.42F);
      int ix = x + Math.round(h * 0.32F);
      int iy = y + (h - icon) / 2;
      this.icon(g, index, ix, iy, icon, index == SETTINGS ? 0xFFFFFFFF : (hot ? 0xFFFFFFFF : TEXT_DIM));

      int size = Math.max(7, Math.round(h * 0.30F));
      int tracking = 1;
      String text = LABELS[index];
      int tx = x + (w - this.spacedWidth(text, size, tracking)) / 2;
      this.spaced(g, text, tx, y + (h - size) / 2, size, tracking, label);
   }

   // line icons, drawn as shapes so they stay sharp at any size, and redrawn once to
   // match the filled forms in his reference rather than the thin outline set
   private void icon(GuiGraphics g, int kind, int x, int y, int s, int color) {
      int t = Math.max(1, s / 8);
      switch (kind) {
         case BACK -> {   // a filled play triangle
            int mid = s / 2;
            for (int r = 0; r < s; r++) {
               int w = Math.max(1, s - 2 * Math.abs(r - mid));
               g.fill(x, y + r, x + w, y + r + 1, color);
            }
         }
         case SETTINGS -> {   // a gear: a ring with teeth
            int cx = x + s / 2;
            int cy = y + s / 2;
            int r = s / 2;
            int inner = Math.max(1, r - t);
            for (int yy = -r; yy <= r; yy++) {
               for (int xx = -r; xx <= r; xx++) {
                  int d2 = xx * xx + yy * yy;
                  if (d2 <= r * r && d2 >= inner * inner) {
                     g.fill(cx + xx, cy + yy, cx + xx + 1, cy + yy + 1, color);
                  }
               }
            }
            for (int k = 0; k < 8; k++) {
               double a = Math.PI * k / 4.0;
               int px = cx + (int) Math.round(Math.cos(a) * (r + t / 2.0));
               int py = cy + (int) Math.round(Math.sin(a) * (r + t / 2.0));
               g.fill(px - t / 2, py - t / 2, px + t / 2 + 1, py + t / 2 + 1, color);
            }
         }
         case MODS -> {   // a puzzle piece
            g.fill(x + s / 4, y, x + 3 * s / 4, y + s / 4, color);
            g.fill(x, y + s / 4, x + s, y + s, color);
         }
         case HUD -> {   // a window with its title bar
            g.fill(x, y, x + s, y + t, color);
            g.fill(x, y + s - t, x + s, y + s, color);
            g.fill(x, y, x + t, y + s, color);
            g.fill(x + s - t, y, x + s, y + s, color);
            g.fill(x + t, y + s / 3, x + s - t, y + s / 3 + 1, color);
         }
         case OPTIONS -> {   // three sliders
            for (int i = 0; i < 3; i++) {
               int ly = y + (i + 1) * s / 4;
               g.fill(x, ly, x + s, ly + t, color);
               int kx = x + (i == 0 ? s / 4 : i == 1 ? 2 * s / 3 : s / 2);
               g.fill(kx - t / 2, ly - t, kx + t / 2 + 1, ly + 2 * t, color);
            }
         }
         default -> {   // power: a ring with a gap and its stem
            int cx = x + s / 2;
            int cy = y + s / 2 + 1;
            int r = Math.max(2, s / 2 - 1);
            int inner = Math.max(1, r - t);
            for (int yy = -r; yy <= r; yy++) {
               for (int xx = -r; xx <= r; xx++) {
                  int d2 = xx * xx + yy * yy;
                  boolean gap = yy < 0 && Math.abs(xx) <= t;
                  if (d2 <= r * r && d2 >= inner * inner && !gap) {
                     g.fill(cx + xx, cy + yy, cx + xx + 1, cy + yy + 1, color);
                  }
               }
            }
            g.fill(cx - t / 2, y, cx + t / 2 + 1, cy, color);
         }
      }
   }

   // ---------------------------------------------------------------- type
   private int spacedWidth(String text, int size, int tracking) {
      int w = 0;
      float factor = Math.max(1, Math.round(size / 9.0F));
      for (int i = 0; i < text.length(); i++) {
         w += Math.round(this.font.width(String.valueOf(text.charAt(i))) * factor) + tracking;
      }
      return Math.max(0, w - tracking);
   }

   private void spaced(GuiGraphics g, String text, int x, int y, int size, int tracking, int color) {
      float scale = Math.max(1, Math.round(size / 9.0F));
      int cx = x;
      for (int i = 0; i < text.length(); i++) {
         String ch = String.valueOf(text.charAt(i));
         g.pose().pushMatrix();
         g.pose().translate(cx, y + (int) scale - 1);
         g.pose().scale(scale, scale);
         Draw.textRaw(g, this.font, ch, 0, 0, color);
         g.pose().popMatrix();
         cx += Math.round(this.font.width(ch) * scale) + tracking;
      }
   }

   // the A silhouette with its slanted crossbar, in the client's cyan-to-magenta
   private void mark(GuiGraphics g, int x, int y, int size) {
      int thick = Math.max(1, Math.round(size * 0.17F));
      int w = Math.max(thick * 2 + 1, Math.round(size * 0.86F));
      for (int i = 0; i < size; i++) {
         float t = i / (float) Math.max(1, size - 1);
         int color = blend(0xFF7FE3FF, 0xFFE07FE0, t);
         int half = Math.round((w - thick) * 0.5F * t);
         int cx = x + w / 2;
         g.fill(cx - half - thick / 2, y + i, cx - half + thick - thick / 2, y + i + 1, color);
         g.fill(cx + half - thick / 2, y + i, cx + half + thick - thick / 2, y + i + 1, color);
      }
      int barY = y + Math.round(size * 0.62F);
      g.fill(x + Math.round(w * 0.12F), barY, x + w - Math.round(w * 0.12F), barY + Math.max(1, Math.round(size * 0.13F)), 0xFFC08BF0);
   }

   private static int blend(int a, int b, float t) {
      int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
      int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
      return 0xFF000000
         | (Math.round(ar + (br - ar) * t) << 16)
         | (Math.round(ag + (bg - ag) * t) << 8)
         | Math.round(ab + (bb - ab) * t);
   }

   // ---------------------------------------------------------------- input
   private int hit(double mx, double my) {
      for (int[] box : this.boxes) {
         if (mx >= box[0] && mx <= box[0] + box[2] && my >= box[1] && my <= box[1] + box[3]) {
            return box[4];
         }
      }
      return -1;
   }

   @Override
   public void mouseMoved(double mx, double my) {
      int now = this.hit(mx, my);
      if (now != this.hovered && now >= 0) {
         Sfx.hover();
      }
      this.hovered = now;
   }

   @Override
   public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent click, boolean doubled) {
      if (click.button() != 0) {
         return super.mouseClicked(click, doubled);
      }
      int index = this.hit(click.x(), click.y());
      if (index < 0) {
         return super.mouseClicked(click, doubled);
      }
      Minecraft mc = Minecraft.getInstance();
      Sfx.click();
      switch (index) {
         case BACK -> {
            mc.setScreen(null);
            mc.mouseHandler.grabMouse();
         }
         case SETTINGS -> mc.setScreen(new ApexScreen());
         case MODS -> mc.setScreen(new ModsScreen());
         case HUD -> mc.setScreen(new ApexScreen(1));
         case OPTIONS -> mc.setScreen(new OptionsScreen(this, mc.options));
         default -> mc.disconnect(new TitleScreen(), false);
      }
      return true;
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
