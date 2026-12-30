package com.flpv.network;

import com.flpv.blast.BlastFxS2CPacket;
import com.flpv.blood.BloodWoundS2CPacket;
import com.flpv.blood.BodyHoleS2CPacket;
import com.flpv.compat.parcool.FLPVParCoolS2CPacket;
import com.flpv.map.AllyPositionsS2CPacket;
import com.flpv.network.interaction.FLPVDocumentSyncPacket;
import com.flpv.network.interaction.FLPVIncomingOfferPacket;
import com.flpv.network.interaction.FLPVIncomingResponsePacket;
import com.flpv.network.interaction.FLPVPassportSyncPacket;
import com.flpv.network.interaction.FLPVPlayerInteractionPacket;
import com.flpv.network.interaction.FLPVTradePacket;
import com.flpv.ragdoll.net.FLPVRagdollInteractPacket;
import com.flpv.ragdoll.net.FLPVRagdollPosePacket;
import com.flpv.ragdoll.net.FLPVRagdollReviveProgressPacket;
import com.flpv.vehicledmg.net.VehicleDamageNetwork;
import com.flpv.voice.VoiceTunnelPackets;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;

public final class FLPVNetwork {
   private static final String PROTOCOL_VERSION = "1";
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation("flpv", "main"), () -> "1", "1"::equals, "1"::equals);

   private FLPVNetwork() {
   }

   public static void register() {
      int var0 = 0;
      CHANNEL.messageBuilder(FLPVUralSupplyActionPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVUralSupplyActionPacket::encode)
         .decoder(FLPVUralSupplyActionPacket::decode)
         .consumerMainThread(FLPVUralSupplyActionPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVUralSupplySyncPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVUralSupplySyncPacket::encode)
         .decoder(FLPVUralSupplySyncPacket::decode)
         .consumerMainThread(FLPVUralSupplySyncPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVSyncStartPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVSyncStartPacket::encode)
         .decoder(FLPVSyncStartPacket::decode)
         .consumerMainThread(FLPVSyncStartPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVChunkPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVChunkPacket::encode)
         .decoder(FLPVChunkPacket::decode)
         .consumerMainThread(FLPVChunkPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVSupplyPointsPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVSupplyPointsPacket::encode)
         .decoder(FLPVSupplyPointsPacket::decode)
         .consumerMainThread(FLPVSupplyPointsPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVPointsPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVPointsPacket::encode)
         .decoder(FLPVPointsPacket::decode)
         .consumerMainThread(FLPVPointsPacket::handle)
         .add();
      CHANNEL.messageBuilder(MarkerAddPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(MarkerAddPacket::encode)
         .decoder(MarkerAddPacket::decode)
         .consumerMainThread(MarkerAddPacket::handle)
         .add();
      CHANNEL.messageBuilder(MarkerRemovePacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(MarkerRemovePacket::encode)
         .decoder(MarkerRemovePacket::decode)
         .consumerMainThread(MarkerRemovePacket::handle)
         .add();
      CHANNEL.messageBuilder(MarkerCreateRequestPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(MarkerCreateRequestPacket::encode)
         .decoder(MarkerCreateRequestPacket::decode)
         .consumerMainThread(MarkerCreateRequestPacket::handle)
         .add();
      CHANNEL.messageBuilder(LineAddPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(LineAddPacket::encode)
         .decoder(LineAddPacket::decode)
         .consumerMainThread(LineAddPacket::handle)
         .add();
      CHANNEL.messageBuilder(LineRemovePacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(LineRemovePacket::encode)
         .decoder(LineRemovePacket::decode)
         .consumerMainThread(LineRemovePacket::handle)
         .add();
      CHANNEL.messageBuilder(LineCreateRequestPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(LineCreateRequestPacket::encode)
         .decoder(LineCreateRequestPacket::decode)
         .consumerMainThread(LineCreateRequestPacket::handle)
         .add();
      CHANNEL.messageBuilder(MarkersSyncPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(MarkersSyncPacket::encode)
         .decoder(MarkersSyncPacket::decode)
         .consumerMainThread(MarkersSyncPacket::handle)
         .add();
      CHANNEL.messageBuilder(BasesSyncPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(BasesSyncPacket::encode)
         .decoder(BasesSyncPacket::decode)
         .consumerMainThread(BasesSyncPacket::handle)
         .add();
      CHANNEL.messageBuilder(TeamSyncPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(TeamSyncPacket::encode)
         .decoder(TeamSyncPacket::decode)
         .consumerMainThread(TeamSyncPacket::handle)
         .add();
      CHANNEL.messageBuilder(TeamSelectRequestPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(TeamSelectRequestPacket::encode)
         .decoder(TeamSelectRequestPacket::decode)
         .consumerMainThread(TeamSelectRequestPacket::handle)
         .add();
      CHANNEL.messageBuilder(SquadSyncPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(SquadSyncPacket::encode)
         .decoder(SquadSyncPacket::decode)
         .consumerMainThread(SquadSyncPacket::handle)
         .add();
      CHANNEL.messageBuilder(SquadActionRequestPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(SquadActionRequestPacket::encode)
         .decoder(SquadActionRequestPacket::decode)
         .consumerMainThread(SquadActionRequestPacket::handle)
         .add();
      CHANNEL.messageBuilder(KitCountsRequestPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(KitCountsRequestPacket::encode)
         .decoder(KitCountsRequestPacket::decode)
         .consumerMainThread(KitCountsRequestPacket::handle)
         .add();
      CHANNEL.messageBuilder(SpawnRequestPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(SpawnRequestPacket::encode)
         .decoder(SpawnRequestPacket::decode)
         .consumerMainThread(SpawnRequestPacket::handle)
         .add();
      CHANNEL.messageBuilder(MatchScoreSyncPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(MatchScoreSyncPacket::encode)
         .decoder(MatchScoreSyncPacket::decode)
         .consumerMainThread(MatchScoreSyncPacket::handle)
         .add();
      CHANNEL.messageBuilder(SquadLeadersSyncPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(SquadLeadersSyncPacket::encode)
         .decoder(SquadLeadersSyncPacket::decode)
         .consumerMainThread(SquadLeadersSyncPacket::handle)
         .add();
      CHANNEL.messageBuilder(ElementDeleteRequestPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(ElementDeleteRequestPacket::encode)
         .decoder(ElementDeleteRequestPacket::decode)
         .consumerMainThread(ElementDeleteRequestPacket::handle)
         .add();
      CHANNEL.messageBuilder(GameStateSyncPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(GameStateSyncPacket::encode)
         .decoder(GameStateSyncPacket::decode)
         .consumerMainThread(GameStateSyncPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVMapSyncStatusPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVMapSyncStatusPacket::encode)
         .decoder(FLPVMapSyncStatusPacket::decode)
         .consumerMainThread(FLPVMapSyncStatusPacket::handle)
         .add();
      CHANNEL.messageBuilder(UniformSyncPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(UniformSyncPacket::encode)
         .decoder(UniformSyncPacket::decode)
         .consumerMainThread(UniformSyncPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVMatchSummaryPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVMatchSummaryPacket::encode)
         .decoder(FLPVMatchSummaryPacket::decode)
         .consumerMainThread(FLPVMatchSummaryPacket::handle)
         .add();
      CHANNEL.messageBuilder(RespawnCooldownSyncPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(RespawnCooldownSyncPacket::encode)
         .decoder(RespawnCooldownSyncPacket::decode)
         .consumerMainThread(RespawnCooldownSyncPacket::handle)
         .add();
      CHANNEL.messageBuilder(TeammatesSyncPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(TeammatesSyncPacket::encode)
         .decoder(TeammatesSyncPacket::decode)
         .consumerMainThread(TeammatesSyncPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVAuthStatusPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVAuthStatusPacket::encode)
         .decoder(FLPVAuthStatusPacket::decode)
         .consumerMainThread(FLPVAuthStatusPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVAuthRequestPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVAuthRequestPacket::encode)
         .decoder(FLPVAuthRequestPacket::decode)
         .consumerMainThread(FLPVAuthRequestPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVAuthResponsePacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVAuthResponsePacket::encode)
         .decoder(FLPVAuthResponsePacket::decode)
         .consumerMainThread(FLPVAuthResponsePacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVSupplySyncPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVSupplySyncPacket::encode)
         .decoder(FLPVSupplySyncPacket::decode)
         .consumerMainThread(FLPVSupplySyncPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVBuildRequestPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVBuildRequestPacket::encode)
         .decoder(FLPVBuildRequestPacket::decode)
         .consumerMainThread(FLPVBuildRequestPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVUpdateWalkieTalkiePacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVUpdateWalkieTalkiePacket::encode)
         .decoder(FLPVUpdateWalkieTalkiePacket::decode)
         .consumerMainThread(FLPVUpdateWalkieTalkiePacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVUpdateWalkieTalkieS2CPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVUpdateWalkieTalkieS2CPacket::encode)
         .decoder(FLPVUpdateWalkieTalkieS2CPacket::decode)
         .consumerMainThread(FLPVUpdateWalkieTalkieS2CPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVUpdateSpeakerPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVUpdateSpeakerPacket::encode)
         .decoder(FLPVUpdateSpeakerPacket::decode)
         .consumerMainThread(FLPVUpdateSpeakerPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVActivateKeyPressedPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVActivateKeyPressedPacket::encode)
         .decoder(FLPVActivateKeyPressedPacket::decode)
         .consumerMainThread(FLPVActivateKeyPressedPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVSyncFrequenciesPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVSyncFrequenciesPacket::encode)
         .decoder(FLPVSyncFrequenciesPacket::decode)
         .consumerMainThread(FLPVSyncFrequenciesPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVUpdateSenderDistancePacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVUpdateSenderDistancePacket::encode)
         .decoder(FLPVUpdateSenderDistancePacket::decode)
         .consumerMainThread(FLPVUpdateSenderDistancePacket::handle)
         .add();
      CHANNEL.messageBuilder(RequestScreenshotPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(RequestScreenshotPacket::encode)
         .decoder(RequestScreenshotPacket::new)
         .consumerMainThread(RequestScreenshotPacket::handle)
         .add();
      CHANNEL.messageBuilder(ScreenshotChunkPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(ScreenshotChunkPacket::encode)
         .decoder(ScreenshotChunkPacket::new)
         .consumerMainThread(ScreenshotChunkPacket::handle)
         .add();
      CHANNEL.messageBuilder(RequestScreenshotListPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(RequestScreenshotListPacket::encode)
         .decoder(RequestScreenshotListPacket::new)
         .consumerMainThread(RequestScreenshotListPacket::handle)
         .add();
      CHANNEL.messageBuilder(ScreenshotListPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(ScreenshotListPacket::encode)
         .decoder(ScreenshotListPacket::new)
         .consumerMainThread(ScreenshotListPacket::handle)
         .add();
      CHANNEL.messageBuilder(RequestCapturedDataPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(RequestCapturedDataPacket::encode)
         .decoder(RequestCapturedDataPacket::new)
         .consumerMainThread(RequestCapturedDataPacket::handle)
         .add();
      CHANNEL.messageBuilder(AdminScreenshotChunkPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(AdminScreenshotChunkPacket::encode)
         .decoder(AdminScreenshotChunkPacket::new)
         .consumerMainThread(AdminScreenshotChunkPacket::handle)
         .add();
      CHANNEL.messageBuilder(AdminRequestScreenshotPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(AdminRequestScreenshotPacket::encode)
         .decoder(AdminRequestScreenshotPacket::new)
         .consumerMainThread(AdminRequestScreenshotPacket::handle)
         .add();
      CHANNEL.messageBuilder(DeleteScreenshotPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(DeleteScreenshotPacket::encode)
         .decoder(DeleteScreenshotPacket::new)
         .consumerMainThread(DeleteScreenshotPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVRankXpNotificationPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVRankXpNotificationPacket::encode)
         .decoder(FLPVRankXpNotificationPacket::decode)
         .consumerMainThread(FLPVRankXpNotificationPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVTpsSyncPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVTpsSyncPacket::encode)
         .decoder(FLPVTpsSyncPacket::decode)
         .consumerMainThread(FLPVTpsSyncPacket::handle)
         .add();
      CHANNEL.messageBuilder(KnockSyncPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(KnockSyncPacket::encode)
         .decoder(KnockSyncPacket::decode)
         .consumerMainThread(KnockSyncPacket::handle)
         .add();
      CHANNEL.messageBuilder(GiveUpRequestPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(GiveUpRequestPacket::encode)
         .decoder(GiveUpRequestPacket::decode)
         .consumerMainThread(GiveUpRequestPacket::handle)
         .add();
      CHANNEL.messageBuilder(ReviveCompletePacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(ReviveCompletePacket::encode)
         .decoder(ReviveCompletePacket::decode)
         .consumerMainThread(ReviveCompletePacket::handle)
         .add();
      CHANNEL.messageBuilder(AutobalanceNotifyPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(AutobalanceNotifyPacket::encode)
         .decoder(AutobalanceNotifyPacket::decode)
         .consumerMainThread(AutobalanceNotifyPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVPlacePingPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVPlacePingPacket::encode)
         .decoder(FLPVPlacePingPacket::decode)
         .consumerMainThread(FLPVPlacePingPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVBroadcastPingPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVBroadcastPingPacket::encode)
         .decoder(FLPVBroadcastPingPacket::decode)
         .consumerMainThread(FLPVBroadcastPingPacket::handle)
         .add();
      CHANNEL.messageBuilder(ReviveStatePacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(ReviveStatePacket::encode)
         .decoder(ReviveStatePacket::decode)
         .consumerMainThread(ReviveStatePacket::handle)
         .add();
      CHANNEL.messageBuilder(ReviveSyncPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(ReviveSyncPacket::encode)
         .decoder(ReviveSyncPacket::decode)
         .consumerMainThread(ReviveSyncPacket::handle)
         .add();
      CHANNEL.messageBuilder(DraggingSyncPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(DraggingSyncPacket::encode)
         .decoder(DraggingSyncPacket::decode)
         .consumerMainThread(DraggingSyncPacket::handle)
         .add();
      CHANNEL.messageBuilder(PurchaseCasePacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(PurchaseCasePacket::encode)
         .decoder(PurchaseCasePacket::decode)
         .consumerMainThread(PurchaseCasePacket::handle)
         .add();
      CHANNEL.messageBuilder(SyncEquippedPatchPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(SyncEquippedPatchPacket::encode)
         .decoder(SyncEquippedPatchPacket::decode)
         .consumerMainThread(SyncEquippedPatchPacket::handle)
         .add();
      CHANNEL.messageBuilder(SyncEquippedKnifePacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(SyncEquippedKnifePacket::encode)
         .decoder(SyncEquippedKnifePacket::decode)
         .consumerMainThread(SyncEquippedKnifePacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVSyncStatsPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVSyncStatsPacket::encode)
         .decoder(FLPVSyncStatsPacket::decode)
         .consumerMainThread(FLPVSyncStatsPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVSyncUserDataPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVSyncUserDataPacket::encode)
         .decoder(FLPVSyncUserDataPacket::decode)
         .consumerMainThread(FLPVSyncUserDataPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVPurchaseResultPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVPurchaseResultPacket::encode)
         .decoder(FLPVPurchaseResultPacket::decode)
         .consumerMainThread(FLPVPurchaseResultPacket::handle)
         .add();
      CHANNEL.messageBuilder(OpenCaseRequestPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(OpenCaseRequestPacket::encode)
         .decoder(OpenCaseRequestPacket::decode)
         .consumerMainThread(OpenCaseRequestPacket::handle)
         .add();
      CHANNEL.messageBuilder(OpenCaseResponsePacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(OpenCaseResponsePacket::encode)
         .decoder(OpenCaseResponsePacket::decode)
         .consumerMainThread(OpenCaseResponsePacket::handle)
         .add();
      CHANNEL.messageBuilder(SaveCustomPatchPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(SaveCustomPatchPacket::encode)
         .decoder(SaveCustomPatchPacket::decode)
         .consumerMainThread(SaveCustomPatchPacket::handle)
         .add();
      CHANNEL.messageBuilder(SyncCustomPatchS2CPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(SyncCustomPatchS2CPacket::encode)
         .decoder(SyncCustomPatchS2CPacket::decode)
         .consumerMainThread(SyncCustomPatchS2CPacket::handle)
         .add();
      CHANNEL.messageBuilder(EquipItemRequestPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(EquipItemRequestPacket::encode)
         .decoder(EquipItemRequestPacket::decode)
         .consumerMainThread(EquipItemRequestPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVEconomySyncPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVEconomySyncPacket::encode)
         .decoder(FLPVEconomySyncPacket::decode)
         .consumerMainThread(FLPVEconomySyncPacket::handle)
         .add();
      CHANNEL.messageBuilder(InteractRagdollPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(InteractRagdollPacket::encode)
         .decoder(InteractRagdollPacket::decode)
         .consumerMainThread(InteractRagdollPacket::handle)
         .add();
      CHANNEL.messageBuilder(ReportActionC2SPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(ReportActionC2SPacket::encode)
         .decoder(ReportActionC2SPacket::decode)
         .consumerMainThread(ReportActionC2SPacket::handle)
         .add();
      CHANNEL.messageBuilder(ReportSyncS2CPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(ReportSyncS2CPacket::encode)
         .decoder(ReportSyncS2CPacket::decode)
         .consumerMainThread(ReportSyncS2CPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVBuildPlacedPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVBuildPlacedPacket::encode)
         .decoder(FLPVBuildPlacedPacket::decode)
         .consumerMainThread(FLPVBuildPlacedPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVBuildPlacementsSyncPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVBuildPlacementsSyncPacket::encode)
         .decoder(FLPVBuildPlacementsSyncPacket::decode)
         .consumerMainThread(FLPVBuildPlacementsSyncPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVBuildRemovedPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVBuildRemovedPacket::encode)
         .decoder(FLPVBuildRemovedPacket::decode)
         .consumerMainThread(FLPVBuildRemovedPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVBuildResultPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVBuildResultPacket::encode)
         .decoder(FLPVBuildResultPacket::decode)
         .consumerMainThread(FLPVBuildResultPacket::handle)
         .add();
      CHANNEL.messageBuilder(TeamLeaderCandidatePacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(TeamLeaderCandidatePacket::encode)
         .decoder(TeamLeaderCandidatePacket::decode)
         .consumerMainThread(TeamLeaderCandidatePacket::handle)
         .add();
      CHANNEL.messageBuilder(TeamLeaderSyncPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(TeamLeaderSyncPacket::encode)
         .decoder(TeamLeaderSyncPacket::decode)
         .consumerMainThread(TeamLeaderSyncPacket::handle)
         .add();
      CHANNEL.messageBuilder(TeamLeaderAssignedPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(TeamLeaderAssignedPacket::encode)
         .decoder(TeamLeaderAssignedPacket::decode)
         .consumerMainThread(TeamLeaderAssignedPacket::handle)
         .add();
      CHANNEL.messageBuilder(RadioStatePacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(RadioStatePacket::encode)
         .decoder(RadioStatePacket::decode)
         .consumerMainThread(RadioStatePacket::handle)
         .add();
      CHANNEL.messageBuilder(RadioSyncPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(RadioSyncPacket::encode)
         .decoder(RadioSyncPacket::decode)
         .consumerMainThread(RadioSyncPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVBuildCreativeDestroyPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVBuildCreativeDestroyPacket::encode)
         .decoder(FLPVBuildCreativeDestroyPacket::decode)
         .consumerMainThread(FLPVBuildCreativeDestroyPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVDebugHitboxesPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVDebugHitboxesPacket::encode)
         .decoder(FLPVDebugHitboxesPacket::decode)
         .consumerMainThread(FLPVDebugHitboxesPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVVehicleSpawnRequestPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVVehicleSpawnRequestPacket::encode)
         .decoder(FLPVVehicleSpawnRequestPacket::decode)
         .consumerMainThread(FLPVVehicleSpawnRequestPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVVehicleSpawnResultPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVVehicleSpawnResultPacket::encode)
         .decoder(FLPVVehicleSpawnResultPacket::decode)
         .consumerMainThread(FLPVVehicleSpawnResultPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVVehicleResupplyRequestPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVVehicleResupplyRequestPacket::encode)
         .decoder(FLPVVehicleResupplyRequestPacket::decode)
         .consumerMainThread(FLPVVehicleResupplyRequestPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVVehicleResupplyResultPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVVehicleResupplyResultPacket::encode)
         .decoder(FLPVVehicleResupplyResultPacket::decode)
         .consumerMainThread(FLPVVehicleResupplyResultPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVVehicleTerminalRequestPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVVehicleTerminalRequestPacket::encode)
         .decoder(FLPVVehicleTerminalRequestPacket::decode)
         .consumerMainThread(FLPVVehicleTerminalRequestPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVVehicleTerminalSyncPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVVehicleTerminalSyncPacket::encode)
         .decoder(FLPVVehicleTerminalSyncPacket::decode)
         .consumerMainThread(FLPVVehicleTerminalSyncPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVVehicleTerminalExitPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVVehicleTerminalExitPacket::encode)
         .decoder(FLPVVehicleTerminalExitPacket::decode)
         .consumerMainThread(FLPVVehicleTerminalExitPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVLeaderOrderPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVLeaderOrderPacket::encode)
         .decoder(FLPVLeaderOrderPacket::decode)
         .consumerMainThread(FLPVLeaderOrderPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVSetLeaderOrderPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVSetLeaderOrderPacket::encode)
         .decoder(FLPVSetLeaderOrderPacket::decode)
         .consumerMainThread(FLPVSetLeaderOrderPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVRanksSyncPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVRanksSyncPacket::encode)
         .decoder(FLPVRanksSyncPacket::decode)
         .consumerMainThread(FLPVRanksSyncPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVPlayerLevelsSyncPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVPlayerLevelsSyncPacket::encode)
         .decoder(FLPVPlayerLevelsSyncPacket::decode)
         .consumerMainThread(FLPVPlayerLevelsSyncPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVUnitsSyncPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVUnitsSyncPacket::encode)
         .decoder(FLPVUnitsSyncPacket::decode)
         .consumerMainThread(FLPVUnitsSyncPacket::handle)
         .add();
      CHANNEL.messageBuilder(MortarActionPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(MortarActionPacket::encode)
         .decoder(MortarActionPacket::decode)
         .consumerMainThread(MortarActionPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVOpenAmmoDepotPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVOpenAmmoDepotPacket::encode)
         .decoder(FLPVOpenAmmoDepotPacket::decode)
         .consumerMainThread(FLPVOpenAmmoDepotPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVAirstrikeRequestPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVAirstrikeRequestPacket::encode)
         .decoder(FLPVAirstrikeRequestPacket::decode)
         .consumerMainThread(FLPVAirstrikeRequestPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVAirstrikeFxPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVAirstrikeFxPacket::encode)
         .decoder(FLPVAirstrikeFxPacket::decode)
         .consumerMainThread(FLPVAirstrikeFxPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVAirstrikeSyncPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVAirstrikeSyncPacket::encode)
         .decoder(FLPVAirstrikeSyncPacket::decode)
         .consumerMainThread(FLPVAirstrikeSyncPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVConcussionPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVConcussionPacket::encode)
         .decoder(FLPVConcussionPacket::decode)
         .consumerMainThread(FLPVConcussionPacket::handle)
         .add();
      CHANNEL.messageBuilder(OpenAdminPanelS2CPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(OpenAdminPanelS2CPacket::encode)
         .decoder(OpenAdminPanelS2CPacket::decode)
         .consumerMainThread(OpenAdminPanelS2CPacket::handle)
         .add();
      CHANNEL.messageBuilder(AdminActionC2SPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(AdminActionC2SPacket::encode)
         .decoder(AdminActionC2SPacket::decode)
         .consumerMainThread(AdminActionC2SPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVRagdollPosePacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVRagdollPosePacket::encode)
         .decoder(FLPVRagdollPosePacket::decode)
         .consumerMainThread(FLPVRagdollPosePacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVRagdollInteractPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVRagdollInteractPacket::encode)
         .decoder(FLPVRagdollInteractPacket::decode)
         .consumerMainThread(FLPVRagdollInteractPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVRagdollReviveProgressPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVRagdollReviveProgressPacket::encode)
         .decoder(FLPVRagdollReviveProgressPacket::decode)
         .consumerMainThread(FLPVRagdollReviveProgressPacket::handle)
         .add();
      CHANNEL.messageBuilder(OpenReforgerInventoryPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(OpenReforgerInventoryPacket::encode)
         .decoder(OpenReforgerInventoryPacket::decode)
         .consumerMainThread(OpenReforgerInventoryPacket::handle)
         .add();
      CHANNEL.messageBuilder(VicinityActionPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(VicinityActionPacket::encode)
         .decoder(VicinityActionPacket::decode)
         .consumerMainThread(VicinityActionPacket::handle)
         .add();
      CHANNEL.messageBuilder(HealBodyPartPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(HealBodyPartPacket::encode)
         .decoder(HealBodyPartPacket::decode)
         .consumerMainThread(HealBodyPartPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVBodyHealthSyncPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVBodyHealthSyncPacket::encode)
         .decoder(FLPVBodyHealthSyncPacket::decode)
         .consumerMainThread(FLPVBodyHealthSyncPacket::handle)
         .add();
      CHANNEL.messageBuilder(UnlockWeaponNodeC2SPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(UnlockWeaponNodeC2SPacket::encode)
         .decoder(UnlockWeaponNodeC2SPacket::decode)
         .consumerMainThread(UnlockWeaponNodeC2SPacket::handle)
         .add();
      CHANNEL.messageBuilder(UnlockWeaponNodeS2CPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(UnlockWeaponNodeS2CPacket::encode)
         .decoder(UnlockWeaponNodeS2CPacket::decode)
         .consumerMainThread(UnlockWeaponNodeS2CPacket::handle)
         .add();
      CHANNEL.messageBuilder(SyncWeaponTechS2CPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(SyncWeaponTechS2CPacket::encode)
         .decoder(SyncWeaponTechS2CPacket::decode)
         .consumerMainThread(SyncWeaponTechS2CPacket::handle)
         .add();
      CHANNEL.messageBuilder(ConvertCoinsC2SPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(ConvertCoinsC2SPacket::encode)
         .decoder(ConvertCoinsC2SPacket::decode)
         .consumerMainThread(ConvertCoinsC2SPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVHitMarkerPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVHitMarkerPacket::encode)
         .decoder(FLPVHitMarkerPacket::decode)
         .consumerMainThread(FLPVHitMarkerPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVBuildDismantleRequestPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVBuildDismantleRequestPacket::encode)
         .decoder(FLPVBuildDismantleRequestPacket::decode)
         .consumerMainThread(FLPVBuildDismantleRequestPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVVehiclesSyncPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVVehiclesSyncPacket::encode)
         .decoder(FLPVVehiclesSyncPacket::decode)
         .consumerMainThread(FLPVVehiclesSyncPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVPlayerInteractionPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVPlayerInteractionPacket::encode)
         .decoder(FLPVPlayerInteractionPacket::new)
         .consumerMainThread(FLPVPlayerInteractionPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVPassportSyncPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVPassportSyncPacket::encode)
         .decoder(FLPVPassportSyncPacket::new)
         .consumerMainThread(FLPVPassportSyncPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVDocumentSyncPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVDocumentSyncPacket::encode)
         .decoder(FLPVDocumentSyncPacket::new)
         .consumerMainThread(FLPVDocumentSyncPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVTradePacket.class, var0++)
         .encoder(FLPVTradePacket::encode)
         .decoder(FLPVTradePacket::new)
         .consumerMainThread(FLPVTradePacket::handle)
         .add();
      CHANNEL.messageBuilder(PromotionSyncS2CPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(PromotionSyncS2CPacket::encode)
         .decoder(PromotionSyncS2CPacket::decode)
         .consumerMainThread(PromotionSyncS2CPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVTriggerDialogueS2CPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVTriggerDialogueS2CPacket::encode)
         .decoder(FLPVTriggerDialogueS2CPacket::decode)
         .consumerMainThread(FLPVTriggerDialogueS2CPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVRegisterRPC2SPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVRegisterRPC2SPacket::encode)
         .decoder(FLPVRegisterRPC2SPacket::decode)
         .consumerMainThread(FLPVRegisterRPC2SPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVPromotionSignC2SPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVPromotionSignC2SPacket::encode)
         .decoder(FLPVPromotionSignC2SPacket::decode)
         .consumerMainThread(FLPVPromotionSignC2SPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVTeleportBasePacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVTeleportBasePacket::encode)
         .decoder(FLPVTeleportBasePacket::decode)
         .consumerMainThread(FLPVTeleportBasePacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVIncomingOfferPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVIncomingOfferPacket::encode)
         .decoder(FLPVIncomingOfferPacket::new)
         .consumerMainThread(FLPVIncomingOfferPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVIncomingResponsePacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVIncomingResponsePacket::encode)
         .decoder(FLPVIncomingResponsePacket::new)
         .consumerMainThread(FLPVIncomingResponsePacket::handle)
         .add();
      var0 = FLPVEconomyNetwork.register(CHANNEL, var0);
      var0 = VehicleDamageNetwork.register(CHANNEL, var0);
      CHANNEL.messageBuilder(FLPVServerTimerS2CPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVServerTimerS2CPacket::encode)
         .decoder(FLPVServerTimerS2CPacket::decode)
         .consumerMainThread(FLPVServerTimerS2CPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVParCoolS2CPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVParCoolS2CPacket::encode)
         .decoder(FLPVParCoolS2CPacket::decode)
         .consumerNetworkThread(FLPVParCoolS2CPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVClientReportC2SPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVClientReportC2SPacket::encode)
         .decoder(FLPVClientReportC2SPacket::decode)
         .consumerMainThread(FLPVClientReportC2SPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVHeadS2CPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVHeadS2CPacket::encode)
         .decoder(FLPVHeadS2CPacket::decode)
         .consumerMainThread(FLPVHeadS2CPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVHeadClearS2CPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVHeadClearS2CPacket::encode)
         .decoder(FLPVHeadClearS2CPacket::decode)
         .consumerMainThread(FLPVHeadClearS2CPacket::handle)
         .add();
      CHANNEL.messageBuilder(RadioConfigPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(RadioConfigPacket::encode)
         .decoder(RadioConfigPacket::decode)
         .consumerMainThread(RadioConfigPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVMachineModeS2CPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVMachineModeS2CPacket::encode)
         .decoder(FLPVMachineModeS2CPacket::decode)
         .consumerMainThread(FLPVMachineModeS2CPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVMachineModeC2SPacket.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVMachineModeC2SPacket::encode)
         .decoder(FLPVMachineModeC2SPacket::decode)
         .consumerMainThread(FLPVMachineModeC2SPacket::handle)
         .add();
      CHANNEL.messageBuilder(FLPVGunFarShotS2CPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVGunFarShotS2CPacket::encode)
         .decoder(FLPVGunFarShotS2CPacket::decode)
         .consumerMainThread(FLPVGunFarShotS2CPacket::handle)
         .add();
      CHANNEL.messageBuilder(BloodWoundS2CPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(BloodWoundS2CPacket::encode)
         .decoder(BloodWoundS2CPacket::decode)
         .consumerMainThread(BloodWoundS2CPacket::handle)
         .add();
      CHANNEL.messageBuilder(AllyPositionsS2CPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(AllyPositionsS2CPacket::encode)
         .decoder(AllyPositionsS2CPacket::decode)
         .consumerMainThread(AllyPositionsS2CPacket::handle)
         .add();
      CHANNEL.messageBuilder(BlastFxS2CPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(BlastFxS2CPacket::encode)
         .decoder(BlastFxS2CPacket::decode)
         .consumerMainThread(BlastFxS2CPacket::handle)
         .add();
      CHANNEL.messageBuilder(BodyHoleS2CPacket.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(BodyHoleS2CPacket::encode)
         .decoder(BodyHoleS2CPacket::decode)
         .consumerMainThread(BodyHoleS2CPacket::handle)
         .add();
      CHANNEL.messageBuilder(VoiceTunnelPackets.Up.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(VoiceTunnelPackets.Up::encode)
         .decoder(VoiceTunnelPackets.Up::decode)
         .consumerNetworkThread(VoiceTunnelPackets.Up::handle)
         .add();
      CHANNEL.messageBuilder(VoiceTunnelPackets.Down.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(VoiceTunnelPackets.Down::encode)
         .decoder(VoiceTunnelPackets.Down::decode)
         .consumerNetworkThread(VoiceTunnelPackets.Down::handle)
         .add();
   }

   public static boolean sendToServerSafe(Object var0) {
      try {
         Minecraft var1 = Minecraft.getInstance();
         if (var1 != null && var1.getConnection() != null) {
            CHANNEL.sendToServer(var0);
            return true;
         }
      } catch (Throwable var2) {
      }

      return false;
   }

   public static void handleServerPacket(Object var0, Context var1) {
      if (var1 == null || var1.getSender() == null || FLPVPacketLimiter.allow(var1.getSender(), var0.getClass().getSimpleName())) {
         try {
            Class var2 = Class.forName("com.flpv.server.network.ServerPacketHandler");
            var2.getMethod("handle", var0.getClass(), Context.class).invoke(null, var0, var1);
         } catch (Exception var3) {
            var3.printStackTrace();
         }
      }
   }
}
