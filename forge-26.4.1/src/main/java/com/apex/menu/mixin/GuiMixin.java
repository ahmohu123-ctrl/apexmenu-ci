package com.apex.menu.mixin;

import com.apex.menu.ApexPauseScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 26.x moved setScreen off Minecraft and onto Gui, so the hook follows it there.
 * A pause screen is swapped for the APEX one the moment the game tries to show
 * it, which is why ESC never paints the vanilla menu first.
 */
@Mixin({Gui.class})
public class GuiMixin {
   @Inject(method = {"setScreen"}, at = {@At("HEAD")}, cancellable = true)
   private void apex$replacePause(Screen var1, CallbackInfo var2) {
      if (var1 instanceof PauseScreen var3 && var3.showsPauseMenu() && !com.apex.menu.ApexMenu.config.bool("menu.vanillaPause", false)) {
         // the replacement is deferred to the next tick: calling setScreen again
         // from inside setScreen left the vanilla pause screen in the stack, drawn
         // over the panel and taking every click
         var2.cancel();
         Minecraft var4 = Minecraft.getInstance();
         if (var4 != null) {
            var4.execute(() -> var4.gui.setScreen(new ApexPauseScreen()));
         }
      }
   }
}
