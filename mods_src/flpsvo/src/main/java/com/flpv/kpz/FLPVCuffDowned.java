package com.flpv.kpz;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.explosives.MinePlanting;
import com.flpv.item.FLPVItems;
import com.flpv.knock.FLPVKnockState;
import com.flpv.server.admin.FLPVActionLog;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;

public final class FLPVCuffDowned {
   public static final int TICKS = 50;
   public static final int MORE = 2400;
   private static final double REACH = 3.2;
   private static final double WALK = 1.2;
   private static final int SILENCE = 12;
   private static final Map<UUID, FLPVCuffDowned.Work> WORKS = new HashMap<>();
   private static final Map<UUID, Long> PUT_OFF = new HashMap<>();

   private FLPVCuffDowned() {
   }

   public static void hold(ServerPlayer var0, int var1, boolean var2) {
      FLPVCuffDowned.Work var3 = WORKS.get(var0.getUUID());
      if (!var2) {
         if (var3 != null) {
            stop(var3);
         }
      } else {
         int var4 = var0.server.getTickCount();
         if (var3 != null && var3.target.getId() == var1) {
            var3.heard = var4;
         } else {
            if (var3 != null) {
               stop(var3);
            }

            if (var0.level().getEntity(var1) instanceof ServerPlayer var5 && FLPVKnockState.isKnocked(var5.getUUID())) {
               String var7 = !var0.isPassenger() && !FLPVKnockState.isKnocked(var0.getUUID()) && !FLPVKpz.isCuffed(var0.getUUID())
                  ? (
                     var0.distanceToSqr(var5) > 10.240000000000002
                        ? "Подойдите ближе."
                        : (FLPVKpz.isCuffed(var5.getUUID()) ? "Игрок уже в наручниках." : FLPVKpz.refusal(var0, var5))
                  )
                  : "Сейчас этого сделать нельзя.";
               if (var7 != null) {
                  var0.displayClientMessage(Component.literal("§c" + var7), true);
                  tell(var0, var1, false);
               } else {
                  WORKS.put(var0.getUUID(), new FLPVCuffDowned.Work(var0, var5, var4));
                  MinePlanting.kneel(var0, true);
                  tell(var0, var1, true);
                  sound(var0, SoundEvents.ARMOR_EQUIP_CHAIN, 0.6F, 1.1F);
               }
            }
         }
      }
   }

   static void tick(MinecraftServer var0) {
      if (!WORKS.isEmpty()) {
         int var1 = var0.getTickCount();

         for (FLPVCuffDowned.Work var5 : WORKS.values().toArray(new FLPVCuffDowned.Work[0])) {
            ServerPlayer var6 = var5.actor;
            ServerPlayer var7 = var5.target;
            if (!var6.isRemoved()
               && var6.isAlive()
               && !var7.isRemoved()
               && var7.isAlive()
               && var6.level() == var7.level()
               && var1 - var5.heard <= 12
               && FLPVKnockState.isKnocked(var7.getUUID())
               && !FLPVKnockState.isKnocked(var6.getUUID())
               && !(var6.position().distanceToSqr(var5.from) > 1.44)
               && !(var6.distanceToSqr(var7) > 17.64)
               && (var6.hurtTime <= 0 || var6.hurtTime < var6.hurtDuration - 1)
               && var6.getMainHandItem().is((Item)FLPVItems.HANDCUFFS.get())) {
               var5.done++;
               if (var5.done == 23 || var5.done == 42) {
                  sound(var6, SoundEvents.TRIPWIRE_CLICK_ON, 0.7F, 0.9F);
               }

               if (var5.done == 14 || var5.done == 33) {
                  sound(var6, SoundEvents.CHAIN_STEP, 0.4F, 0.8F);
               }

               if (var5.done >= 50) {
                  stop(var5);
                  String var8 = FLPVKpz.cuff(var6, var7);
                  String var9 = var7.getGameProfile().getName();
                  if (var8 != null) {
                     var6.displayClientMessage(Component.literal("§c" + var8), true);
                  } else {
                     FLPVActionLog.log(var6.getGameProfile().getName(), var9, "надел наручники на раненого");
                     var6.sendSystemMessage(
                        Component.literal(
                           "§7[Взаимодействие] §fВы надели наручники на раненого §e"
                              + var9
                              + "§f: он проживёт на 2 минуты дольше. Поднимите его, и он ваш пленный."
                        )
                     );
                  }
               }
            } else {
               stop(var5);
            }
         }
      }
   }

   private static void stop(FLPVCuffDowned.Work var0) {
      WORKS.remove(var0.actor.getUUID(), var0);
      MinePlanting.kneel(var0.actor, false);
      if (!var0.actor.isRemoved()) {
         tell(var0.actor, var0.target.getId(), false);
      }
   }

   private static void tell(ServerPlayer var0, int var1, boolean var2) {
      for (ServerPlayer var4 : var0.serverLevel().players()) {
         if (var4 == var0 || !(var4.distanceToSqr(var0) > 4096.0)) {
            FLPVApps.send(var4, "kpz", 7, var3 -> {
               var3.writeVarInt(var0.getId());
               var3.writeVarInt(var1);
               var3.writeBoolean(var2);
            });
         }
      }
   }

   private static void sound(ServerPlayer var0, SoundEvent var1, float var2, float var3) {
      var0.level().playSound(null, var0.getX(), var0.getY(), var0.getZ(), var1, SoundSource.PLAYERS, var2, var3);
   }

   static void cuffed(ServerPlayer var0) {
      if (FLPVKnockState.isKnocked(var0.getUUID())) {
         try {
            long var1 = FLPVKnockState.knockedSince(var0.getUUID());
            Long var3 = PUT_OFF.get(var0.getUUID());
            if (var3 != null && var3 == var1) {
               return;
            }

            if (FLPVKnockState.prolong(var0, 2400)) {
               PUT_OFF.put(var0.getUUID(), var1);
               var0.sendSystemMessage(Component.literal("§7[КПЗ] §fКровотечение остановили: у вас на §e2 минуты§f больше."));
            }
         } catch (Throwable var4) {
            FLPV.LOGGER.error("Cuffs on a downed man: his time was not put off", var4);
         }
      }
   }

   static void forget(UUID var0) {
      PUT_OFF.remove(var0);
      Iterator var1 = WORKS.values().iterator();

      while (var1.hasNext()) {
         FLPVCuffDowned.Work var2 = (FLPVCuffDowned.Work)var1.next();
         if (var2.actor.getUUID().equals(var0) || var2.target.getUUID().equals(var0)) {
            var1.remove();
            MinePlanting.kneel(var2.actor, false);
         }
      }
   }

   private static final class Work {
      final ServerPlayer actor;
      final ServerPlayer target;
      final Vec3 from;
      int done;
      int heard;

      Work(ServerPlayer var1, ServerPlayer var2, int var3) {
         this.actor = var1;
         this.target = var2;
         this.from = var1.position();
         this.heard = var3;
      }
   }
}
