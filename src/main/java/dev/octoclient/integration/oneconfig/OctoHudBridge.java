package dev.octoclient.integration.oneconfig;

import dev.octoclient.config.ConfigManager;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.hud.HudModule;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class OctoHudBridge {
   private static final String WRAPPER = "org.polyfrost.oneconfig.api.hud.v1.OneConfigHudWrapper";
   private static final String COMPAT_HUD = "org.polyfrost.oneconfig.api.hud.v1.OneConfigHudCompat";
   private static final Map<Method, MethodHandle> DEFAULT_METHODS = new ConcurrentHashMap<>();
   private static final boolean PUBLISH_TO_ONECONFIG = true;
   private static boolean installed;
   private static final Map<HudModule, String> IDS = new ConcurrentHashMap<>();
   private static final Map<HudModule, Object> PUBLISHED = new ConcurrentHashMap<>();

   private OctoHudBridge() {
   }

   public static synchronized void install() {
      if (!installed) {
         installed = true;

         try {
            Class.forName("org.polyfrost.oneconfig.api.hud.v1.OneConfigHudWrapper");
         } catch (Throwable var4) {
            return;
         }

         Set<String> usedIds = new HashSet<>();

         for (HudModule module : ModuleManager.get().getHudModules()) {
            String id = "octoclient:" + slug(module.getName());
            if (!usedIds.add(id)) {
               id = "octoclient:" + slug(module.getClass().getSimpleName());
               usedIds.add(id);
            }

            IDS.put(module, id);
         }

         sync();
         hidePlaceholderBoxes();
         PolyTheme.report();
      }
   }

   public static synchronized void sync() {
      if (installed) {
         try {
            Class<?> wrapperType = Class.forName("org.polyfrost.oneconfig.api.hud.v1.OneConfigHudWrapper");
            Class<?> managerType = Class.forName("org.polyfrost.oneconfig.api.hud.v1.HudManager");
            Class<?> hudType = Class.forName("org.polyfrost.oneconfig.api.hud.v1.Hud");
            Object manager = managerType.getField("INSTANCE").get(null);
            Method removeHud = managerType.getMethod("removeHud", hudType, boolean.class);
            Method register = wrapperType.getMethod("register");
            Map<String, Object> knownById = new HashMap<>();
            Field idField = hudType.getField("id");

            for (Object hud : (Iterable)managerType.getMethod("getActiveInstances").invoke(manager)) {
               try {
                  knownById.put(String.valueOf(idField.get(hud)), hud);
               } catch (Throwable var16) {
               }
            }

            int added = 0;
            int removed = 0;

            for (HudModule module : ModuleManager.get().getHudModules()) {
               String id = IDS.get(module);
               if (id != null) {
                  boolean published = PUBLISHED.containsKey(module);
                  Object known = knownById.get(id);
                  if (module.isEnabled() && !published && known == null) {
                     Object wrapper = Proxy.newProxyInstance(
                        OctoHudBridge.class.getClassLoader(), new Class[]{wrapperType}, new OctoHudBridge.Handler(module, id)
                     );
                     register.invoke(wrapper);
                     PUBLISHED.put(module, wrapper);
                     added++;
                  } else if (!module.isEnabled() && known != null) {
                     removeHud.invoke(manager, known, true);
                     PUBLISHED.remove(module);
                     removed++;
                  }
               }
            }

            if (added > 0 || removed > 0) {
               System.out.println("[OctoClient] OneConfig HUD list: +" + added + " / -" + removed + " (now " + PUBLISHED.size() + " elements)");
            }
         } catch (Throwable var17) {
            System.err.println("[OctoClient] could not sync the HUD list: " + unwrap(var17));
         }
      }
   }

   public static void hidePlaceholderBoxes() {
      try {
         Class<?> managerClass = Class.forName("org.polyfrost.oneconfig.api.hud.v1.HudManager");
         Object manager = managerClass.getField("INSTANCE").get(null);
         if (!(managerClass.getMethod("getActiveInstances").invoke(manager) instanceof Iterable<?> huds)) {
            return;
         }

         Class<?> hudType = Class.forName("org.polyfrost.oneconfig.api.hud.v1.Hud");
         Method setBackground = hudType.getMethod("setShowBackground", boolean.class);
         int hidden = 0;
         int foreign = 0;

         for (Object hud : huds) {
            if (hud.getClass().getName().startsWith("org.polyfrost.oneconfig.api.hud.v1.OneConfigHudCompat")) {
               setBackground.invoke(hud, false);
               hidden++;
            } else {
               foreign++;
               System.out.println("[OctoClient] foreign OneConfig HUD: " + describe(hudType, hud));
            }
         }

         System.out.println("[OctoClient] OneConfig knows " + hidden + " bridged and " + foreign + " other HUD elements");
         System.out.println("[OctoClient] hid OneConfig's HUD background on " + hidden + " elements");
      } catch (Throwable var10) {
         System.err.println("[OctoClient] could not hide OneConfig's HUD placeholder boxes: " + var10);
      }
   }

   private static String describe(Class<?> hudType, Object hud) {
      StringBuilder line = new StringBuilder(hud.getClass().getSimpleName());

      for (String method : new String[]{"getName", "getModId", "getHidden", "getStaticWidth"}) {
         try {
            line.append(' ').append(method).append('=').append(hudType.getMethod(method).invoke(hud));
         } catch (Throwable var8) {
         }
      }

      return line.toString();
   }

   private static Throwable unwrap(Throwable t) {
      return t instanceof InvocationTargetException && t.getCause() != null ? t.getCause() : t;
   }

   private static String slug(String value) {
      return value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
   }

   private static final class Handler implements InvocationHandler {
      private final HudModule module;
      private final String id;

      Handler(HudModule module, String id) {
         this.module = module;
         this.id = id;
      }

      @Override
      public Object invoke(Object proxy, Method method, Object[] args) {
         String name = method.getName();
         if ("hashCode".equals(name)) {
            return System.identityHashCode(proxy);
         } else if ("equals".equals(name)) {
            return proxy == args[0];
         } else if ("toString".equals(name)) {
            return "OctoHud[" + this.id + "]";
         } else {
            try {
               switch (name) {
                  case "getId":
                     return this.id;
                  case "setId":
                     return null;
                  case "getName":
                     return this.module.getName();
                  case "setName":
                     return null;
                  case "getModId":
                     return "octoclient";
                  case "getX":
                     return this.module.x;
                  case "setX":
                     this.module.x = args == null ? 0.0F : asFloat(args[0]);
                     return null;
                  case "getY":
                     return this.module.y;
                  case "setY":
                     this.module.y = args == null ? 0.0F : asFloat(args[0]);
                     return null;
                  case "getScale":
                     return this.module.sizeSetting().getFloat();
                  case "setScale":
                     if (args != null) {
                        this.module.sizeSetting().setRaw((double)asFloat(args[0]));
                     }

                     return null;
                  case "getScaledWidth":
                     return this.module.width;
                  case "setScaledWidth":
                     this.module.width = args == null ? this.module.width : asFloat(args[0]);
                     return null;
                  case "getScaledHeight":
                     return this.module.height;
                  case "setScaledHeight":
                     this.module.height = args == null ? this.module.height : asFloat(args[0]);
                     return null;
                  case "getHidden":
                     return !this.module.isEnabled();
                  case "setHidden":
                     this.module.setEnabled(args == null || !Boolean.TRUE.equals(args[0]));
                     return null;
                  case "getSupportsScale":
                     return true;
                  case "getPlacementReady":
                     return true;
                  case "getOwnsPlacement":
                     return false;
                  case "save":
                  case "onDragEnd":
                     ConfigManager.save();
                     return null;
                  default:
                     return method.isDefault() ? invokeDefault(proxy, method, args) : null;
               }
            } catch (Throwable var7) {
               System.err.println("[OctoClient] HUD bridge '" + this.id + "' failed in " + name + ": " + var7);
               return null;
            }
         }
      }

      private static Object invokeDefault(Object proxy, Method method, Object[] args) throws Throwable {
         MethodHandle handle = OctoHudBridge.DEFAULT_METHODS.get(method);
         if (handle == null) {
            Class<?> declaring = method.getDeclaringClass();
            handle = MethodHandles.privateLookupIn(declaring, MethodHandles.lookup()).unreflectSpecial(method, declaring);
            OctoHudBridge.DEFAULT_METHODS.put(method, handle);
         }

         return handle.bindTo(proxy).invokeWithArguments(args == null ? new Object[0] : args);
      }

      private static float asFloat(Object value) {
         return value instanceof Number number ? number.floatValue() : 0.0F;
      }
   }
}
