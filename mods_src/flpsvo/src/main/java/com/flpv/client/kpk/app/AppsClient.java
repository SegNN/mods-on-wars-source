package com.flpv.client.kpk.app;

import com.flpv.FLPV;
import com.flpv.client.FLPVClientData;
import com.flpv.client.FLPVFieldSpawn;
import com.flpv.client.FLPVLicenceClient;
import com.flpv.client.HomeChoice;
import com.flpv.client.atmo.FLPVAtmosphere;
import com.flpv.client.couple.CoupleClient;
import com.flpv.client.diag.ClientCrashes;
import com.flpv.client.drone.MavicGrenadeClient;
import com.flpv.client.exam.ExamClient;
import com.flpv.client.face.FLPVFaceClient;
import com.flpv.client.group.GroupClient;
import com.flpv.client.gui.FLPVChangeTeamScreen;
import com.flpv.client.gui.FLPVGunsmithScreen;
import com.flpv.client.gui.FLPVLumberScreen;
import com.flpv.client.gui.FLPVPerebivScreen;
import com.flpv.client.gui.FLPVTraderScreen;
import com.flpv.client.gui.FLPVTruckerScreen;
import com.flpv.client.gui.FLPVWeedDealerScreen;
import com.flpv.client.gui.economy.FLPVBotCheckScreen;
import com.flpv.client.gui.economy.FLPVHelperScreen;
import com.flpv.client.gui.economy.FLPVIndustryRepairScreen;
import com.flpv.client.gui.economy.FLPVWarehouseScreen;
import com.flpv.client.gui.menu.AdminConvoyState;
import com.flpv.client.gui.menu.AdminCreativeState;
import com.flpv.client.gui.menu.AdminFactionsState;
import com.flpv.client.gui.menu.PlayerReportApp;
import com.flpv.client.gui.rp.FLPVDossierPage;
import com.flpv.client.guitar.GuitarClient;
import com.flpv.client.gunpose.GunPoses;
import com.flpv.client.gunskin.GunSkinClient;
import com.flpv.client.hangar.FLPVHangarClient;
import com.flpv.client.housing.FLPVHousingScreen;
import com.flpv.client.hud.ConvoyMarksClient;
import com.flpv.client.hud.FLPVAdminTagsClient;
import com.flpv.client.hud.FLPVChatBubbles;
import com.flpv.client.hud.FLPVNewcomerBonusHud;
import com.flpv.client.hud.FLPVOreNodesClient;
import com.flpv.client.hud.FLPVPlayerCardHud;
import com.flpv.client.hud.FLPVPvpModeHud;
import com.flpv.client.hud.FLPVRecruitPathHud;
import com.flpv.client.hud.FLPVUgonkaClient;
import com.flpv.client.hud.FLPVVehicleFlipHud;
import com.flpv.client.hud.PassMark;
import com.flpv.client.kpk.KpkCapture;
import com.flpv.client.kpk.KpkMapZones;
import com.flpv.client.kpk.KpkPlan;
import com.flpv.client.kpk.KpkWeedDealer;
import com.flpv.client.kpk.KpkWeedRoute;
import com.flpv.client.kpk.Navigation;
import com.flpv.client.kpz.FLPVKpzClient;
import com.flpv.client.look.ClientLook;
import com.flpv.client.pvd.PvdClient;
import com.flpv.client.pvd.YardClient;
import com.flpv.client.render.FLPVCrateZoneRender;
import com.flpv.client.render.LumberZonesClient;
import com.flpv.client.voicechat.VoiceTunnelClient;
import com.flpv.network.FLPVAppC2SPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.weed.client.WeedCutGame;
import com.flpv.weed.client.WeedHud;
import com.flpv.weed.client.WeedPlantGame;
import com.flpv.weed.client.WeedPourGame;
import com.flpv.weed.client.WeedTableGame;
import com.flpv.weed.client.WeedWaterGame;
import io.netty.buffer.Unpooled;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingIn;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class AppsClient {
   private static int ticksSinceJoin = -1;
   private static final Set<String> OUTDATED = ConcurrentHashMap.newKeySet();

   private AppsClient() {
   }

   public static void send(String var0, int var1, Consumer<FriendlyByteBuf> var2) {
      FriendlyByteBuf var3 = new FriendlyByteBuf(Unpooled.buffer());

      try {
         var2.accept(var3);
         byte[] var4 = new byte[var3.readableBytes()];
         var3.readBytes(var4);
         if (var4.length <= 28000) {
            FLPVNetwork.sendToServerSafe(new FLPVAppC2SPacket(var0, var1, var4));
            return;
         }
      } finally {
         var3.release();
      }
   }

   public static void send(String var0, int var1) {
      send(var0, var1, var0x -> {});
   }

   public static boolean outdated(String var0) {
      return OUTDATED.contains(var0);
   }

   public static void clearOutdated() {
      OUTDATED.clear();
   }

   public static void receive(String var0, int var1, byte[] var2) {
      FriendlyByteBuf var3 = new FriendlyByteBuf(Unpooled.wrappedBuffer(var2));

      try {
         switch (var0) {
            case "bank":
               BankApp.receive(var1, var3);
               break;
            case "msg":
               MessengerState.receive(var1, var3);
               break;
            case "sup":
               SupplierState.receive(var1, var3);
               break;
            case "cap":
               KpkCapture.receive(var1, var3);
               break;
            case "plan":
               KpkPlan.receive(var1, var3);
               break;
            case "hangar":
               FLPVHangarClient.receive(var1, var3);
               break;
            case "kpz":
               FLPVKpzClient.receive(var1, var3);
               break;
            case "fac":
               RosterState.receive(var1, var3);
               break;
            case "veh":
               VehiclesApp.receive(var1, var3);
               break;
            case "pvp":
               PvpState.receive(var1, var3);
               break;
            case "res":
               ResearchState.receive(var1, var3);
               break;
            case "bat":
               BattleState.receive(var1, var3);
               break;
            case "don":
               DonateApp.receive(var1, var3);
               break;
            case "mask":
               MaskShopApp.receive(var1, var3);
               break;
            case "inv":
               InventoryApp.receive(var1, var3);
               break;
            case "goal":
               SideGoalsWidget.receive(var1, var3);
               break;
            case "ctr":
               PassApp.receiveTasks(var1, var3);
               break;
            case "pass":
               PassApp.receive(var1, var3);
               break;
            case "gskin":
               GunSkinClient.receive(var1, var3);
               break;
            case "gskinf":
               GunSkinClient.receiveFetch(var1, var3);
               break;
            case "gkeep":
               GunKeepApp.receive(var1, var3);
               break;
            case "stat":
               StatsApp.receive(var1, var3);
               break;
            case "skl":
               SkillsApp.receive(var1, var3);
               break;
            case "bub":
               FLPVChatBubbles.receive(var1, var3);
               break;
            case "face":
               FLPVFaceClient.receive(var1, var3);
               break;
            case "guns":
               GunPoses.receive(var1, var3);
               break;
            case "atm":
               FLPVAtmosphere.receive(var1, var3);
               break;
            case "nbonus":
               FLPVNewcomerBonusHud.receive(var1, var3);
               break;
            case "org":
               OrgState.receive(var1, var3);
               break;
            case "dos":
               FLPVDossierPage.receive(var1, var3);
               break;
            case "wh":
               FLPVWarehouseScreen.receive(var1, var3);
               break;
            case "zn":
               FLPVCrateZoneRender.receive(var1, var3);
               break;
            case "admf":
               AdminFactionsState.receive(var1, var3);
               break;
            case "admc":
               AdminCreativeState.receive(var1, var3);
               break;
            case "cvy":
               AdminConvoyState.receive(var1, var3);
               break;
            case "nav":
               Navigation.receive(var1, var3);
               break;
            case "help":
               FLPVHelperScreen.receive(var1, var3);
               break;
            case "irep":
               FLPVIndustryRepairScreen.receive(var1, var3);
               break;
            case "ore":
               FLPVOreNodesClient.receive(var1, var3);
               break;
            case "bot":
               FLPVBotCheckScreen.receive(var1, var3);
               break;
            case "path":
               FLPVRecruitPathHud.receive(var1, var3);
               break;
            case "side":
               FLPVChangeTeamScreen.receive(var1, var3);
               break;
            case "truck":
               FLPVTruckerScreen.receive(var1, var3);
               break;
            case "flip":
               FLPVVehicleFlipHud.receive(var1, var3);
               break;
            case "ugon":
               FLPVUgonkaClient.receive(var1, var3);
               break;
            case "cvm":
               ConvoyMarksClient.receive(var1, var3);
               break;
            case "perebiv":
               FLPVPerebivScreen.receive(var1, var3);
               break;
            case "lumber":
               LumberZonesClient.receive(var1, var3);
               break;
            case "rent":
               if (var1 == 3) {
                  FLPVLumberScreen.open(var3);
               }
               break;
            case "field":
               FLPVFieldSpawn.receive(var1, var3);
               break;
            case "trader":
               FLPVTraderScreen.receive(var1, var3);
               break;
            case "mzn":
               KpkMapZones.receive(var1, var3);
               break;
            case "gsmith":
               FLPVGunsmithScreen.receive(var1, var3);
               break;
            case "exam":
               ExamClient.receive(var1, var3);
               break;
            case "home":
               FLPVHousingScreen.receive(var1, var3);
               break;
            case "hspawn":
               HomeChoice.receive(var1, var3);
               break;
            case "weed":
               if (var1 == 2) {
                  KpkWeedDealer.receive(var3);
               } else if (var1 == 10) {
                  WeedPlantGame.receive(var3);
               } else if (var1 == 11) {
                  WeedHud.receive(var3);
               } else {
                  if (var1 != 12 && var1 != 13) {
                     if (var1 != 14 && var1 != 15) {
                        if (var1 == 18) {
                           WeedPourGame.receive(var3);
                        } else if (var1 == 19) {
                           WeedWaterGame.receive(var3);
                        } else if (var1 == 16) {
                           DarknetBot.receive(var3);
                        } else if (var1 == 20) {
                           DarknetBot.receiveBot(var3);
                        } else if (var1 == 17) {
                           KpkWeedRoute.receive(var3);
                        } else {
                           FLPVWeedDealerScreen.receive(var1, var3);
                        }
                        break;
                     }

                     WeedTableGame.receive(var1, var3);
                     break;
                  }

                  WeedCutGame.receive(var1, var3);
               }
               break;
            case "lic":
               FLPVLicenceClient.receive(var1, var3);
               break;
            case "media":
               FLPVClientData.media = var1 == 1 && var3.readBoolean();
               break;
            case "pcard":
               FLPVPlayerCardHud.receive(var1, var3);
               break;
            case "rlist":
               PlayerReportApp.receive(var1, var3);
               break;
            case "atag":
               FLPVAdminTagsClient.receive(var1, var3);
               break;
            case "pvpm":
               FLPVPvpModeHud.receive(var1, var3);
               break;
            case "look":
               ClientLook.receive(var1, var3);
               break;
            case "diag":
               ClientCrashes.receive(var1, var3);
               break;
            case "badge":
               PassMark.receive(var1, var3);
               break;
            case "voice":
               VoiceTunnelClient.receive(var1, var3);
               break;
            case "mavic":
               MavicGrenadeClient.receive(var1, var3);
               break;
            case "gtr":
               GuitarClient.receive(var1, var3);
               break;
            case "grp":
               GroupClient.receive(var1, var3);
               break;
            case "pvd":
               PvdClient.receive(var1, var3);
               break;
            case "yard":
               YardClient.receive(var1, var3);
               break;
            case "couple":
               CoupleClient.receive(var1, var3);
         }

         OUTDATED.remove(var0);
      } catch (Exception var9) {
         OUTDATED.add(var0);
         FLPV.LOGGER
            .warn("Tablet app '{}' op {}: bad packet (the server mod is probably older than the client): {}", new Object[]{var0, var1, var9.toString()});
      } finally {
         var3.release();
      }
   }

   @SubscribeEvent
   public static void onJoin(LoggingIn var0) {
      ticksSinceJoin = 0;
   }

   @SubscribeEvent
   public static void onLeave(LoggingOut var0) {
      ticksSinceJoin = -1;
      MessengerState.MUTED.clear();
   }

   @SubscribeEvent
   public static void onTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END && ticksSinceJoin >= 0) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.player != null && var1.level != null) {
            if (++ticksSinceJoin >= 80) {
               ticksSinceJoin = -1;
               send("msg", 24);
            }
         }
      }
   }

   public static void onTabletOpened() {
      send("msg", 25);
      send("sup", 3);
      send("bank", 1);
      send("bat", 1);
      send("inv", 1);
      send("org", 1);
      send("msg", 24);
      send("cap", 3);
      send("veh", 1);
   }
}
