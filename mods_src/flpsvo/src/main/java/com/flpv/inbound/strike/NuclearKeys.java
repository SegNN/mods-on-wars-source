package com.flpv.inbound.strike;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.compat.mc120.IPayloadContext;
import com.flpv.inbound.net.C2S;
import com.flpv.inbound.registry.ModAttachments;
import com.flpv.inbound.registry.ModSounds;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import org.jetbrains.annotations.Nullable;

public final class NuclearKeys {
   public static final int MIN_WARNING = 1800;
   public static final int AREA_CELL = 256;
   public static final String KEY = "key.inbound.second_key";
   private static final int PROMPT_EVERY = 20;
   private final List<NuclearKeys.Order> orders = new ArrayList<>();

   NuclearKeys() {
   }

   public static NuclearKeys get(ServerLevel var0) {
      return StrikeWorld.get(var0).keys();
   }

   public static boolean trusted(ServerPlayer var0) {
      return var0.hasPermissions(2) || var0.server.isSingleplayerOwner(var0.getGameProfile());
   }

   public static boolean order(
      ServerPlayer var0, Collection<? extends ServerPlayer> var1, Loadout var2, ServerActions.Aim var3, Waypoints var4, @Nullable Munitions.Bill var5
   ) {
      ServerLevel var6 = var0.serverLevel();
      NuclearKeys var7 = get(var6);
      NuclearKeys.Order var8 = new NuclearKeys.Order(var0, var2, var3, var4, var5, var6.getGameTime() + window());
      boolean var9 = true;

      for (ServerPlayer var11 : var1) {
         if (!var11.getUUID().equals(var0.getUUID())) {
            var9 = false;
         }
      }

      if (var9) {
         return var7.arm(var8, var1);
      } else {
         var7.orders.add(var8);
         var0.sendSystemMessage(
            Component.translatable("inbound.nuke.key.wait", new Object[]{what(var2), distance(), Component.keybind("key.inbound.second_key"), window() / 20})
               .withStyle(ChatFormatting.GOLD)
         );
         var7.prompt(var8, var1, var0);
         Inbound.LOG
            .info(
               "Nuclear launch waits {} s for a second key: {} at {} {} {} — {}",
               new Object[]{
                  window() / 20,
                  var2.weapon().getSerializedName(),
                  Mth.floor(var3.point().x),
                  Mth.floor(var3.point().y),
                  Mth.floor(var3.point().z),
                  var8.name
               }
            );
         return true;
      }
   }

   public static void onKey(C2S.NuclearKey var0, IPayloadContext var1) {
      if (var1.player() instanceof ServerPlayer var3) {
         confirm(var3, var3.server.getPlayerList().getPlayers());
      }
   }

   public static boolean confirm(ServerPlayer var0, Collection<? extends ServerPlayer> var1) {
      double var2 = distance();
      NuclearKeys.Order var4 = null;
      NuclearKeys var5 = null;

      for (ServerLevel var7 : var0.server.getAllLevels()) {
         if (ModAttachments.has(var7, ModAttachments.STRIKE_WORLD)) {
            NuclearKeys var8 = get(var7);

            for (NuclearKeys.Order var10 : var8.orders) {
               if (var10.launchAt < 0L && !var10.ownerId.equals(var0.getUUID())) {
                  ServerPlayer var11 = var10.owner(var1);
                  if (var11 != null
                     && var11.level() == var0.level()
                     && !(var11.distanceToSqr(var0) > var2 * var2)
                     && (var4 == null || var10.created < var4.created)) {
                     var4 = var10;
                     var5 = var8;
                  }
               }
            }
         }
      }

      if (var4 == null) {
         var0.displayClientMessage(Component.translatable("inbound.nuke.key.none", new Object[]{distance()}).withStyle(ChatFormatting.GRAY), true);
         return false;
      } else {
         var4.confirmer = var0.getGameProfile().getName();
         Inbound.LOG.info("Second key: {} confirmed nuclear launch {} — {}", new Object[]{var4.confirmer, var4.loadout.weapon().getSerializedName(), var4.name});
         MutableComponent var12 = Component.translatable("inbound.nuke.key.confirmed", new Object[]{var0.getDisplayName(), what(var4.loadout)})
            .withStyle(ChatFormatting.GOLD);
         var0.sendSystemMessage(var12);
         ServerPlayer var13 = var4.owner(var1);
         if (var13 != null) {
            var13.sendSystemMessage(var12);
         }

         var5.arm(var4, var1);
         return true;
      }
   }

   private boolean arm(NuclearKeys.Order var1, Collection<? extends ServerPlayer> var2) {
      if (var1.icbm()) {
         this.orders.remove(var1);
         return launch(var1, var2).ok();
      } else {
         var1.launchAt = var1.level.getGameTime() + 1800L;
         if (!this.orders.contains(var1)) {
            this.orders.add(var1);
         }

         alarm(var1, var2);
         ServerPlayer var3 = var1.owner(var2);
         if (var3 != null) {
            var3.sendSystemMessage(Component.translatable("inbound.nuke.alarm.armed", new Object[]{90}).withStyle(ChatFormatting.GOLD));
         }

         Inbound.LOG
            .info(
               "Nuclear alarm at target {} {} {}: {} — launch in {} s — {}",
               new Object[]{
                  Mth.floor(var1.aim.point().x),
                  Mth.floor(var1.aim.point().y),
                  Mth.floor(var1.aim.point().z),
                  var1.loadout.weapon().getSerializedName(),
                  90,
                  var1.name
               }
            );
         return true;
      }
   }

   private static void alarm(NuclearKeys.Order var0, Collection<? extends ServerPlayer> var1) {
      Vec3 var2 = var0.aim.point();
      StrikeService.siren(var0.level, var0.loadout.weapon(), var2);
      double var3 = ((Integer)InboundConfig.SERVER.nukeWarningRadius.get()).intValue();
      MutableComponent var5 = Component.translatable("inbound.nuke.alarm.carrier", new Object[]{what(var0.loadout), cell(var2.x), cell(var2.z), 90})
         .withStyle(new ChatFormatting[]{ChatFormatting.RED, ChatFormatting.BOLD});

      for (ServerPlayer var7 : var1) {
         if (var7.level() == var0.level && var7.position().distanceToSqr(var2) <= var3 * var3) {
            var7.sendSystemMessage(var5);
         }
      }
   }

   private static StrikeService.Result launch(NuclearKeys.Order var0, Collection<? extends ServerPlayer> var1) {
      ServerPlayer var2 = var0.owner(var1);
      Loadout var3 = var0.loadout;
      ServerActions.Aim var4 = var0.aim;
      String var5 = var0.name + (var0.confirmer == null ? "" : " (second key — " + var0.confirmer + ")");
      StrikeService.log(var0.level, var5, var3.weapon(), 1, 0, var4.target(), var4.point(), var0.via, (LaunchOrigin)null);
      String var6 = "nuclear launch failed";

      StrikeService.Result var7;
      try {
         if (var0.icbm()) {
            var7 = StrikeService.launchIcbm(var0.level, var4.target(), var4.point(), var3.nuke(), var2, flightTicks());
         } else if (var2 != null) {
            var7 = StrikeService.launchBy(
               var0.level, var3.weapon(), var4.target(), var4.point(), var2.getYRot(), var2, true, var3.nuke(), var0.via, (LaunchOrigin)null
            );
         } else {
            var7 = StrikeService.launch(
               var0.level, var3.weapon(), var4.target(), var4.point(), var0.lastYaw, var0.ownerId, true, var3.nuke(), var0.via, (LaunchOrigin)null
            );
         }
      } catch (RuntimeException var9) {
         Inbound.LOG.error("Nuclear launch {} failed with an exception — {}", new Object[]{var3.weapon().getSerializedName(), var5, var9});
         var7 = StrikeService.Result.FAILED;
         var6 = "nuclear launch failed with an exception";
      }

      if (var2 != null) {
         if (var7.ok()) {
            StrikeService.confirm(var2, var3.weapon(), var7.eta());
         } else {
            var2.displayClientMessage(Component.translatable("inbound.launch_failed").withStyle(ChatFormatting.RED), true);
         }
      }

      if (!var7.ok()) {
         if (var0.paid != null) {
            Munitions.refund((Collection<? extends ServerPlayer>)(var2 != null ? List.of(var2) : var1), var0.ownerId, var0.paid, var6);
         }
      } else {
         detected(var0, var1);
      }

      return var7;
   }

   static int flightTicks() {
      return Math.max((Integer)InboundConfig.SERVER.nukeFlightTime.get(), 1800);
   }

   private static void detected(NuclearKeys.Order var0, Collection<? extends ServerPlayer> var1) {
      Vec3 var2 = var0.lastPos;
      int var3 = cell(var2.x);
      int var4 = cell(var2.z);
      MutableComponent var5 = (var0.icbm()
            ? Component.translatable("inbound.nuke.launch_detected", new Object[]{var3, var4})
            : Component.translatable("inbound.nuke.launch_detected.carrier", new Object[]{item(var0.loadout).getDescription(), var3, var4}))
         .withStyle(ChatFormatting.RED);
      double var6 = ((Integer)InboundConfig.SERVER.nukeWarningRadius.get()).intValue();
      ArrayList<ServerPlayer> var8 = new ArrayList<>(var1);
      ServerPlayer var9 = var0.owner(var1);
      if (var9 != null && !var8.contains(var9)) {
         var8.add(var9);
      }

      for (ServerPlayer var11 : var8) {
         var11.sendSystemMessage(var5);
         boolean var12 = var0.icbm() && var11.level() == var0.level && var11.position().distanceToSqr(var0.aim.point()) <= var6 * var6;
         if (!var12) {
            var11.playNotifySound((SoundEvent)ModSounds.SIREN.get(), SoundSource.MASTER, 1.0F, 1.0F);
         }
      }

      Inbound.LOG.info("Nuclear launch detected: {} from area {} {} — {}", new Object[]{var0.loadout.weapon().getSerializedName(), var3, var4, var0.name});
   }

   public static int cell(double var0) {
      return (int)(Math.round(var0 / 256.0) * 256L);
   }

   private void prompt(NuclearKeys.Order var1, Collection<? extends ServerPlayer> var2, ServerPlayer var3) {
      double var4 = distance();
      long var6 = Math.max(1L, (var1.deadline - var1.level.getGameTime() + 19L) / 20L);
      Vec3 var8 = var1.aim.point();

      for (ServerPlayer var10 : var2) {
         if (!var10.getUUID().equals(var1.ownerId)
            && var10.level() == var3.level()
            && !(var10.distanceToSqr(var3) > var4 * var4)
            && var1.prompted.add(var10.getUUID())) {
            var10.sendSystemMessage(
               Component.translatable(
                     "inbound.nuke.key.prompt",
                     new Object[]{
                        var3.getDisplayName(),
                        what(var1.loadout),
                        Mth.floor(var8.x),
                        Mth.floor(var8.z),
                        Component.keybind("key.inbound.second_key"),
                        var6
                     }
                  )
                  .withStyle(ChatFormatting.GOLD)
            );
            var10.playNotifySound((SoundEvent)SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.MASTER, 1.0F, 1.2F);
         }
      }
   }

   void tick(ServerLevel var1, Collection<? extends ServerPlayer> var2) {
      if (!this.orders.isEmpty()) {
         long var3 = var1.getGameTime();

         for (NuclearKeys.Order var6 : List.copyOf(this.orders)) {
            if (var6.launchAt >= 0L) {
               if (var3 >= var6.launchAt) {
                  this.orders.remove(var6);
                  launch(var6, var2);
               }
            } else if (var3 >= var6.deadline) {
               this.orders.remove(var6);
               ServerPlayer var7 = var6.owner(var2);
               if (var7 != null) {
                  var7.sendSystemMessage(Component.translatable("inbound.nuke.key.expired", new Object[]{window() / 20}).withStyle(ChatFormatting.RED));
               }

               if (var6.paid != null) {
                  Munitions.refund((Collection<? extends ServerPlayer>)(var7 != null ? List.of(var7) : var2), var6.ownerId, var6.paid, "no second key");
               }

               Inbound.LOG
                  .info("No second key within {} s: nuclear launch {} cancelled — {}", new Object[]{window() / 20, var6.loadout.weapon().getSerializedName(), var6.name});
            } else if ((var3 - var6.created) % 20L == 0L) {
               ServerPlayer var8 = var6.owner(var2);
               if (var8 != null) {
                  this.prompt(var6, var2, var8);
               }
            }
         }
      }
   }

   public int pending() {
      return this.orders.size();
   }

   public int waiting(UUID var1) {
      int var2 = 0;

      for (NuclearKeys.Order var4 : this.orders) {
         if (var4.ownerId.equals(var1)) {
            var2 += var4.loadout.count();
         }
      }

      return var2;
   }

   public static int cancelAll(MinecraftServer var0, Collection<? extends ServerPlayer> var1, @Nullable Component var2, String var3) {
      int var4 = 0;

      for (ServerLevel var6 : var0.getAllLevels()) {
         if (ModAttachments.has(var6, ModAttachments.STRIKE_WORLD)) {
            NuclearKeys var7 = get(var6);

            for (NuclearKeys.Order var9 : List.copyOf(var7.orders)) {
               var7.orders.remove(var9);
               var4++;
               ServerPlayer var10 = var9.owner(var1);
               if (var10 != null && var2 != null) {
                  var10.sendSystemMessage(var2);
               }

               if (var9.paid != null) {
                  Munitions.refund((Collection<? extends ServerPlayer>)(var10 != null ? List.of(var10) : var1), var9.ownerId, var9.paid, var3);
               }

               Inbound.LOG.info("Nuclear launch {} cancelled ({}) — {}", new Object[]{var9.loadout.weapon().getSerializedName(), var3, var9.name});
            }
         }
      }

      return var4;
   }

   public static void onLogout(PlayerLoggedOutEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var2) {
         for (ServerLevel var4 : var2.server.getAllLevels()) {
            if (ModAttachments.has(var4, ModAttachments.STRIKE_WORLD)) {
               NuclearKeys var5 = get(var4);

               for (NuclearKeys.Order var7 : List.copyOf(var5.orders)) {
                  if (var7.launchAt < 0L && var7.ownerId.equals(var2.getUUID())) {
                     var5.orders.remove(var7);
                     if (var7.paid != null) {
                        Munitions.refund(List.of(var2), var7.ownerId, var7.paid, "launching player left before the second key");
                     }

                     Inbound.LOG.info("Nuclear launch {} cancelled: {} left before the second key", var7.loadout.weapon().getSerializedName(), var7.name);
                  }
               }
            }
         }
      }
   }

   private static Component what(Loadout var0) {
      return Component.translatable(
         var0.weapon().spec().warhead().always() ? "inbound.nuke.key.what" : "inbound.nuke.key.what.carrier",
         new Object[]{item(var0).getDescription(), var0.nuke().yieldKt()}
      );
   }

   private static Item item(Loadout var0) {
      return var0.weapon().spec().munition().item().get();
   }

   private static int window() {
      return (Integer)InboundConfig.SERVER.nukeSecondKeyWindow.get() * 20;
   }

   private static int distance() {
      return (Integer)InboundConfig.SERVER.nukeSecondKeyDistance.get();
   }

   private static final class Order {
      final ServerLevel level;
      final UUID ownerId;
      final String name;
      final Loadout loadout;
      final ServerActions.Aim aim;
      final Waypoints via;
      @Nullable
      final Munitions.Bill paid;
      final long created;
      final long deadline;
      final Set<UUID> prompted = new HashSet<>();
      ServerPlayer owner;
      Vec3 lastPos;
      float lastYaw;
      long launchAt = -1L;
      @Nullable
      String confirmer;

      Order(ServerPlayer var1, Loadout var2, ServerActions.Aim var3, Waypoints var4, @Nullable Munitions.Bill var5, long var6) {
         this.level = var1.serverLevel();
         this.ownerId = var1.getUUID();
         this.name = var1.getGameProfile().getName();
         this.loadout = var2;
         this.aim = var3;
         this.via = var4;
         this.paid = var5;
         this.created = this.level.getGameTime();
         this.deadline = var6;
         this.owner = var1;
         this.lastPos = var1.position();
         this.lastYaw = var1.getYRot();
      }

      boolean icbm() {
         return this.loadout.weapon().spec().launch() == WeaponSpec.Launch.ICBM;
      }

      @Nullable
      ServerPlayer owner(Collection<? extends ServerPlayer> var1) {
         ServerPlayer var2 = null;

         for (ServerPlayer var4 : var1) {
            if (var4.getUUID().equals(this.ownerId)) {
               var2 = var4;
            }
         }

         if (var2 == null && !this.owner.isRemoved() && !this.owner.hasDisconnected()) {
            var2 = this.owner;
         }

         if (var2 != null) {
            this.owner = var2;
            this.lastPos = var2.position();
            this.lastYaw = var2.getYRot();
         }

         return var2;
      }
   }
}
