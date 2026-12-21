package com.apex.menu;

import net.minecraftforge.fml.common.Mod;

/**
 * Forge 1.21.1-52.1.22 ships Mixin 0.8.7 (JAVA_21 compatible) and reads
 * MixinConfigs from the jar manifest, so the pause screen and the HUD are hooked
 * with the same mixins the fabric tree uses, and this class only starts the mod.
 */
@Mod(ApexMenu.MOD_ID)
public class ApexForgeMod {
   public ApexForgeMod() {
      System.out.println("[apex-forge] entry point constructed, starting the mod");
      ApexMenu.init();
      System.out.println("[apex-forge] init returned");
   }
}
