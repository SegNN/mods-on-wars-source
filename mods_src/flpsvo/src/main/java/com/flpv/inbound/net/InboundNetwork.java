package com.flpv.inbound.net;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.compat.VoxyLods;
import com.flpv.inbound.compat.mc120.CustomPacketPayload;
import com.flpv.inbound.compat.mc120.IPayloadContext;
import com.flpv.inbound.compat.mc120.StreamCodec;
import com.flpv.inbound.strike.NuclearKeys;
import com.flpv.inbound.strike.PdaSurvey;
import com.flpv.inbound.strike.PickHints;
import com.flpv.inbound.strike.ServerActions;
import io.netty.buffer.ByteBuf;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.PacketDistributor.TargetPoint;
import net.minecraftforge.network.simple.SimpleChannel;

public final class InboundNetwork {
   public static final String PROTOCOL = "56";
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(Inbound.id("inbound"), () -> "56", "56"::equals, "56"::equals);
   private static int discriminator;

   private InboundNetwork() {
   }

   public static void register() {
      client(S2C.Blast.class, S2C.Blast.CODEC, (var0, var1) -> ClientHooks.get().blast(var0));
      client(S2C.BunkerImpact.class, S2C.BunkerImpact.CODEC, (var0, var1) -> ClientHooks.get().bunkerImpact(var0));
      client(S2C.Vent.class, S2C.Vent.CODEC, (var0, var1) -> ClientHooks.get().vent(var0));
      client(S2C.Collapse.class, S2C.Collapse.CODEC, (var0, var1) -> ClientHooks.get().collapse(var0));
      client(S2C.FuelFire.class, S2C.FuelFire.CODEC, (var0, var1) -> ClientHooks.get().fuelFire(var0));
      client(S2C.GridFailure.class, S2C.GridFailure.CODEC, (var0, var1) -> ClientHooks.get().gridFailure(var0));
      client(S2C.GridDistrict.class, S2C.GridDistrict.CODEC, (var0, var1) -> ClientHooks.get().gridDistrict(var0));
      client(S2C.Quake.class, S2C.Quake.CODEC, (var0, var1) -> ClientHooks.get().quake(var0));
      client(S2C.Siren.class, S2C.Siren.CODEC, (var0, var1) -> ClientHooks.get().siren(var0));
      client(S2C.SalvoStatus.class, S2C.SalvoStatus.CODEC, (var0, var1) -> ClientHooks.get().salvoStatus(var0));
      client(S2C.Cleared.class, S2C.Cleared.CODEC, (var0, var1) -> ClientHooks.get().cleared(var0));
      client(S2C.NukeWarning.class, S2C.NukeWarning.CODEC, (var0, var1) -> ClientHooks.get().nukeWarning(var0));
      client(S2C.NukeDetonation.class, S2C.NukeDetonation.CODEC, (var0, var1) -> ClientHooks.get().nukeDetonation(var0));
      client(S2C.NukeDebris.class, S2C.NukeDebris.CODEC, (var0, var1) -> ClientHooks.get().nukeDebris(var0));
      client(S2C.NukeFlashMarks.class, S2C.NukeFlashMarks.CODEC, (var0, var1) -> ClientHooks.get().nukeFlashMarks(var0));
      client(S2C.NukeSync.class, S2C.NukeSync.CODEC, (var0, var1) -> ClientHooks.get().nukeSync(var0));
      client(S2C.Radiation.class, S2C.Radiation.CODEC, (var0, var1) -> ClientHooks.get().radiation(var0));
      client(S2C.RetinaScars.class, S2C.RetinaScars.CODEC, (var0, var1) -> ClientHooks.get().retinaScars(var0));
      client(S2C.Flights.class, S2C.Flights.CODEC, (var0, var1) -> ClientHooks.get().flights(var0));
      client(S2C.FarFlights.class, S2C.FarFlights.CODEC, (var0, var1) -> ClientHooks.get().farFlights(var0));
      client(S2C.MapPlayers.class, S2C.MapPlayers.CODEC, (var0, var1) -> ClientHooks.get().mapPlayers(var0));
      client(S2C.OpenRemote.class, S2C.OpenRemote.CODEC, (var0, var1) -> ClientHooks.get().openRemote());
      client(S2C.ReplayTick.class, S2C.ReplayTick.CODEC, (var0, var1) -> ClientHooks.get().replayTick(var0));
      client(S2C.Intercept.class, S2C.Intercept.CODEC, (var0, var1) -> ClientHooks.get().intercept(var0));
      client(S2C.RadarScope.class, S2C.RadarScope.CODEC, (var0, var1) -> ClientHooks.get().radarScope(var0));
      client(S2C.LodBatchStart.class, S2C.LodBatchStart.CODEC, (var0, var1) -> ClientHooks.get().lodBatchStart(var0, var1));
      client(S2C.VoxyChunk.class, S2C.VoxyChunk.CODEC, (var0, var1) -> ClientHooks.get().voxyChunk(var0));
      client(S2C.LodBatchFinished.class, S2C.LodBatchFinished.CODEC, (var0, var1) -> ClientHooks.get().lodBatchFinished(var0, var1));
      server(C2S.Fire.class, C2S.Fire.CODEC, ServerActions::fire);
      server(C2S.SetLoadout.class, C2S.SetLoadout.CODEC, ServerActions::setLoadout);
      server(C2S.Clear.class, C2S.Clear.CODEC, ServerActions::clear);
      server(C2S.Retarget.class, C2S.Retarget.CODEC, ServerActions::retarget);
      server(C2S.CameraView.class, C2S.CameraView.CODEC, ServerActions::cameraView);
      server(C2S.MapPlayers.class, C2S.MapPlayers.CODEC, ServerActions::mapPlayers);
      server(C2S.Pick.class, C2S.Pick.CODEC, PickHints::pick);
      server(C2S.NuclearKey.class, C2S.NuclearKey.CODEC, NuclearKeys::onKey);
      server(C2S.LodMods.class, C2S.LodMods.CODEC, VoxyLods::lodMods);
      server(C2S.VoxyStale.class, C2S.VoxyStale.CODEC, VoxyLods::stale);
      server(C2S.LodBatchReceived.class, C2S.LodBatchReceived.CODEC, VoxyLods::batchReceived);
      server(PdaSurveyPackets.Request.class, PdaSurveyPackets.Request.CODEC, PdaSurvey::request);
      client(PdaSurveyPackets.Tiles.class, PdaSurveyPackets.Tiles.CODEC, (var0, var1) -> ClientHooks.get().pdaTiles(var0));
   }

   private static <T extends CustomPacketPayload> void client(Class<T> var0, StreamCodec<ByteBuf, T> var1, BiConsumer<T, IPayloadContext> var2) {
      message(var0, var1, NetworkDirection.PLAY_TO_CLIENT, var2);
   }

   private static <T extends CustomPacketPayload> void server(Class<T> var0, StreamCodec<ByteBuf, T> var1, BiConsumer<T, IPayloadContext> var2) {
      message(var0, var1, NetworkDirection.PLAY_TO_SERVER, var2);
   }

   private static <T extends CustomPacketPayload> void message(
      Class<T> var0, StreamCodec<ByteBuf, T> var1, NetworkDirection var2, BiConsumer<T, IPayloadContext> var3
   ) {
      CHANNEL.messageBuilder(var0, discriminator++, var2)
         .encoder((var1x, var2x) -> var1.encode(var2x, var1x))
         .decoder(var1::decode)
         .consumerMainThread((var1x, var2x) -> consume(var1x, var2x, var3))
         .add();
   }

   private static <T> void consume(T var0, Supplier<Context> var1, BiConsumer<T, IPayloadContext> var2) {
      Context var3 = (Context)var1.get();
      var2.accept(var0, new IPayloadContext(var3));
      var3.setPacketHandled(true);
   }

   public static void sendToServer(CustomPacketPayload var0) {
      CHANNEL.sendToServer(var0);
   }

   public static void sendToPlayer(ServerPlayer var0, CustomPacketPayload var1) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), var1);
   }

   public static void sendToAllPlayers(CustomPacketPayload var0) {
      CHANNEL.send(PacketDistributor.ALL.noArg(), var0);
   }

   public static void sendToPlayersInDimension(ServerLevel var0, CustomPacketPayload var1) {
      CHANNEL.send(PacketDistributor.DIMENSION.with(var0::dimension), var1);
   }

   public static void sendToPlayersNear(ServerLevel var0, ServerPlayer var1, double var2, double var4, double var6, double var8, CustomPacketPayload var10) {
      CHANNEL.send(PacketDistributor.NEAR.with(() -> new TargetPoint(var2, var4, var6, var8, var0.dimension())), var10);
   }
}
