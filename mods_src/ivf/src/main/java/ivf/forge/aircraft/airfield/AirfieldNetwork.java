package ivf.forge.aircraft.airfield;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;

public final class AirfieldNetwork {
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation("ivf:airfield"), () -> "1", "1"::equals, "1"::equals);
   private static boolean registered;

   private AirfieldNetwork() {
   }

   static synchronized void register() {
      if (!registered) {
         registered = true;
         CHANNEL.messageBuilder(AirfieldNetwork.Sites.class, 0, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(AirfieldNetwork::encode)
            .decoder(AirfieldNetwork::decode)
            .consumerMainThread((p, c) -> {
               if (p.replace()) {
                  AirfieldSites.Known.SITES.clear();
               }

               for (AirfieldSites.Site s : p.sites()) {
                  AirfieldSites.Known.SITES.put(s.pos().asLong(), s);
               }

               AirfieldSites.Known.revision++;
               ((Context)c.get()).setPacketHandled(true);
            })
            .add();
         CHANNEL.messageBuilder(AirfieldNetwork.Removed.class, 1, NetworkDirection.PLAY_TO_CLIENT)
            .encoder((p, b) -> b.writeLong(p.pos()))
            .decoder(b -> new AirfieldNetwork.Removed(b.readLong()))
            .consumerMainThread((p, c) -> {
               AirfieldSites.Known.SITES.remove(p.pos());
               AirfieldSites.Known.revision++;
               ((Context)c.get()).setPacketHandled(true);
            })
            .add();
         CHANNEL.messageBuilder(AirfieldNetwork.Weather.class, 2, NetworkDirection.PLAY_TO_CLIENT)
            .encoder((p, b) -> b.writeBoolean(p.wind()))
            .decoder(b -> new AirfieldNetwork.Weather(b.readBoolean()))
            .consumerMainThread((p, c) -> {
               AirfieldWeather.clientWind = p.wind();
               ((Context)c.get()).setPacketHandled(true);
            })
            .add();
      }
   }

   private static void encode(AirfieldNetwork.Sites p, FriendlyByteBuf b) {
      b.writeBoolean(p.replace());
      b.writeVarInt(p.sites().size());

      for (AirfieldSites.Site s : p.sites()) {
         b.writeLong(s.pos().asLong());
         b.writeByte(s.kind().ordinal());
         b.writeFloat(s.course());
         b.writeByte(s.setting());
      }
   }

   private static AirfieldNetwork.Sites decode(FriendlyByteBuf b) {
      boolean replace = b.readBoolean();
      int n = b.readVarInt();
      if (n >= 0 && n <= 4096) {
         AirfieldSites.Kind[] kinds = AirfieldSites.Kind.values();
         ArrayList<AirfieldSites.Site> list = new ArrayList<>(n);

         for (int i = 0; i < n; i++) {
            BlockPos pos = BlockPos.of(b.readLong());
            int k = b.readByte();
            float c = b.readFloat();
            int s = b.readByte();
            if (k < 0 || k >= kinds.length || !Float.isFinite(c) || s < 0 || s > 3) {
               throw new IllegalArgumentException("Airfield site");
            }

            list.add(new AirfieldSites.Site(pos, kinds[k], c, s));
         }

         return new AirfieldNetwork.Sites(replace, list);
      } else {
         throw new IllegalArgumentException("Airfield sites");
      }
   }

   static void changed(ServerLevel level, AirfieldSites.Site site) {
      if (level != null) {
         CHANNEL.send(PacketDistributor.DIMENSION.with(level::dimension), new AirfieldNetwork.Sites(false, List.of(site)));
      }
   }

   static void removed(ServerLevel level, BlockPos pos) {
      if (level != null) {
         CHANNEL.send(PacketDistributor.DIMENSION.with(level::dimension), new AirfieldNetwork.Removed(pos.asLong()));
      }
   }

   static void join(ServerPlayer player) {
      ServerLevel level = player.serverLevel();
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new AirfieldNetwork.Weather(AirfieldWeather.windOn(level)));
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new AirfieldNetwork.Sites(true, List.copyOf(AirfieldSites.get(level).all())));
   }

   @EventBusSubscriber(
      modid = "ivf"
   )
   static final class Events {
      private static final Map<ResourceKey<Level>, Boolean> SENT = new HashMap<>();

      @SubscribeEvent
      static void login(PlayerLoggedInEvent e) {
         if (e.getEntity() instanceof ServerPlayer p) {
            AirfieldNetwork.join(p);
         }
      }

      @SubscribeEvent
      static void dimension(PlayerChangedDimensionEvent e) {
         if (e.getEntity() instanceof ServerPlayer p) {
            AirfieldNetwork.join(p);
         }
      }

      @SubscribeEvent
      static void respawn(PlayerRespawnEvent e) {
         if (e.getEntity() instanceof ServerPlayer p) {
            AirfieldNetwork.join(p);
         }
      }

      @SubscribeEvent
      static void tick(LevelTickEvent e) {
         if (e.phase == Phase.END && e.level instanceof ServerLevel level && level.getGameTime() % 100L == 0L) {
            boolean on = AirfieldWeather.windOn(level);
            Boolean was = SENT.put(level.dimension(), on);
            if (was != null && was != on) {
               AirfieldNetwork.CHANNEL.send(PacketDistributor.DIMENSION.with(level::dimension), new AirfieldNetwork.Weather(on));
            }
         }
      }
   }

   public record Removed(long pos) {
   }

   public record Sites(boolean replace, List<AirfieldSites.Site> sites) {
   }

   public record Weather(boolean wind) {
   }
}
