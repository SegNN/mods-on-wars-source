package ivf.forge.aircraft.helictl;

import ivf.aircraft.helictl.HelicopterControlState;
import ivf.aircraft.helictl.HelicopterInstruments;
import ivf.aircraft.helictl.HelicopterSpec;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.mi8.Mi8Entity;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.network.PacketDistributor;

public final class HelicopterControlServer {
   private static final Map<AircraftEntity, HelicopterControlServer.Holder> HOLDERS = new WeakHashMap<>();

   private HelicopterControlServer() {
   }

   private static HelicopterControlServer.Holder holder(AircraftEntity e) {
      if (e.level().isClientSide) {
         throw new IllegalStateException("the helicopter's controls are held on the server");
      } else {
         return HOLDERS.computeIfAbsent(e, HelicopterControlServer.Holder::new);
      }
   }

   public static HelicopterControlState state(AircraftEntity e) {
      HelicopterControlServer.Holder h = holder(e);
      LivingEntity pilot = Helicopters.pilot(e);
      if (pilot == null || !e.canActFromSeat(pilot) || h.pilot == null || !h.pilot.equals(pilot.getUUID())) {
         handsOff(e, h);
      }

      return h.state;
   }

   private static void handsOff(AircraftEntity e, HelicopterControlServer.Holder h) {
      if (!(e instanceof Ah1zEntity) && !(e instanceof Mi8Entity)) {
         h.state.handsOff();
      } else {
         h.state.assistedHandsOff();
      }
   }

   public static void publish(AircraftEntity e, HelicopterInstruments instruments) {
      if (!e.level().isClientSide) {
         HelicopterNetwork.Instruments p = new HelicopterNetwork.Instruments(e.getId(), instruments);

         for (Entity rider : e.getPassengers()) {
            if (rider instanceof ServerPlayer player) {
               HelicopterNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), p);
            }
         }
      }
   }

   public static void receive(ServerPlayer sender, HelicopterNetwork.Controls p) {
      if (sender.level().getEntity(p.entity()) instanceof AircraftEntity e && !e.isRemoved() && Helicopters.isHelicopter(e) && Helicopters.pilot(e) == sender) {
         HelicopterControlServer.Holder h = holder(e);
         if (p.hello()) {
            h.pilot = sender.getUUID();
            h.state.newPilot(p.sequence());
            if (e instanceof Ah1zEntity || e instanceof Mi8Entity) {
               h.state.assistedHandsOff();
            }

            HelicopterNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sender), new HelicopterNetwork.Sync(e.getId(), h.state.pilot()));
         } else if (sender.getUUID().equals(h.pilot)) {
            if (!e.canActFromSeat(sender)) {
               handsOff(e, h);
            } else {
               h.state.accept(p.sequence(), p.controls());
            }
         }
      }
   }

   private static final class Holder {
      final HelicopterControlState state;
      UUID pilot;

      Holder(AircraftEntity e) {
         HelicopterSpec spec = Helicopters.spec(e);
         this.state = new HelicopterControlState(Helicopters.engineCount(e), spec.afcs());
      }
   }
}
