package ivf.forge.aircraft;

import ivf.forge.aircraft.preflight.Preflight;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Su25Escape {
   static final Logger LOG = LoggerFactory.getLogger("ivf-su25");
   private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "ivf");
   public static final RegistryObject<EntityType<Su25Ejection>> EJECTION = ENTITIES.register(
      "su25_ejection", () -> Builder.of(Su25Ejection::new, MobCategory.MISC).sized(0.8F, 1.4F).clientTrackingRange(16).updateInterval(1).build("ivf:su25_ejection")
   );
   public static final RegistryObject<EntityType<Su25Debris>> DEBRIS = ENTITIES.register(
      "su25_debris", () -> Builder.of(Su25Debris::new, MobCategory.MISC).sized(1.0F, 1.0F).clientTrackingRange(16).updateInterval(1).build("ivf:su25_debris")
   );
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation("ivf:su25_escape"), () -> "1", "1"::equals, "1"::equals);

   private Su25Escape() {
   }

   static void register(IEventBus modBus) {
      ENTITIES.register(modBus);
      CHANNEL.messageBuilder(Su25Escape.Handles.class, 0, NetworkDirection.PLAY_TO_SERVER)
         .encoder((p, b) -> b.writeVarInt(p.aircraft()))
         .decoder(b -> new Su25Escape.Handles(b.readVarInt()))
         .consumerMainThread((p, c) -> {
            ServerPlayer sender = ((Context)c.get()).getSender();
            if (sender != null && sender.level().getEntity(p.aircraft()) instanceof Su25Entity aircraft) {
               eject(aircraft, sender);
            }

            ((Context)c.get()).setPacketHandled(true);
         })
         .add();
      CHANNEL.messageBuilder(Su25Escape.Risers.class, 1, NetworkDirection.PLAY_TO_SERVER).encoder((p, b) -> {
         b.writeVarInt(p.ejection());
         b.writeVarLong(p.sequence());
         b.writeFloat(p.fore());
         b.writeFloat(p.right());
         b.writeFloat(p.yaw());
      }).decoder(b -> new Su25Escape.Risers(b.readVarInt(), b.readVarLong(), b.readFloat(), b.readFloat(), b.readFloat())).consumerMainThread((p, c) -> {
         ServerPlayer sender = ((Context)c.get()).getSender();
         if (sender != null && sender.level().getEntity(p.ejection()) instanceof Su25Ejection e) {
            e.risers(sender, p);
         }

         ((Context)c.get()).setPacketHandled(true);
      }).add();
      MinecraftForge.EVENT_BUS.addListener(Su25Escape::harness);
   }

   public static Su25Ejection eject(Su25Entity aircraft, Player pilot) {
      if (aircraft.level().isClientSide
         || pilot.getVehicle() != aircraft
         || !pilot.getUUID().equals(aircraft.pilotId())
         || aircraft.ejection() != 0
         || !aircraft.canActFromSeat(pilot)) {
         return null;
      } else if (Preflight.seatPinned(aircraft, pilot)) {
         return null;
      } else {
         Su25Ejection e = Su25Ejection.start(aircraft, pilot);
         if (e != null) {
            LOG.info("SU25 {} ejection: handles pulled by {}", aircraft.physicsId(), pilot.getGameProfile().getName());
         }

         return e;
      }
   }

   private static void harness(EntityMountEvent event) {
      if (event.isDismounting()
         && !event.getLevel().isClientSide
         && event.getEntityBeingMounted() instanceof Su25Ejection e
         && event.getEntityMounting() instanceof Player p
         && p.isAlive()
         && !p.isRemoved()
         && p.isShiftKeyDown()
         && !e.releasing()
         && e.holds(p)) {
         event.setCanceled(true);
      }
   }

   public record Handles(int aircraft) {
   }

   public record Risers(int ejection, long sequence, float fore, float right, float yaw) {
   }
}
