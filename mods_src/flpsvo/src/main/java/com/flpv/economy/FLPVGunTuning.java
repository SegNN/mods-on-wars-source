package com.flpv.economy;

import com.flpv.FLPV;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.client.resource.index.ClientGunIndex;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.modifier.AttachmentPropertyManager;
import com.tacz.guns.resource.pojo.data.gun.BulletData;
import com.tacz.guns.resource.pojo.data.gun.BurstData;
import com.tacz.guns.resource.pojo.data.gun.ExtraDamage;
import com.tacz.guns.resource.pojo.data.gun.FeedType;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import com.tacz.guns.resource.pojo.data.gun.GunReloadData;
import com.tacz.guns.resource.pojo.data.gun.ExtraDamage.DistanceDamagePair;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv"
)
public final class FLPVGunTuning {
   public static final Map<String, float[]> CHANGES;
   public static final Map<String, Integer> RPM = Map.of("maxstuff:ak107", 650, "maxstuff:ak108", 650, "maxstuff:ak109", 650, "maxstuff:ak_alpha", 650);
   public static final float AFTER_FEED = 0.45F;
   private static final Set<Object> DONE = Collections.newSetFromMap(Collections.synchronizedMap(new WeakHashMap<>()));
   private static final Set<Object> REPAIRED = Collections.newSetFromMap(Collections.synchronizedMap(new WeakHashMap<>()));
   private static Field ammoAmount;
   private static Field damageAmount;
   private static Field pairDamage;
   private static Field rpm;
   private static Field burstBpm;
   private static Field tacticalTime;
   private static Method scriptParam;
   private static Method luaGet;
   private static Method luaSet;
   private static Method luaNumber;
   private static boolean broken;
   private static long lastClientSecond;

   private static Object scriptTimes(Object var0) throws ReflectiveOperationException {
      if (scriptParam == null) {
         scriptParam = var0.getClass().getMethod("getScriptParam");
      }

      return scriptParam.invoke(var0);
   }

   private FLPVGunTuning() {
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && var0.getServer() != null && var0.getServer().getTickCount() % 20 == 3 && apply() > 0) {
         for (ServerPlayer var2 : var0.getServer().getPlayerList().getPlayers()) {
            freshInHands(var2);
         }
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END && System.nanoTime() / 1000000000L != lastClientSecond) {
         lastClientSecond = System.nanoTime() / 1000000000L;
         int var1 = apply();
         FLPVGunTuning.ClientSide.apply(var1);
      }
   }

   public static synchronized int apply() {
      if (broken) {
         return 0;
      } else {
         int var0 = 0;

         try {
            for (Entry var2 : CHANGES.entrySet()) {
               ResourceLocation var3 = ResourceLocation.tryParse((String)var2.getKey());
               if (var3 != null) {
                  CommonGunIndex var4 = (CommonGunIndex)TimelessAPI.getCommonGunIndex(var3).orElse(null);
                  if (var4 != null && change(var4.getGunData(), (float[])var2.getValue())) {
                     var0++;
                  }
               }
            }

            for (Entry var7 : TimelessAPI.getAllCommonGunIndex()) {
               if (repair(((ResourceLocation)var7.getKey()).toString(), ((CommonGunIndex)var7.getValue()).getGunData(), scriptTimes(var7.getValue()))) {
                  var0++;
               }
            }
         } catch (Throwable var5) {
            broken = true;
            FLPV.LOGGER.warn("Gun tuning: the TaCZ gun data could not be changed: {}", var5.toString());
         }

         if (var0 > 0) {
            FLPV.LOGGER.info("Gun tuning: {} TaCZ gun data objects changed (damage / magazine of the owner's list, pace, distance curve)", var0);
         }

         return var0;
      }
   }

   static synchronized boolean repair(String var0, GunData var1, Object var2) throws ReflectiveOperationException {
      if (var1 == null) {
         return false;
      } else {
         boolean var3 = FLPVGunTimes.shorten(var0, var1, var2);
         if (!REPAIRED.add(var1)) {
            return var3;
         } else {
            Integer var4 = RPM.get(var0);
            if (var4 != null) {
               if (rpm == null) {
                  (rpm = var1.getClass().getDeclaredField("roundsPerMinute")).setAccessible(true);
               }

               if (rpm.getInt(var1) > var4) {
                  rpm.setInt(var1, var4);
                  var3 = true;
               }

               BurstData var5 = var1.getBurstData();
               if (var5 != null) {
                  if (burstBpm == null) {
                     (burstBpm = var5.getClass().getDeclaredField("bpm")).setAccessible(true);
                  }

                  if (var5.getBpm() > var4) {
                     burstBpm.setInt(var5, var4);
                  }
               }
            }

            GunReloadData var16 = var1.getReloadData();
            if (!FLPVGunTimes.knows(var0)
               && var16 != null
               && var16.getType() == FeedType.MAGAZINE
               && var16.getFeed() != null
               && var16.getCooldown() != null
               && var1.getScript() == null) {
               float var6 = var16.getFeed().getTacticalTime();
               float var7 = var16.getCooldown().getTacticalTime();
               if (var6 > 1.0F && var7 > var6 + 0.45F) {
                  if (tacticalTime == null) {
                     (tacticalTime = var16.getCooldown().getClass().getDeclaredField("tacticalTime")).setAccessible(true);
                  }

                  tacticalTime.setFloat(var16.getCooldown(), var6 + 0.45F);
                  var3 = true;
               }
            }

            if (var2 != null && luaGet == null) {
               Class var17 = Class.forName("org.luaj.vm2.LuaValue", false, var2.getClass().getClassLoader());
               luaNumber = var17.getMethod("optdouble", double.class);
               luaSet = var17.getMethod("set", String.class, double.class);
               luaGet = var17.getMethod("get", String.class);
            }

            if (!FLPVGunTimes.knows(var0) && var2 != null && var1.getScript() != null && var1.getScript().getPath().endsWith("xmag_reload_logic")) {
               for (String var9 : new String[]{"reload_", "reload_xmag_1_", "reload_xmag_2_", "reload_xmag_3_"}) {
                  Object var10 = luaGet.invoke(var2, var9 + "feed");
                  Object var11 = luaGet.invoke(var2, var9 + "cooldown");
                  double var12 = (Double)luaNumber.invoke(var10, 0.0);
                  double var14 = (Double)luaNumber.invoke(var11, 0.0);
                  if (!(var12 <= 0.0) && !(var14 <= var12 + 0.45F)) {
                     luaSet.invoke(var2, var9 + "cooldown", var12 + 0.45F);
                     var3 = true;
                  }
               }
            }

            ExtraDamage var19 = var1.getBulletData() == null ? null : var1.getBulletData().getExtraDamage();
            if (var19 != null && var19.getDamageAdjust() != null && var19.getDamageAdjust().size() > 1) {
               ArrayList var21 = new ArrayList(var19.getDamageAdjust());
               float[] var22 = new float[var21.size()];

               for (int var23 = 0; var23 < var22.length; var23++) {
                  var22[var23] = ((DistanceDamagePair)var21.get(var23)).getDamage();
               }

               if (even(var22)) {
                  if (pairDamage == null) {
                     (pairDamage = ((DistanceDamagePair)var21.get(0)).getClass().getDeclaredField("damage")).setAccessible(true);
                  }

                  for (int var24 = 0; var24 < var22.length; var24++) {
                     pairDamage.setFloat(var21.get(var24), var22[var24]);
                  }

                  var3 = true;
               }
            }

            return var3;
         }
      }
   }

   static boolean even(float[] var0) {
      boolean var1 = false;

      for (int var2 = 1; var2 < var0.length; var2++) {
         if (var0[var2] > var0[0]) {
            var0[var2] = var0[var2 - 1];
            var1 = true;
         }
      }

      for (int var3 = var0.length - 2; var3 > 0; var3--) {
         if (var0[var3] < var0[var3 + 1]) {
            var0[var3] = var0[var3 + 1];
            var1 = true;
         }
      }

      return var1;
   }

   private static void freshInHands(LivingEntity var0) {
      ItemStack var1 = var0.getMainHandItem();
      if (IGun.getIGunOrNull(var1) != null) {
         AttachmentPropertyManager.postChangeEvent(var0, var1);
      }
   }

   static synchronized boolean change(GunData var0, float[] var1) throws ReflectiveOperationException {
      if (var0 != null && !DONE.contains(var0)) {
         BulletData var2 = var0.getBulletData();
         if (ammoAmount == null) {
            ammoAmount = var0.getClass().getDeclaredField("ammoAmount");
            ammoAmount.setAccessible(true);
         }

         if (damageAmount == null && var2 != null) {
            damageAmount = var2.getClass().getDeclaredField("damageAmount");
            damageAmount.setAccessible(true);
         }

         if (var1[0] != 0.0F && var2 != null) {
            float var3 = damageAmount.getFloat(var2);
            boolean var4 = var1.length < 3 || var1[2] <= 0.0F || Math.abs(var3 - var1[2]) < 0.01F;
            if (var4) {
               damageAmount.setFloat(var2, Math.max(0.5F, var3 + var1[0]));
               ExtraDamage var5 = var0.getBulletData().getExtraDamage();
               if (var5 != null && var5.getDamageAdjust() != null) {
                  for (DistanceDamagePair var7 : var5.getDamageAdjust()) {
                     if (pairDamage == null) {
                        pairDamage = var7.getClass().getDeclaredField("damage");
                        pairDamage.setAccessible(true);
                     }

                     pairDamage.setFloat(var7, Math.max(0.5F, var7.getDamage() + var1[0]));
                  }
               }
            }
         }

         boolean var8 = var1.length < 4 || var1[3] <= 0.0F || ammoAmount.getInt(var0) == Math.round(var1[3]);
         if (var1[1] != 0.0F && var8) {
            ammoAmount.setInt(var0, Math.max(1, ammoAmount.getInt(var0) + Math.round(var1[1])));
         }

         DONE.add(var0);
         return true;
      } else {
         return false;
      }
   }

   public static float[] statsOf(String var0) {
      try {
         CommonGunIndex var1 = (CommonGunIndex)TimelessAPI.getCommonGunIndex(new ResourceLocation(var0)).orElse(null);
         return var1 == null ? null : new float[]{var1.getGunData().getBulletData().getDamageAmount(), var1.getGunData().getAmmoAmount()};
      } catch (Throwable var2) {
         return null;
      }
   }

   static {
      LinkedHashMap var0 = new LinkedHashMap();
      var0.put("maxstuff:ak15", new float[]{-0.5F, 0.0F, 9.0F});
      var0.put("maxstuff:ak107", new float[]{0.5F, 0.0F, 6.5F});
      var0.put("tacz:ak47", new float[]{-1.0F, 0.0F, 9.0F});
      var0.put("maxstuff:ak9", new float[]{-1.0F, 0.0F, 9.5F});
      var0.put("maxstuff:ak308", new float[]{-7.0F, 0.0F, 17.0F});
      var0.put("maxstuff:ak_alpha", new float[]{-0.5F, 0.0F, 9.0F});
      var0.put("maxstuff:ak109", new float[]{-0.5F, 0.0F, 9.0F});
      var0.put("tacz:m700", new float[]{-6.0F, 0.0F, 24.0F});
      var0.put("maxstuff:scar_ssr", new float[]{-13.0F, -8.0F, 28.0F, 20.0F});
      var0.put("tacz:m1911", new float[]{0.0F, 2.0F});
      var0.put("tacz:b93r", new float[]{-0.5F, 0.0F, 7.5F});
      var0.put("tacz:cz75", new float[]{2.0F, 0.0F, 5.0F});
      var0.put("tacz:rhino357", new float[]{0.5F, 0.0F, 10.5F});
      var0.put("maxstuff:dp28", new float[]{-4.0F, 0.0F, 24.0F});
      var0.put("hare:6p62", new float[]{-18.0F, 0.0F, 60.0F});
      var0.put("maxstuff:ak74", new float[]{1.0F, 0.0F, 6.5F});
      var0.put("hare:lr300", new float[]{1.4F, 0.0F, 7.6F});
      var0.put("suffuse:ash12", new float[]{-12.0F, 0.0F, 35.0F});
      var0.put("tacz:hcar", new float[]{-4.0F, 0.0F, 18.0F});
      var0.put("maxstuff:mk23", new float[]{0.0F, -3.0F});
      CHANGES = Collections.unmodifiableMap(var0);
   }

   static final class ClientSide {
      private static boolean clientBroken;

      static void apply(int var0) {
         if (!clientBroken && !FLPVGunTuning.broken) {
            int var1 = 0;

            try {
               for (Entry var3 : FLPVGunTuning.CHANGES.entrySet()) {
                  ResourceLocation var4 = ResourceLocation.tryParse((String)var3.getKey());
                  if (var4 != null) {
                     ClientGunIndex var5 = (ClientGunIndex)TimelessAPI.getClientGunIndex(var4).orElse(null);
                     if (var5 != null && FLPVGunTuning.change(var5.getGunData(), (float[])var3.getValue())) {
                        var1++;
                     }
                  }
               }

               for (Entry var9 : TimelessAPI.getAllClientGunIndex()) {
                  if (FLPVGunTuning.repair(((ResourceLocation)var9.getKey()).toString(), ((ClientGunIndex)var9.getValue()).getGunData(), null)) {
                     var1++;
                  }
               }

               LocalPlayer var8 = Minecraft.getInstance().player;
               if (var1 + var0 > 0 && var8 != null) {
                  FLPVGunTuning.freshInHands(var8);
               }
            } catch (Throwable var6) {
               clientBroken = true;
               FLPV.LOGGER.warn("Gun tuning: the client gun data could not be changed: {}", var6.toString());
            }

            if (var1 > 0) {
               FLPV.LOGGER.info("Gun tuning: {} client gun data objects changed", var1);
            }
         }
      }
   }
}
