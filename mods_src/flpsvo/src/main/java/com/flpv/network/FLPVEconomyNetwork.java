package com.flpv.network;

import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.simple.SimpleChannel;

public final class FLPVEconomyNetwork {
   private FLPVEconomyNetwork() {
   }

   public static int register(SimpleChannel var0, int var1) {
      var0.messageBuilder(FLPVMaterialsSyncS2CPacket.class, var1++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVMaterialsSyncS2CPacket::encode)
         .decoder(FLPVMaterialsSyncS2CPacket::decode)
         .consumerMainThread(FLPVMaterialsSyncS2CPacket::handle)
         .add();
      var0.messageBuilder(FLPVNpcResultS2CPacket.class, var1++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVNpcResultS2CPacket::encode)
         .decoder(FLPVNpcResultS2CPacket::decode)
         .consumerMainThread(FLPVNpcResultS2CPacket::handle)
         .add();
      var0.messageBuilder(FLPVMineOpenS2CPacket.class, var1++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVMineOpenS2CPacket::encode)
         .decoder(FLPVMineOpenS2CPacket::decode)
         .consumerMainThread(FLPVMineOpenS2CPacket::handle)
         .add();
      var0.messageBuilder(FLPVMineSellC2SPacket.class, var1++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVMineSellC2SPacket::encode)
         .decoder(FLPVMineSellC2SPacket::decode)
         .consumerMainThread(FLPVMineSellC2SPacket::handle)
         .add();
      var0.messageBuilder(FLPVFactoryOpenS2CPacket.class, var1++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVFactoryOpenS2CPacket::encode)
         .decoder(FLPVFactoryOpenS2CPacket::decode)
         .consumerMainThread(FLPVFactoryOpenS2CPacket::handle)
         .add();
      var0.messageBuilder(FLPVFactoryOrderC2SPacket.class, var1++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVFactoryOrderC2SPacket::encode)
         .decoder(FLPVFactoryOrderC2SPacket::decode)
         .consumerMainThread(FLPVFactoryOrderC2SPacket::handle)
         .add();
      var0.messageBuilder(FLPVFactoryOrdersSyncS2CPacket.class, var1++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVFactoryOrdersSyncS2CPacket::encode)
         .decoder(FLPVFactoryOrdersSyncS2CPacket::decode)
         .consumerMainThread(FLPVFactoryOrdersSyncS2CPacket::handle)
         .add();
      var0.messageBuilder(FLPVOreMineStartS2CPacket.class, var1++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVOreMineStartS2CPacket::encode)
         .decoder(FLPVOreMineStartS2CPacket::decode)
         .consumerMainThread(FLPVOreMineStartS2CPacket::handle)
         .add();
      var0.messageBuilder(FLPVOreMineFinishC2SPacket.class, var1++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVOreMineFinishC2SPacket::encode)
         .decoder(FLPVOreMineFinishC2SPacket::decode)
         .consumerMainThread(FLPVOreMineFinishC2SPacket::handle)
         .add();
      var0.messageBuilder(FLPVAdminLogRequestC2SPacket.class, var1++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVAdminLogRequestC2SPacket::encode)
         .decoder(FLPVAdminLogRequestC2SPacket::decode)
         .consumerMainThread(FLPVAdminLogRequestC2SPacket::handle)
         .add();
      var0.messageBuilder(FLPVAdminLogSyncS2CPacket.class, var1++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVAdminLogSyncS2CPacket::encode)
         .decoder(FLPVAdminLogSyncS2CPacket::decode)
         .consumerMainThread(FLPVAdminLogSyncS2CPacket::handle)
         .add();
      var0.messageBuilder(FLPVHelloC2SPacket.class, var1++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVHelloC2SPacket::encode)
         .decoder(FLPVHelloC2SPacket::decode)
         .consumerMainThread(FLPVHelloC2SPacket::handle)
         .add();
      var0.messageBuilder(FLPVHelloS2CPacket.class, var1++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVHelloS2CPacket::encode)
         .decoder(FLPVHelloS2CPacket::decode)
         .consumerMainThread(FLPVHelloS2CPacket::handle)
         .add();
      var0.messageBuilder(FLPVFactorySyncS2CPacket.class, var1++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVFactorySyncS2CPacket::encode)
         .decoder(FLPVFactorySyncS2CPacket::decode)
         .consumerMainThread(FLPVFactorySyncS2CPacket::handle)
         .add();
      var0.messageBuilder(FLPVFactoryInteractC2SPacket.class, var1++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVFactoryInteractC2SPacket::encode)
         .decoder(FLPVFactoryInteractC2SPacket::decode)
         .consumerMainThread(FLPVFactoryInteractC2SPacket::handle)
         .add();
      var0.messageBuilder(FLPVRepairStartS2CPacket.class, var1++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVRepairStartS2CPacket::encode)
         .decoder(FLPVRepairStartS2CPacket::decode)
         .consumerMainThread(FLPVRepairStartS2CPacket::handle)
         .add();
      var0.messageBuilder(FLPVRepairResultC2SPacket.class, var1++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVRepairResultC2SPacket::encode)
         .decoder(FLPVRepairResultC2SPacket::decode)
         .consumerMainThread(FLPVRepairResultC2SPacket::handle)
         .add();
      var0.messageBuilder(FLPVMachineStartS2CPacket.class, var1++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVMachineStartS2CPacket::encode)
         .decoder(FLPVMachineStartS2CPacket::decode)
         .consumerMainThread(FLPVMachineStartS2CPacket::handle)
         .add();
      var0.messageBuilder(FLPVMachineResultC2SPacket.class, var1++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVMachineResultC2SPacket::encode)
         .decoder(FLPVMachineResultC2SPacket::decode)
         .consumerMainThread(FLPVMachineResultC2SPacket::handle)
         .add();
      var0.messageBuilder(FLPVTreasurySyncS2CPacket.class, var1++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVTreasurySyncS2CPacket::encode)
         .decoder(FLPVTreasurySyncS2CPacket::decode)
         .consumerMainThread(FLPVTreasurySyncS2CPacket::handle)
         .add();
      var0.messageBuilder(FLPVWipeSyncS2CPacket.class, var1++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVWipeSyncS2CPacket::encode)
         .decoder(FLPVWipeSyncS2CPacket::decode)
         .consumerMainThread(FLPVWipeSyncS2CPacket::handle)
         .add();
      var0.messageBuilder(FLPVGhostS2CPacket.class, var1++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVGhostS2CPacket::encode)
         .decoder(FLPVGhostS2CPacket::decode)
         .consumerMainThread(FLPVGhostS2CPacket::handle)
         .add();
      var0.messageBuilder(FLPVHackStartS2CPacket.class, var1++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVHackStartS2CPacket::encode)
         .decoder(FLPVHackStartS2CPacket::decode)
         .consumerMainThread(FLPVHackStartS2CPacket::handle)
         .add();
      var0.messageBuilder(FLPVHackResultC2SPacket.class, var1++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVHackResultC2SPacket::encode)
         .decoder(FLPVHackResultC2SPacket::decode)
         .consumerMainThread(FLPVHackResultC2SPacket::handle)
         .add();
      var0.messageBuilder(FLPVCrateLoadC2SPacket.class, var1++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVCrateLoadC2SPacket::encode)
         .decoder(FLPVCrateLoadC2SPacket::decode)
         .consumerMainThread(FLPVCrateLoadC2SPacket::handle)
         .add();
      var0.messageBuilder(FLPVKpkStateC2SPacket.class, var1++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVKpkStateC2SPacket::encode)
         .decoder(FLPVKpkStateC2SPacket::decode)
         .consumerMainThread(FLPVKpkStateC2SPacket::handle)
         .add();
      var0.messageBuilder(FLPVKpkStateS2CPacket.class, var1++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVKpkStateS2CPacket::encode)
         .decoder(FLPVKpkStateS2CPacket::decode)
         .consumerMainThread(FLPVKpkStateS2CPacket::handle)
         .add();
      var0.messageBuilder(FLPVAppC2SPacket.class, var1++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(FLPVAppC2SPacket::encode)
         .decoder(FLPVAppC2SPacket::decode)
         .consumerMainThread(FLPVAppC2SPacket::handle)
         .add();
      var0.messageBuilder(FLPVAppS2CPacket.class, var1++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVAppS2CPacket::encode)
         .decoder(FLPVAppS2CPacket::decode)
         .consumerMainThread(FLPVAppS2CPacket::handle)
         .add();
      var0.messageBuilder(FLPVAreaNoticeS2CPacket.class, var1++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(FLPVAreaNoticeS2CPacket::encode)
         .decoder(FLPVAreaNoticeS2CPacket::decode)
         .consumerMainThread(FLPVAreaNoticeS2CPacket::handle)
         .add();
      return var1;
   }
}
