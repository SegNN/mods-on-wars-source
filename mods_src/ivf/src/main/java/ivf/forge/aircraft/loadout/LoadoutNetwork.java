package ivf.forge.aircraft.loadout;

import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreCatalog;
import ivf.aircraft.stores.Su25Variant;
import ivf.physics.math.Vec3;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;

public final class LoadoutNetwork {
   private static final int MAX_ID = 32;
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("ivf", "su25_loadout"), () -> "1", "1"::equals, "1"::equals
   );
   public static Consumer<LoadoutNetwork.Show> clientReceiver = show -> {};
   public static BiConsumer<Player, LoadoutNetwork.Show> opener = (player, show) -> {
      if (player instanceof ServerPlayer server && server.connection != null) {
         CHANNEL.send(PacketDistributor.PLAYER.with(() -> server), show);
      }
   };

   private LoadoutNetwork() {
   }

   static void show(Player player, LoadoutHost host) {
      opener.accept(player, LoadoutNetwork.Show.of(host));
   }

   static void register() {
      CHANNEL.registerMessage(0, LoadoutNetwork.Show.class, (p, b) -> {
         b.writeVarInt(p.entity());
         b.writeUtf(p.variant(), 32);

         for (int i = 0; i < 10; i++) {
            b.writeUtf(p.stores()[i], 32);
            b.writeVarInt(p.rounds()[i]);
            b.writeDouble(p.fuel()[i]);
         }

         b.writeDouble(p.baseMass());
         b.writeDouble(p.baseX());
         b.writeDouble(p.baseY());
         b.writeDouble(p.baseZ());
      }, b -> {
         int entity = b.readVarInt();
         String variant = b.readUtf(32);
         String[] stores = new String[10];
         int[] rounds = new int[10];
         double[] fuel = new double[10];

         for (int i = 0; i < 10; i++) {
            stores[i] = b.readUtf(32);
            rounds[i] = b.readVarInt();
            fuel[i] = b.readDouble();
         }

         return new LoadoutNetwork.Show(entity, variant, stores, rounds, fuel, b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble());
      }, (p, context) -> {
         Context c = (Context)context.get();
         c.enqueueWork(() -> clientReceiver.accept(p));
         c.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
   }

   public record Show(int entity, String variant, String[] stores, int[] rounds, double[] fuel, double baseMass, double baseX, double baseY, double baseZ) {
      public Show(int entity, String variant, String[] stores, int[] rounds, double[] fuel, double baseMass, double baseX, double baseY, double baseZ) {
         if (stores.length == 10 && rounds.length == 10 && fuel.length == 10) {
            this.entity = entity;
            this.variant = variant;
            this.stores = stores;
            this.rounds = rounds;
            this.fuel = fuel;
            this.baseMass = baseMass;
            this.baseX = baseX;
            this.baseY = baseY;
            this.baseZ = baseZ;
         } else {
            throw new IllegalArgumentException("Loadout snapshot");
         }
      }

      static LoadoutNetwork.Show of(LoadoutHost host) {
         Loadout loadout = host.loadout();
         String[] stores = new String[10];
         int[] rounds = new int[10];
         double[] fuel = new double[10];

         for (int i = 0; i < 10; i++) {
            Loadout.Slot s = loadout.slot(i);
            stores[i] = s.empty() ? "" : s.type().id();
            rounds[i] = s.rounds();
            fuel[i] = s.fuel();
         }

         Vec3 c = host.baseCenter();
         return new LoadoutNetwork.Show(host.hostId(), loadout.variant().packId(), stores, rounds, fuel, host.baseMass(), c.x(), c.y(), c.z());
      }

      public Loadout loadout() {
         Loadout loadout = new Loadout(Su25Variant.byPackId(this.variant));

         for (int i = 0; i < 10; i++) {
            if (!this.stores[i].isEmpty() && StoreCatalog.exists(this.stores[i])) {
               loadout.set(i, new Loadout.Slot(StoreCatalog.byId(this.stores[i]), this.rounds[i], this.fuel[i]));
            }
         }

         return loadout;
      }

      public Vec3 baseCenter() {
         return new Vec3(this.baseX, this.baseY, this.baseZ);
      }
   }
}
