package ivf.forge.fire;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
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

@EventBusSubscriber(
   modid = "ivf"
)
public final class OilFires {
   public static final long FOREVER = -1L;
   public static final int MIN_POWER = 1;
   public static final int MAX_POWER = 4;
   public static final double MERGE_RADIUS = 10.0;
   public static final int MAX_FIRES = 64;
   public static Consumer<List<OilFires.Fire>> clientList = l -> {};
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("ivf", "fires"), () -> "1", NetworkRegistry.acceptMissingOr("1"), NetworkRegistry.acceptMissingOr("1")
   );

   private OilFires() {
   }

   public static void register() {
      CHANNEL.registerMessage(0, OilFires.Sync.class, (m, b) -> {
         b.writeVarInt(m.fires().size());

         for (OilFires.Fire f : m.fires()) {
            b.writeVarInt(f.id());
            b.writeDouble(f.x());
            b.writeDouble(f.y());
            b.writeDouble(f.z());
            b.writeByte(f.power());
            b.writeBoolean(f.weak());
         }
      }, b -> {
         int n = Math.min(b.readVarInt(), 64);
         List<OilFires.Fire> list = new ArrayList<>(n);

         for (int i = 0; i < n; i++) {
            list.add(new OilFires.Fire(b.readVarInt(), b.readDouble(), b.readDouble(), b.readDouble(), b.readByte(), b.readBoolean(), -1L));
         }

         return new OilFires.Sync(list);
      }, (m, context) -> {
         Context c = (Context)context.get();
         c.enqueueWork(() -> clientList.accept(m.fires()));
         c.setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
   }

   private static OilFires.Data data(ServerLevel level) {
      return (OilFires.Data)level.getDataStorage().computeIfAbsent(OilFires.Data::load, OilFires.Data::new, "ivf_oil_fires");
   }

   private static int clamp(int power) {
      return Math.max(1, Math.min(4, power));
   }

   public static synchronized int start(ServerLevel level, double x, double y, double z, int power, int seconds, boolean weak) {
      OilFires.Data d = data(level);
      long now = level.getGameTime();
      long until = seconds > 0 ? now + seconds * 20L : -1L;
      if (weak) {
         for (OilFires.Fire f : d.fires.values()) {
            if (f.weak() && !((f.x() - x) * (f.x() - x) + (f.z() - z) * (f.z() - z) > 100.0)) {
               long longer = f.until() != -1L && until != -1L ? Math.max(f.until(), until) : -1L;
               d.fires.put(f.id(), new OilFires.Fire(f.id(), f.x(), f.y(), f.z(), Math.max(f.power(), clamp(power)), true, longer));
               d.setDirty();
               sync(level);
               return f.id();
            }
         }
      }

      if (d.fires.size() >= 64) {
         return -1;
      } else {
         OilFires.Fire fx = new OilFires.Fire(d.next++, x, y, z, clamp(power), weak, until);
         d.fires.put(fx.id(), fx);
         d.setDirty();
         sync(level);
         return fx.id();
      }
   }

   public static synchronized boolean stop(ServerLevel level, int id) {
      OilFires.Data d = data(level);
      if (d.fires.remove(id) == null) {
         return false;
      } else {
         d.setDirty();
         sync(level);
         return true;
      }
   }

   public static synchronized int stopNear(ServerLevel level, double x, double z, double radius) {
      OilFires.Data d = data(level);
      int before = d.fires.size();
      d.fires.values().removeIf(f -> radius < 0.0 || (f.x() - x) * (f.x() - x) + (f.z() - z) * (f.z() - z) <= radius * radius);
      int gone = before - d.fires.size();
      if (gone > 0) {
         d.setDirty();
         sync(level);
      }

      return gone;
   }

   public static synchronized List<OilFires.Fire> list(ServerLevel level) {
      return List.copyOf(data(level).fires.values());
   }

   static Collection<OilFires.Fire> firesNow(ServerLevel level) {
      OilFires.Data d = (OilFires.Data)level.getDataStorage().get(OilFires.Data::load, "ivf_oil_fires");
      return d != null && !d.fires.isEmpty() ? d.fires.values() : null;
   }

   public static long secondsLeft(ServerLevel level, OilFires.Fire f) {
      return f.until() == -1L ? -1L : Math.max(0L, (f.until() - level.getGameTime()) / 20L);
   }

   private static void sync(ServerLevel level) {
      CHANNEL.send(PacketDistributor.DIMENSION.with(level::dimension), new OilFires.Sync(list(level)));
   }

   private static void sendTo(ServerPlayer p) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new OilFires.Sync(list(p.serverLevel())));
   }

   @SubscribeEvent
   public static void tick(LevelTickEvent event) {
      if (event.phase == Phase.END && event.level instanceof ServerLevel level && level.getGameTime() % 20L == 0L) {
         synchronized (OilFires.class) {
            OilFires.Data d = (OilFires.Data)level.getDataStorage().get(OilFires.Data::load, "ivf_oil_fires");
            if (d != null && !d.fires.isEmpty()) {
               long now = level.getGameTime();
               if (d.fires.values().removeIf(f -> f.until() != -1L && f.until() <= now)) {
                  d.setDirty();
                  sync(level);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void login(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer p) {
         sendTo(p);
      }
   }

   @SubscribeEvent
   public static void changedDimension(PlayerChangedDimensionEvent event) {
      if (event.getEntity() instanceof ServerPlayer p) {
         sendTo(p);
      }
   }

   @SubscribeEvent
   public static void respawn(PlayerRespawnEvent event) {
      if (event.getEntity() instanceof ServerPlayer p) {
         sendTo(p);
      }
   }

   public static CompoundTag saveForTests(ServerLevel level, CompoundTag tag) {
      return data(level).save(tag);
   }

   public static List<OilFires.Fire> loadForTests(CompoundTag tag) {
      return List.copyOf(OilFires.Data.load(tag).fires.values());
   }

   static final class Data extends SavedData {
      final Map<Integer, OilFires.Fire> fires = new LinkedHashMap<>();
      int next = 1;

      static OilFires.Data load(CompoundTag tag) {
         OilFires.Data d = new OilFires.Data();
         d.next = Math.max(1, tag.getInt("Next"));

         for (Tag t : tag.getList("Fires", 10)) {
            CompoundTag f = (CompoundTag)t;
            OilFires.Fire fire = new OilFires.Fire(
               f.getInt("Id"),
               f.getDouble("X"),
               f.getDouble("Y"),
               f.getDouble("Z"),
               OilFires.clamp(f.getInt("Power")),
               f.getBoolean("Weak"),
               f.getLong("Until")
            );
            d.fires.put(fire.id(), fire);
            d.next = Math.max(d.next, fire.id() + 1);
         }

         return d;
      }

      public CompoundTag save(CompoundTag tag) {
         tag.putInt("Next", this.next);
         ListTag list = new ListTag();

         for (OilFires.Fire f : this.fires.values()) {
            CompoundTag t = new CompoundTag();
            t.putInt("Id", f.id());
            t.putDouble("X", f.x());
            t.putDouble("Y", f.y());
            t.putDouble("Z", f.z());
            t.putInt("Power", f.power());
            t.putBoolean("Weak", f.weak());
            t.putLong("Until", f.until());
            list.add(t);
         }

         tag.put("Fires", list);
         return tag;
      }
   }

   public record Fire(int id, double x, double y, double z, int power, boolean weak, long until) {
   }

   private record Sync(List<OilFires.Fire> fires) {
   }
}
