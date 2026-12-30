package com.flpv.compat.emf;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.joml.Vector3f;

public final class EmfPoses {
   public static final String TACZ = "tacz";
   public static final String PARCOOL = "parcool";
   public static final String PRONE = "prone";
   public static final String EXECUTION = "execution";
   private static final Map<UUID, Map<String, EmfPoses.Saved>> BY_SOURCE = new HashMap<>();
   private static final Map<String, Integer> PRIORITY = Map.of("tacz", 0, "parcool", 10, "prone", 20, "execution", 30);
   private static long lastCleanupMs;

   private EmfPoses() {
   }

   static void cleanupIfNeeded() {
      long var0 = System.currentTimeMillis();
      if (var0 - lastCleanupMs >= 5000L) {
         lastCleanupMs = var0;
         Minecraft var2 = Minecraft.getInstance();
         if (var2.level != null) {
            HashSet var3 = new HashSet();

            for (Entity var5 : var2.level.entitiesForRendering()) {
               var3.add(var5.getUUID());
            }

            BY_SOURCE.keySet().retainAll(var3);
            EmfPoseFade.retainOnly(var3);
         }
      }
   }

   public static void save(UUID var0, String var1, EmfPoses.Saved var2) {
      BY_SOURCE.computeIfAbsent(var0, var0x -> new HashMap<>()).put(var1, var2);
   }

   public static void clear(UUID var0, String var1) {
      Map var2 = BY_SOURCE.get(var0);
      if (var2 != null) {
         var2.remove(var1);
         if (var2.isEmpty()) {
            BY_SOURCE.remove(var0);
         }
      }
   }

   static EmfPoses.Saved merged(UUID var0) {
      Map<String, EmfPoses.Saved> var1 = BY_SOURCE.get(var0);
      if (var1 != null && !var1.isEmpty()) {
         if (var1.size() == 1) {
            return var1.values().iterator().next();
         } else {
            HashMap<String, EmfPose> var2 = new HashMap<>();
            EmfPose var3 = null;
            EmfPose var4 = null;
            Vector3f var5 = null;
            ArrayList<Entry<String, EmfPoses.Saved>> var6 = new ArrayList<>(var1.entrySet());
            var6.sort(Comparator.<Entry<String, EmfPoses.Saved>>comparingInt(var0x -> PRIORITY.getOrDefault(var0x.getKey(), 0)).thenComparing(Entry::getKey));

            for (Entry<String, EmfPoses.Saved> var8 : var6) {
               EmfPoses.Saved var9 = (EmfPoses.Saved)var8.getValue();
               Map var10 = var9.parts();
               if (var10 != null) {
                  var2.putAll(var10);
               }

               if (var10 != null && var10.containsKey("left_arm")) {
                  var3 = null;
               } else if (var9.leftArm() != null) {
                  var3 = var9.leftArm();
                  var2.remove("left_arm");
               }

               if (var10 != null && var10.containsKey("right_arm")) {
                  var4 = null;
               } else if (var9.rightArm() != null) {
                  var4 = var9.rightArm();
                  var2.remove("right_arm");
               }

               if (var9.bodyBase() != null) {
                  var5 = var9.bodyBase();
               }
            }

            return new EmfPoses.Saved(var3, var4, var2, var5);
         }
      } else {
         return null;
      }
   }

   public record Saved(EmfPose leftArm, EmfPose rightArm, Map<String, EmfPose> parts, Vector3f bodyBase) {
   }
}
