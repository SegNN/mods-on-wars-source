package com.flpv.ragdoll.server;

import com.flpv.ragdoll.core.PhysicsWorld;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv"
)
public final class PhysicsWorlds {
   public static final int CELL = 4096;
   private static final Map<PhysicsWorlds.ResourceKeyed, PhysicsWorld> WORLDS = new ConcurrentHashMap<>();

   private PhysicsWorlds() {
   }

   private static PhysicsWorlds.ResourceKeyed keyFor(ServerLevel var0, Vec3 var1) {
      BlockPos var2 = BlockPos.containing(var1.x, var1.y, var1.z);
      return new PhysicsWorlds.ResourceKeyed(
         var0.dimension().location().toString(),
         Math.floorDiv(var2.getX(), 4096),
         Math.floorDiv(var2.getY(), 4096),
         Math.floorDiv(var2.getZ(), 4096)
      );
   }

   public static PhysicsWorld of(ServerLevel var0, Vec3 var1) {
      PhysicsWorlds.ResourceKeyed var2 = keyFor(var0, var1);
      return WORLDS.computeIfAbsent(var2, var0x -> new PhysicsWorld(new Vec3(var0x.cx() * 4096.0, var0x.cy() * 4096.0, var0x.cz() * 4096.0)));
   }

   public static int liveWorldCount() {
      return WORLDS.size();
   }

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent var0) {
      if (var0.phase == Phase.END && var0.level instanceof ServerLevel var1) {
         String var5 = var1.dimension().location().toString();

         for (Entry var4 : WORLDS.entrySet()) {
            if (((PhysicsWorlds.ResourceKeyed)var4.getKey()).dimension().equals(var5) && ((PhysicsWorld)var4.getValue()).isOpen()) {
               ((PhysicsWorld)var4.getValue()).step();
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLevelUnload(Unload var0) {
      if (var0.getLevel() instanceof ServerLevel var2) {
         forget(var2);
      }
   }

   @SubscribeEvent
   public static void onServerStopped(ServerStoppedEvent var0) {
      closeAll();
   }

   public static void forget(ServerLevel var0) {
      String var1 = var0.dimension().location().toString();
      Iterator var2 = WORLDS.entrySet().iterator();

      while (var2.hasNext()) {
         Entry var3 = (Entry)var2.next();
         if (((PhysicsWorlds.ResourceKeyed)var3.getKey()).dimension().equals(var1)) {
            ((PhysicsWorld)var3.getValue()).close();
            var2.remove();
         }
      }
   }

   public static void closeAll() {
      WORLDS.values().forEach(PhysicsWorld::close);
      WORLDS.clear();
   }

   private record ResourceKeyed(String dimension, int cx, int cy, int cz) {
   }
}
