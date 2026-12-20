package com.apex.menu.mixin;

import com.apex.menu.hud.Overlays;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Gui.class})
public class HudMixin {
   @Inject(method = {"render"}, at = {@At("TAIL")})
   private void apex$renderOverlays(GuiGraphics var1, DeltaTracker var2, CallbackInfo var3) {
      Overlays.render(var1);
   }
}
