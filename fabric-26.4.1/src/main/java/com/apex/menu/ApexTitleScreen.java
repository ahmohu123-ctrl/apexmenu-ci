package com.apex.menu;

import com.apex.menu.ui.Draw;
import com.apex.menu.ui.Surface;
import com.apex.menu.ui.Surface26;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;

/**
 * The client's own title screen.
 *
 * The layout is measured off his reference image and kept in fractions of the window,
 * so it holds its proportions at any resolution and at either GUI scale instead of
 * being a picture of a menu. Everything that changes - the version, the mods count,
 * the player name and state, the performance line - is read at draw time.
 *
 * Six rows, each one a real screen. The reference has a seventh, APEX SERVERS AND
 * REALMS, and there is no servers screen in this tree yet, so the row is not drawn:
 * a button that opens the vanilla multiplayer list under another name is a lie.
 */
public class ApexTitleScreen extends Screen {
   // measured off the reference and expressed as fractions so the whole block scales
   private static final float BLOCK_W = 0.3200F;
   private static final float FIRST_Y = 0.4206F;
   private static final float ROW_H = 0.0639F;
   private static final float GAP = 0.0119F;
   private static final float HALF_GAP = 0.0052F;
   private static final float PLATE_W = 0.1900F;
   private static final float PLATE_H = 0.0730F;
   private static final float CARD_W = 0.1410F;
   private static final float CARD_H = 0.0580F;
   private static final int PLATE_Y = 6;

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
      "SINGLEPLAYER", "MULTIPLAYER", "MOD LIBRARY & MANAGER",
      "APEX CLIENT SETTINGS", "OPTIONS...", "QUIT GAME"
   };
   private static final int[] ICONS = { 0, 1, 3, 4, 5, 6 };

   private final List<int[]> boxes = new ArrayList<int[]>();
   private int hovered = -1;
   private int framesDrawn;

   private static final boolean VERIFY = Boolean.getBoolean("apexmenu.verify");

   public ApexTitleScreen() {
      super(Component.literal("APEX CLIENT"));
   }

   @Override
   protected void init() {
      this.boxes.clear();
      int w = this.width;
      int h = this.height;
      int blockW = Math.round(w * BLOCK_W);
      int x = (w - blockW) / 2;
      int y = Math.round(h * FIRST_Y);
      int rowH = Math.round(h * ROW_H);
      int gap = Math.round(h * GAP);
      int halfGap = Math.round(w * HALF_GAP);
      int halfW = (blockW - halfGap) / 2;
      // rows 1 and 2 full, rows 3 and 4 as a pair, then the last two full
      this.boxes.add(new int[] { x, y, blockW, rowH });
      this.boxes.add(new int[] { x, y + rowH + gap, blockW, rowH });
      int pairY = y + 2 * (rowH + gap);
      this.boxes.add(new int[] { x, pairY, halfW, rowH });
      this.boxes.add(new int[] { x + halfW + halfGap, pairY, halfW, rowH });
      int tailY = pairY + rowH + gap;
      this.boxes.add(new int[] { x, tailY, blockW, rowH });
      this.boxes.add(new int[] { x, tailY + rowH + gap, blockW, rowH });
      if (VERIFY) {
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
      return "Fabric " + ApexMenu.MC;
   }

   // The account accessors are looked up rather than compiled in: their names moved
   // between the versions this mod ships for, and a screen must not fail to build
   // over a label.
   private String playerName() {
      try {
         Minecraft mc = Minecraft.getInstance();
         Object user = mc.getClass().getMethod("getUser").invoke(mc);
         if (user != null) {
            Object name = user.getClass().getMethod("getName").invoke(user);
            if (name != null && !name.toString().isEmpty()) {
               return name.toString();
            }
         }
      } catch (Throwable ignored) {
      }
      return "Player";
   }

   private boolean online() {
      try {
         Minecraft mc = Minecraft.getInstance();
         Object user = mc.getClass().getMethod("getUser").invoke(mc);
         if (user == null) {
            return false;
         }
         Object token = user.getClass().getMethod("getAccessToken").invoke(user);
         if (token == null) {
            return false;
         }
         String t = token.toString();
         return !t.isEmpty() && !"0".equals(t);
      } catch (Throwable ignored) {
         return false;
      }
   }

   private String shadersLine() {
      String shaders = "None";
      try {
         Class.forName("net.irisshaders.iris.Iris");
         shaders = "Iris";
      } catch (Throwable ignored) {
      }
      boolean boost = ApexMenu.config == null || ApexMenu.config.bool("perf.boost", true);
      return "Performance Boost: " + (boost ? "ON" : "OFF") + " | Loaded Shaders: " + shaders;
   }

   // ---------------------------------------------------------------- drawing
   // This screen paints its own backdrop. The vanilla panorama is not wanted here,
   // and drawing ours first and letting the parent paint after it put the panorama
   // straight over the menu.
   @Override
   public void extractBackground(GuiGraphicsExtractor ext) {
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor ext) {
      Surface s = new Surface26(ext);
      int mouseX = ext.mouseX();
      int mouseY = ext.mouseY();
      int w = this.width;
      int h = this.height;
      // the backdrop: sky above, ground below, drawn as bands so it stays crisp at
      // any window size instead of being a stretched screenshot
      s.fill(0, 0, w, h, 0xFF8C97AE);
      s.fillGradient(0, 0, w, Math.round(h * 0.62F), 0xFF9AA6BE, 0xFFB9C2CE);
      s.fillGradient(0, Math.round(h * 0.62F), w, h, 0xFF6E8A54, 0xFF3C5133);
      s.fill(0, Math.round(h * 0.60F), w, Math.round(h * 0.61F), 0x40FFFFFF);

      this.plate(s, w, h);
      this.card(s, w, h);
      this.footer(s, w, h);

      this.hovered = this.hit(mouseX, mouseY);
      for (int i = 0; i < this.boxes.size() && i < LABELS.length; i++) {
         this.row(s, i, i == 0);
      }
      this.logFrame();
   }

   private void logFrame() {
      if (!VERIFY) {
         return;
      }
      this.framesDrawn++;
      if (this.framesDrawn == 1 || this.framesDrawn % 60 == 0) {
         System.out.println("[apex-render] frame " + this.framesDrawn + " screen=" + this.getClass().getSimpleName()
            + " size=" + this.width + "x" + this.height);
      }
   }

   private void plate(Surface s, int w, int h) {
      int pw = Math.round(w * PLATE_W);
      int ph = Math.round(h * PLATE_H) + 4;
      int px = (w - pw) / 2;
      Draw.roundedRect(s, px, PLATE_Y, pw, ph, 6, 0xFF14261E);
      Draw.roundedBorder(s, px, PLATE_Y, pw, ph, 6, GREEN);
      Draw.textCentered(s, this.font, "APEX CLIENT  v" + this.version(), px + pw / 2, PLATE_Y + ph / 2 - 9, TEXT);
      Draw.textCentered(s, this.font, "APEX CLIENT MENU", px + pw / 2, PLATE_Y + ph / 2 + 2, GREEN_BRIGHT);
   }

   private void card(Surface s, int w, int h) {
      int cw = Math.round(w * CARD_W);
      int ch = Math.max(Math.round(h * CARD_H), this.font.lineHeight * 2 + 12);
      int cx = Math.round(w * 0.989F) - cw;
      int cy = Math.round(h * 0.024F);
      Draw.roundedRect(s, cx, cy, cw, ch, 4, CARD);
      Draw.roundedBorder(s, cx, cy, cw, ch, 4, ROW_BORDER);
      int box = ch - 8;
      Draw.roundedRect(s, cx + 4, cy + 4, box, box, 3, 0xFF3B6E3F);
      String name = this.playerName();
      String initial = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
      Draw.text(s, this.font, initial, cx + 4 + (box - this.font.width(initial)) / 2,
         cy + 4 + (box - this.font.lineHeight) / 2, 0xFFEFFBF3);
      Draw.text(s, this.font, Draw.truncate(this.font, name, cw - 60), cx + ch, cy + 5, TEXT);
      boolean on = this.online();
      Draw.text(s, this.font, on ? "Online" : "Offline", cx + ch, cy + 5 + this.font.lineHeight,
         on ? GREEN_BRIGHT : TEXT_DIM);
   }

   private void footer(Surface s, int w, int h) {
      String left = "Minecraft " + ApexMenu.MC + " / " + this.loaderName()
         + " / Apex Client v" + this.version() + " / Not affiliated with Mojang Studios";
      Draw.text(s, this.font, left, Math.round(w * 0.008F),
         h - this.font.lineHeight - Math.round(h * 0.012F), TEXT);
      String right = this.shadersLine();
      int tw = this.font.width(right);
      int pad = 6;
      int pillW = tw + pad * 2;
      int pillH = this.font.lineHeight + 6;
      int pillX = Math.round(w * 0.989F) - pillW;
      int pillY = h - pillH - Math.round(h * 0.010F);
      Draw.roundedRect(s, pillX, pillY, pillW, pillH, 4, PILL);
      Draw.roundedBorder(s, pillX, pillY, pillW, pillH, 4, ROW_BORDER);
      Draw.text(s, this.font, right, pillX + pad, pillY + 3, TEXT);
   }

   private void row(Surface s, int index, boolean primary) {
      int[] b = this.boxes.get(index);
      boolean hot = index == this.hovered;
      int fill = primary ? ROW_HI_FILL : (hot ? ROW_FILL_HOVER : ROW_FILL);
      Draw.roundedRect(s, b[0], b[1], b[2], b[3], 5, fill);
      Draw.roundedBorder(s, b[0], b[1], b[2], b[3], 5, primary ? GREEN : ROW_BORDER);
      if (primary) {
         Draw.roundedBorder(s, b[0] + 1, b[1] + 1, b[2] - 2, b[3] - 2, 4, 0x8052966F);
      }
      int cx = b[0] + b[2] / 2;
      int cy = b[1] + (b[3] - this.font.lineHeight) / 2;
      Draw.textCentered(s, this.font, LABELS[index], cx, cy, primary ? GREEN_BRIGHT : TEXT);
      this.icon(s, ICONS[index], b[0] + b[2] - 18, b[1] + b[3] / 2 - 5, primary ? GREEN_BRIGHT : TEXT_DIM);
   }

   // small glyphs, drawn so the rows read as the reference without shipping art
   private void icon(Surface s, int kind, int x, int y, int color) {
      switch (kind) {
         case 0: // cube
            s.fill(x, y + 2, x + 10, y + 10, color);
            s.fill(x + 2, y, x + 8, y + 2, color);
            break;
         case 1: // globe
            s.fill(x + 2, y, x + 8, y + 10, color);
            s.fill(x, y + 3, x + 10, y + 7, color);
            break;
         case 3: // puzzle piece
            s.fill(x, y + 2, x + 10, y + 10, color);
            s.fill(x + 3, y, x + 7, y + 2, color);
            break;
         case 4: // gear
            s.fill(x + 3, y + 3, x + 7, y + 7, color);
            s.fill(x + 1, y + 1, x + 9, y + 3, color);
            s.fill(x + 1, y + 7, x + 9, y + 9, color);
            break;
         case 5: // sliders
            s.fill(x, y + 1, x + 10, y + 3, color);
            s.fill(x, y + 7, x + 10, y + 9, color);
            break;
         default: // door
            s.fill(x + 2, y, x + 8, y + 10, color);
            break;
      }
   }

   // ---------------------------------------------------------------- input
   private int hit(double mx, double my) {
      for (int i = 0; i < this.boxes.size(); i++) {
         int[] b = this.boxes.get(i);
         if (mx >= b[0] && mx <= b[0] + b[2] && my >= b[1] && my <= b[1] + b[3]) {
            return i;
         }
      }
      return -1;
   }

   @Override
   public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubled) {
      double mx = event.x();
      double my = event.y();
      int i = this.hit(mx, my);
      if (i < 0 || !event.isLeftMouse()) {
         return super.mouseClicked(event, doubled);
      }
      Minecraft mc = Minecraft.getInstance();
      System.out.println("[apex-click] title x=" + (int) mx + " y=" + (int) my + " -> " + LABELS[i]);
      switch (i) {
         case 0:
            mc.gui.setScreen(new SelectWorldScreen(this));
            break;
         case 1:
            mc.gui.setScreen(new JoinMultiplayerScreen(this));
            break;
         case 2:
            mc.gui.setScreen(new ApexDownloadScreen(this));
            break;
         case 3:
            mc.gui.setScreen(new ApexScreen());
            break;
         case 4:
            mc.gui.setScreen(new OptionsScreen(this, mc.options));
            break;
         default:
            mc.stop();
            break;
      }
      return true;
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
