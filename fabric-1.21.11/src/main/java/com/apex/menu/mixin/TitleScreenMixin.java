package com.apex.menu.mixin;

import com.apex.menu.ApexTitleScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The client's front door: wherever the game asks for the vanilla title screen,
 * it gets the client's own one instead. It substitutes at setScreen, so the
 * vanilla screen is never built and never paints behind ours.
 */
@Mixin({Minecraft.class})
public class TitleScreenMixin {
   @Inject(method = {"setScreen"}, at = {@At("HEAD")}, cancellable = true)
   private void apex$replaceTitleScreen(Screen screen, CallbackInfo ci) {
      if (screen != null && screen.getClass() == TitleScreen.class) {
         Minecraft mc = (Minecraft) (Object) this;
         mc.setScreen(new ApexTitleScreen());
         ci.cancel();
      }
   }
}
