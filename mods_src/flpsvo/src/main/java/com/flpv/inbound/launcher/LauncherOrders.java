package com.flpv.inbound.launcher;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.compat.SubLevels;
import com.flpv.inbound.strike.LaunchOrigin;
import com.flpv.inbound.strike.Loadout;
import com.flpv.inbound.strike.Munitions;
import com.flpv.inbound.strike.SalvoData;
import com.flpv.inbound.strike.ServerActions;
import com.flpv.inbound.strike.StrikeWorld;
import com.flpv.inbound.strike.Waypoints;
import com.flpv.inbound.util.Terrain;
import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.GameProfileCache;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class LauncherOrders {
   private LauncherOrders() {
   }

   @Nullable
   public static Component fire(ServerLevel var0, FixedLauncherBlockEntity var1) {
      Mission var2 = var1.mission();
      if (var2 == null) {
         return Component.translatable("inbound.fixed_launcher.no_mission.short");
      } else {
         BlockPos var3 = var1.getBlockPos();
         if (SubLevels.inPlotGrid(var0, new ChunkPos(var3))) {
            return Component.translatable("inbound.fixed_launcher.on_craft");
         } else {
            UUID var4 = var1.owner();
            if (var4 != null) {
               MutableComponent var5 = rules(var0.getServer(), var4, var1.position(), var2.point());
               if (var5 != null) {
                  return var5;
               }
            }

            if (busy(var0, var1)) {
               return Component.translatable("inbound.fixed_launcher.busy");
            } else {
               LaunchOrigin.Fixed var12 = new LaunchOrigin.Fixed(var3);
               Loadout var6 = ServerActions.clamp(
                  new Loadout(
                     var2.weapon(), var2.count(), var2.spread(), Loadout.DEFAULT.mode(), "", Loadout.Nuke.DEFAULT.withFlightClearance(var2.flightClearance())
                  )
               );
               MutableComponent var7 = ServerActions.routeProblem(var0, (ServerPlayer)null, false, var2.weapon(), var12, var2.via(), var2.point());
               if (var7 != null) {
                  return var7;
               } else {
                  MutableComponent var8 = Munitions.shortage(var1.store().items(), Munitions.Bill.of(var6));
                  if (var8 != null) {
                     return var8;
                  } else {
                     String var9 = "launcher " + var3.toShortString();
                     Component var10 = var1.lastReport();
                     boolean var11 = ServerActions.fromLauncher(
                        var0, var9, var4, var6, new ServerActions.Aim(var2.target(), var2.point(), (Component)null), var2.via(), var12
                     );
                     if (var11) {
                        return null;
                     } else {
                        return (Component)(var1.lastReport() != var10 ? var1.lastReport() : Component.translatable("inbound.fixed_launcher.failed"));
                     }
                  }
               }
            }
         }
      }
   }

   public static boolean busy(ServerLevel var0, FixedLauncherBlockEntity var1) {
      return SalvoData.busy(var0, new LaunchOrigin.Fixed(var1.getBlockPos())) || !var1.queue().silent(var0.getGameTime());
   }

   @Nullable
   private static MutableComponent rules(MinecraftServer var0, UUID var1, Vec3 var2, Vec3 var3) {
      int var4 = permission(var0, var1);
      if (!(Boolean)InboundConfig.SERVER.designatorForEveryone.get() && var4 < 2) {
         return Component.translatable("inbound.fixed_launcher.no_rights");
      } else {
         int var5 = (Integer)InboundConfig.SERVER.maxActivePerPlayer.get();
         if (var5 > 0 && var4 < 2) {
            int var6 = StrikeWorld.active(var0, var1);
            if (var6 >= var5) {
               return Component.translatable("inbound.too_many_active", new Object[]{var6, var5});
            }
         }

         return inRange(var2, var3) ? null : Component.translatable("inbound.fixed_launcher.out_of_range", new Object[]{InboundConfig.SERVER.mapRange.get()});
      }
   }

   private static boolean inRange(Vec3 var0, Vec3 var1) {
      double var2 = ((Integer)InboundConfig.SERVER.mapRange.get()).intValue();
      double var4 = var1.x - var0.x;
      double var6 = var1.z - var0.z;
      return var4 * var4 + var6 * var6 <= var2 * var2;
   }

   private static int permission(MinecraftServer var0, UUID var1) {
      ServerPlayer var2 = var0.getPlayerList().getPlayer(var1);
      GameProfileCache var3 = var0.getProfileCache();
      GameProfile var4 = var2 != null ? var2.getGameProfile() : (var3 == null ? null : (GameProfile)var3.get(var1).orElse(null));
      return var4 == null ? 0 : var0.getProfilePermissions(var4);
   }

   public static void assign(ServerPlayer var0, ItemStack var1, Loadout var2, ServerActions.Aim var3, Waypoints var4) {
      List<GlobalPos> var5 = LauncherLinks.of(var1);
      Loadout var6 = ServerActions.clamp(var2);
      if (!Mission.accepts(var6.weapon())) {
         var0.displayClientMessage(Component.translatable("inbound.fixed_launcher.unsupported", new Object[]{var6.weapon().displayName()}).withStyle(ChatFormatting.RED), true);
      } else if (var6.nuclear()) {
         var0.displayClientMessage(Component.translatable("inbound.fixed_launcher.no_nuke").withStyle(ChatFormatting.RED), true);
      } else {
         ServerActions.Aim var7 = ServerActions.ruled(var0, var3);
         if (var7 != null) {
            Mission var8 = new Mission(var6.weapon(), var6.count(), var6.spread(), var7.target(), var7.point(), var4, var6.nuke().flightClearance());
            int var9 = 0;
            MutableComponent var10 = null;
            ArrayList var11 = new ArrayList();

            for (GlobalPos var13 : var5) {
               MutableComponent var14 = assign(var0, var13, var8);
               if (var14 == null) {
                  var9++;
               } else if (var10 == null) {
                  var10 = var14;
               }

               if (missing(var0.serverLevel(), var13)) {
                  var11.add(var13);
               }
            }

            if (!var11.isEmpty()) {
               LauncherLinks.forget(var1, var11);
            }

            Inbound.LOG
               .info(
                  "Launcher mission: {} ×{} at {} {} {} — {} of {}, {}",
                  new Object[]{
                     var6.weapon().getSerializedName(),
                     var6.count(),
                     Math.round(var7.point().x),
                     Math.round(var7.point().y),
                     Math.round(var7.point().z),
                     var9,
                     var5.size(),
                     var0.getGameProfile().getName()
                  }
               );
            MutableComponent var15 = var9 > 0
               ? Component.translatable("inbound.fixed_launcher.assigned", new Object[]{var9, var5.size()}).withStyle(ChatFormatting.GOLD)
               : Component.translatable("inbound.fixed_launcher.assigned.none").withStyle(ChatFormatting.RED);
            if (var10 != null && var9 < var5.size()) {
               var15.append(Component.literal(" — ").append(var10).withStyle(ChatFormatting.RED));
            }

            var0.displayClientMessage(var15, true);
         }
      }
   }

   private static boolean missing(ServerLevel var0, GlobalPos var1) {
      return var1.dimension().equals(var0.dimension())
         && Terrain.ready(var0, var1.pos())
         && !(var0.getBlockEntity(var1.pos()) instanceof FixedLauncherBlockEntity);
   }

   @Nullable
   private static MutableComponent assign(ServerPlayer var0, GlobalPos var1, Mission var2) {
      ServerLevel var3 = var0.serverLevel();
      if (!var1.dimension().equals(var3.dimension())) {
         return Component.translatable("inbound.fixed_launcher.elsewhere");
      } else if (!Terrain.ready(var3, var1.pos())) {
         return Component.translatable("inbound.fixed_launcher.not_loaded");
      } else if (var3.getBlockEntity(var1.pos()) instanceof FixedLauncherBlockEntity var5) {
         if (!LauncherLinks.mayCommand(var0, var5)) {
            return Component.translatable("inbound.fixed_launcher.not_yours");
         } else if (busy(var3, var5)) {
            return Component.translatable("inbound.fixed_launcher.busy");
         } else if (!inRange(var5.position(), var2.point())) {
            return Component.translatable("inbound.fixed_launcher.out_of_range", new Object[]{InboundConfig.SERVER.mapRange.get()});
         } else {
            MutableComponent var6 = ServerActions.routeProblem(
               var3, var0, true, var2.weapon(), new LaunchOrigin.Fixed(var1.pos()), var2.via(), var2.point()
            );
            if (var6 != null) {
               return var6;
            } else {
               var5.setMission(var2);
               return null;
            }
         }
      } else {
         return Component.translatable("inbound.fixed_launcher.gone");
      }
   }
}
