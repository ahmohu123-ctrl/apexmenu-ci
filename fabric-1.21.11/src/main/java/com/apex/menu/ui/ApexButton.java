package com.apex.menu.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

public class ApexButton extends AbstractWidget {
   private final ApexButton.Style style;
   private final Runnable action;
   private float hover;
   private float prevHover;
   private float press;
   private int revealDelayMs;
   private final long bornNanos = System.nanoTime();
   private long lastNanos;

   public ApexButton(int var1, int var2, int var3, int var4, String var5, ApexButton.Style var6, Runnable var7) {
      super(var1, var2, var3, var4, Component.literal(var5));
      this.style = var6;
      this.action = var7;
   }

   @Override
   protected void renderWidget(GuiGraphics var1, int rmx, int rmy, float rpt) {
      long var2 = System.nanoTime();
      float var4 = this.lastNanos == 0L ? 0.016F : Math.min(0.05F, (float)(var2 - this.lastNanos) / 1.0E9F);
      this.lastNanos = var2;
      this.hover = Ease.approach(this.hover, this.isHovered() ? 1.0F : 0.0F, var4, 0.14F);
      if (this.hover > 0.5F && this.prevHover <= 0.5F) {
         Sfx.hover();
      }

      this.prevHover = this.hover;
      this.press = Math.max(0.0F, this.press - var4 * 7.0F);
      float var14 = Ease.clamp(((float)(var2 - this.bornNanos) / 1.0E9F - this.revealDelayMs / 1000.0F) / 0.16F, 0.0F, 1.0F);
      var14 = var14 * var14 * (3.0F - 2.0F * var14);
      int var15 = (int)((1.0F - var14) * 7.0F + this.press * 1.5F);
      int var5 = this.getX();
      int var6 = this.getY() + var15;
      int var7 = this.width;
      int var8 = this.height;
      if (this.style == ApexButton.Style.PRIMARY) {
         int var9 = Theme.mix(-13726892, -12330633, this.hover);
         int var10 = Theme.mix(-14918600, -13652384, this.hover);
         Draw.roundedRectGradient(var1, var5, var6, var7, var8, 4, Theme.withAlpha(var9, var14), Theme.withAlpha(var10, var14));
         if (this.hover > 0.01F) {
            Draw.roundedRect(var1, var5 - 1, var6 - 1, var7 + 2, var8 + 2, 5, Theme.withAlpha(1431625850, 0.55F * this.hover));
            Draw.roundedRectGradient(var1, var5, var6, var7, var8, 4, Theme.withAlpha(-1, 0.1F * this.hover), 16777215);
         }

         Draw.roundedBorder(var1, var5, var6, var7, var8, 4, Theme.mix(-11214726, -1, 0.35F * this.hover));
      } else if (this.style == ApexButton.Style.DANGER) {
         int var11 = Theme.mix(-10871012, -7458002, this.hover);
         Draw.roundedRect(var1, var5, var6, var7, var8, 4, Theme.withAlpha(var11, var14));
         Draw.roundedBorder(var1, var5, var6, var7, var8, 4, Theme.mix(-8504779, -4173750, this.hover));
      } else {
         Draw.roundedRect(var1, var5, var6, var7, var8, 4, Theme.withAlpha(0xFF0E1014, (0.72F + 0.10F * this.hover) * var14));
         Draw.roundedBorder(var1, var5 + 1, var6 + 1, var7 - 2, var8 - 2, 4, Theme.mix(-13879248, -11771563, this.hover));
         if (this.hover > 0.01F) {
            int var16 = (int)(var7 * this.hover);
            Draw.roundedRectGradient(var1, var5, var6, var16, var8, 4, Theme.withAlpha(-11214726, 0.22F * this.hover * var14), Theme.withAlpha(-11214726, 0.05F * this.hover * var14));
         }
      }

      Minecraft var12 = Minecraft.getInstance();
      int var13 = this.style == ApexButton.Style.PRIMARY ? -851978 : Theme.mix(-4602178, -1, this.hover);
      // The label is drawn every frame and only its alpha fades. A threshold here
      // ("draw only once the fade passes 0.35") leaves a button with no words on it
      // for the whole fade, and on a machine running at three frames a second that
      // is seconds, not milliseconds - the player sees an empty button, not a fade.
      Draw.textCentered(var1, var12.font, this.getMessage().getString(), var5 + var7 / 2, var6 + (var8 - 8) / 2, Theme.withAlpha(var13, var14));
   }

   @Override
   public void onClick(MouseButtonEvent var1, boolean var2) {
      this.press = 1.0F;
      Sfx.click();
      this.action.run();
   }

   public ApexButton setRevealDelay(int var1) {
      this.revealDelayMs = Math.max(0, var1);
      return this;
   }

   @Override
   protected void updateWidgetNarration(NarrationElementOutput var1) {
      var1.add(NarratedElementType.TITLE, this.getMessage());
   }

   public static enum Style {
      PRIMARY,
      NORMAL,
      DANGER;
   }
}
