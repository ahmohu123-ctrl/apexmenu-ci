package com.apex.menu.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** All UI sound goes through here. Vanilla UI events only, no extra audio files. */
public final class Sfx {
   private Sfx() {
   }

   private static void play(Holder<SoundEvent> var0, float var1, float var2) {
      Minecraft var3 = Minecraft.getInstance();
      if (var3 != null && var3.getSoundManager() != null) {
         var3.getSoundManager().play(SimpleSoundInstance.forUI(var0.value(), var2, var1));
      }
   }

   public static void hover() {
      play(SoundEvents.UI_BUTTON_CLICK, 0.05F, 1.9F);
   }

   public static void click() {
      play(SoundEvents.UI_BUTTON_CLICK, 0.25F, 1.0F);
   }

   public static void tab() {
      play(SoundEvents.UI_BUTTON_CLICK, 0.18F, 1.3F);
   }

   public static void toggle(boolean var0) {
      play(SoundEvents.UI_BUTTON_CLICK, 0.20F, var0 ? 1.45F : 0.80F);
   }

   public static void tick() {
      play(SoundEvents.UI_BUTTON_CLICK, 0.08F, 2.1F);
   }

   public static void open() {
      play(SoundEvents.UI_BUTTON_CLICK, 0.30F, 0.90F);
   }

   public static void close() {
      play(SoundEvents.UI_BUTTON_CLICK, 0.28F, 0.70F);
   }
}
