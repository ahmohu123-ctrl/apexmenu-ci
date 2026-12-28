package com.apex.menu;

import com.apex.menu.ui.Draw;
import com.apex.menu.ui.Ease;
import com.apex.menu.ui.Sfx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * "Preparing for you": the screen shown while the client does real start-up work - reading
 * the config, indexing the instance's jars, bringing the HUD up - and while a relaunch puts
 * the player back into their world.
 *
 * Every number on it comes from a stage that has actually finished: the bar cannot move
 * unless a step did, and the line under it names the step running now. Nothing here loops.
 */
public class PreparingScreen extends Screen {
   /** One piece of real work, named the way it is shown. */
   public interface Step {
      String name();

      void run() throws Exception;
   }

   private final List<Step> steps = new ArrayList<>();
   private final List<String> done = new ArrayList<>();
   private int index;
   private int finished;
   private int failures;
   private String current = "";
   private long openNanos;
   private int framesDrawn;
   private float shownProgress;

   public PreparingScreen(List<Step> steps) {
      super(Component.literal(NAME));
      this.steps.addAll(steps);
   }

   private static final String NAME = "ACLINTE";

   /** The work the client really does on the way up, in the order it happens. */
   public static PreparingScreen startup() {
      List<Step> steps = new ArrayList<>();
      steps.add(new Step() {
         public String name() { return "Reading your settings"; }
         public void run() { ApexMenu.config = ApexConfig.load(); }
      });
      steps.add(new Step() {
         public String name() { return "Indexing the instance's mods"; }
         public void run() { ModsFolder.scan(); }
      });
      steps.add(new Step() {
         public String name() { return "Applying the visual settings"; }
         public void run() { ApexMenu.applyRuntimeSettings(); }
      });
      return new PreparingScreen(steps);
   }

   @Override
   protected void init() {
      this.openNanos = System.nanoTime();
      Sfx.open();
   }

   @Override
   public void tick() {
      if (this.index >= this.steps.size()) {
         // every step has run: hand off, do not linger
         if (this.finished >= this.steps.size()) {
            Minecraft client = Minecraft.getInstance();
            // a capture run keeps the screen up so it can be photographed; a player's
            // client hands straight off to the world
            if (client.screen == this && !Boolean.getBoolean("apexmenu.verify")) {
               client.setScreen(null);
            }
         }
         return;
      }
      Step step = this.steps.get(this.index);
      this.current = step.name();
      try {
         step.run();
         this.done.add(step.name());
      } catch (Exception e) {
         this.failures++;
         System.err.println("[aclinte] step failed: " + step.name() + ": " + e);
      }
      this.index++;
      this.finished++;
   }

   private float progress() {
      if (this.steps.isEmpty()) {
         return 1.0F;
      }
      return Math.min(1.0F, this.finished / (float) this.steps.size());
   }

   // ---------------------------------------------------------------- drawing
   @Override
   public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
      if (com.apex.menu.ui.Blur.once()) {
         super.renderBackground(g, mouseX, mouseY, partial);
      }
   }

   @Override
   public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
      float open = Ease.outCubic(Math.min(1.0F, (System.nanoTime() - this.openNanos) / 1.6E8F));
      this.shownProgress += (this.progress() - this.shownProgress) * 0.25F;

      int w = Math.round(this.width * 0.416F);    // 555 of 1334
      int h = Math.round(this.height * 0.600F);   // 450 of 750
      int x = (this.width - w) / 2;
      int y = (this.height - h) / 2;
      int unit = Math.max(1, Math.round(this.height / 750.0F * 1.0F));

      // The card is glass. Whatever is behind it has to be soft first: this screen opens on
      // top of the title screen, whose wordmark is huge and sits exactly where the card's
      // middle does, so without this dim it read straight through the card. The pause screen
      // never showed the problem because the world behind it was blurred and dark.
      g.fill(0, 0, this.width, this.height, 0xB8080A0C);
      Draw.roundedRect(g, x, y, w, h, unit * 16, 0xF40B0D10);
      Draw.roundedBorder(g, x - 3, y - 3, w + 6, h + 6, unit * 19, 0x2248B07A);
      Draw.roundedBorder(g, x - 2, y - 2, w + 4, h + 4, unit * 18, 0x3348B07A);
      Draw.roundedBorder(g, x - 1, y - 1, w + 2, h + 2, unit * 17, 0x7748B07A);
      Draw.roundedBorder(g, x, y, w, h, unit * 16, 0x22FFFFFF);

      // the top block: mark, wordmark, version line
      int mark = unit * 44;
      int wordSize = unit * 18;                       // the name at title size
      int wordW = this.font.width(NAME.substring(1)) * 2;
      int blockW = mark + unit * 10 + Math.round(wordSize * 0.86F) + 1 + wordW;
      int bx = x + (w - blockW) / 2;
      int by = y + unit * 34;
      Draw.roundedRect(g, bx, by, mark, mark, unit * 12, 0xFF17301F);
      Draw.roundedBorder(g, bx, by, mark, mark, unit * 12, 0x664FC98A);
      this.mark(g, bx + mark / 4, by + mark / 5, mark / 2);

      int wx = bx + mark + unit * 10;
      int capHeight = Math.round(wordSize * 0.78F);
      int markW = Math.round(capHeight * 0.86F);
      this.mark(g, wx, by + unit * 4 + (wordSize - capHeight), capHeight);
      g.pose().pushMatrix();
      g.pose().translate(wx + markW + 1, by + unit * 4);
      g.pose().scale(2.0F, 2.0F);
      Draw.textRaw(g, this.font, NAME.substring(1), 0, 0, 0xFFFFFFFF);
      g.pose().popMatrix();
      int lineY = by + unit * 30;
      this.text(g, "v" + ApexMenu.VERSION, wx, lineY, 0xFF7FE3FF);
      int vw = this.font.width("v" + ApexMenu.VERSION);
      g.fill(wx + vw + unit * 6, lineY, wx + vw + unit * 6 + 1, lineY + 8, 0x66FFFFFF);
      this.text(g, "Initializing Client Assets", wx + vw + unit * 12, lineY, 0xFF7FE3FF);

      int divider = by + mark + unit * 18;
      g.fill(x + unit * 14, divider, x + w - unit * 14, divider + 1, 0x22FFFFFF);

      // PREPARING FOR YOU...
      String title = "PREPARING FOR YOU...";
      int titleY = divider + unit * 44;
      g.pose().pushMatrix();
      g.pose().translate((this.width - this.font.width(title) * 2) / 2, titleY);
      g.pose().scale(2.0F, 2.0F);
      Draw.textRaw(g, this.font, title, 0, 0, 0xFFFFFFFF);
      g.pose().popMatrix();
      String sub = "Loading game modules, optimized mods, and configurations...";
      this.text(g, sub, (this.width - this.font.width(sub)) / 2, titleY + unit * 26, 0xFF9C9CA8);

      // the bar and its real percentage
      int barW = Math.min(unit * 460, w - unit * 96);
      int barH = unit * 26;
      int barX = x + (w - barW) / 2;
      int barY = titleY + unit * 52;
      Draw.roundedRect(g, barX, barY, barW, barH, barH / 2, 0xFF14181C);
      int fill = Math.max(0, Math.round((barW - unit * 4) * this.shownProgress));
      if (fill > unit * 6) {
         Draw.roundedRect(g, barX + unit * 2, barY + unit * 2, fill, barH - unit * 4, (barH - unit * 4) / 2, 0xFF8FE6B4);
         // lighter at the left, deeper at the right, drawn column by column
         for (int i = 0; i < fill; i++) {
            float t = i / (float) Math.max(1, fill);
            int color = 0xFF000000
               | (Math.round(0x8F + (0x2F - 0x8F) * t) << 16)
               | (Math.round(0xE6 + (0x7D - 0xE6) * t) << 8)
               | Math.round(0xB4 + (0x4F - 0xB4) * t);
            int cx0 = barX + unit * 2 + i;
            g.fill(cx0, barY + unit * 4, cx0 + 1, barY + barH - unit * 4, color);
         }
      }
      String pct = Math.round(this.shownProgress * 100) + "%";
      this.text(g, pct, barX + barW - this.font.width(pct) - unit * 14, barY + (barH - 8) / 2, 0xFFFFFFFF);

      this.sparkles(g, barX, barY, barW, barH, unit);

      String now = this.current.isEmpty() ? "Starting" : this.current;
      String loading = "Loading: " + now + "...";
      this.text(g, loading, (this.width - this.font.width(loading)) / 2, barY + barH + unit * 12, 0xFF9C9CA8);

      // The tip names the key the game actually has. It is only printed because the key is
      // registered through Fabric API; if that failed, the line says so instead of lying.
      String tip = Keybinds.available()
         ? "Press " + Keybinds.openLabel() + " in game to open the " + NAME + " menu"
         : "Menu key off: Fabric API is missing from this instance";
      this.text(g, tip, (this.width - this.font.width(tip)) / 2, barY + barH + unit * 26, 0xFF6E6E7C);

      int footerDivider = y + h - unit * 54;
      g.fill(x + unit * 14, footerDivider, x + w - unit * 14, footerDivider + 1, 0x22FFFFFF);
      String foot = NAME + " v" + ApexMenu.VERSION;
      String wait = "Please wait";
      int fw = this.font.width(foot) + this.font.width(wait) + unit * 26;
      int fx = (this.width - fw) / 2;
      int fy = footerDivider + unit * 16;
      this.text(g, foot, fx, fy, 0xFF7FE3FF);
      int sepX = fx + this.font.width(foot) + unit * 10;
      g.fill(sepX, fy, sepX + 1, fy + 8, 0x66FFFFFF);
      this.text(g, wait, sepX + unit * 10, fy, 0xFF7FE3FF);
      // a spinner that turns with the work, not with a timer
      int spinX = sepX + unit * 10 + this.font.width(wait) + unit * 8;
      int spinR = unit * 5;
      int spinCx = spinX + spinR;
      int spinCy = fy + 4;
      for (int i = 0; i < 12; i++) {
         double a = Math.PI * 2 * i / 12.0 + this.finished * 0.35;
         int px = spinCx + (int) Math.round(Math.cos(a) * spinR);
         int py = spinCy + (int) Math.round(Math.sin(a) * spinR);
         int alpha = 0x30 + (i * 0x10) % 0xC0;
         g.fill(px, py, px + 1, py + 1, (alpha << 24) | 0x7FE3FF);
      }

      if (Boolean.getBoolean("apexmenu.verify") && this.framesDrawn++ == 5) {
         ApexTitleScreen.writeFrameTo("apex-loading.png");
      }
   }

   /** Small green sparks around the bar, drifting and fading rather than sitting still. */
   private void sparkles(GuiGraphics g, int barX, int barY, int barW, int barH, int unit) {
      double seconds = System.nanoTime() / 1.0E9;
      for (int i = 0; i < 7; i++) {
         double phase = seconds * 0.6 + i * 0.9;
         int px = barX + (int) ((Math.sin(phase * 0.7 + i) * 0.5 + 0.5) * barW);
         int py = barY - unit * 6 + (int) ((Math.cos(phase + i * 1.7) * 0.5 + 0.5) * (barH + unit * 12));
         int alpha = (int) (0x40 + 0x80 * (Math.sin(phase * 1.3 + i) * 0.5 + 0.5));
         int arm = i % 2 == 0 ? unit * 3 : unit * 2;
         int color = (alpha << 24) | 0x9FE6B4;
         g.fill(px - arm, py, px + arm, py + 1, color);
         g.fill(px, py - arm, px + 1, py + arm, color);
      }
   }

   /** The A of the wordmark: two strokes and a crossbar, in the client's violet. */
   private void mark(GuiGraphics g, int x, int y, int size) {
      int thick = Math.max(1, Math.round(size * 0.17F));
      int w = Math.max(thick * 2 + 1, Math.round(size * 0.86F));
      for (int i = 0; i < size; i++) {
         float t = i / (float) Math.max(1, size - 1);
         int color = 0xFF000000 | (Math.round(0x7F + (0xE0 - 0x7F) * t) << 16)
            | (Math.round(0xE3 + (0x7F - 0xE3) * t) << 8) | 0xFF;
         int half = Math.round((w - thick) * 0.5F * t);
         int cx = x + w / 2;
         g.fill(cx - half, y + i, cx - half + thick, y + i + 1, color);
         g.fill(cx + half, y + i, cx + half + thick, y + i + 1, color);
      }
      int barY = y + Math.round(size * 0.62F);
      g.fill(x + Math.round(w * 0.12F), barY, x + w - Math.round(w * 0.12F),
         barY + Math.max(1, Math.round(size * 0.13F)), 0xFFC08BF0);
   }

   private void text(GuiGraphics g, String text, int x, int y, int color) {
      Draw.textRaw(g, this.font, text, x, y, color);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   @Override
   public boolean shouldCloseOnEsc() {
      return false;
   }
}
