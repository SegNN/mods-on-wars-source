package com.flpv.inbound.strike;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.compat.SubLevels;
import com.flpv.inbound.compat.mc120.IPayloadContext;
import com.flpv.inbound.compat.sable.SubLevelAccess;
import com.flpv.inbound.entity.DebrisEntity;
import com.flpv.inbound.entity.LauncherEntity;
import com.flpv.inbound.entity.SpentBoosterEntity;
import com.flpv.inbound.entity.StrikeProjectile;
import com.flpv.inbound.guidance.FlightController;
import com.flpv.inbound.item.DesignatorItem;
import com.flpv.inbound.launcher.LauncherLinks;
import com.flpv.inbound.launcher.LauncherOrders;
import com.flpv.inbound.net.C2S;
import com.flpv.inbound.net.InboundNetwork;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.nuclear.NuclearEvents;
import com.flpv.inbound.nuclear.NuclearStrikes;
import com.flpv.inbound.registry.ModAttachments;
import com.flpv.inbound.registry.ModDataComponents;
import com.flpv.inbound.target.Sides;
import com.flpv.inbound.target.Sightings;
import com.flpv.inbound.target.Target;
import com.flpv.inbound.target.TargetPicker;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class ServerActions {
   private static final int FIRE_INTERVAL = 4;
   private static final double AIRCRAFT_HINT_SLACK = 32.0;

   private ServerActions() {
   }

   public static boolean mayUse(Player var0) {
      return (Boolean)InboundConfig.SERVER.designatorForEveryone.get() || var0.hasPermissions(2);
   }

   public static void fire(C2S.Fire var0, IPayloadContext var1) {
      if (var1.player() instanceof ServerPlayer var3) {
         fire(var3, var0);
      }
   }

   public static void fire(ServerPlayer var0, C2S.Fire var1) {
      if (!mayUse(var0)) {
         var0.displayClientMessage(Component.translatable("inbound.no_permission").withStyle(ChatFormatting.RED), true);
      } else if (!tooSoon(var0, ModAttachments.LAST_FIRE)) {
         Loadout var2 = var1.loadout();
         ServerActions.Aim var3 = var1.aim().isPresent() ? fromHint(var0, var1.aim().get()) : fromMode(var0, var2, var1.aircraft().orElse((UUID)null));
         if (var3 != null) {
            ItemStack var4 = designator(var0);
            if (!LauncherLinks.of(var4).isEmpty()) {
               LauncherOrders.assign(var0, var4, var2, var3, var1.via());
            } else {
               LaunchOrigin.Place var5 = null;
               if (var1.from().isPresent()) {
                  Vec3 var6 = new Vec3(var1.from().get().x, 0.0, var1.from().get().z);
                  MutableComponent var7 = launchSiteProblem(var0, var6);
                  if (var7 != null) {
                     var0.displayClientMessage(var7.withStyle(ChatFormatting.RED), true);
                     return;
                  }

                  var5 = new LaunchOrigin.Place(var6);
               }

               MutableComponent var8 = routeProblem(var0.serverLevel(), var0, true, var2.weapon(), var5, var1.via(), var3.point());
               if (var8 != null) {
                  var0.displayClientMessage(var8.withStyle(ChatFormatting.RED), true);
               } else {
                  strike(var0, var2.weapon(), var2.count(), var2.spread(), var3, var2.nuke(), var1.via(), var5, true);
               }
            }
         }
      }
   }

   @Nullable
   public static MutableComponent launchSiteProblem(ServerPlayer var0, Vec3 var1) {
      if (!NuclearKeys.trusted(var0)) {
         return Component.translatable("inbound.map.launch.ops_only");
      } else if (!inWorld(var0.serverLevel(), var1)) {
         return outsideWorld(var1);
      } else if (var0.level().dimensionType().hasCeiling()) {
         return Component.translatable("inbound.map.no_ceiling");
      } else {
         return !groundInRange(var0, var1.x, var1.z)
            ? Component.translatable("inbound.map.launch.out_of_range", new Object[]{InboundConfig.SERVER.mapRange.get()})
            : null;
      }
   }

   private static ItemStack designator(ServerPlayer var0) {
      if (var0.isUsingItem() && var0.getUseItem().getItem() instanceof DesignatorItem) {
         return var0.getUseItem();
      } else {
         for (InteractionHand var4 : InteractionHand.values()) {
            ItemStack var5 = var0.getItemInHand(var4);
            if (var5.getItem() instanceof DesignatorItem) {
               return var5;
            }
         }

         return ItemStack.EMPTY;
      }
   }

   @Nullable
   public static MutableComponent routeProblem(
      ServerLevel var0, @Nullable ServerPlayer var1, boolean var2, WeaponType var3, @Nullable LaunchOrigin var4, Waypoints var5, Vec3 var6
   ) {
      if (var4 != null && !inWorld(var0, var4.at())) {
         return outsideWorld(var4.at());
      } else if (var5.isEmpty()) {
         return null;
      } else {
         WeaponSpec.Route var7 = var3.spec().route();
         if (!var7.waypoints()) {
            return Component.translatable("inbound.route.unsupported", new Object[]{var3.displayName()});
         } else {
            for (Vec3 var9 : var5.points()) {
               if (!inWorld(var0, var9)) {
                  return outsideWorld(var9);
               }

               if (var2 && var1 != null && !groundInRange(var1, var9.x, var9.z)) {
                  return Component.translatable("inbound.route.out_of_range", new Object[]{InboundConfig.SERVER.mapRange.get()});
               }
            }

            Vec3 var10 = var4 != null ? var4.at() : (var1 != null ? var1.position() : var5.points().get(0));
            return !var5.within(var3, var10, var6)
               ? Component.translatable("inbound.route.too_long", new Object[]{var3.displayName(), kilometres(var5.length(var10, var6)), kilometres(var7.reach())})
               : null;
         }
      }
   }

   private static boolean inWorld(ServerLevel var0, Vec3 var1) {
      return Double.isFinite(var1.x) && Double.isFinite(var1.z) && var0.getWorldBorder().isWithinBounds(var1.x, var1.z);
   }

   private static MutableComponent outsideWorld(Vec3 var0) {
      return Component.translatable("inbound.route.outside_world", new Object[]{Mth.floor(var0.x), Mth.floor(var0.z)});
   }

   private static String kilometres(double var0) {
      return String.format(Locale.ROOT, "%.1f", var0 / 1000.0);
   }

   public static void retarget(C2S.Retarget var0, IPayloadContext var1) {
      if (var1.player() instanceof ServerPlayer var3 && mayUse(var3)) {
         ServerLevel var4 = var3.serverLevel();
         if (var4.getEntity(var0.projectile()) instanceof StrikeProjectile var6 && var3.getUUID().equals(var6.ownerId())) {
            if (var6.isNuclear() && !NuclearKeys.trusted(var3)) {
               var3.displayClientMessage(Component.translatable("inbound.nuke.no_retarget").withStyle(ChatFormatting.RED), true);
            } else {
               C2S.AimHint var7 = var0.aim();
               if (valid(var7) && !(var7.point().distanceToSqr(var6.position()) > 1048576.0)) {
                  if (!tooSoon(var3, ModAttachments.LAST_RETARGET)) {
                     ServerActions.Aim var8 = resolveHint(var4, var3, var7);
                     ServerActions.Aim var9 = var8 == null ? null : sighted(var3, var8, var3x -> CameraLink.holds(var4, var6, var3x, var8.point()));
                     if (var9 != null && var6.retarget(var9.target(), var9.point())) {
                        Object var10 = var9.label() != null ? var9.label() : Component.translatable("inbound.target.point");
                        var3.displayClientMessage(Component.translatable("inbound.retargeted", new Object[]{var10}).withStyle(ChatFormatting.GOLD), true);
                        Inbound.LOG
                           .info(
                              "Retarget: {} → {} {} {} — {}",
                              new Object[]{
                                 var6.getType().getDescriptionId(),
                                 Mth.floor(var9.point().x),
                                 Mth.floor(var9.point().y),
                                 Mth.floor(var9.point().z),
                                 var3.getGameProfile().getName()
                              }
                           );
                     }
                  }
               }
            }
         }
      }
   }

   public static void cameraView(C2S.CameraView var0, IPayloadContext var1) {
      if (var1.player() instanceof ServerPlayer var3) {
         CameraLink.receive(var3, var0.projectile(), var0.yaw(), var0.pitch());
      }
   }

   public static void setLoadout(C2S.SetLoadout var0, IPayloadContext var1) {
      if (var1.player() instanceof ServerPlayer var3) {
         ItemStack var4 = var3.getItemInHand(var0.hand());
         if (var4.getItem() instanceof DesignatorItem) {
            ModDataComponents.loadout(var4, clamp(var0.loadout()));
         }
      }
   }

   public static void mapPlayers(C2S.MapPlayers var0, IPayloadContext var1) {
      if (var1.player() instanceof ServerPlayer var3) {
         S2C.MapPlayers var4 = mapPlayers(var3, var3.server.getPlayerList().getPlayers());
         if (var4 != null) {
            InboundNetwork.sendToPlayer(var3, var4);
         }
      }
   }

   @Nullable
   public static S2C.MapPlayers mapPlayers(ServerPlayer var0, Collection<? extends ServerPlayer> var1) {
      return mayUse(var0) && !tooSoon(var0, ModAttachments.LAST_MAP_PLAYERS)
         ? new S2C.MapPlayers(marks(var0, var1), (Boolean)InboundConfig.SERVER.mapPlayers.get())
         : null;
   }

   private static List<S2C.MapPlayer> marks(ServerPlayer var0, Collection<? extends ServerPlayer> var1) {
      boolean var2 = (Boolean)InboundConfig.SERVER.sightRules.get();
      ServerLevel var3 = var0.serverLevel();
      ArrayList var4 = new ArrayList();
      HashMap var5 = new HashMap();

      for (ServerPlayer var7 : var1) {
         if (var7 != var0 && var7.level() == var3 && !var7.isSpectator() && !var7.isInvisible()) {
            boolean var8 = Sides.friendly(var0, var7);
            if (!var8 && var2) {
               var5.put(var7.getUUID(), var7);
            } else if (withinMapRange(var0, var7.getX(), var7.getZ())) {
               var4.add(
                  new S2C.MapPlayer(var7.getUUID(), mapName(var7.getGameProfile().getName()), var7.getX(), var7.getZ(), Sightings.Kind.PLAYER, var8, 0)
               );
            }
         }
      }

      if (!var2) {
         return var4;
      } else {
         long var11 = var3.getGameTime();

         for (Sightings.Contact var9 : Sightings.contacts(var3, Sides.side(var0))) {
            if ((var9.kind() != Sightings.Kind.PLAYER || var5.containsKey(var9.id())) && withinMapRange(var0, var9.pos().x, var9.pos().z)) {
               int var10 = (int)(Math.max(0L, var9.age(var11) - 10L) / 20L);
               var4.add(new S2C.MapPlayer(var9.id(), mapName(var9.name()), var9.pos().x, var9.pos().z, var9.kind(), false, var10));
            }
         }

         return var4;
      }
   }

   private static String mapName(String var0) {
      return StringUtil.truncateStringIfNecessary(var0, 64, false);
   }

   public static void clear(C2S.Clear var0, IPayloadContext var1) {
      if (var1.player() instanceof ServerPlayer var3 && mayUse(var3) && !tooSoon(var3, ModAttachments.LAST_FIRE)) {
         var3.sendSystemMessage(recall(var3).withStyle(ChatFormatting.GRAY));
      }
   }

   private static boolean tooSoon(ServerPlayer var0, ModAttachments.Token<Long> var1) {
      long var2 = var0.serverLevel().getGameTime();
      if (ModAttachments.has(var0, var1) && var2 - ModAttachments.<Long>get(var0, var1) < 4L) {
         return true;
      } else {
         ModAttachments.set(var0, var1, var2);
         return false;
      }
   }

   private static boolean valid(C2S.AimHint var0) {
      return finite(var0.point()) && finite(var0.plotPos());
   }

   private static boolean finite(Vec3 var0) {
      return Double.isFinite(var0.x) && Double.isFinite(var0.y) && Double.isFinite(var0.z);
   }

   public static Loadout clamp(Loadout var0) {
      boolean var1 = var0.nuke().onCarrier() && (Boolean)InboundConfig.SERVER.carrierNukes.get();
      Loadout.Nuke var2 = new Loadout.Nuke(
         Math.min(var0.nuke().yieldKt(), (Integer)InboundConfig.SERVER.nukeMaxYield.get()),
         var0.nuke().airBurst(),
         var1,
         var0.weapon() == WeaponType.NUKE ? var0.nuke().highExplosiveTier() : 0,
         var0.nuke().flightClearance()
      );
      Loadout var3 = new Loadout(var0.weapon(), var0.count(), var0.spread(), var0.mode(), var0.player(), var2);
      return var3.nuclear()
         ? new Loadout(var0.weapon(), 1, 0, var0.mode(), var0.player(), var2)
         : new Loadout(
            var0.weapon(),
            Math.min(var0.count(), (Integer)InboundConfig.SERVER.maxSalvo.get()),
            Math.min(var0.spread(), (Integer)InboundConfig.SERVER.maxSpread.get()),
            var0.mode(),
            var0.player(),
            var2
         );
   }

   public static boolean mayUseNuke(ServerPlayer var0) {
      return (Boolean)InboundConfig.SERVER.nukeEnabled.get() && (!(Boolean)InboundConfig.SERVER.nukeOpsOnly.get() || var0.hasPermissions(2));
   }

   public static boolean strike(
      ServerPlayer var0,
      WeaponType var1,
      int var2,
      int var3,
      ServerActions.Aim var4,
      Loadout.Nuke var5,
      Waypoints var6,
      @Nullable LaunchOrigin var7,
      boolean var8
   ) {
      if (var8) {
         var4 = ruled(var0, var4);
         if (var4 == null) {
            return false;
         }
      }

      Loadout var9 = order(var1, var2, var3, var5);
      if (var9.nuclear() && !mayUseNuke(var0)) {
         var0.displayClientMessage(
            Component.translatable(InboundConfig.SERVER.nukeEnabled.get() ? "inbound.nuke.ops_only" : "inbound.nuke.disabled").withStyle(ChatFormatting.RED), true
         );
         return false;
      } else {
         int var10 = (Integer)InboundConfig.SERVER.maxActivePerPlayer.get();
         if (var10 > 0 && !var0.hasPermissions(2)) {
            int var11 = StrikeWorld.active(var0.server, var0.getUUID());
            if (var11 >= var10) {
               var0.displayClientMessage(Component.translatable("inbound.too_many_active", new Object[]{var11, var10}).withStyle(ChatFormatting.RED), true);
               return false;
            }
         }

         Munitions.Bill var12 = var8 && !var0.getAbilities().instabuild ? Munitions.Bill.of(var9) : null;
         if (var12 != null && !Munitions.pay(var0, var12)) {
            return false;
         } else {
            if (var4.label() != null) {
               var0.sendSystemMessage(locked(var1, var4).withStyle(ChatFormatting.GOLD));
            }

            return var9.nuclear() && var8 && !NuclearKeys.trusted(var0)
               ? NuclearKeys.order(var0, var0.server.getPlayerList().getPlayers(), var9, var4, var6, var12)
               : launch(var0.serverLevel(), var0.getGameProfile().getName(), var0, var0.getYRot(), var9, var4, var6, var7, var12);
         }
      }
   }

   @Nullable
   public static ServerActions.Aim ruled(ServerPlayer var0, ServerActions.Aim var1) {
      if (!withinMapRange(var0, var1.point().x, var1.point().z)) {
         var0.displayClientMessage(Component.translatable("inbound.map.out_of_range", new Object[]{InboundConfig.SERVER.mapRange.get()}).withStyle(ChatFormatting.RED), true);
         return null;
      } else {
         return sighted(var0, var1, var1x -> seesNow(var0, var1x));
      }
   }

   @Nullable
   public static ServerActions.Aim sighted(ServerPlayer var0, ServerActions.Aim var1, Predicate<Target> var2) {
      Target var3 = var1.target();
      if (!(var3 instanceof Target.OfEntity) && !(var3 instanceof Target.OfSubLevel)) {
         return var1;
      } else {
         ServerActions.Aim var4 = new ServerActions.Aim(new Target.Sighted(var3, var1.point()), var1.point(), var1.label());
         if (!(Boolean)InboundConfig.SERVER.sightRules.get()) {
            return var4;
         } else {
            ServerLevel var5 = var0.serverLevel();
            UUID var6;
            Component var7;
            if (var3 instanceof Target.OfEntity var8) {
               Entity var9 = var5.getEntity(var8.uuid());
               Player var10 = var9 != null ? rider(var9) : null;
               if (var10 == null || Sides.friendly(var0, var10)) {
                  return var4;
               }

               var6 = var10.getUUID();
               var7 = var10.getDisplayName();
            } else {
               SubLevelAccess var12 = SubLevels.containing(var5, ((Target.OfSubLevel)var3).plotPos());
               if (var12 == null) {
                  return var4;
               }

               var6 = var12.getUniqueId();
               var7 = SubLevels.describe(var12);
            }

            if (var2.test(var3)) {
               return var4;
            } else {
               Sightings.Contact var13 = Sightings.contact(var5, Sides.side(var0), var6);
               if (var13 == null) {
                  var0.displayClientMessage(Component.translatable("inbound.target.unseen", new Object[]{var7}).withStyle(ChatFormatting.RED), true);
                  return null;
               } else {
                  long var14 = var13.age(var5.getGameTime());
                  if (var14 <= 10L) {
                     return var4;
                  } else {
                     Vec3 var11 = var13.kind() == Sightings.Kind.PLAYER ? var13.pos().add(0.0, 1.0, 0.0) : var13.pos();
                     var0.sendSystemMessage(
                        Component.translatable("inbound.target.last_seen", new Object[]{var7, Math.max(1L, var14 / 20L)}).withStyle(ChatFormatting.GOLD)
                     );
                     return new ServerActions.Aim(new Target.Point(var11), var11, (Component)null);
                  }
               }
            }
         }
      }
   }

   private static boolean seesNow(ServerPlayer var0, Target var1) {
      ServerLevel var2 = var0.serverLevel();
      if (var1 instanceof Target.OfEntity var3) {
         Entity var7 = var2.getEntity(var3.uuid());
         Player var6 = var7 == null ? null : rider(var7);
         return var7 != null && (Sightings.sees(var0, var7) || var6 != null && var6 != var7 && Sightings.sees(var0, var6));
      } else if (!(var1 instanceof Target.OfSubLevel var4)) {
         return true;
      } else {
         SubLevelAccess var5 = SubLevels.containing(var2, var4.plotPos());
         return var5 != null && Sightings.seesCraft(var0, var5);
      }
   }

   private static MutableComponent locked(WeaponType var0, ServerActions.Aim var1) {
      Target var2 = var1.target();
      if (var2 instanceof Target.Sighted) {
         return var0.spec().tracking() == WeaponSpec.Tracking.CAMERA
            ? Component.translatable("inbound.target.locked.camera", new Object[]{var1.label(), Component.keybind("key.inbound.camera")})
            : Component.translatable("inbound.target.locked.point", new Object[]{var1.label()});
      } else {
         return !(var2 instanceof Target.OfEntity) && !(var2 instanceof Target.OfSubLevel)
            ? Component.translatable("inbound.target.locked.place", new Object[]{var1.label()})
            : Component.translatable("inbound.target.locked", new Object[]{var1.label()});
      }
   }

   public static boolean dispatch(
      ServerLevel var0,
      String var1,
      float var2,
      WeaponType var3,
      int var4,
      int var5,
      ServerActions.Aim var6,
      Loadout.Nuke var7,
      Waypoints var8,
      @Nullable LaunchOrigin var9
   ) {
      return launch(var0, var1, (ServerPlayer)null, (UUID)null, var2, order(var3, var4, var5, var7), var6, var8, var9, (Munitions.Bill)null);
   }

   public static boolean fromLauncher(
      ServerLevel var0, String var1, @Nullable UUID var2, Loadout var3, ServerActions.Aim var4, Waypoints var5, LaunchOrigin.Fixed var6
   ) {
      return launch(var0, var1, (ServerPlayer)null, var2, 0.0F, clamp(var3), var4, var5, var6, (Munitions.Bill)null);
   }

   private static Loadout order(WeaponType var0, int var1, int var2, Loadout.Nuke var3) {
      return clamp(new Loadout(var0, var1, var2, TargetMode.LOOK, "", var3));
   }

   private static boolean launch(
      ServerLevel var0,
      String var1,
      @Nullable ServerPlayer var2,
      float var3,
      Loadout var4,
      ServerActions.Aim var5,
      Waypoints var6,
      @Nullable LaunchOrigin var7,
      @Nullable Munitions.Bill var8
   ) {
      return launch(var0, var1, var2, var2 == null ? null : var2.getUUID(), var3, var4, var5, var6, var7, var8);
   }

   private static boolean launch(
      ServerLevel var0,
      String var1,
      @Nullable ServerPlayer var2,
      @Nullable UUID var3,
      float var4,
      Loadout var5,
      ServerActions.Aim var6,
      Waypoints var7,
      @Nullable LaunchOrigin var8,
      @Nullable Munitions.Bill var9
   ) {
      StrikeService.log(var0, var1, var5.weapon(), var5.count(), var5.spread(), var6.target(), var6.point(), var7, var8);
      float var10 = var8 != null ? FlightController.anglesTo(var8.at(), var6.point())[0] : var4;
      if (var5.count() <= 1 && var5.spread() <= 0 && !LaunchPlaces.waits(var0, var5.weapon(), var8)) {
         String var11 = "launch failed";

         StrikeService.Result var12;
         try {
            var12 = var2 == null
               ? StrikeService.launch(var0, var5.weapon(), var6.target(), var6.point(), var10, var3, true, var5.nuke(), var7, var8)
               : StrikeService.launchBy(var0, var5.weapon(), var6.target(), var6.point(), var10, var2, true, var5.nuke(), var7, var8);
         } catch (RuntimeException var14) {
            Inbound.LOG.error("Launch {} failed with an exception — {}", new Object[]{var5.weapon().getSerializedName(), var1, var14});
            var12 = StrikeService.Result.FAILED;
            var11 = "launch failed with an exception";
         }

         if (var2 != null) {
            if (var12.ok()) {
               StrikeService.confirm(var2, var5.weapon(), var12.eta());
            } else {
               var2.displayClientMessage(Component.translatable("inbound.launch_failed").withStyle(ChatFormatting.RED), true);
            }

            if (!var12.ok() && var9 != null) {
               Munitions.refund(List.of(var2), var2.getUUID(), var9, var11);
            }
         }

         return var12.ok();
      } else {
         SalvoData.start(var0, var5.weapon(), var5.count(), var5.spread(), var6.target(), var6.point(), var10, var3, var5.nuke(), var7, var8, var9 != null);
         return true;
      }
   }

   @Nullable
   private static ServerActions.Aim fromHint(ServerPlayer var0, C2S.AimHint var1) {
      if (!valid(var1)) {
         notFound(var0);
         return null;
      } else {
         if (var1.kind() == 4) {
            ServerLevel var2 = var0.serverLevel();
            if (!groundInRange(var0, var1.point().x, var1.point().z)
               || var1.point().y < var2.getMinBuildHeight()
               || var1.point().y >= var2.getMaxBuildHeight()) {
               notFound(var0);
               return null;
            }
         } else if (var1.kind() == 3) {
            if (var0.level().dimensionType().hasCeiling()) {
               var0.displayClientMessage(Component.translatable("inbound.map.no_ceiling").withStyle(ChatFormatting.RED), true);
               return null;
            }

            if (!groundInRange(var0, var1.point().x, var1.point().z)) {
               var0.displayClientMessage(
                  Component.translatable("inbound.map.out_of_range", new Object[]{InboundConfig.SERVER.mapRange.get()}).withStyle(ChatFormatting.RED), true
               );
               return null;
            }
         } else {
            double var4 = (Integer)InboundConfig.SERVER.aimRange.get() + 32;
            if (var1.point().distanceToSqr(var0.getEyePosition()) > var4 * var4) {
               notFound(var0);
               return null;
            }
         }

         return resolveHint(var0.serverLevel(), var0, var1);
      }
   }

   public static boolean groundInRange(ServerPlayer var0, double var1, double var3) {
      return var0.level().dimensionType().hasCeiling() ? false : withinMapRange(var0, var1, var3) && var0.level().getWorldBorder().isWithinBounds(var1, var3);
   }

   public static boolean withinMapRange(ServerPlayer var0, double var1, double var3) {
      double var5 = ((Integer)InboundConfig.SERVER.mapRange.get()).intValue();
      double var7 = var1 - var0.getX();
      double var9 = var3 - var0.getZ();
      return var7 * var7 + var9 * var9 <= var5 * var5;
   }

   @Nullable
   private static ServerActions.Aim resolveHint(ServerLevel var0, ServerPlayer var1, C2S.AimHint var2) {
      switch (var2.kind()) {
         case 1:
            Entity var3 = var0.getEntity(var2.entityId());
            if (var3 != null && TargetPicker.aimable(var1).test(var3) && var3.getBoundingBox().inflate(8.0).contains(var2.point())) {
               return new ServerActions.Aim(Target.OfEntity.of(var3, var2.point()), var2.point(), var3.getDisplayName());
            }
            break;
         case 2:
            SubLevelAccess var4 = SubLevels.containing(var0, var2.plotPos());
            Vec3 var5 = var4 == null ? null : SubLevels.toWorld(var0, var2.plotPos());
            if (var5 != null && var5.distanceToSqr(var2.point()) <= 1024.0) {
               return new ServerActions.Aim(new Target.OfSubLevel(var2.plotPos()), var5, SubLevels.describe(var4));
            }
            break;
         case 3:
            return groundAim(var0, var2);
         case 4:
            return new ServerActions.Aim(new Target.Point(var2.point(), true), var2.point(), (Component)null);
      }

      return new ServerActions.Aim(new Target.Point(var2.point()), var2.point(), (Component)null);
   }

   public static ServerActions.Aim groundAim(ServerLevel var0, C2S.AimHint var1) {
      return groundAim(var0, var1.point().x, var1.point().z, var1.mapSurface());
   }

   public static ServerActions.Aim groundAim(ServerLevel var0, double var1, double var3, Optional<Integer> var5) {
      Target.Ground var6 = Target.Ground.at(var0, var1, var3, var5);
      return new ServerActions.Aim(var6, var6.pos(), Component.translatable("inbound.target.map_point", new Object[]{Mth.floor(var1), Mth.floor(var3)}));
   }

   @Nullable
   public static ServerActions.Aim fromMode(ServerPlayer var0, Loadout var1, @Nullable UUID var2) {
      ServerLevel var3 = var0.serverLevel();
      switch (var1.mode()) {
         case AROUND_ME:
            return new ServerActions.Aim(new Target.Point(var0.position()), var0.position(), (Component)null);
         case PLAYER:
            ServerPlayer var4 = findPlayer(var0.server, var1.player());
            if (var4 == null) {
               var0.displayClientMessage(Component.translatable("inbound.player_not_found", new Object[]{var1.player()}).withStyle(ChatFormatting.RED), false);
               return null;
            } else if (var4.level() != var3) {
               var0.displayClientMessage(Component.translatable("inbound.player_other_world", new Object[]{var4.getDisplayName()}).withStyle(ChatFormatting.RED), false);
               return null;
            } else {
               if (!withinMapRange(var0, var4.getX(), var4.getZ())) {
                  var0.displayClientMessage(
                     Component.translatable("inbound.player_out_of_range", new Object[]{var4.getDisplayName(), InboundConfig.SERVER.mapRange.get()})
                        .withStyle(ChatFormatting.RED),
                     false
                  );
                  return null;
               }

               return atPlayer(var4);
            }
         case MAP:
            notFound(var0);
            return null;
         case AIRCRAFT:
            SubLevelAccess var5 = var2 == null ? null : SubLevels.byId(var3, var0.position(), var2);
            if (var5 == null) {
               notFound(var0);
               return null;
            }

            Vec3 var6 = SubLevels.center(var5);
            return new ServerActions.Aim(new Target.OfSubLevel(SubLevels.toPlot(var5, var6)), var6, SubLevels.describe(var5));
         default:
            TargetPicker.Pick var7 = TargetPicker.pick(var3, var0, var0.getEyePosition(), var0.getLookAngle(), ((Integer)InboundConfig.SERVER.aimRange.get()).intValue());
            if (var7 == null) {
               notFound(var0);
               return null;
            } else {
               Component var8 = var7.kind() != TargetPicker.Kind.ENTITY && var7.kind() != TargetPicker.Kind.PLAYER && var7.kind() != TargetPicker.Kind.AIRCRAFT
                  ? null
                  : var7.label();
               return new ServerActions.Aim(var7.target(), var7.point(), var8);
            }
      }
   }

   @Nullable
   private static Player rider(Entity var0) {
      if (var0 instanceof Player var1) {
         return var1;
      } else {
         Entity var2 = var0.getRootVehicle();
         if (var2 instanceof Player var3) {
            return var3;
         } else {
            for (Entity var5 : var2.getIndirectPassengers()) {
               if (var5 instanceof Player) {
                  return (Player)var5;
               }
            }

            return null;
         }
      }
   }

   public static ServerActions.Aim atPlayer(Entity var0) {
      return new ServerActions.Aim(new Target.OfEntity(var0.getUUID(), new Vec3(0.0, 1.0, 0.0)), var0.position().add(0.0, 1.0, 0.0), (Component)null);
   }

   @Nullable
   public static ServerPlayer findPlayer(MinecraftServer var0, String var1) {
      return var1 != null && !var1.isBlank() ? var0.getPlayerList().getPlayerByName(var1) : null;
   }

   private static void notFound(ServerPlayer var0) {
      var0.displayClientMessage(Component.translatable("inbound.target_not_found").withStyle(ChatFormatting.RED), true);
   }

   public static int clearAll(MinecraftServer var0, boolean var1, String var2) {
      Predicate<StrikeProjectile> var3 = var1x -> var1 || !var1x.isNuclear();
      ArrayList<UUID> var4 = new ArrayList<>();
      int var5 = 0;
      int var6 = 0;
      int var7 = 0;
      int var8 = 0;
      int var9 = 0;
      ArrayList<String> var10 = new ArrayList<>();

      for (ServerLevel var12 : var0.getAllLevels()) {
         List<UUID> var13 = VirtualFlights.get(var12).clear(var12, var3);
         var6 += var13.size();
         var4.addAll(var13);
         ArrayList<Entity> var14 = new ArrayList<>();
         ArrayList<LauncherEntity> var15 = new ArrayList<>();
         ArrayList<StrikeProjectile> var16 = new ArrayList<>();

         for (StrikeProjectile var18 : VirtualFlights.get(var12).flights()) {
            if (var18.flightPhase().onLauncher()) {
               var16.add(var18);
            }
         }

         for (Entity var25 : var12.getAllEntities()) {
            if (var25 instanceof StrikeProjectile var19) {
               if (var3.test(var19)) {
                  var14.add(var19);
               } else if (var19.flightPhase().onLauncher()) {
                  var16.add(var19);
               }
            } else if (var25 instanceof LauncherEntity var20) {
               var15.add(var20);
            } else if (var25 instanceof DebrisEntity || var25 instanceof SpentBoosterEntity) {
               var14.add(var25);
            }
         }

         for (LauncherEntity var26 : var15) {
            if (var16.stream().noneMatch(var26::serves)) {
               var14.add(var26);
            }
         }

         for (Entity var27 : var14) {
            if (var27 instanceof StrikeProjectile) {
               var4.add(var27.getUUID());
            } else if (var27 instanceof LauncherEntity) {
               var7++;
            }

            var27.discard();
         }

         var8 += StrikeWorld.clearSalvos(var12, var1);
         if (var1) {
            NuclearEvents var24 = NuclearEvents.get(var12);

            for (NuclearEvents.ScheduledStrike var29 : var24.scheduled()) {
               var10.add(
                  "ICBM #"
                     + var29.id()
                     + " ("
                     + Math.round(var29.yieldKt())
                     + " kt at "
                     + Mth.floor(var29.target().x)
                     + " "
                     + Mth.floor(var29.target().y)
                     + " "
                     + Mth.floor(var29.target().z)
                     + ")"
               );
            }

            var9 += var24.detonations().size();
            var5 += NuclearStrikes.clear(var12);
         }
      }

      if (var1) {
         var5 += NuclearKeys.cancelAll(
            var0, var0.getPlayerList().getPlayers(), Component.translatable("inbound.nuke.key.cancelled").withStyle(ChatFormatting.GRAY), "nuclear clear — " + var2
         );
      }

      InboundNetwork.sendToAllPlayers(new S2C.Cleared(Optional.empty(), var1, var4));
      Inbound.LOG
         .info(
            "Clear{} — {}: projectiles {} (off-world {}), launchers {}, salvos {}{}{}",
            new Object[]{
               var1 ? " with nukes" : "",
               var2,
               var4.size(),
               var6,
               var7,
               var8,
               var10.isEmpty() ? "" : "; " + String.join(", ", var10),
               var9 == 0 ? "" : "; detonations forgotten " + var9
            }
         );
      return var5 + var4.size();
   }

   public static ServerActions.Recalled recall(MinecraftServer var0, UUID var1, String var2) {
      Predicate<StrikeProjectile> var3 = var1x -> var1.equals(var1x.ownerId()) && !var1x.isNuclear();
      ArrayList<UUID> var4 = new ArrayList<>();
      int var5 = 0;
      int var6 = 0;
      int var7 = 0;
      int var8 = 0;
      int var9 = 0;
      int var10 = 0;

      for (ServerLevel var12 : var0.getAllLevels()) {
         List<UUID> var13 = VirtualFlights.get(var12).clear(var12, var1x -> var3.test(var1x) && (var1x.flightPhase().onLauncher() || var1x.recallable()));
         var8 += var13.size();
         var4.addAll(var13);
         ArrayList<StrikeProjectile> var14 = new ArrayList<>();
         ArrayList<StrikeProjectile> var15 = new ArrayList<>();
         ArrayList<LauncherEntity> var16 = new ArrayList<>();
         ArrayList<StrikeProjectile> var17 = new ArrayList<>();

         for (StrikeProjectile var19 : VirtualFlights.get(var12).flights()) {
            if (var19.flightPhase().onLauncher()) {
               var17.add(var19);
            }
         }

         for (Entity var26 : var12.getAllEntities()) {
            if (var26 instanceof StrikeProjectile var20) {
               if (!var20.flightPhase().onLauncher()) {
                  if (var3.test(var20)) {
                     var14.add(var20);
                  }
               } else if (var3.test(var20)) {
                  var15.add(var20);
               } else {
                  var17.add(var20);
               }
            } else if (var26 instanceof LauncherEntity var21 && var1.equals(var21.ownerId())) {
               var16.add(var21);
            }
         }

         for (StrikeProjectile var27 : var15) {
            var27.discard();
            var4.add(var27.getUUID());
            var7++;
         }

         for (LauncherEntity var28 : var16) {
            if (var17.stream().noneMatch(var28::serves)) {
               var28.discard();
               var9++;
            }
         }

         for (StrikeProjectile var29 : var14) {
            if (var29.recall(var12)) {
               if (var29.isRemoved()) {
                  var4.add(var29.getUUID());
                  var5++;
               } else {
                  var6++;
               }
            }
         }

         var10 += SalvoData.get(var12).cancel(var12, var1, var0.getPlayerList().getPlayers(), false);
      }

      InboundNetwork.sendToAllPlayers(new S2C.Cleared(Optional.of(var1), false, var4));
      Inbound.LOG
         .info(
            "Stand down — {}: self-destructed {}, turned away {}, taken off launchers {} (launchers {}), off-world {}, salvos {}",
            new Object[]{var2, var5, var6, var7, var9, var8, var10}
         );
      return new ServerActions.Recalled(var5 + var6 + var7 + var8, var10);
   }

   public static MutableComponent recall(ServerPlayer var0) {
      ServerActions.Recalled var1 = recall(var0.server, var0.getUUID(), var0.getGameProfile().getName());
      return Component.translatable("inbound.recalled", new Object[]{var1.projectiles(), var1.salvos()});
   }

   public static MutableComponent clearedMessage(int var0, boolean var1) {
      return Component.translatable(var1 ? "inbound.cleared" : "inbound.cleared.conventional", new Object[]{var0});
   }

   public record Aim(Target target, Vec3 point, @Nullable Component label) {
   }

   public record Recalled(int projectiles, int salvos) {
   }
}
