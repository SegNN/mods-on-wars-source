package com.flpv.client.hud;

import com.flpv.client.org.OrgTags;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public final class FLPVAdminTagsClient {
   public static final int DONOR = 1;
   public static final int LEADER = 2;
   private static final int RED = 16730698;
   private static final int BLUE = 5086207;
   private static final int GRAY = 13813688;
   private static final int ADM = 16733695;
   private static final Map<UUID, Integer> TAGS = new ConcurrentHashMap<>();
   private static volatile boolean glow;
   private static final Map<UUID, String> UNITS = new ConcurrentHashMap<>();
   private static volatile long lastTagsMs;
   private static volatile boolean nicksOff;

   private FLPVAdminTagsClient() {
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         lastTagsMs = System.currentTimeMillis();
         int var2 = var1.readVarInt();
         HashMap var3 = new HashMap();
         UUID[] var4 = new UUID[var2];

         for (int var5 = 0; var5 < var2; var5++) {
            UUID var6 = var1.readUUID();
            int var7 = var1.readByte() & 255;
            int var8 = var1.readByte() & 255;
            var3.put(var6, var7 | var8 << 8);
            var4[var5] = var6;
         }

         TAGS.keySet().retainAll(var3.keySet());
         TAGS.putAll(var3);
         HashMap var9 = new HashMap();
         if (var1.isReadable()) {
            for (int var10 = 0; var10 < var2; var10++) {
               String var11 = var1.readUtf(16);
               if (!var11.isEmpty()) {
                  var9.put(var4[var10], var11);
               }
            }
         }

         UNITS.keySet().retainAll(var9.keySet());
         UNITS.putAll(var9);
      } else if (var0 == 2) {
         glow = var1.readBoolean();
      } else if (var0 == 3) {
         nicksOff = var1.readBoolean();
      } else if (var0 == 4) {
         HiddenHud.vanished(var1.readBoolean());
      }
   }

   private static boolean operatorView() {
      Minecraft var0 = Minecraft.getInstance();
      return var0.player != null && (var0.player.hasPermissions(2) || System.currentTimeMillis() - lastTagsMs < 3000L);
   }

   public static boolean admin() {
      return operatorView() && !nicksOff;
   }

   public static int flags(UUID var0) {
      Integer var1 = TAGS.get(var0);
      return var1 == null ? 0 : var1 & 0xFF;
   }

   public static int side(UUID var0) {
      Integer var1 = TAGS.get(var0);
      return var1 == null ? 0 : var1 >> 8 & 0xFF;
   }

   static String unit(UUID var0) {
      return UNITS.getOrDefault(var0, "");
   }

   static int sideColor(UUID var0) {
      if (OrgTags.isPmc(var0)) {
         return 12896462;
      } else {
         return switch (side(var0)) {
            case 1 -> 16730698;
            case 2 -> 5086207;
            case 3 -> 16733695;
            default -> 13813688;
         };
      }
   }

   public static boolean glows(Entity var0) {
      if (glow && var0 instanceof Player var1) {
         Minecraft var2 = Minecraft.getInstance();
         return var1 != var2.player && !var1.isSpectator() && operatorView();
      } else {
         return false;
      }
   }

   public static int glowColor(Entity var0) {
      return glow && var0 instanceof Player var1 && var1.level().isClientSide ? sideColor(var1.getUUID()) : 0;
   }
}
