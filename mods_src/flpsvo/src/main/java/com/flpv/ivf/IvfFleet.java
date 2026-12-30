package com.flpv.ivf;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Predicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class IvfFleet {
   public static final String API_CLASS = "ivf.forge.api.IvfFleetApi";
   private static String apiClassName = "ivf.forge.api.IvfFleetApi";
   private static final Logger LOG = LogManager.getLogger("flpv");
   private static final int MAX_ID = 60;
   private static final int MAX_KIT = 60;
   private static final int MAX_PAINT = 36;
   private static Class<?> api;
   private static boolean probed;
   private static volatile boolean forcedAbsent;
   private static volatile boolean optionalOff;
   private static final Object NO_METHOD = new Object();
   private static final Map<String, Object> METHODS = new ConcurrentHashMap<>();
   private static final Map<String, IvfFleet.Resolved[]> FAST = new ConcurrentHashMap<>();
   private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();
   private static final Map<String, IvfFleet.Model> MODELS = new ConcurrentHashMap<>();
   private static final Map<String, String> KIT_NAMES = new ConcurrentHashMap<>();
   private static final Map<String, String> KIT_PARTS = new ConcurrentHashMap<>();
   private static volatile Boolean availableCache;
   private static volatile List<String> idsCache = List.of();
   private static volatile long idsAt = Long.MIN_VALUE;
   private static Method glowMethod;
   private static boolean glowLooked;
   private static final Map<String, Object> ENTITY_METHODS = new ConcurrentHashMap<>();
   public static final double STEER_SIGN = 1.0;
   private static boolean botMethodsLooked;
   private static Method seatBotM;
   private static Method unseatBotM;
   private static Method driveBotM;
   private static Method driveInfoM;
   private static Method driveReverseM;
   private static Method headingM;
   private static Method botFireM;
   private static Method botFireKindM;
   private static Method wheelsLostM;
   private static Method driveLostM;
   private static Method trackedM;
   private static Method reloadingM;
   private static Method launcherBurstM;
   public static final int WEAPON_ANY = 0;
   public static final int WEAPON_LIGHT = 1;
   public static final int WEAPON_HEAVY = 2;
   private static final Object[] DRIVE_ARGS = new Object[5];
   public static final String NO_MARKINGS = "no-markings";
   private static final Class<?>[] HULL = new Class[]{Entity.class, double.class, double.class, double.class, double.class, double.class, double.class};

   private IvfFleet() {
   }

   private static synchronized Class<?> apiClass() {
      if (forcedAbsent) {
         return null;
      } else {
         if (!probed) {
            probed = true;
            Class var0 = null;

            try {
               var0 = Class.forName(apiClassName, true, IvfFleet.class.getClassLoader());
            } catch (Throwable var5) {
               try {
                  ClassLoader var2 = Thread.currentThread().getContextClassLoader();
                  if (var2 != null) {
                     var0 = Class.forName(apiClassName, true, var2);
                  }
               } catch (Throwable var4) {
               }
            }

            api = var0;
            if (var0 != null) {
               try {
                  LOG.info("IVF fleet API found, version {}", var0.getField("API_VERSION").get(null));
               } catch (Throwable var3) {
                  LOG.info("IVF fleet API found (no API_VERSION field)");
               }
            }
         }

         return api;
      }
   }

   private static Method method(String var0, Class<?>... var1) {
      if (forcedAbsent) {
         return null;
      } else {
         IvfFleet.Resolved[] var2 = FAST.get(var0);
         if (var2 != null) {
            for (IvfFleet.Resolved var6 : var2) {
               if (Arrays.equals((Object[])var6.params, (Object[])var1)) {
                  return var6.method;
               }
            }
         }

         Method var7 = resolve(var0, var1);
         if (var7 != null || apiClass() != null) {
            FAST.compute(var0, (var2x, var3) -> {
               IvfFleet.Resolved[] var4 = var3 == null ? new IvfFleet.Resolved[1] : Arrays.copyOf(var3, var3.length + 1);
               var4[var4.length - 1] = new IvfFleet.Resolved((Class<?>[])var1.clone(), var7);
               return var4;
            });
         }

         return var7;
      }
   }

   private static Method resolve(String var0, Class<?>... var1) {
      Class var2 = apiClass();
      if (var2 == null) {
         return null;
      } else {
         StringBuilder var3 = new StringBuilder(var0);

         for (Class var7 : var1) {
            var3.append(',').append(var7.getName());
         }

         return METHODS.computeIfAbsent(var3.toString(), var3x -> {
            try {
               Method var4 = var2.getMethod(var0, var1);

               try {
                  var4.setAccessible(true);
               } catch (Throwable var6) {
               }

               return var4;
            } catch (Throwable var7x) {
               return NO_METHOD;
            }
         }) instanceof Method var9 ? var9 : null;
      }
   }

   private static Method optional(String var0, Class<?>... var1) {
      return optionalOff ? null : method(var0, var1);
   }

   private static void warnOnce(String var0, Throwable var1) {
      if (WARNED.add(var0)) {
         Throwable var2 = var1 instanceof InvocationTargetException var3 && var3.getCause() != null ? var3.getCause() : var1;
         LOG.warn("IVF API call {} failed (further failures of this call are not logged): {}", var0, String.valueOf(var2), var2);
      }
   }

   private static Object call(Method var0, Object... var1) {
      if (var0 == null) {
         return null;
      } else {
         try {
            return var0.invoke(null, var1);
         } catch (Throwable var3) {
            warnOnce(var0.getName(), var3);
            return null;
         }
      }
   }

   private static String str(Object var0) {
      return var0 instanceof String var1 ? var1 : "";
   }

   private static List<String> strings(Object var0) {
      ArrayList var1 = new ArrayList();
      if (var0 instanceof Collection) {
         for (Object var4 : (Collection)var0) {
            if (var4 != null) {
               var1.add(var4.toString());
            }
         }
      }

      return var1;
   }

   public static boolean available() {
      Boolean var0 = availableCache;
      if (var0 != null) {
         return var0;
      } else {
         boolean var1 = apiClass() != null
            && method("modelIds") != null
            && method(
                  "spawn",
                  ServerLevel.class,
                  String.class,
                  String.class,
                  Collection.class,
                  double.class,
                  double.class,
                  double.class,
                  float.class,
                  CompoundTag.class
               )
               != null;
         availableCache = var1;
         return var1;
      }
   }

   public static void setForcedAbsentForTests(boolean var0) {
      forcedAbsent = var0;
      availableCache = null;
      resetCaches();
   }

   public static synchronized void setApiClassNameForTests(String var0) {
      apiClassName = var0 != null && !var0.isEmpty() ? var0 : "ivf.forge.api.IvfFleetApi";
      probed = false;
      api = null;
      METHODS.clear();
      FAST.clear();
      availableCache = null;
      resetCaches();
   }

   public static void setOptionalOffForTests(boolean var0) {
      optionalOff = var0;
      botMethodsLooked = false;
   }

   public static void resetCaches() {
      MODELS.clear();
      KIT_NAMES.clear();
      KIT_PARTS.clear();
      idsCache = List.of();
      idsAt = Long.MIN_VALUE;
      botMethodsLooked = false;
   }

   public static boolean forbidsHandheldWeapon(Entity var0) {
      if (var0 != null && var0.getVehicle() != null) {
         Method var1 = optional("forbidsHandheldWeapon", Entity.class);
         return var1 != null && Boolean.TRUE.equals(call(var1, var0));
      } else {
         return false;
      }
   }

   public static List<String> modelIds() {
      if (!available()) {
         return List.of();
      } else {
         long var0 = System.nanoTime();
         if (idsAt != Long.MIN_VALUE && var0 - idsAt < 1000000000L) {
            return idsCache;
         } else {
            List<String> var2 = strings(call(method("modelIds")));
            ArrayList<String> var3 = new ArrayList<>();

            for (String var5 : var2) {
               if (var5.length() > 60) {
                  warnOnce("longid:" + var5, new IllegalArgumentException("model id longer than 60 characters: " + var5));
               } else if (!var5.isBlank() && !var3.contains(var5)) {
                  var3.add(var5);
               }
            }

            idsCache = Collections.unmodifiableList(var3);
            idsAt = var0;
            return idsCache;
         }
      }
   }

   public static String stateKey() {
      if (!available()) {
         return "absent";
      } else {
         List var0 = modelIds();
         return "ok:" + var0.size() + ":" + var0.hashCode();
      }
   }

   public static boolean hasModel(String var0) {
      return var0 != null && modelIds().contains(var0);
   }

   public static Set<String> families() {
      LinkedHashSet var0 = new LinkedHashSet();

      for (String var2 : modelIds()) {
         IvfFleet.Model var3 = model(var2);
         if (var3 != null && !var3.family().isBlank()) {
            var0.add(var3.family().toLowerCase(Locale.ROOT));
         }
      }

      return var0;
   }

   public static IvfFleet.Model model(String var0) {
      if (var0 != null && !var0.isEmpty() && available()) {
         IvfFleet.Model var1 = MODELS.get(var0);
         if (var1 != null) {
            return var1;
         } else if (!modelIds().contains(var0)) {
            return null;
         } else {
            try {
               String var2 = str(call(method("name", String.class), var0));
               double[] var3 = new double[]{3.0, 3.0, 6.0};
               if (call(method("size", String.class), var0) instanceof double[] var5 && var5.length >= 3) {
                  var3 = new double[]{Math.max(1.0, var5[0]), Math.max(1.0, var5[1]), Math.max(2.0, var5[2])};
               }

               int var6 = call(method("seats", String.class), var0) instanceof Number var7 ? Math.max(1, var7.intValue()) : 2;
               ArrayList<String> var15 = new ArrayList<>();

               for (String var9 : strings(call(method("paintIds", String.class), var0))) {
                  if (var9.length() <= 36) {
                     var15.add(var9);
                  }
               }

               LinkedHashMap<String, String> var16 = new LinkedHashMap<>();
               LinkedHashMap<String, String> var17 = new LinkedHashMap<>();

               for (String var11 : var15) {
                  String var12 = str(call(method("paintName", String.class, String.class), var0, var11));
                  var16.put(var11, IvfRules.clipName(var12.isBlank() ? var11 : var12));
                  var17.put(var11, str(call(method("paintTexture", String.class, String.class), var0, var11)));
               }

               ArrayList<String> var18 = new ArrayList<>();

               for (String var21 : strings(call(method("kitIds", String.class), var0))) {
                  if (var21.length() <= 60) {
                     var18.add(var21);
                  }
               }

               IvfFleet.Model var20 = new IvfFleet.Model(
                  var0,
                  IvfRules.clipName(var2.isBlank() ? var0 : var2),
                  str(call(method("family", String.class), var0)),
                  str(call(method("vehicleClass", String.class), var0)),
                  str(call(method("side", String.class), var0)),
                  var6,
                  var3,
                  str(call(method("icon", String.class), var0)),
                  List.copyOf(var15),
                  var16,
                  var17,
                  List.copyOf(var18)
               );
               MODELS.put(var0, var20);
               return var20;
            } catch (Throwable var13) {
               warnOnce("model:" + var0, var13);
               return null;
            }
         }
      } else {
         return null;
      }
   }

   public static String name(String var0) {
      IvfFleet.Model var1 = model(var0);
      return var1 == null ? var0 : var1.name();
   }

   public static String icon(String var0) {
      IvfFleet.Model var1 = model(var0);
      return var1 == null ? "" : var1.icon();
   }

   public static double[] size(String var0) {
      IvfFleet.Model var1 = model(var0);
      return var1 == null ? new double[]{3.0, 3.0, 6.0} : (double[])var1.size().clone();
   }

   public static String kitName(String var0) {
      if (var0 != null && available()) {
         return KIT_NAMES.computeIfAbsent(var0, var0x -> {
            String var1 = str(call(method("kitName", String.class), var0x));
            return IvfRules.clipName(var1.isBlank() ? var0x : var1);
         });
      } else {
         return var0 == null ? "" : var0;
      }
   }

   public static String kitIvPartId(String var0) {
      return var0 != null && available() ? KIT_PARTS.computeIfAbsent(var0, var0x -> str(call(method("kitIvPartId", String.class), var0x))) : "";
   }

   public static Entity spawn(
      ServerLevel var0, String var1, String var2, Collection<String> var3, double var4, double var6, double var8, float var10, CompoundTag var11
   ) {
      if (var0 != null && var1 != null && available()) {
         return call(
               method(
                  "spawn",
                  ServerLevel.class,
                  String.class,
                  String.class,
                  Collection.class,
                  double.class,
                  double.class,
                  double.class,
                  float.class,
                  CompoundTag.class
               ),
               var0,
               var1,
               var2 != null && !var2.isEmpty() ? var2 : null,
               var3 == null ? null : new ArrayList(var3),
               var4,
               var6,
               var8,
               var10,
               var11
            ) instanceof Entity var13
            ? var13
            : null;
      } else {
         return null;
      }
   }

   private static Method exhibitMethod() {
      return optional("spawnExhibit", ServerLevel.class, String.class, String.class, Collection.class, double.class, double.class, double.class, float.class);
   }

   public static boolean canExhibit() {
      return available() && exhibitMethod() != null;
   }

   public static Entity spawnExhibit(ServerLevel var0, String var1, String var2, Collection<String> var3, double var4, double var6, double var8, float var10) {
      if (var0 != null && var1 != null && available()) {
         return call(
               exhibitMethod(), var0, var1, var2 != null && !var2.isEmpty() ? var2 : null, var3 == null ? null : new ArrayList(var3), var4, var6, var8, var10
            ) instanceof Entity var12
            ? var12
            : null;
      } else {
         return null;
      }
   }

   public static CompoundTag save(Entity var0) {
      if (var0 != null && available()) {
         return call(method("save", Entity.class), var0) instanceof CompoundTag var1 ? var1 : null;
      } else {
         return null;
      }
   }

   public static boolean isIvfVehicle(Entity var0) {
      return var0 != null && available() ? Boolean.TRUE.equals(call(method("isIvfVehicle", Entity.class), var0)) : false;
   }

   public static boolean isExhibit(Entity var0) {
      if (var0 != null && available()) {
         Method var1 = optional("isExhibit", Entity.class);
         return var1 != null && Boolean.TRUE.equals(call(var1, var0));
      } else {
         return false;
      }
   }

   public static String modelId(Entity var0) {
      return var0 != null && available() ? str(call(method("modelId", Entity.class), var0)) : "";
   }

   public static String paintId(Entity var0) {
      return var0 != null && available() ? str(call(method("paintId", Entity.class), var0)) : "";
   }

   public static void setPaint(Entity var0, String var1) {
      if (var0 != null && var1 != null && !var1.isEmpty() && available()) {
         call(method("setPaint", Entity.class, String.class), var0, var1);
      }
   }

   public static Set<String> kitIds(Entity var0) {
      return (Set<String>)(var0 != null && available() ? new LinkedHashSet<>(strings(call(method("kitIds", Entity.class), var0))) : Set.of());
   }

   public static void setKits(Entity var0, Collection<String> var1) {
      if (var0 != null && available()) {
         call(method("setKits", Entity.class, Collection.class), var0, var1 == null ? List.of() : new ArrayList(var1));
      }
   }

   public static boolean isDestroyed(Entity var0) {
      return var0 != null && available() ? Boolean.TRUE.equals(call(method("isDestroyed", Entity.class), var0)) : false;
   }

   public static boolean hasOccupants(Entity var0) {
      return var0 != null && available() ? Boolean.TRUE.equals(call(method("hasOccupants", Entity.class), var0)) : false;
   }

   public static UUID lastAttacker(Entity var0) {
      if (var0 != null && available()) {
         Method var1 = optional("lastAttacker", Entity.class);
         return var1 != null && call(var1, var0) instanceof UUID var2 ? var2 : null;
      } else {
         return null;
      }
   }

   public static boolean isWreck(Entity var0) {
      if (var0 != null && available()) {
         Method var1 = optional("isWreck", Entity.class);
         return var1 != null && Boolean.TRUE.equals(call(var1, var0));
      } else {
         return false;
      }
   }

   public static int startFire(ServerLevel var0, double var1, double var3, double var5, int var7, int var8, boolean var9) {
      if (var0 != null && available()) {
         Method var10 = optional("startFire", ServerLevel.class, double.class, double.class, double.class, int.class, int.class, boolean.class);
         return var10 != null && call(var10, var0, var1, var3, var5, var7, var8, var9) instanceof Integer var11 ? var11 : -1;
      } else {
         return -1;
      }
   }

   public static boolean stopFire(ServerLevel var0, int var1) {
      if (var0 != null && available()) {
         Method var2 = optional("stopFire", ServerLevel.class, int.class);
         return var2 != null && Boolean.TRUE.equals(call(var2, var0, var1));
      } else {
         return false;
      }
   }

   public static int stopFiresNear(ServerLevel var0, double var1, double var3, double var5) {
      if (var0 != null && available()) {
         Method var7 = optional("stopFiresNear", ServerLevel.class, double.class, double.class, double.class);
         return var7 != null && call(var7, var0, var1, var3, var5) instanceof Integer var8 ? var8 : -1;
      } else {
         return -1;
      }
   }

   public static List<double[]> fires(ServerLevel var0) {
      if (var0 != null && available()) {
         Method var1 = optional("fires", ServerLevel.class);
         return var1 != null && call(var1, var0) instanceof List var2 ? var2 : null;
      } else {
         return null;
      }
   }

   public static int crashFlight(ServerLevel var0, double var1, double var3, double var5, double var7, double var9, double var11) {
      if (var0 != null && available()) {
         Method var13 = optional("crashFlight", ServerLevel.class, double.class, double.class, double.class, double.class, double.class, double.class);
         return var13 != null && call(var13, var0, var1, var3, var5, var7, var9, var11) instanceof Integer var14 ? var14 : -1;
      } else {
         return -1;
      }
   }

   public static double[] crashFlightState(int var0) {
      Method var1 = available() ? optional("crashFlightState", int.class) : null;
      return var1 != null && call(var1, var0) instanceof double[] var2 ? var2 : null;
   }

   public static Entity crashFlightEntity(int var0) {
      Method var1 = available() ? optional("crashFlightEntity", int.class) : null;
      return var1 != null && call(var1, var0) instanceof Entity var2 ? var2 : null;
   }

   public static void stopCrashFlight(int var0) {
      Method var1 = available() ? optional("stopCrashFlight", int.class) : null;
      if (var1 != null) {
         call(var1, var0);
      }
   }

   public static List<double[]> glowLights() {
      if (!glowLooked) {
         glowLooked = true;
         glowMethod = optional("glowLights");
      }

      if (glowMethod == null) {
         return Collections.emptyList();
      } else {
         return call(glowMethod) instanceof List var0 ? var0 : Collections.emptyList();
      }
   }

   public static List<ServerPlayer> crewOf(Entity var0) {
      ArrayList var1 = new ArrayList();
      if (var0 == null) {
         return var1;
      } else {
         for (Entity var3 : var0.getPassengers()) {
            if (var3 instanceof ServerPlayer var4 && !var1.contains(var4)) {
               var1.add(var4);
            }
         }

         return var1;
      }
   }

   public static boolean isOverturned(Entity var0) {
      return var0 != null && available() ? Boolean.TRUE.equals(call(method("isOverturned", Entity.class), var0)) : false;
   }

   public static void remove(Entity var0) {
      if (var0 != null && available()) {
         try {
            var0.ejectPassengers();
         } catch (Throwable var2) {
         }

         call(method("remove", Entity.class), var0);
      }
   }

   public static Entity find(ServerLevel var0, UUID var1) {
      if (var0 != null && var1 != null && available()) {
         return call(method("find", ServerLevel.class, UUID.class), var0, var1) instanceof Entity var2 ? var2 : null;
      } else {
         return null;
      }
   }

   public static void resupply(Entity var0) {
      if (var0 != null && available()) {
         call(method("resupply", Entity.class), var0);
      }
   }

   public static boolean setDisplayMode(Entity var0, boolean var1) {
      Method var2 = optional("setDisplayMode", Entity.class, boolean.class);
      if (var0 != null && var2 != null) {
         call(var2, var0, var1);
         return true;
      } else {
         return false;
      }
   }

   public static boolean seatDriver(Entity var0, ServerPlayer var1) {
      if (var0 != null && var1 != null) {
         Method var2 = optional("seatDriver", Entity.class, ServerPlayer.class);
         if (var2 != null) {
            Object var3 = call(var2, var0, var1);
            if (Boolean.TRUE.equals(var3)) {
               return true;
            }

            if (var3 != null) {
               return false;
            }
         }

         try {
            var1.stopRiding();
            return var1.startRiding(var0, true);
         } catch (Throwable var4) {
            warnOnce("startRiding", var4);
            return false;
         }
      } else {
         return false;
      }
   }

   public static double[] cargoBed(Entity var0) {
      if (var0 != null && available()) {
         Method var1 = optional("cargoBed", Entity.class);
         return var1 != null && call(var1, var0) instanceof double[] var2 ? var2 : null;
      } else {
         return null;
      }
   }

   public static Vec3 worldPoint(Entity var0, double var1, double var3, double var5) {
      if (var0 != null && available()) {
         Method var7 = optional("worldPoint", Entity.class, double.class, double.class, double.class);
         return var7 != null && call(var7, var0, var1, var3, var5) instanceof Vec3 var8 ? var8 : null;
      } else {
         return null;
      }
   }

   public static float headingYaw(Entity var0) {
      if (var0 != null && available()) {
         Method var1 = optional("headingYaw", Entity.class);
         return var1 != null && call(var1, var0) instanceof Float var2 ? var2 : Float.NaN;
      } else {
         return Float.NaN;
      }
   }

   public static double[] renderedPose(Entity var0, float var1) {
      if (var0 != null && available()) {
         Method var2 = optional("renderedPose", Entity.class, float.class);
         return var2 != null && call(var2, var0, var1) instanceof double[] var3 && var3.length >= 7 ? var3 : null;
      } else {
         return null;
      }
   }

   public static double speed(Entity var0) {
      if (var0 != null && available()) {
         Method var1 = optional("speed", Entity.class);
         return var1 != null && call(var1, var0) instanceof Double var2 ? var2 : 0.0;
      } else {
         return 0.0;
      }
   }

   public static void setCargo(Entity var0, int var1) {
      if (var0 != null && available()) {
         Method var2 = optional("setCargo", Entity.class, int.class);
         if (var2 != null) {
            call(var2, var0, Math.max(0, var1));
         }
      }
   }

   public static boolean setFuel(Entity var0, double var1) {
      if (var0 != null && available()) {
         Method var3 = optional("setFuel", Entity.class, double.class);
         double var4 = Double.isNaN(var1) ? 0.0 : Math.max(0.0, Math.min(1.0, var1));
         return var3 != null && Boolean.TRUE.equals(call(var3, var0, var4));
      } else {
         return false;
      }
   }

   public static boolean alarm(Entity var0, int var1) {
      if (var0 != null && var1 > 0 && available()) {
         Method var2 = optional("alarm", Entity.class, int.class);
         return var2 != null && Boolean.TRUE.equals(call(var2, var0, var1));
      } else {
         return false;
      }
   }

   public static Entity vehicleOf(Entity var0) {
      if (var0 != null && available()) {
         Method var1 = optional("vehicleOf", Entity.class);
         if (var1 != null && call(var1, var0) instanceof Entity var4) {
            return var4;
         } else if (isIvfVehicle(var0)) {
            return var0;
         } else {
            Entity var2 = var0.getRootVehicle();
            return var2 != var0 && isIvfVehicle(var2) ? var2 : null;
         }
      } else {
         return null;
      }
   }

   public static Entity ridden(Player var0) {
      if (var0 != null && available()) {
         Entity var1 = var0.getVehicle();
         if (var1 == null) {
            return null;
         } else {
            Method var2 = optional("vehicleOf", Entity.class);
            if (var2 != null && call(var2, var1) instanceof Entity var5) {
               return var5;
            } else if (isIvfVehicle(var1)) {
               return var1;
            } else {
               Entity var3 = var1.getRootVehicle();
               return var3 != var1 && isIvfVehicle(var3) ? var3 : null;
            }
         }
      } else {
         return null;
      }
   }

   public static Entity weaponCarrier(DamageSource var0) {
      if (var0 != null && available()) {
         return call(optional("weaponCarrier", DamageSource.class), var0) instanceof Entity var1 ? var1 : null;
      } else {
         return null;
      }
   }

   public static double weaponCalibre(DamageSource var0) {
      if (var0 != null && available()) {
         return call(optional("weaponCalibre", DamageSource.class), var0) instanceof Number var1 ? var1.doubleValue() : 0.0;
      } else {
         return 0.0;
      }
   }

   public static String weaponMunition(DamageSource var0) {
      return var0 != null && available() ? str(call(optional("weaponMunition", DamageSource.class), var0)) : "";
   }

   public static Entity nearest(ServerLevel var0, Vec3 var1, double var2) {
      if (var0 != null && var1 != null && available()) {
         Entity var4 = null;
         double var5 = var2 * var2;

         for (Entity var8 : var0.getEntitiesOfClass(Entity.class, new AABB(var1, var1).inflate(var2 + 6.0), var0x -> !var0x.isRemoved() && isIvfVehicle(var0x))) {
            double var9 = var8.position().distanceToSqr(var1);
            if (var9 < var5) {
               var5 = var9;
               var4 = var8;
            }
         }

         return var4;
      } else {
         return null;
      }
   }

   public static boolean hasOtherRider(Entity var0, Player var1) {
      if (var0 == null) {
         return false;
      } else {
         for (Entity var3 : var0.getPassengers()) {
            if (var3 != var1) {
               return true;
            }
         }

         if (var0.level() instanceof ServerLevel var5) {
            for (ServerPlayer var4 : var5.players()) {
               if (var4 != var1 && ridden(var4) == var0) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   public static List<String> seatRoles(String var0) {
      if (var0 != null && !var0.isEmpty() && available()) {
         Method var1 = optional("seatRoles", String.class);
         if (var1 == null) {
            return null;
         } else {
            Object var2 = call(var1, var0);
            return var2 instanceof List ? strings(var2) : null;
         }
      } else {
         return null;
      }
   }

   private static Method entityMethod(Entity var0, String var1, Class<?>... var2) {
      Class var3 = var0.getClass();
      StringBuilder var4 = new StringBuilder(var3.getName()).append('#').append(var1);

      for (Class var8 : var2) {
         var4.append(',').append(var8.getName());
      }

      return ENTITY_METHODS.computeIfAbsent(var4.toString(), var3x -> {
         try {
            return var3.getMethod(var1, var2);
         } catch (Throwable var5) {
            return NO_METHOD;
         }
      }) instanceof Method var10 ? var10 : null;
   }

   public static boolean mountSeat(Entity var0, ServerPlayer var1, int var2) {
      if (var0 != null && var1 != null) {
         Method var3 = entityMethod(var0, "mount", Player.class, int.class);

         try {
            return var3 == null ? var1.startRiding(var0) : Boolean.TRUE.equals(var3.invoke(var0, var1, var2)) && var1.getVehicle() == var0;
         } catch (Throwable var5) {
            warnOnce("mount", var5);
            return false;
         }
      } else {
         return false;
      }
   }

   public static int seatOf(Entity var0, Entity var1) {
      if (var0 != null && var1 != null) {
         Method var2 = entityMethod(var0, "seat", Entity.class);
         if (var2 == null) {
            return -1;
         } else {
            try {
               return var2.invoke(var0, var1) instanceof Number var3 ? var3.intValue() : -1;
            } catch (Throwable var5) {
               return -1;
            }
         }
      } else {
         return -1;
      }
   }

   public static String markings(Entity var0) {
      if (var0 != null && available()) {
         Method var1 = optional("markings", Entity.class);
         return var1 != null && call(var1, var0) instanceof CompoundTag var2 ? (var2.isEmpty() ? "" : var2.toString()) : null;
      } else {
         return null;
      }
   }

   public static boolean setMarkings(Entity var0, String var1) {
      if (var0 != null && available()) {
         Method var2 = optional("setMarkings", Entity.class, CompoundTag.class);
         if (var2 == null) {
            return false;
         } else {
            CompoundTag var3 = new CompoundTag();
            if (var1 != null && !var1.isBlank()) {
               try {
                  var3 = TagParser.parseTag(var1);
               } catch (Exception var5) {
                  warnOnce("setMarkings parse", var5);
                  return false;
               }
            }

            call(var2, var0, var3);
            return true;
         }
      } else {
         return false;
      }
   }

   public static String openMarkingEditor(ServerPlayer var0, Entity var1) {
      if (var0 != null && var1 != null && available()) {
         Method var2 = optional("openMarkingEditor", ServerPlayer.class, Entity.class);
         if (var2 == null) {
            return "no-markings";
         } else {
            return call(var2, var0, var1) instanceof String var4 ? var4 : null;
         }
      } else {
         return "no-markings";
      }
   }

   public static String cages(Entity var0) {
      if (var0 != null && available()) {
         Method var1 = optional("cages", Entity.class);
         return var1 != null && call(var1, var0) instanceof CompoundTag var2 ? (var2.isEmpty() ? "" : var2.toString()) : null;
      } else {
         return null;
      }
   }

   public static boolean setCages(Entity var0, String var1) {
      if (var0 != null && available()) {
         Method var2 = optional("setCages", Entity.class, CompoundTag.class);
         if (var2 == null) {
            return false;
         } else {
            CompoundTag var3 = new CompoundTag();
            if (var1 != null && !var1.isBlank()) {
               try {
                  var3 = TagParser.parseTag(var1);
               } catch (Exception var5) {
                  warnOnce("setCages parse", var5);
                  return false;
               }
            }

            call(var2, var0, var3);
            return true;
         }
      } else {
         return false;
      }
   }

   public static String openCageEditor(ServerPlayer var0, Entity var1) {
      if (var0 != null && var1 != null && available()) {
         Method var2 = optional("openCageEditor", ServerPlayer.class, Entity.class);
         if (var2 == null) {
            return "no-markings";
         } else {
            return call(var2, var0, var1) instanceof String var3 ? var3 : null;
         }
      } else {
         return "no-markings";
      }
   }

   public static void installCageListener(BiConsumer<Entity, CompoundTag> var0) {
      Method var1 = available() ? optional("setCageListener", BiConsumer.class) : null;
      if (var1 != null) {
         call(var1, var0);
      }
   }

   public static boolean installMarkingHooks(BiFunction<ServerPlayer, Entity, String> var0, BiConsumer<Entity, CompoundTag> var1) {
      if (!available()) {
         return false;
      } else {
         Method var2 = optional("setMarkingGate", BiFunction.class);
         Method var3 = optional("setMarkingListener", BiConsumer.class);
         if (var2 != null && var3 != null) {
            call(var2, var0);
            call(var3, var1);
            return true;
         } else {
            return false;
         }
      }
   }

   public static void installSafeZoneGate(Predicate<Entity> var0) {
      Method var1 = available() ? optional("setSafeZoneGate", Predicate.class) : null;
      if (var1 != null) {
         call(var1, var0);
      }
   }

   public static void installMarkingCharge(BiFunction<ServerPlayer, Integer, String> var0) {
      Method var1 = available() ? optional("setMarkingCharge", BiFunction.class) : null;
      if (var1 != null) {
         call(var1, var0);
      }
   }

   public static void installCageCharge(BiFunction<ServerPlayer, Integer, String> var0) {
      Method var1 = available() ? optional("setCageCharge", BiFunction.class) : null;
      if (var1 != null) {
         call(var1, var0);
      }
   }

   public static int apiVersion() {
      Class var0 = apiClass();
      if (var0 == null) {
         return 0;
      } else {
         try {
            return var0.getField("API_VERSION").get(null) instanceof Number var1 ? var1.intValue() : 0;
         } catch (Throwable var3) {
            return 0;
         }
      }
   }

   private static void lookBotMethods() {
      if (!botMethodsLooked) {
         botMethodsLooked = true;
         seatBotM = optional("seatBot", Entity.class, LivingEntity.class, int.class);
         unseatBotM = optional("unseatBot", Entity.class, LivingEntity.class);
         driveBotM = optional("driveBot", Entity.class, double.class, double.class, double.class, boolean.class);
         driveInfoM = optional("driveInfo", Entity.class);
         driveReverseM = optional("driveBotReverse", Entity.class, boolean.class);
         headingM = optional("headingYaw", Entity.class);
         botFireM = optional("botFire", Entity.class, LivingEntity.class, double.class, double.class, double.class, boolean.class);
         botFireKindM = optional("botFire", Entity.class, LivingEntity.class, double.class, double.class, double.class, int.class, boolean.class);
         wheelsLostM = optional("wheelsLost", Entity.class);
         driveLostM = optional("driveLost", Entity.class);
         trackedM = optional("tracked", String.class);
         reloadingM = optional("weaponReloading", Entity.class);
         launcherBurstM = optional(
            "launcherBurst", ServerLevel.class, String.class, double.class, double.class, double.class, double.class, double.class, double.class
         );
      }
   }

   public static boolean weaponReloading(Entity var0) {
      if (var0 != null && available()) {
         lookBotMethods();
         return reloadingM != null && Boolean.TRUE.equals(call(reloadingM, var0));
      } else {
         return false;
      }
   }

   public static boolean launcherBurst(ServerLevel var0, String var1, double var2, double var4, double var6, double var8, double var10, double var12) {
      if (var0 != null && available()) {
         lookBotMethods();
         if (launcherBurstM == null) {
            return false;
         } else {
            call(launcherBurstM, var0, var1, var2, var4, var6, var8, var10, var12);
            return true;
         }
      } else {
         return false;
      }
   }

   public static boolean blast(Level var0, double var1, double var3, double var5, double var7, String var9, boolean var10) {
      if (var0 != null && var0.isClientSide && available()) {
         Method var11 = optional("blast", Level.class, double.class, double.class, double.class, double.class, String.class, boolean.class);
         return var11 != null && Boolean.TRUE.equals(call(var11, var0, var1, var3, var5, var7, var9, var10));
      } else {
         return false;
      }
   }

   public static boolean mortarBomb(ServerLevel var0, LivingEntity var1, boolean var2, Vec3 var3) {
      if (!available()) {
         return false;
      } else {
         Method var4 = optional("mortarBomb", ServerLevel.class, LivingEntity.class, boolean.class, double.class, double.class, double.class);
         return var4 != null && Boolean.TRUE.equals(call(var4, var0, var1, var2, var3.x, var3.y, var3.z));
      }
   }

   public static boolean hasHull(Entity var0) {
      return var0 != null && !var0.isRemoved() && var0.getClass().getName().startsWith("ivf.forge.vehicle.") && available() && hullM() != null;
   }

   private static Method hullM() {
      return optional("hull", HULL);
   }

   public static double[] hull(Entity var0, Vec3 var1, Vec3 var2) {
      return call(hullM(), var0, var1.x, var1.y, var1.z, var2.x, var2.y, var2.z) instanceof double[] var3
            && var3.length >= 8
         ? var3
         : null;
   }

   public static Vec3 pointMotion(Entity var0, Vec3 var1) {
      Method var2 = optional("pointMotion", Entity.class, double.class, double.class, double.class);
      return call(var2, var0, var1.x, var1.y, var1.z) instanceof double[] var3 && var3.length >= 3
         ? new Vec3(var3[0], var3[1], var3[2])
         : Vec3.ZERO;
   }

   public static double fragment(Entity var0, DamageSource var1, float var2, Vec3 var3, Vec3 var4, boolean var5) {
      Method var6 = optional(
         "fragment",
         Entity.class,
         DamageSource.class,
         float.class,
         double.class,
         double.class,
         double.class,
         double.class,
         double.class,
         double.class,
         boolean.class
      );
      return call(var6, var0, var1, var2, var3.x, var3.y, var3.z, var4.x, var4.y, var4.z, var5) instanceof Double var7
         ? var7
         : -1.0;
   }

   public static List<Entity> hullsNear(Entity var0, AABB var1) {
      return var0.level().getEntities(var0, var1.inflate(9.0), var1x -> var1x.getBoundingBox().intersects(var1) && hasHull(var1x));
   }

   public static boolean hasWheels() {
      return available() && optional("wheelOver", Entity.class, double.class, double.class, double.class, double.class, double.class) != null;
   }

   public static List<Entity> vehicles(ServerLevel var0) {
      return call(optional("vehicles", ServerLevel.class), var0) instanceof List var1 ? var1 : List.of();
   }

   public static boolean wheelOver(Entity var0, Vec3 var1, double var2, double var4) {
      Method var6 = optional("wheelOver", Entity.class, double.class, double.class, double.class, double.class, double.class);
      return Boolean.TRUE.equals(call(var6, var0, var1.x, var1.y, var1.z, var2, var4));
   }

   public static boolean canFireKind() {
      if (!available()) {
         return false;
      } else {
         lookBotMethods();
         return botFireKindM != null;
      }
   }

   public static boolean botFire(Entity var0, LivingEntity var1, double var2, double var4, double var6, int var8, boolean var9) {
      if (var0 != null && var1 != null) {
         lookBotMethods();
         if (!available()) {
            return false;
         } else if (botFireKindM == null) {
            return botFire(var0, var1, var2, var4, var6, var9);
         } else {
            try {
               return Boolean.TRUE.equals(botFireKindM.invoke(null, var0, var1, var2, var4, var6, var8, var9));
            } catch (Throwable var11) {
               warnOnce("botFireKind", var11);
               return false;
            }
         }
      } else {
         return false;
      }
   }

   public static boolean isTrackedModel(String var0) {
      if (var0 != null && !var0.isEmpty() && available()) {
         lookBotMethods();
         return trackedM != null && Boolean.TRUE.equals(call(trackedM, var0));
      } else {
         return false;
      }
   }

   public static int wheelsLost(Entity var0) {
      if (var0 != null && available()) {
         lookBotMethods();
         return wheelsLostM != null && call(wheelsLostM, var0) instanceof Number var1 ? var1.intValue() : 0;
      } else {
         return 0;
      }
   }

   public static boolean driveLost(Entity var0) {
      if (var0 != null && available()) {
         lookBotMethods();
         return driveLostM != null && Boolean.TRUE.equals(call(driveLostM, var0));
      } else {
         return false;
      }
   }

   public static boolean isCrippled(Entity var0) {
      return var0 != null && (isWreck(var0) || isDestroyed(var0) || wheelsLost(var0) > 0 || driveLost(var0));
   }

   public static boolean canFireBot() {
      if (!available()) {
         return false;
      } else {
         lookBotMethods();
         return botFireM != null;
      }
   }

   public static boolean botFire(Entity var0, LivingEntity var1, double var2, double var4, double var6, boolean var8) {
      if (var0 != null && var1 != null) {
         lookBotMethods();
         if (botFireM != null && available()) {
            try {
               return Boolean.TRUE.equals(botFireM.invoke(null, var0, var1, var2, var4, var6, var8));
            } catch (Throwable var10) {
               warnOnce("botFire", var10);
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean canDriveBot() {
      if (!available()) {
         return false;
      } else {
         lookBotMethods();
         return driveBotM != null && driveInfoM != null;
      }
   }

   public static boolean seatBot(Entity var0, LivingEntity var1, int var2) {
      if (var0 != null && var1 != null && available()) {
         lookBotMethods();
         return seatBotM != null && Boolean.TRUE.equals(call(seatBotM, var0, var1, var2));
      } else {
         return false;
      }
   }

   public static void unseatBot(Entity var0, LivingEntity var1) {
      if (var0 != null && var1 != null) {
         lookBotMethods();
         if (unseatBotM != null && available()) {
            call(unseatBotM, var0, var1);
         } else {
            var1.stopRiding();
         }
      }
   }

   public static void driveBot(Entity var0, double var1, double var3, double var5, boolean var7) {
      if (var0 != null) {
         lookBotMethods();
         if (driveBotM != null && available()) {
            Object[] var8 = DRIVE_ARGS;
            var8[0] = var0;
            var8[1] = Math.max(0.0, Math.min(1.0, var1));
            var8[2] = Math.max(-1.0, Math.min(1.0, var3 * 1.0));
            var8[3] = Math.max(0.0, Math.min(1.0, var5));
            var8[4] = var7;

            try {
               driveBotM.invoke(null, var8);
            } catch (Throwable var13) {
               warnOnce("driveBot", var13);
            } finally {
               var8[0] = null;
            }
         }
      }
   }

   public static double[] driveInfo(Entity var0) {
      if (var0 == null) {
         return null;
      } else {
         lookBotMethods();
         if (driveInfoM != null && available()) {
            try {
               return driveInfoM.invoke(null, var0) instanceof double[] var1 && var1.length >= 6 ? var1 : null;
            } catch (Throwable var3) {
               warnOnce("driveInfo", var3);
               return null;
            }
         } else {
            return null;
         }
      }
   }

   public static boolean driveBotReverse(Entity var0, boolean var1) {
      if (var0 == null) {
         return false;
      } else {
         lookBotMethods();
         if (driveReverseM != null && available()) {
            try {
               driveReverseM.invoke(null, var0, var1);
               return true;
            } catch (Throwable var3) {
               warnOnce("driveBotReverse", var3);
               return false;
            }
         } else {
            return false;
         }
      }
   }

   public static float headingYawFast(Entity var0) {
      if (var0 == null) {
         return Float.NaN;
      } else {
         lookBotMethods();
         if (headingM != null && available()) {
            try {
               return headingM.invoke(null, var0) instanceof Float var1 ? var1 : Float.NaN;
            } catch (Throwable var3) {
               return Float.NaN;
            }
         } else {
            return Float.NaN;
         }
      }
   }

   public record Model(
      String id,
      String name,
      String family,
      String vehicleClass,
      String side,
      int seats,
      double[] size,
      String icon,
      List<String> paints,
      Map<String, String> paintNames,
      Map<String, String> paintTextures,
      List<String> kits
   ) {
   }

   private record Resolved(Class<?>[] params, Method method) {
   }
}
