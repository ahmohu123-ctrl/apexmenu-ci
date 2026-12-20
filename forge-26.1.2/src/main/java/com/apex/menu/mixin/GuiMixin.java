package com.apex.menu.mixin;

import com.apex.menu.ApexPauseScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Minecraft.class})
public class GuiMixin {
   @Inject(method = {"setScreen"}, at = {@At("HEAD")}, cancellable = true)
   private void apex$replacePause(Screen var1, CallbackInfo var2) {
      if (var1 instanceof PauseScreen var3 && var3.showsPauseMenu() && !com.apex.menu.ApexMenu.config.bool("menu.vanillaPause", false)) {
         // deferred: calling setScreen again from inside setScreen left the vanilla
         // pause screen in the stack, drawn over the panel and taking every click
         var2.cancel();
         Minecraft var4 = (Minecraft)(Object)this;
         var4.execute(() -> var4.setScreen(new ApexPauseScreen()));
      }
   }
}
