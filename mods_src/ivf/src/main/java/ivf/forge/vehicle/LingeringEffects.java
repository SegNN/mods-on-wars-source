package ivf.forge.vehicle;

import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;

@EventBusSubscriber(
   modid = "ivf"
)
public final class LingeringEffects {
   private static final Map<ServerLevel, List<LingeringEffects.Entry>> RECENT = new IdentityHashMap<>();
   static final int MAX = 96;
   static final int PERIOD = 5;

   private LingeringEffects() {
   }

   public static void happened(Level level, MountedWeapons.Effect effect, boolean tracked) {
      happened(level, effect, tracked, 160.0);
   }

   public static void happened(Level level, MountedWeapons.Effect effect, boolean tracked, double range) {
      if (level instanceof ServerLevel server && effect.lingerTicks() > 0) {
         HashSet<UUID> sent = new HashSet<>();
         Vec3 point = effect.hit();

         for (ServerPlayer player : server.players()) {
            if (near(player, point, range)) {
               sent.add(player.getUUID());
            }
         }

         List<LingeringEffects.Entry> list = RECENT.computeIfAbsent(server, k -> new ArrayList<>());
         list.add(new LingeringEffects.Entry(effect, tracked, server.getGameTime(), sent, range));

         while (list.size() > 96) {
            list.remove(0);
         }
      }
   }

   private static boolean near(ServerPlayer player, Vec3 point, double range) {
      double x = player.getX() - point.x();
      double y = player.getY() - point.y();
      double z = player.getZ() - point.z();
      return x * x + y * y + z * z < range * range;
   }

   public static int held(ServerLevel level) {
      List<LingeringEffects.Entry> list = RECENT.get(level);
      return list == null ? 0 : list.size();
   }

   public static boolean holds(ServerLevel level, long projectile) {
      List<LingeringEffects.Entry> list = RECENT.get(level);
      return list != null && list.stream().anyMatch(entry -> entry.effect().projectile() == projectile);
   }

   @SubscribeEvent
   public static void tick(LevelTickEvent event) {
      if (event.phase == Phase.END && event.level instanceof ServerLevel level) {
         List<LingeringEffects.Entry> list = RECENT.get(level);
         if (list != null) {
            long now = level.getGameTime();
            if (now % 5L == 0L) {
               list.removeIf(entry -> {
                  long age = now - entry.created();
                  if (age < entry.effect().lingerTicks() && age >= 0L) {
                     for (ServerPlayer player : level.players()) {
                        if (!entry.sent().contains(player.getUUID()) && near(player, entry.effect().hit(), entry.range())) {
                           entry.sent().add(player.getUUID());
                           WeaponNetwork.Late late = new WeaponNetwork.Late(entry.effect(), (int)age);
                           if (entry.tracked()) {
                              TrackedNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), late);
                           } else {
                              WeaponNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), late);
                           }
                        }
                     }

                     return false;
                  } else {
                     return true;
                  }
               });
               if (list.isEmpty()) {
                  RECENT.remove(level);
               }
            }
         }
      }
   }

   private static void forget(UUID player) {
      for (List<LingeringEffects.Entry> list : RECENT.values()) {
         for (LingeringEffects.Entry entry : list) {
            entry.sent().remove(player);
         }
      }
   }

   @SubscribeEvent
   public static void login(PlayerLoggedInEvent event) {
      forget(event.getEntity().getUUID());
   }

   @SubscribeEvent
   public static void dimension(PlayerChangedDimensionEvent event) {
      forget(event.getEntity().getUUID());
   }

   @SubscribeEvent
   public static void respawn(PlayerRespawnEvent event) {
      forget(event.getEntity().getUUID());
   }

   @SubscribeEvent
   public static void unloaded(Unload event) {
      RECENT.remove(event.getLevel());
   }

   private record Entry(MountedWeapons.Effect effect, boolean tracked, long created, Set<UUID> sent, double range) {
   }
}
