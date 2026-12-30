package com.flpv.apps;

import com.flpv.FLPV;
import com.flpv.blood.BodyShots;
import com.flpv.compat.FLPVVehicleFlip;
import com.flpv.compat.MavicGrenade;
import com.flpv.config.FLPVConfig;
import com.flpv.contracts.FLPVDailyContracts;
import com.flpv.convoy.ConvoyAdmin;
import com.flpv.couple.FLPVCouples;
import com.flpv.decor.DecorHands;
import com.flpv.diag.FLPVDiag;
import com.flpv.donate.FLPVDonate;
import com.flpv.donate.FLPVStatsApp;
import com.flpv.economy.FLPVBattleCoins;
import com.flpv.economy.FLPVFactoryPrices;
import com.flpv.economy.FLPVMineManager;
import com.flpv.economy.FLPVResearch;
import com.flpv.economy.FLPVSkills;
import com.flpv.economy.FLPVWarehouse;
import com.flpv.economy.FLPVWorkGuard;
import com.flpv.exam.FLPVExams;
import com.flpv.face.FLPVFace;
import com.flpv.faction.FLPVBlanks;
import com.flpv.faction.FLPVDossier;
import com.flpv.faction.FLPVFactionApp;
import com.flpv.goals.FLPVSideGoals;
import com.flpv.guitar.FLPVGuitar;
import com.flpv.gunkeep.FLPVGunKeep;
import com.flpv.gunskin.FLPVGunSkins;
import com.flpv.gunsmith.FLPVGunsmith;
import com.flpv.hangar.FLPVFieldTerminal;
import com.flpv.hangar.FLPVHangarNet;
import com.flpv.hangar.FLPVVehiclesApp;
import com.flpv.haul.FLPVTrucker;
import com.flpv.housing.FLPVHomeSpawn;
import com.flpv.housing.FLPVHousing;
import com.flpv.industry.FLPVIndustryRepair;
import com.flpv.kpz.FLPVKpz;
import com.flpv.look.FLPVLook;
import com.flpv.look.FLPVMaskShop;
import com.flpv.lumber.FLPVLumber;
import com.flpv.network.FLPVAppS2CPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.org.FLPVOrgApp;
import com.flpv.pass.FLPVBattlePass;
import com.flpv.perebiv.FLPVPerebiv;
import com.flpv.pvd.PvdBase;
import com.flpv.pvp.FLPVPvpApp;
import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVBookHud;
import com.flpv.server.FLPVCapture;
import com.flpv.server.FLPVHelperNpc;
import com.flpv.server.FLPVMapPlan;
import com.flpv.server.FLPVNav;
import com.flpv.server.FLPVPromotion;
import com.flpv.server.FLPVRental;
import com.flpv.server.FLPVReports;
import com.flpv.server.FLPVSideBalance;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVAdminFactions;
import com.flpv.server.admin.FLPVCreativeLog;
import com.flpv.server.interaction.FLPVPlayerCardNet;
import com.flpv.supplier.FLPVNeutralTrader;
import com.flpv.supplier.FLPVSupplier;
import com.flpv.ugon.FLPVUgonka;
import com.flpv.weed.FLPVWeedDealer;
import io.netty.buffer.Unpooled;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

public final class FLPVApps {
   private static final Map<String, FLPVApps.Handler> HANDLERS = new ConcurrentHashMap<>();
   private static final Map<UUID, long[]> RATE = new ConcurrentHashMap<>();
   private static final int PACKETS_PER_SECOND = 40;
   private static int tickCounter;
   public static final Set<String> TABLET_APPS = Set.of(
      "bank",
      "msg",
      "sup",
      "hangar",
      "fac",
      "veh",
      "pvp",
      "res",
      "bat",
      "don",
      "inv",
      "stat",
      "org",
      "wh",
      "skl",
      "gskin",
      "gkeep",
      "weed",
      "plan",
      "mask",
      "goal",
      "ctr",
      "pass"
   );

   private FLPVApps() {
   }

   public static void handle(ServerPlayer var0, String var1, int var2, byte[] var3) {
      FLPVApps.Handler var4 = HANDLERS.get(var1);
      if (var4 != null) {
         if (FLPVAuthStorage.isAuthenticated(var0.getUUID())) {
            if (!tabletRefused(var0, var1)) {
               if (allow(var0.getUUID())) {
                  FLPVDiag.app(var0, var1, var2);
                  FriendlyByteBuf var5 = new FriendlyByteBuf(Unpooled.wrappedBuffer(var3));

                  try {
                     var4.handle(var0, var2, var5);
                  } catch (Throwable var10) {
                     FLPV.LOGGER.warn("App '{}' op {} from {} failed: {}", new Object[]{var1, var2, var0.getGameProfile().getName(), var10.toString()});
                     FLPVDiag.caught("приложение " + var1 + " " + var2, var10);
                  } finally {
                     var5.release();
                  }
               }
            }
         }
      }
   }

   public static boolean tabletRefused(ServerPlayer var0, String var1) {
      if (var0 != null && var1 != null && TABLET_APPS.contains(var1)) {
         try {
            return FLPVKpz.handsTied(var0);
         } catch (Throwable var3) {
            return false;
         }
      } else {
         return false;
      }
   }

   public static void testResetRate() {
      RATE.clear();
   }

   private static boolean allow(UUID var0) {
      long var1 = System.currentTimeMillis();
      long[] var3 = RATE.computeIfAbsent(var0, var2 -> new long[]{var1, 0L});
      synchronized (var3) {
         if (var1 - var3[0] >= 1000L) {
            var3[0] = var1;
            var3[1] = 0L;
         }

         return ++var3[1] <= 40L;
      }
   }

   public static void send(ServerPlayer var0, String var1, int var2, Consumer<FriendlyByteBuf> var3) {
      if (var0 != null && var0.connection != null) {
         FriendlyByteBuf var4 = new FriendlyByteBuf(Unpooled.buffer());

         try {
            var3.accept(var4);
            byte[] var5 = new byte[var4.readableBytes()];
            var4.readBytes(var5);
            FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new FLPVAppS2CPacket(var1, var2, var5));
         } finally {
            var4.release();
         }
      }
   }

   public static void send(ServerPlayer var0, String var1, int var2) {
      send(var0, var1, var2, var0x -> {});
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         FLPVPlayerIds.touch(var1);
         FLPVSupplier.onLogin(var1);

         try {
            if (!(Boolean)FLPVConfig.PROFILE_API_ENABLED.get()) {
               FLPVBank.onProfileReady(var1);
            }
         } catch (Throwable var3) {
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         RATE.remove(var1.getUUID());
         FLPVMessenger.onLogout(var1);
         FLPVReports.left(var1);
         FLPVSupplier.onLogout(var1);
         FLPVWarehouse.onLogout(var1.getUUID());
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         FLPVSupplier.tick(var0.getServer());
         if (tickCounter % 100 == 0) {
            FLPVBank.tick(var0.getServer());
            FLPVActionLog.flushAuto(false);
         }

         if (++tickCounter % 600 == 0) {
            flush();
         }
      }
   }

   @SubscribeEvent
   public static void onServerStopping(ServerStoppingEvent var0) {
      FLPVActionLog.flushAuto(true);
      flush();
      FLPVPromotion.flush();
      FLPVJson.finishAndGoSync();
      FLPVUserDataManager.flushAll();
   }

   public static void flush() {
      FLPVPlayerIds.flush();
      FLPVBank.flush();
      FLPVMessenger.flush();
      FLPVSupplier.flush();
      FLPVResearch.flush();
   }

   static {
      HANDLERS.put("bank", FLPVBank::handle);
      HANDLERS.put("fprice", FLPVFactoryPrices::handle);
      HANDLERS.put("msg", FLPVMessenger::handle);
      HANDLERS.put("body", BodyShots::handle);
      HANDLERS.put("dos", FLPVDossier::handle);
      HANDLERS.put("sup", FLPVSupplier::handle);
      HANDLERS.put("hangar", FLPVHangarNet::handle);
      HANDLERS.put("fac", FLPVFactionApp::handle);
      HANDLERS.put("kpz", FLPVKpz::handle);
      HANDLERS.put("blank", FLPVBlanks::handle);
      HANDLERS.put("veh", FLPVVehiclesApp::handle);
      HANDLERS.put("pvp", FLPVPvpApp::handle);
      HANDLERS.put("res", FLPVResearch::handle);
      HANDLERS.put("bat", FLPVBattleCoins::handle);
      HANDLERS.put("don", FLPVDonate::handle);
      HANDLERS.put("inv", FLPVDonate::handleInventory);
      HANDLERS.put("gskin", FLPVGunSkins::handle);
      HANDLERS.put("gskinf", FLPVGunSkins::handleFetch);
      HANDLERS.put("gkeep", FLPVGunKeep::handle);
      HANDLERS.put("stat", FLPVStatsApp::handle);
      HANDLERS.put("skl", FLPVSkills::handle);
      HANDLERS.put("truck", FLPVTrucker::handle);
      HANDLERS.put("perebiv", FLPVPerebiv::handle);
      HANDLERS.put("weed", FLPVWeedDealer::handle);
      HANDLERS.put("gsmith", FLPVGunsmith::handle);
      HANDLERS.put("bub", FLPVBubbles::handle);
      HANDLERS.put("org", FLPVOrgApp::handle);
      HANDLERS.put("wh", FLPVWarehouse::handle);
      HANDLERS.put("admf", FLPVAdminFactions::handle);
      HANDLERS.put("cvy", ConvoyAdmin::handle);
      HANDLERS.put("admc", FLPVCreativeLog::handle);
      HANDLERS.put("cap", FLPVCapture::handle);
      HANDLERS.put("plan", FLPVMapPlan::handle);
      HANDLERS.put("nav", FLPVNav::handle);
      HANDLERS.put("rlist", FLPVReports::handleList);
      HANDLERS.put("path", FLPVBookHud::handle);
      HANDLERS.put("help", FLPVHelperNpc::handle);
      HANDLERS.put("lumber", FLPVLumber::handle);
      HANDLERS.put("rent", FLPVRental::handle);
      HANDLERS.put("field", FLPVFieldTerminal::handle);
      HANDLERS.put("trader", FLPVNeutralTrader::handle);
      HANDLERS.put("mine", FLPVMineManager::handle);
      HANDLERS.put("irep", FLPVIndustryRepair::handle);
      HANDLERS.put("ugon", FLPVUgonka::handle);
      HANDLERS.put("flip", FLPVVehicleFlip::handle);
      HANDLERS.put("bot", FLPVWorkGuard::handle);
      HANDLERS.put("side", FLPVSideBalance::handle);
      HANDLERS.put("pcard", FLPVPlayerCardNet::handle);
      HANDLERS.put("look", FLPVLook::handle);
      HANDLERS.put("mask", FLPVMaskShop::handle);
      HANDLERS.put("exam", FLPVExams::handle);
      HANDLERS.put("home", FLPVHousing::handle);
      HANDLERS.put("hspawn", FLPVHomeSpawn::handle);
      HANDLERS.put("goal", FLPVSideGoals::handle);
      HANDLERS.put("ctr", FLPVDailyContracts::handle);
      HANDLERS.put("pass", FLPVBattlePass::handle);
      HANDLERS.put("face", FLPVFace::handle);
      HANDLERS.put("diag", FLPVDiag::handle);
      HANDLERS.put("couple", FLPVCouples::handle);
      HANDLERS.put("decor", DecorHands::handle);
      HANDLERS.put("mavic", MavicGrenade::handle);
      HANDLERS.put("pvd", PvdBase::handle);
      HANDLERS.put("gtr", FLPVGuitar::handle);
   }

   public interface Handler {
      void handle(ServerPlayer var1, int var2, FriendlyByteBuf var3) throws Exception;
   }
}
