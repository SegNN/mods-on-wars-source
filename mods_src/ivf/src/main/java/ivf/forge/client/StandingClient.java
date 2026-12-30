package ivf.forge.client;

import ivf.forge.ForgeCollisionScene;
import ivf.forge.vehicle.StandingNetwork;
import ivf.forge.vehicle.VehicleWorld;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class StandingClient {
   private static final Map<Integer, StandingClient.Footing> REMOTE = new HashMap<>();
   private static final List<StandingClient.Saved> MOVED = new ArrayList<>();
   private static long ticks;

   private StandingClient() {
   }

   private static void heard(StandingNetwork.Stood stood) {
      StandingClient.Footing footing = REMOTE.computeIfAbsent(stood.entity(), id -> new StandingClient.Footing());
      if (footing.vehicle != stood.vehicle() || footing.current == null) {
         footing.vehicle = stood.vehicle();
         footing.previous = footing.current = stood.local();
      }

      footing.latest = stood.local();
      footing.heard = ticks;
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.START) {
         ticks++;
         REMOTE.values().removeIf(fx -> ticks - fx.heard > 3L);

         for (StandingClient.Footing f : REMOTE.values()) {
            f.previous = f.current;
            f.current = f.latest;
         }

         if (Minecraft.getInstance().level == null) {
            REMOTE.clear();
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void frame(RenderTickEvent event) {
      if (event.phase == Phase.END) {
         restore();
      } else {
         restore();
         Minecraft mc = Minecraft.getInstance();
         ClientLevel level = mc.level;
         if (level != null && VehicleWorld.find(level) != null) {
            double partial = event.renderTickTime;
            if (mc.player != null && !mc.player.isPassenger()) {
               Vec3 feet = ForgeCollisionScene.drawnFeet(mc.player, partial);
               if (feet != null) {
                  move(mc.player, feet, partial);
               }
            }

            for (Entry<Integer, StandingClient.Footing> entry : REMOTE.entrySet()) {
               Entity entity = level.getEntity(entry.getKey());
               Entity vehicle = level.getEntity(entry.getValue().vehicle);
               if (entity != null && vehicle != null && entity != mc.player && !entity.isPassenger()) {
                  BodyState hull = ForgeCollisionScene.drawnHull(vehicle, partial);
                  if (hull != null) {
                     StandingClient.Footing f = entry.getValue();
                     move(entity, hull.worldPoint(f.previous.add(f.current.subtract(f.previous).multiply(partial))), partial);
                  }
               }
            }
         }
      }
   }

   private static void move(Entity entity, Vec3 feet, double partial) {
      double dx = feet.x() - Mth.lerp(partial, entity.xo, entity.getX());
      double dy = feet.y() - Mth.lerp(partial, entity.yo, entity.getY());
      double dz = feet.z() - Mth.lerp(partial, entity.zo, entity.getZ());
      AABB box = entity.getBoundingBox();
      MOVED.add(
         new StandingClient.Saved(
            entity,
            entity.getX(),
            entity.getY(),
            entity.getZ(),
            entity.xo,
            entity.yo,
            entity.zo,
            entity.xOld,
            entity.yOld,
            entity.zOld,
            box
         )
      );
      entity.setPosRaw(entity.getX() + dx, entity.getY() + dy, entity.getZ() + dz);
      entity.setBoundingBox(box.move(dx, dy, dz));
      entity.xo += dx;
      entity.yo += dy;
      entity.zo += dz;
      entity.xOld += dx;
      entity.yOld += dy;
      entity.zOld += dz;
   }

   private static void restore() {
      for (int i = MOVED.size() - 1; i >= 0; i--) {
         StandingClient.Saved s = MOVED.get(i);
         Entity e = s.entity();
         e.setPosRaw(s.x(), s.y(), s.z());
         e.setBoundingBox(s.box());
         e.xo = s.xo();
         e.yo = s.yo();
         e.zo = s.zo();
         e.xOld = s.xOld();
         e.yOld = s.yOld();
         e.zOld = s.zOld();
      }

      MOVED.clear();
   }

   static {
      StandingNetwork.clientReceiver = StandingClient::heard;
   }

   private static final class Footing {
      int vehicle;
      Vec3 previous;
      Vec3 current;
      Vec3 latest;
      long heard;
   }

   private record Saved(Entity entity, double x, double y, double z, double xo, double yo, double zo, double xOld, double yOld, double zOld, AABB box) {
   }
}
