package com.apex.menu.mixin;

import com.apex.menu.SettingsScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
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
      if (client.level == null || client.getWindow() == null) {
         apexHeld = false;
         return;
      }
      boolean down = InputConstants.isKeyDown(client.getWindow().getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT);
      if (down && !apexHeld && client.screen == null) {
         client.setScreen(new SettingsScreen());
      }
      apexHeld = down;
   }
}
