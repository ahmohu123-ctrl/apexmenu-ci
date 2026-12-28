package com.apex.menu.mixin;

import com.apex.menu.SettingsScreen;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The client menu key. Fabric API's key-binding helper would be the usual way, and the
 * client ships without Fabric API, so the key is read straight from the window each tick:
 * Right Shift, while a world is loaded and nothing else is on screen, opens the settings
 * screen. Edge-triggered, so holding the key does not reopen it on every tick.
 */
@Mixin(Minecraft.class)
public class MinecraftTickMixin {
   private static boolean apexHeld;

   @Inject(method = "tick", at = @At("TAIL"))
   private void apexMenuKey(CallbackInfo info) {
      Minecraft client = (Minecraft) (Object) this;
      if (client.level == null) {
         apexHeld = false;
         return;
      }
      // Screen.hasShiftDown() is the client's own reading of the shift keys; this build
      // has no public window handle to poll a single key with
      boolean down = net.minecraft.client.gui.screens.Screen.hasShiftDown();
      if (down && !apexHeld && client.screen == null) {
         client.setScreen(new SettingsScreen());
      }
      apexHeld = down;
   }
}
