package com.apex.menu;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

/**
 * NeoForge 26.1.2 entry point. The screens and the HUD are hooked with mixins, the
 * same ones the fabric tree uses, because this generation no longer exposes a GUI
 * render event to hang them on; this class only starts the mod.
 */
@Mod(value = ApexMenu.MOD_ID, dist = Dist.CLIENT)
public class ApexNeoMod {
   public ApexNeoMod() {
      System.out.println("[apex-neo] entry point constructed, starting the mod");
      ApexMenu.init();
      System.out.println("[apex-neo] init returned");
   }
}
