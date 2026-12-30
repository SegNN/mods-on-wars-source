package com.flpv.inbound.net;

import com.flpv.inbound.compat.mc120.IPayloadContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

public interface ClientHooks {
   ClientHooks NONE = new ClientHooks() {};

   default Player player() {
      return null;
   }

   default void blast(S2C.Blast var1) {
   }

   default void bunkerImpact(S2C.BunkerImpact var1) {
   }

   default void vent(S2C.Vent var1) {
   }

   default void fuelFire(S2C.FuelFire var1) {
   }

   default void collapse(S2C.Collapse var1) {
   }

   default void quake(S2C.Quake var1) {
   }

   default void gridFailure(S2C.GridFailure var1) {
   }

   default void gridDistrict(S2C.GridDistrict var1) {
   }

   default void substation(BlockPos var1, boolean var2, boolean var3, float var4) {
   }

   default void siren(S2C.Siren var1) {
   }

   default void salvoStatus(S2C.SalvoStatus var1) {
   }

   default void openRemote() {
   }

   default void pdaTiles(PdaSurveyPackets.Tiles var1) {
   }

   default void cleared(S2C.Cleared var1) {
   }

   default void nukeWarning(S2C.NukeWarning var1) {
   }

   default void nukeDetonation(S2C.NukeDetonation var1) {
   }

   default void nukeDebris(S2C.NukeDebris var1) {
   }

   default void nukeFlashMarks(S2C.NukeFlashMarks var1) {
   }

   default void nukeSync(S2C.NukeSync var1) {
   }

   default void radiation(S2C.Radiation var1) {
   }

   default void retinaScars(S2C.RetinaScars var1) {
   }

   default void flights(S2C.Flights var1) {
   }

   default void farFlights(S2C.FarFlights var1) {
   }

   default void mapPlayers(S2C.MapPlayers var1) {
   }

   default void replayTick(S2C.ReplayTick var1) {
   }

   default void intercept(S2C.Intercept var1) {
   }

   default void radarScope(S2C.RadarScope var1) {
   }

   default void voxyChunk(S2C.VoxyChunk var1) {
   }

   default void lodBatchStart(S2C.LodBatchStart var1, IPayloadContext var2) {
   }

   default void lodBatchFinished(S2C.LodBatchFinished var1, IPayloadContext var2) {
   }

   static ClientHooks get() {
      return ClientHooks.Holder.instance;
   }

   static void set(ClientHooks var0) {
      ClientHooks.Holder.instance = var0;
   }

   public static final class Holder {
      static volatile ClientHooks instance = ClientHooks.NONE;

      private Holder() {
      }
   }
}
