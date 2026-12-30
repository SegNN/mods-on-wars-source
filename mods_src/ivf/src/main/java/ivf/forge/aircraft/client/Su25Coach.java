package ivf.forge.aircraft.client;

import ivf.aircraft.frame.MouseAim;
import ivf.aircraft.preflight.Su25Startup;
import ivf.forge.IvfClientConfig;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Network;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.frame.client.FlightCoach;
import ivf.forge.aircraft.frame.client.MouseAimClient;
import ivf.forge.aircraft.frame.client.PlaneCoach;
import ivf.forge.aircraft.preflight.Preflight;
import ivf.forge.aircraft.preflight.PreflightState;
import ivf.forge.aircraft.preflight.client.PreflightClient;
import ivf.physics.body.BodyState;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;

final class Su25Coach extends PlaneCoach {
   static void register() {
      FlightCoach.register(new Su25Coach());
   }

   @Override
   public boolean owns(AircraftEntity e) {
      return e instanceof Su25Entity && IvfClientConfig.flightMode(false).get() == IvfClientConfig.FlightMode.REALISTIC;
   }

   @Override
   protected BodyState fuselage(AircraftEntity e) {
      return Su25Client.fuselage((Su25Entity)e, 1.0);
   }

   @Override
   protected double airspeedScale() {
      return 4.0;
   }

   @Override
   protected double spool(AircraftEntity e) {
      Su25Network.State s = ((Su25Entity)e).shown();
      return s != null && s.enginesOn() ? Math.min(s.spoolLeft(), s.spoolRight()) : -1.0;
   }

   @Override
   protected double idleSpool() {
      return 0.33;
   }

   @Override
   protected double rotateKmh(AircraftEntity e) {
      return MouseAim.SU25.rotateSpeed() * 3.6;
   }

   @Override
   protected List<Component> start(AircraftEntity a) {
      Su25Entity e = (Su25Entity)a;
      PreflightState s = Preflight.state(e);
      if (!MouseAimClient.ARCADE || s != null && s.procedure && (s.su25 != null ? s.su25.autostarting() : s.f16.autostarting())) {
         if (s == null || !s.procedure) {
            Su25Network.State shown = e.shown();
            return shown != null && shown.enginesOn() ? null : List.of(FlightCoach.t("coach.ivf.engines_start", FlightCoach.key(Su25Client.ENGINES)));
         } else if (s.su25.autostarting()) {
            return List.of(FlightCoach.t("coach.ivf.autostarting"));
         } else {
            boolean running = (s.running & 3) == 3;
            String next = null;

            for (Su25Startup.Item item : s.su25.checklist(s.covers.clear(), s.chute.packed())) {
               if (!item.done() && !item.key().equals("preflight.ivf.check.chute")) {
                  next = item.key();
                  break;
               }
            }

            if (next != null && (!running || !next.equals("startup.ivf.check.su25.master"))) {
               ArrayList<Component> out = new ArrayList<>();
               switch (next) {
                  case "preflight.ivf.check.covers":
                     out.add(coversSeated(e, s.covers.count()));
                     break;
                  case "startup.ivf.check.su25.battery":
                     out.add(FlightCoach.t("coach.ivf.su25.battery", FlightCoach.key(PreflightClient.SU_BATTERY)));
                     break;
                  case "startup.ivf.check.su25.pumps":
                     out.add(FlightCoach.t("coach.ivf.su25.pumps", FlightCoach.key(PreflightClient.SU_PUMPS)));
                     break;
                  case "startup.ivf.check.su25.engine_right":
                     out.add(
                        (s.starting & 2) != 0
                           ? FlightCoach.t("coach.ivf.engine_spooling")
                           : FlightCoach.t("coach.ivf.su25.engine_right", FlightCoach.key(PreflightClient.SU_RIGHT))
                     );
                     break;
                  case "startup.ivf.check.su25.engine_left":
                     out.add(
                        (s.starting & 1) != 0
                           ? FlightCoach.t("coach.ivf.engine_spooling")
                           : FlightCoach.t("coach.ivf.su25.engine_left", FlightCoach.key(PreflightClient.SU_LEFT))
                     );
                     break;
                  case "startup.ivf.check.su25.generators":
                     out.add(FlightCoach.t("coach.ivf.su25.generators", FlightCoach.key(PreflightClient.SU_GENERATORS)));
                     break;
                  default:
                     if (!running) {
                        out.add(FlightCoach.t("coach.ivf.engines_start", FlightCoach.key(Su25Client.ENGINES)));
                     }
               }

               if (!running && s.covers.clear()) {
                  out.add(FlightCoach.t("coach.ivf.autostart", FlightCoach.key(Su25Client.ENGINES)));
               }

               return out;
            } else {
               return null;
            }
         }
      } else if (Su25Client.enginesOn) {
         return null;
      } else {
         return e.standsOnWheels()
            ? List.of(FlightCoach.t("coach.ivf.start_all", FlightCoach.key(Su25Client.ENGINES)))
            : List.of(FlightCoach.t("coach.ivf.engines_start", FlightCoach.key(Su25Client.ENGINES)));
      }
   }

   @Override
   protected MouseAimClient.Aim aim() {
      return Su25Client.AIM;
   }

   @Override
   protected KeyMapping throttleUp() {
      return Su25Client.THROTTLE_UP;
   }

   @Override
   protected KeyMapping throttleDown() {
      return Su25Client.THROTTLE_DOWN;
   }

   @Override
   protected KeyMapping pedalLeft() {
      return Su25Client.PEDAL_LEFT;
   }

   @Override
   protected KeyMapping pedalRight() {
      return Su25Client.PEDAL_RIGHT;
   }

   @Override
   protected KeyMapping brakes() {
      return Su25Client.BRAKES;
   }

   @Override
   protected KeyMapping gear() {
      return Su25Client.GEAR;
   }

   @Override
   protected KeyMapping engine() {
      return Su25Client.ENGINES;
   }

   @Override
   protected KeyMapping freeLook() {
      return Su25Client.FREE_LOOK;
   }

   @Override
   protected KeyMapping mouseMode() {
      return Su25Client.MOUSE_STICK;
   }

   @Override
   protected KeyMapping stickForward() {
      return Su25Client.STICK_FORWARD;
   }

   @Override
   protected KeyMapping stickBack() {
      return Su25Client.STICK_BACK;
   }

   @Override
   protected KeyMapping stickLeft() {
      return Su25Client.STICK_LEFT;
   }

   @Override
   protected KeyMapping stickRight() {
      return Su25Client.STICK_RIGHT;
   }

   @Override
   protected KeyMapping speedbrake() {
      return Su25Client.AIRBRAKE;
   }

   @Override
   protected KeyMapping trimDown() {
      return Su25Client.TRIM_DOWN;
   }

   @Override
   protected KeyMapping trimUp() {
      return Su25Client.TRIM_UP;
   }

   @Override
   protected KeyMapping eject() {
      return Su25EjectionClient.EJECT;
   }

   @Override
   protected KeyMapping weapon() {
      return Su25Client.WEAPON;
   }

   @Override
   protected KeyMapping releaseMode() {
      return Su25Client.RELEASE_MODE;
   }

   @Override
   protected KeyMapping flares() {
      return Su25Client.FLARES;
   }

   @Override
   protected KeyMapping lock() {
      return Su25Client.LOCK;
   }

   @Override
   protected KeyMapping gun() {
      return Su25Client.GUN;
   }

   @Override
   protected KeyMapping release() {
      return Su25Client.RELEASE;
   }

   @Override
   protected KeyMapping master() {
      return PreflightClient.SU_MASTER;
   }

   @Override
   protected KeyMapping flaps() {
      return Su25Client.FLAPS;
   }

   @Override
   protected int flapStop() {
      return Su25Client.flapStop;
   }

   @Override
   protected KeyMapping fuze() {
      return Su25Client.FUZE;
   }

   @Override
   protected double throttle() {
      return Su25Client.throttle;
   }

   @Override
   protected boolean gearDown() {
      return Su25Client.gearDown;
   }

   @Override
   protected Component rollOut(AircraftEntity e) {
      PreflightState s = Preflight.state(e);
      return s != null && s.chute.packed() ? FlightCoach.t("coach.ivf.su25.chute", FlightCoach.key(PreflightClient.SU_CHUTE)) : null;
   }

   @Override
   protected void cardExtras(AircraftEntity e, List<FlightCoach.Line> l) {
      l.add(line(FlightCoach.key(Su25Client.JETTISON), FlightCoach.t("coach.ivf.card.jettison")));
      l.add(line(FlightCoach.key(PreflightClient.SU_CHUTE), FlightCoach.t("coach.ivf.card.chute")));
      l.add(
         line(
            keys(
               new KeyMapping[]{
                  PreflightClient.SU_BATTERY, PreflightClient.SU_PUMPS, PreflightClient.SU_RIGHT, PreflightClient.SU_LEFT, PreflightClient.SU_GENERATORS
               }
            ),
            FlightCoach.t("coach.ivf.card.su25_start")
         )
      );
      l.add(line(FlightCoach.key(PreflightClient.SU_MASTER), FlightCoach.t("coach.ivf.card.su25_master")));
   }
}
