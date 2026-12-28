package com.apex.menu;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;

/**
 * The client's own keys, registered the supported way through Fabric API so they appear in
 * Minecraft's controls screen and can be rebound there or from our Keybinds page.
 *
 * Nothing here is a mixin: the binding is a real KeyMapping, the tick handler is Fabric's
 * client tick event, and the key that opens the menu is the key the game will report. If the
 * binding cannot be registered, {@link #failure()} carries the reason and the screens say so
 * in one line instead of promising a key that does nothing.
 */
@Environment(EnvType.CLIENT)
public final class Keybinds {
   public static final String OPEN_ID = "bind.open";
   public static final String UPDATE_ID = "bind.update";

   private static KeyMapping open;
   private static KeyMapping update;
   private static String failure = "";

   private Keybinds() {
   }

   /** Called once from the client initializer, before any screen is built. */
   public static void init() {
      try {
         KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("apexmenu", "aclinte"));
         open = KeyBindingHelper.registerKeyBinding(
            new KeyMapping("key.aclinte.open", InputConstants.Type.KEYSYM, InputConstants.KEY_RSHIFT, category));
         update = KeyBindingHelper.registerKeyBinding(
            new KeyMapping("key.aclinte.update", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), category));
         failure = "";
      } catch (Throwable t) {
         open = null;
         update = null;
         failure = t.getClass().getSimpleName() + (t.getMessage() == null ? "" : ": " + t.getMessage());
      }
      ClientTickEvents.END_CLIENT_TICK.register(Keybinds::tick);
   }

   private static void tick(Minecraft client) {
      if (client == null || open == null) {
         return;
      }
      while (open.consumeClick()) {
         // the menu is an in-game screen: at the title there is no world to sit over
         if (client.screen == null && client.level != null) {
            client.setScreen(new ApexPauseScreen());
         }
      }
      while (update != null && update.consumeClick()) {
         if (client.screen == null && client.level != null) {
            client.setScreen(new UpdateScreen(null));
         }
      }
   }

   private static KeyMapping of(String id) {
      if (OPEN_ID.equals(id)) {
         return open;
      }
      return UPDATE_ID.equals(id) ? update : null;
   }

   /** The key as the game names it right now ("RIGHT SHIFT"), or NONE when unbound. */
   public static String label(String id) {
      KeyMapping mapping = of(id);
      if (mapping == null) {
         return "UNAVAILABLE";
      }
      return mapping.isUnbound() ? "NONE" : mapping.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT);
   }

   public static boolean isBound(String id) {
      return of(id) != null;
   }

   /** Binds a key the player pressed, and writes it into options.txt like a vanilla change. */
   public static boolean bind(String id, InputConstants.Key key) {
      KeyMapping mapping = of(id);
      if (mapping == null) {
         return false;
      }
      mapping.setKey(key);
      Minecraft client = Minecraft.getInstance();
      if (client != null && client.options != null) {
         client.options.save();
      }
      return true;
   }

   public static boolean available() {
      return open != null;
   }

   public static String openLabel() {
      return label(OPEN_ID);
   }

   public static String failure() {
      return failure;
   }
}
