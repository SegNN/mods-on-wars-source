package com.flpv.inbound.defense;

import com.flpv.inbound.registry.ModSounds;
import com.flpv.inbound.target.Sides;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class AirAlert {
   static final int FORGET = 200;
   static final int SOUND_GAP = 100;
   private static final String[] COMPASS = new String[]{"n", "ne", "e", "se", "s", "sw", "w", "nw"};

   private AirAlert() {
   }

   public static void sweep(ServerLevel var0, @Nullable UUID var1, @Nullable String var2, List<Radar.Track> var3) {
      if (var1 != null && var2 != null) {
         DefenseWorld var4 = DefenseWorld.get(var0);
         long var5 = var0.getGameTime();
         Map<UUID, Long> var7 = var4.alerted(var2);
         ArrayList<Radar.Track> var8 = new ArrayList<>();

         for (Radar.Track var10 : var3) {
            if (var10.hostile() && var7.put(var10.id(), var5) == null) {
               var8.add(var10);
            }
         }

         var7.values().removeIf(var2x -> var5 - var2x > 200L);
         if (!var8.isEmpty()) {
            boolean var13 = var4.alertSound(var2, var5, 100);
            MinecraftServer var14 = var0.getServer();

            for (ServerPlayer var12 : var0.players()) {
               if (Sides.friendly(var14, var1, var12.getUUID())) {
                  var12.sendSystemMessage(message(var12.position(), var8));
                  if (var13) {
                     var12.playNotifySound((SoundEvent)ModSounds.DESIGNATOR_LOCK.get(), SoundSource.AMBIENT, 1.0F, 0.7F);
                  }
               }
            }
         }
      }
   }

   static Component message(Vec3 var0, List<Radar.Track> var1) {
      Radar.Track var2 = (Radar.Track)var1.get(0);

      for (Radar.Track var4 : var1) {
         if (var4.position().distanceToSqr(var0) < var2.position().distanceToSqr(var0)) {
            var2 = var4;
         }
      }

      Vec3 var8 = var2.position().subtract(var0);
      Component var9 = var2.projectile().getType().getDescription();
      MutableComponent var5 = Component.translatable("inbound.compass." + compass(var8.x, var8.z));
      String var6 = String.format(Locale.ROOT, "%.1f", Math.hypot(var8.x, var8.z) / 1000.0);
      MutableComponent var7 = var1.size() == 1
         ? Component.translatable("inbound.sam.alert", new Object[]{var9, var5, var6})
         : Component.translatable("inbound.sam.alert_many", new Object[]{String.valueOf(var1.size()), var9, var5, var6});
      return var7.withStyle(ChatFormatting.RED);
   }

   static String compass(double var0, double var2) {
      double var4 = Math.toDegrees(Math.atan2(var0, -var2));
      return COMPASS[Math.floorMod((int)Math.round(var4 / 45.0), 8)];
   }
}
