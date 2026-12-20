package com.apex.menu.ui;

import com.apex.menu.ApexScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import com.apex.menu.ui.Surface;
import com.apex.menu.ui.Surface26;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

public class ApexPauseButton extends AbstractWidget {
   private float hover;

   public ApexPauseButton(int var1, int var2, int var3, int var4) {
      super(var1, var2, var3, var4, Component.literal("APEX CLIENT"));
   }

   @Override
   protected void extractWidgetRenderState(GuiGraphicsExtractor ext) {
      Surface var1 = new Surface26(ext);
      int rmx = ext.mouseX();
      int rmy = ext.mouseY();
      float rpt = ext.partialTicks();
      float var2 = this.isHovered() ? 1.0F : 0.0F;
      this.hover = Ease.approach(this.hover, var2, 0.016F, 0.14F);
      Draw.roundedRect(var1, this.getX(), this.getY(), this.width, this.height, 5, -1341517299);
      Draw.roundedRect(var1, this.getX() + 1, this.getY() + 1, this.width - 2, this.height - 2, 5, Theme.mix(16777215, 1431625850, 0.25F + 0.5F * this.hover));
      Draw.roundedBorder(var1, this.getX(), this.getY(), this.width, this.height, 5, Theme.mix(-13857710, -11214726, this.hover));
      int var3 = this.getX() + 12;
      int var4 = this.getY() + this.height / 2;
      Draw.triangle(var1, var3 + 3, var4 - 5, 9, -11214726);
      Minecraft var5 = Minecraft.getInstance();
      Draw.text(var1, var5.font, "APEX MENU", this.getX() + 24, this.getY() + (this.height - 8) / 2, Theme.mix(-1379860, -1, this.hover));
      Draw.textRight(var1, var5.font, "MODS  |  HUD", this.getX() + this.width - 10, this.getY() + (this.height - 8) / 2, -13721408);
   }

   @Override
   public void onClick(MouseButtonEvent var1, boolean var2) {
      Minecraft var3 = Minecraft.getInstance();
      var3.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F, 1.0F));
      var3.gui.setScreen(new ApexScreen());
   }

   @Override
   protected void updateWidgetNarration(NarrationElementOutput var1) {
      var1.add(NarratedElementType.TITLE, this.getMessage());
   }
}
