package com.flpv.server;

import com.flpv.alerts.FLPVAlerts;
import com.flpv.apps.FLPVApps;
import com.flpv.atmo.FLPVAtmosphereServer;
import com.flpv.blast.BlastBroadcast;
import com.flpv.blocklog.BlockLog;
import com.flpv.blood.BloodWounds;
import com.flpv.blood.BodyHoles;
import com.flpv.blood.BodyShots;
import com.flpv.breach.ArmorHitEffectHandler;
import com.flpv.breach.BloodHitEffectHandler;
import com.flpv.breach.BreachHitHandler;
import com.flpv.combat.ArmaMuzzleOrigin;
import com.flpv.compat.FLPVBusyGuard;
import com.flpv.compat.FLPVDroneLaunchers;
import com.flpv.compat.FLPVDronePusk;
import com.flpv.compat.FLPVDroneViewFix;
import com.flpv.compat.FLPVIvGhostRiders;
import com.flpv.compat.FLPVIvServerConfigFix;
import com.flpv.compat.FLPVParCoolServer;
import com.flpv.compat.FLPVProneResync;
import com.flpv.compat.FLPVPusk;
import com.flpv.compat.FLPVVehicleFlip;
import com.flpv.compat.FLPVWrenchGuard;
import com.flpv.compat.MavicGrenade;
import com.flpv.compat.c4.FLPVC4Blast;
import com.flpv.compat.c4.FLPVC4Rules;
import com.flpv.compat.parcool.FLPVClingBlacklist;
import com.flpv.compat.parcool.FLPVParCoolGuard;
import com.flpv.contracts.FLPVDailyContracts;
import com.flpv.convoy.ConvoyCommands;
import com.flpv.convoy.ConvoyProtection;
import com.flpv.convoy.ConvoyScheduler;
import com.flpv.convoy.bot.BotSense;
import com.flpv.couple.FLPVCarry;
import com.flpv.couple.FLPVCoupleCommands;
import com.flpv.couple.FLPVCouples;
import com.flpv.couple.FLPVHugs;
import com.flpv.decor.FLPVGarlands;
import com.flpv.diag.DiagEvents;
import com.flpv.diag.FLPVDiag;
import com.flpv.diag.HostWatch;
import com.flpv.donate.FLPVGearKeep;
import com.flpv.donate.FLPVTopDonors;
import com.flpv.economy.FLPVBattleCoins;
import com.flpv.economy.FLPVDeliveryZones;
import com.flpv.economy.FLPVFactoryManager;
import com.flpv.economy.FLPVFactoryPlant;
import com.flpv.economy.FLPVHourCaps;
import com.flpv.economy.FLPVInactiveReset;
import com.flpv.economy.FLPVNewcomerBonus;
import com.flpv.economy.FLPVOreNodes;
import com.flpv.economy.FLPVPayDay;
import com.flpv.economy.FLPVRefillCrates;
import com.flpv.economy.FLPVRewipe;
import com.flpv.economy.FLPVShadedWar;
import com.flpv.economy.FLPVSkills;
import com.flpv.economy.FLPVSkladChests;
import com.flpv.economy.FLPVTreasury;
import com.flpv.economy.FLPVTrophies;
import com.flpv.economy.FLPVUnitPerks;
import com.flpv.economy.FLPVWorkGuard;
import com.flpv.exam.FLPVExamCommands;
import com.flpv.exam.FLPVExams;
import com.flpv.explosives.MineField;
import com.flpv.face.FLPVDrinks;
import com.flpv.face.FLPVFace;
import com.flpv.faction.FLPVRoster;
import com.flpv.flashlight.FLPVFlashlightServer;
import com.flpv.goals.FLPVSideGoals;
import com.flpv.group.FLPVGroupCommands;
import com.flpv.group.FLPVGroups;
import com.flpv.guncarry.GunCarry;
import com.flpv.gunkeep.FLPVGunKeep;
import com.flpv.gunskin.FLPVGunSkins;
import com.flpv.gunskin.FLPVSkinMarket;
import com.flpv.gunsmith.FLPVGunsmith;
import com.flpv.gunsmith.FLPVRange;
import com.flpv.gunsmith.FLPVRangeGun;
import com.flpv.hangar.FLPVGarageZones;
import com.flpv.hangar.FLPVHangarGraffiti;
import com.flpv.hangar.FLPVHangarLogic;
import com.flpv.hangar.FLPVHangarSessions;
import com.flpv.haul.FLPVCrateZone;
import com.flpv.haul.FLPVHaul;
import com.flpv.haul.FLPVLoaderJob;
import com.flpv.haul.FLPVTrucker;
import com.flpv.heads.FLPVHeads;
import com.flpv.housing.FLPVHousing;
import com.flpv.housing.FLPVHousingCommands;
import com.flpv.inbound.nuclear.world.NukeGroundFix;
import com.flpv.industry.FLPVBridges;
import com.flpv.industry.FLPVCobwebNoDrops;
import com.flpv.industry.FLPVDroneBlast;
import com.flpv.industry.FLPVFactoryCobwebs;
import com.flpv.industry.FLPVFactoryScaffolds;
import com.flpv.industry.FLPVIndustry;
import com.flpv.ivf.IvfBounty;
import com.flpv.ivf.IvfClear;
import com.flpv.ivf.IvfFuelShop;
import com.flpv.keys.FLPVVehicleKeys;
import com.flpv.kit.KitDonate;
import com.flpv.kit.KitStock;
import com.flpv.kpk.FLPVKpkState;
import com.flpv.kpz.FLPVCuffHands;
import com.flpv.kpz.FLPVCuffLadder;
import com.flpv.kpz.FLPVCuffRestrictions;
import com.flpv.kpz.FLPVExecution;
import com.flpv.kpz.FLPVKpz;
import com.flpv.kpz.FLPVKpzSafeZone;
import com.flpv.kpz.FLPVPrisoners;
import com.flpv.leaderboard.FLPVDailyTop;
import com.flpv.look.FLPVDrawnPatch;
import com.flpv.look.FLPVLook;
import com.flpv.lumber.FLPVLumber;
import com.flpv.map.AllyPositions;
import com.flpv.medical.FLPVMedicine;
import com.flpv.network.FLPVPacketLimiter;
import com.flpv.org.FLPVContracts;
import com.flpv.org.FLPVOrgs;
import com.flpv.org.FLPVPmcFaction;
import com.flpv.org.FLPVPmcPoints;
import com.flpv.org.FLPVPmcZones;
import com.flpv.org.FLPVStandingOrgs;
import com.flpv.pass.FLPVBattlePass;
import com.flpv.pbr.FLPVPbr;
import com.flpv.perebiv.FLPVPerebiv;
import com.flpv.pvd.CrateYard;
import com.flpv.pvd.FLPVPvdPosts;
import com.flpv.pvd.FLPVSnowShovel;
import com.flpv.pvd.PvdBase;
import com.flpv.pvd.PvdSky;
import com.flpv.pvp.FLPVPvp;
import com.flpv.pvp.FLPVPvpVoucher;
import com.flpv.raid.HeliCrash;
import com.flpv.raid.SquareBots;
import com.flpv.schematic.FLPVBuilder;
import com.flpv.schematic.FLPVExampleSchematics;
import com.flpv.schematic.FLPVGhostSync;
import com.flpv.scope.FLPVLpvoServer;
import com.flpv.server.admin.FLPVCreativeLog;
import com.flpv.server.admin.FLPVHeal;
import com.flpv.server.admin.FLPVVanish;
import com.flpv.server.admin.FLPVWarps;
import com.flpv.server.combat.FLPVBackpackKeep;
import com.flpv.server.combat.FLPVBackpackRules;
import com.flpv.server.combat.FLPVBlastZones;
import com.flpv.server.combat.FLPVCarryLimits;
import com.flpv.server.combat.FLPVFriendlyFire;
import com.flpv.server.combat.FLPVPvpMode;
import com.flpv.server.combat.FLPVShotClock;
import com.flpv.server.combat.FLPVVestRules;
import com.flpv.server.moderation.FLPVAfk;
import com.flpv.server.moderation.FLPVModeration;
import com.flpv.server.moderation.FLPVRestart;
import com.flpv.server.perf.HeapRoom;
import com.flpv.server.voicechat.VoiceTunnelServer;
import com.flpv.siren.SirenAdventure;
import com.flpv.siren.SirenAlarm;
import com.flpv.siren.SirenCommands;
import com.flpv.supplier.FLPVNeutralTrader;
import com.flpv.ugon.FLPVUgonka;
import com.flpv.vehicledmg.VehicleDamageCommands;
import com.flpv.vehicledmg.VehicleDamageEvents;
import com.flpv.weed.FLPVWeedDealer;
import com.flpv.weed.WeedAdmin;
import com.flpv.weed.WeedAdventure;
import com.flpv.weed.WeedFarm;
import com.flpv.weed.WeedOrders;
import com.flpv.weed.WeedStashDrop;
import com.flpv.weed.WeedTable;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;

public final class ServerInit {
   private static final Class<?>[] SUBSCRIBERS = new Class[]{
      FLPVPatience.class,
      HostWatch.class,
      FLPVShotClock.class,
      MavicGrenade.class,
      FLPVCorpseSweep.class,
      BotSense.class,
      VoiceTunnelServer.class,
      FLPVPassBadge.class,
      FLPVGearKeep.class,
      KitDonate.class,
      FLPVTopDonors.class,
      FLPVGarlands.class,
      DiagEvents.class,
      MineField.class,
      FLPVLevels.class,
      ArmaMuzzleOrigin.class,
      KitStock.class,
      AllyPositions.class,
      FLPVCorpseDrag.class,
      BlastBroadcast.class,
      FLPVApps.class,
      FLPVServerPerfLog.class,
      FLPVLumber.class,
      FLPVTrophies.class,
      FLPVBridges.class,
      FLPVSnowShovel.class,
      FLPVNeutralTrader.class,
      FLPVIgnore.class,
      FLPVParking.class,
      FLPVRental.class,
      FLPVWipeLaunch.class,
      FLPVPbr.class,
      PvdBase.class,
      PvdSky.class,
      FLPVPvdPosts.class,
      NukeGroundFix.class,
      FLPVPalkaBot.class,
      FLPVStandingOrgs.class,
      FLPVNewbies.class,
      FLPVBattleCoins.class,
      FLPVInactiveReset.class,
      FLPVAtmosphereServer.class,
      ArmorHitEffectHandler.class,
      BloodHitEffectHandler.class,
      BloodWounds.class,
      BodyShots.class,
      BodyHoles.class,
      BreachHitHandler.class,
      FLPVC4Rules.class,
      FLPVC4Blast.class,
      FLPVBlastZones.class,
      FLPVBusyGuard.class,
      FLPVDroneLaunchers.class,
      FLPVDroneViewFix.class,
      FLPVIvGhostRiders.class,
      FLPVIvServerConfigFix.class,
      FLPVParCoolServer.class,
      FLPVProneResync.class,
      FLPVVehicleFlip.class,
      FLPVWrenchGuard.class,
      FLPVClingBlacklist.class,
      FLPVParCoolGuard.class,
      ConvoyCommands.class,
      ConvoyProtection.class,
      ConvoyScheduler.class,
      FLPVBattlePass.class,
      HeliCrash.class,
      SquareBots.class,
      FLPVDeliveryZones.class,
      FLPVFactoryManager.class,
      FLPVFactoryPlant.class,
      FLPVHourCaps.class,
      FLPVNewcomerBonus.class,
      FLPVOreNodes.class,
      FLPVPayDay.class,
      FLPVRefillCrates.class,
      FLPVShadedWar.class,
      FLPVSkills.class,
      FLPVSkladChests.class,
      FLPVTreasury.class,
      FLPVUnitPerks.class,
      FLPVWorkGuard.class,
      FLPVFace.class,
      FLPVMedicine.class,
      FLPVDrinks.class,
      GunCarry.class,
      FLPVLook.class,
      FLPVDrawnPatch.class,
      FLPVRoster.class,
      FLPVGarageZones.class,
      FLPVHangarGraffiti.class,
      FLPVHangarLogic.class,
      FLPVHangarSessions.class,
      FLPVCrateZone.class,
      FLPVHaul.class,
      FLPVLoaderJob.class,
      FLPVTrucker.class,
      CrateYard.class,
      FLPVFlashlightServer.class,
      FLPVGunSkins.class,
      FLPVSkinMarket.class,
      FLPVSideGoals.class,
      FLPVDailyContracts.class,
      FLPVDailyTop.class,
      FLPVCobwebNoDrops.class,
      FLPVDroneBlast.class,
      FLPVFactoryCobwebs.class,
      FLPVFactoryScaffolds.class,
      FLPVIndustry.class,
      IvfBounty.class,
      IvfClear.class,
      IvfFuelShop.class,
      FLPVVehicleKeys.class,
      FLPVKpkState.class,
      FLPVCuffHands.class,
      FLPVCuffLadder.class,
      FLPVCuffRestrictions.class,
      FLPVKpz.class,
      FLPVKpzSafeZone.class,
      FLPVPrisoners.class,
      FLPVExecution.class,
      FLPVPacketLimiter.class,
      FLPVContracts.class,
      FLPVOrgs.class,
      FLPVPmcZones.class,
      FLPVPmcFaction.class,
      FLPVPmcPoints.class,
      FLPVPerebiv.class,
      FLPVPvp.class,
      FLPVPvpVoucher.class,
      FLPVLpvoServer.class,
      FLPVBuilder.class,
      FLPVExampleSchematics.class,
      FLPVGhostSync.class,
      FLPVCreativeLog.class,
      FLPVVanish.class,
      FLPVWarps.class,
      FLPVHeal.class,
      FLPVBackpackKeep.class,
      FLPVGunKeep.class,
      FLPVMedia.class,
      FLPVCreativeInventory.class,
      FLPVBackpackRules.class,
      FLPVCarryLimits.class,
      FLPVVestRules.class,
      FLPVMapRollback.class,
      BlockLog.class,
      FLPVFriendlyFire.class,
      FLPVPvpMode.class,
      FLPVAdminChat.class,
      FLPVAdminTags.class,
      FLPVAdventureMode.class,
      FLPVBookHud.class,
      FLPVBroadcast.class,
      FLPVCapture.class,
      FLPVClientCheck.class,
      FLPVCommandGuard.class,
      FLPVCommandRoles.class,
      FLPVCorpseFast.class,
      FLPVCraftBan.class,
      FLPVDataBackup.class,
      FLPVRewipe.class,
      FLPVExitWatchdog.class,
      FLPVFieldFires.class,
      FLPVLicenceGates.class,
      FLPVWeaponResearchGate.class,
      FLPVLicenses.class,
      FLPVLoginUnstuck.class,
      FLPVSeatReturn.class,
      FLPVLoginShield.class,
      FLPVProneClipGuard.class,
      FLPVMaintenance.class,
      FLPVModGuides.class,
      FLPVNrpChat.class,
      FLPVOnboarding.class,
      FLPVPoi.class,
      FLPVRecruitPath.class,
      FLPVTrainingZone.class,
      FLPVRpg7Backblast.class,
      FLPVRpg7Burst.class,
      FLPVSideBalance.class,
      FLPVSlowRegen.class,
      FLPVSmoke.class,
      FLPVSpawnZone.class,
      FLPVExplosions.class,
      FLPVWipe.class,
      FLPVWipeEpoch.class,
      FLPVAfk.class,
      FLPVModeration.class,
      FLPVRestart.class,
      FLPVUgonka.class,
      VehicleDamageCommands.class,
      FLPVHeads.class,
      FLPVAlerts.class,
      FLPVWeedDealer.class,
      FLPVMapZones.class,
      WeedAdmin.class,
      WeedAdventure.class,
      WeedFarm.class,
      WeedOrders.class,
      WeedStashDrop.class,
      WeedTable.class,
      FLPVGunsmith.class,
      FLPVRange.class,
      FLPVRangeGun.class,
      FLPVExams.class,
      FLPVExamCommands.class,
      FLPVHousing.class,
      FLPVHousingCommands.class,
      FLPVCouples.class,
      FLPVCoupleCommands.class,
      FLPVCarry.class,
      FLPVHugs.class,
      FLPVGroups.class,
      FLPVGroupCommands.class,
      VehicleDamageEvents.class,
      SirenAlarm.class,
      SirenAdventure.class,
      SirenCommands.class,
      FLPVDownedStream.class,
      FLPVPusk.class,
      FLPVDronePusk.class,
      HeapRoom.class
   };

   private ServerInit() {
   }

   public static void init() {
      FLPVAuthStorage.init();
      FLPVLevels.init();
      FLPVUnits.init();
      FLPVZones.init();
      FLPVBaseRegistry.init();
      FLPVPromotion.init();
      FLPVVehicleTerminalManager.init();
      FLPVUserDataManager.init();
      MinecraftForge.EVENT_BUS.register(FLPVServerEvents.class);
   }

   public static void init(IEventBus var0) {
      FLPVDiag.boot();
      init();
      var0.<net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent>addListener(var0x -> registerSubscribers());
   }

   static void registerSubscribers() {
      for (Class var3 : SUBSCRIBERS) {
         MinecraftForge.EVENT_BUS.register(var3);
      }
   }
}
