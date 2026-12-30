package ivf.forge.test;

import com.mojang.authlib.GameProfile;
import io.netty.channel.ChannelHandler;
import io.netty.channel.embedded.EmbeddedChannel;
import ivf.aircraft.Su25Airframe;
import ivf.aircraft.Su25Controls;
import ivf.aircraft.airframe.Su25Part;
import ivf.aircraft.crew.PilotPhysiology;
import ivf.forge.aircraft.Su25Ejection;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.Su25Escape;
import ivf.forge.aircraft.Su25Network;
import ivf.forge.aircraft.Su25Registry;
import ivf.forge.aircraft.Su25Wreck;
import ivf.forge.vehicle.VehicleWorld;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.Locale;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class Su25CrashGameTests {
   private static final Logger LOG = LoggerFactory.getLogger("ivf-su25");

   private Su25CrashGameTests() {
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-su25-wreck-impact"
   )
   public static void su25BrokenAirframeImpactKillsWithoutEjection(GameTestHelper h) {
      brokenAirframeImpact(h, false);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-su25-ejected-wreck-impact"
   )
   public static void su25BrokenAirframeImpactDoesNotHurtEjectedPilot(GameTestHelper h) {
      brokenAirframeImpact(h, true);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-su25-gentle-wreck-contact"
   )
   public static void su25GentleWreckContactDoesNotKillThePilot(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false, 24);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            Su25Entity e = null;

            try {
               e = Su25Entity.spawn(h.getLevel(), p.getX() + 0.5, p.getY(), p.getZ() + 12, 0.0F);
               if (e == null) {
                  throw new GameTestAssertException("no Su-25");
               }

               VehicleWorld manager = VehicleWorld.get(h.getLevel());
               Player pilot = h.makeMockPlayer();
               h.assertTrue(e.mount(pilot), "pilot aboard");

               for (int n = 0; n < 40; n++) {
                  manager.tick();
               }

               float health = pilot.getHealth();
               Su25Airframe a = e.assembly().aircraft().airframe();
               a.tearOff(Su25Part.WING_LEFT);
               a.tearOff(Su25Part.TAIL);
               e.assembly().launch(new Vec3(0.5555555555555556, 0.0, 0.0));

               for (int n = 0; n < 120; n++) {
                  manager.tick();
               }

               h.assertTrue(e.wreckStage().destroyed(), "broken aircraft uses wreck contact protection");
               h.assertTrue(
                  pilot.isAlive() && pilot.getHealth() == health,
                  "a wreck flag and gentle 2 km/h ground motion do not kill or injure the pilot: " + pilot.getHealth()
               );
               h.succeed();
            } finally {
               if (e != null) {
                  e.discard();
               }

               VehicleTestTerrain.release();
            }
         }
      );
   }

   private static void brokenAirframeImpact(GameTestHelper h, boolean eject) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false, 24);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            Su25Entity e = null;
            Su25Ejection seat = null;
            ServerPlayer escaped = null;
            EmbeddedChannel channel = null;

            try {
               e = Su25Entity.spawn(h.getLevel(), p.getX() + 0.5, p.getY() + 4, p.getZ() + 12, 0.0F);
               if (e == null) {
                  throw new GameTestAssertException("no Su-25");
               }

               VehicleWorld manager = VehicleWorld.get(h.getLevel());
               PhysicsWorld world = manager.physics();
               Su25Airframe a = e.assembly().aircraft().airframe();
               Player pilot;
               if (eject) {
                  ServerLevel level = h.getLevel();
                  Connection connection = new Connection(PacketFlow.SERVERBOUND);
                  channel = new EmbeddedChannel(new ChannelHandler[]{connection});
                  connection.setProtocol(ConnectionProtocol.PLAY);
                  escaped = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "wreck-escape-test"));
                  escaped.connection = new ServerGamePacketListenerImpl(level.getServer(), connection, escaped);
                  level.addNewPlayer(escaped);
                  escaped.setGameMode(GameType.SURVIVAL);
                  pilot = escaped;
               } else {
                  pilot = h.makeMockPlayer();
               }

               pilot.setPos(e.getX(), e.getY(), e.getZ());
               h.assertTrue(e.mount(pilot), "pilot aboard before breakup");

               for (int n = 0; n < 4; n++) {
                  e.assembly().aircraft().fuel().set(n, 0.0);
               }

               a.tearOff(Su25Part.WING_LEFT);
               a.tearOff(Su25Part.WING_RIGHT);
               a.tearOff(Su25Part.TAIL);
               manager.tick();
               h.assertTrue(e.wreckStage() == Su25Wreck.Stage.DISABLED, "broken airframe, no fuel fire");
               if (eject) {
                  seat = Su25Escape.eject(e, pilot);
                  h.assertTrue(seat != null, "ejection handles accepted");

                  for (int n = 0; n < 20 && pilot.getVehicle() == e; n++) {
                     seat.tick();
                  }

                  h.assertTrue(pilot.getVehicle() == seat, "pilot left aircraft on ejection seat");
               }

               BodyState root = world.state(e.assembly().fuselage());
               Quat turn = Quat.axisAngle(Vec3.Z, Math.PI);

               for (BodyHandle body : e.assembly().bodies()) {
                  BodyState s = world.state(body);
                  Quat q = turn.multiply(s.rotation());
                  Vec3 pos = root.position().add(turn.rotate(s.position().subtract(root.position())));
                  Vec3 center = pos.add(q.rotate(world.definition(body).mass().center()));
                  world.restoreLoosePose(body, new BodyState(pos, q, center, new Vec3(0.0, -8.0, 0.0), Vec3.ZERO, true));
               }

               double top = 0.0;

               for (int n = 0; n < 100; n++) {
                  manager.tick();
                  h.assertTrue(!world.frozen(e.assembly().fuselage()), "test impact stays in loaded chunks");
                  top = Math.max(top, world.state(e.assembly().fuselage()).linearVelocity().length());
               }

               LOG.info(
                  "SU25 broken inverted fall: top speed {} m/s, ejected {}, pilot health {}, alive {}, wreck {}",
                  new Object[]{top, eject, pilot.getHealth(), pilot.isAlive(), e.wreckStage()}
               );
               h.assertTrue(top < 20.0, "moderate wreck speed, not the existing 50 m/s crash test: " + top);
               h.assertTrue(
                  eject ? pilot.isAlive() : !pilot.isAlive(),
                  eject ? "wreck impact cannot damage a pilot who ejected" : "pilot still inside broken cockpit is killed by its impact"
               );
               if (!eject) {
                  h.assertTrue(pilot.getLastDamageSource() != null && pilot.getLastDamageSource().getMsgId().equals("ivf_su25_crash"), "impact uses aircraft crash damage");
               }

               h.succeed();
            } finally {
               if (seat != null) {
                  seat.discard();
               }

               if (e != null) {
                  e.discard();
               }

               if (escaped != null) {
                  escaped.discard();
               }

               if (channel != null) {
                  channel.finishAndReleaseAll();
               }

               VehicleTestTerrain.release();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-su25-structural-disable"
   )
   public static void structuralFailureDoesNotIgniteFuelButALaterSevereImpactStillCan(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false, 16);
      VehicleTestTerrain.whenReady(h, () -> {
         Su25Entity e = null;

         try {
            e = Su25Entity.spawn(h.getLevel(), p.getX() + 0.5, p.getY(), p.getZ() + 12, 0.0F);
            if (e == null) {
               throw new GameTestAssertException("no Su-25");
            }

            VehicleWorld manager = VehicleWorld.get(h.getLevel());

            for (int n = 0; n < 20; n++) {
               manager.tick();
            }

            e.assembly().aircraft().airframe().integrity(Su25Part.FUSELAGE).breakNow();
            manager.tick();
            h.assertTrue(e.wreckStage() == Su25Wreck.Stage.DISABLED, "structural crush disables without automatic fire");
            e.wreck().destroy("later severe collision", true);
            h.assertTrue(e.wreckStage() == Su25Wreck.Stage.BLAZING, "a disabled aircraft is still vulnerable to a later severe crash");
            h.succeed();
         } finally {
            if (e != null) {
               e.discard();
            }

            VehicleTestTerrain.release();
         }
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-su25-crash-1"
   )
   public static void su25DropOnTheWheelsIsNoCrash(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false, 16);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            ServerLevel level = h.getLevel();
            Su25Entity e = null;

            try {
               e = Su25Entity.spawn(level, p.getX() + 0.5, p.getY() + 1, p.getZ() + 12, 0.0F);
               if (e == null) {
                  throw new GameTestAssertException("no Su-25 spawned");
               }

               Player pilot = h.makeMockPlayer();
               h.assertTrue(e.mount(pilot), "the pilot takes the seat");
               VehicleWorld manager = VehicleWorld.get(level);
               float health = pilot.getHealth();

               for (int i = 0; i < 120; i++) {
                  manager.tick();
               }

               LOG.info(
                  "SU25 crash test: 1 m drop, pilot health {} -> {}, wreck {}, vision {}",
                  new Object[]{health, pilot.getHealth(), e.wreckStage(), e.crewVision(0)}
               );
               h.assertTrue(e.wreckStage() == Su25Wreck.Stage.INTACT, "a 1 m drop onto the gear destroys nothing: " + e.wreckStage());
               h.assertTrue(pilot.getHealth() == health && pilot.isAlive(), "and hurts nobody: " + pilot.getHealth());
               h.assertTrue(e.crewVision(0) == 0.0F && !e.crewUnconscious(0), "nor greys his vision");
               h.succeed();
            } finally {
               if (e != null) {
                  e.discard();
               }

               VehicleTestTerrain.release();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 900,
      batch = "ivf-su25-crash-3"
   )
   public static void su25GLocTakesTheHandsOffTheControls(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false, 16);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            ServerLevel level = h.getLevel();
            Su25Entity e = null;

            try {
               e = Su25Entity.spawn(level, p.getX() + 0.5, p.getY(), p.getZ() + 12, 0.0F);
               if (e == null) {
                  throw new GameTestAssertException("no Su-25 spawned");
               }

               VehicleWorld manager = VehicleWorld.get(level);
               Player pilot = h.makeMockPlayer();
               h.assertTrue(e.mount(pilot), "the pilot takes the seat");
               long[] sequence = new long[]{1L};
               Su25Entity su25 = e;
               Runnable send = () -> su25.control(
                  pilot, new Su25Network.Controls(su25.getId(), (long)(sequence[0]++), 1.0F, 1.0F, 1.0F, 0.7F, false, 0.0F, false, true, 1.0F, 0.0F)
               );
               send.run();
               manager.tick();
               h.assertTrue(e.controls().stickPitch() == 1.0 && e.controls().wheelBrakes() == 1.0, "awake, his hands are on the controls");
               PilotPhysiology body = e.crew().physiology(0);

               int ticks;
               for (ticks = 0; !body.unconscious() && ticks < 200; ticks++) {
                  body.update(0.05, 8.0);
               }

               h.assertTrue(body.unconscious(), "8 g held ends in G-LOC");
               send.run();
               manager.tick();
               Su25Controls c = e.controls();
               LOG.info(
                  "SU25 G-LOC test: after {} s at 8 g: synced unconscious {} vision {}, controls stick {} {} pedals {} brakes {} throttle {}",
                  new Object[]{
                     ticks * 0.05, e.crewUnconscious(0), e.crewVision(0), c.stickPitch(), c.stickRoll(), c.pedals(), c.wheelBrakes(), c.throttleLeft()
                  }
               );
               h.assertTrue(ticks * 0.05 >= 1.25 && ticks * 0.05 <= 1.5, "after the scaled oxygen reserve: " + ticks * 0.05);
               h.assertTrue(e.crewUnconscious(0) && e.crewVision(0) >= 1.0F, "the clients are told: black");
               h.assertTrue(
                  c.stickPitch() == 0.0 && c.stickRoll() == 0.0 && c.pedals() == 0.0 && c.wheelBrakes() == 0.0, "his hands and feet are off the controls"
               );
               h.assertTrue(Math.abs(c.throttleLeft() - 0.7F) < 1.0E-6, "the throttles stay where his hand left them");

               int out;
               for (out = 0; e.crewUnconscious(0) && out < 400; out++) {
                  send.run();
                  manager.tick();
               }

               LOG.info("SU25 G-LOC test: conscious again after {} s at 1 g", out * 0.05);
               h.assertTrue(Math.abs(out * 0.05 - 12.0) < 0.6, "12 s of absolute incapacitation: " + out * 0.05);
               send.run();
               manager.tick();
               h.assertTrue(e.controls().stickPitch() == 1.0, "and he has the stick back");
               h.succeed();
            } finally {
               if (e != null) {
                  e.discard();
               }

               VehicleTestTerrain.release();
            }
         }
      );
   }

   private static void knockOut(Su25Entity e, VehicleWorld manager) {
      PilotPhysiology body = e.crew().physiology(0);

      for (int ticks = 0; !body.unconscious() && ticks < 200; ticks++) {
         body.update(0.05, 8.0);
      }

      manager.tick();
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 1200,
      batch = "ivf-su25-crash-5"
   )
   public static void su25GLocHoldsThePilotInTheSeat(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false, 16);
      VehicleTestTerrain.whenReady(h, () -> {
         ServerLevel level = h.getLevel();
         Su25Entity e = null;

         try {
            e = Su25Entity.spawn(level, p.getX() + 0.5, p.getY(), p.getZ() + 12, 0.0F);
            if (e == null) {
               throw new GameTestAssertException("no Su-25 spawned");
            } else {
               VehicleWorld manager = VehicleWorld.get(level);
               Su25Entity aircraft = e;
               Player pilot = h.makeMockPlayer();
               BiConsumer<Su25Entity, Player> sneak = (a, rider) -> {
                  rider.setShiftKeyDown(true);
                  a.tick();
                  rider.rideTick();
               };
               h.assertTrue(e.mount(pilot), "the pilot takes the seat");
               manager.tick();
               sneak.accept(e, pilot);
               h.assertTrue(pilot.getVehicle() == null && e.getPassengers().isEmpty(), "awake, sneaking gets him out");
               h.assertTrue(e.mount(pilot), "back in");
               manager.tick();
               knockOut(e, manager);
               h.assertTrue(e.crewUnconscious(0), "8 g held ends in G-LOC");

               for (int i = 0; i < 40; i++) {
                  sneak.accept(e, pilot);
                  manager.tick();
                  if (pilot.getVehicle() != e || !e.getPassengers().contains(pilot) || !pilot.getUUID().equals(aircraft.pilotId())) {
                     throw new GameTestAssertException("sneaking got a pilot in G-LOC out of his seat at step " + i);
                  }
               }

               h.assertTrue(e.crewUnconscious(0), "still out cold after 2 s of sneaking");

               int woke;
               for (woke = 0; e.crewUnconscious(0) && woke < 400; woke++) {
                  manager.tick();
               }

               LOG.info("SU25 G-LOC hold test: woke {} s after the sneaking began", woke * 0.05);
               h.assertTrue(!e.crewUnconscious(0) && pilot.getVehicle() == e, "awake again and still seated");
               sneak.accept(e, pilot);
               h.assertTrue(pilot.getVehicle() == null && e.getPassengers().isEmpty(), "awake again, sneaking gets him out");
               h.assertTrue(e.mount(pilot), "back in");
               manager.tick();
               knockOut(e, manager);
               h.assertTrue(e.crewUnconscious(0), "out cold again");
               pilot.setShiftKeyDown(true);
               pilot.stopRiding();
               h.assertTrue(pilot.getVehicle() == null, "a command or a teleport takes him out of the seat, sneaking or not");
               Player second = h.makeMockPlayer();
               h.assertTrue(e.mount(second), "a second pilot");
               manager.tick();
               knockOut(e, manager);
               h.assertTrue(e.crewUnconscious(0), "out cold");
               second.kill();
               h.assertTrue(!second.isAlive(), "he died");
               sneak.accept(e, second);
               h.assertTrue(second.getVehicle() == null, "a dead pilot is not held in the seat");
               Player third = h.makeMockPlayer();
               h.assertTrue(e.mount(third), "a third pilot");
               manager.tick();
               knockOut(e, manager);
               h.assertTrue(e.crewUnconscious(0) && third.getVehicle() == e, "out cold");
               e.discard();
               h.assertTrue(third.getVehicle() == null, "the aircraft removed: the pilot out cold is released");
               h.succeed();
            }
         } finally {
            if (e != null && !e.isRemoved()) {
               e.discard();
            }

            VehicleTestTerrain.release();
         }
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 900,
      batch = "ivf-su25-crash-4"
   )
   public static void su25ShotDownBurnsThenExplodes(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false, 16);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            ServerLevel level = h.getLevel();
            Su25Entity e = null;

            try {
               e = Su25Entity.spawn(level, p.getX() + 0.5, p.getY(), p.getZ() + 12, 0.0F);
               if (e == null) {
                  throw new GameTestAssertException("no Su-25 spawned");
               }

               VehicleWorld manager = VehicleWorld.get(level);
               manager.tick();
               DamageSource blast = level.damageSources().explosion(null, null);
               e.hurt(blast, 150.0F);
               h.assertTrue(e.wreckStage() == Su25Wreck.Stage.INTACT && e.wreck().hull() == 150.0F, "the hull's reserve takes a blast: " + e.wreck().hull());
               e.hurt(blast, 150.0F);
               h.assertTrue(e.wreckStage() == Su25Wreck.Stage.BURNING, "the reserve gone: destroyed, burning: " + e.wreckStage());
               h.assertTrue(!e.controls().enginesOn(), "its engines dead");

               int ticks;
               for (ticks = 0; e.wreckStage() == Su25Wreck.Stage.BURNING && ticks < 540; ticks++) {
                  e.tick();
                  manager.tick();
               }

               LOG.info(
                  "SU25 shot-down test: burning {} s, then {}, fuel left {} kg",
                  new Object[]{ticks / 20.0, e.wreckStage(), Math.round(e.assembly().aircraft().fuel().total())}
               );
               h.assertTrue(
                  e.wreckStage() == Su25Wreck.Stage.BLAZING && ticks == 500, "the fire reached the full tanks after 25 s: " + ticks + " " + e.wreckStage()
               );
               h.assertTrue(e.assembly().aircraft().fuel().total() < 1.0, "and the fuel went up");
               h.succeed();
            } finally {
               if (e != null) {
                  e.discard();
               }

               VehicleTestTerrain.release();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-su25-crash-2"
   )
   public static void su25CrashKillsThePilotAndBurns(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 40, 0, false, 16);
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            ServerLevel level = h.getLevel();
            Su25Entity e = null;

            try {
               e = Su25Entity.spawn(level, p.getX() + 0.5, p.getY() + 40, p.getZ() + 12, 0.0F);
               if (e == null) {
                  throw new GameTestAssertException("no Su-25 spawned");
               }

               VehicleWorld manager = VehicleWorld.get(level);
               e.assembly().launch(new Vec3(0.0, -60.0, 0.0));
               Player pilot = h.makeMockPlayer();
               h.assertTrue(e.mount(pilot), "the pilot takes the seat");
               int destroyed = -1;
               double top = 0.0;

               for (int i = 0; i < 160; i++) {
                  manager.tick();
                  top = Math.max(top, manager.physics().state(e.assembly().fuselage()).linearVelocity().length());
                  if (destroyed < 0 && e.wreckStage().destroyed()) {
                     destroyed = i + 1;
                  }

                  if (destroyed >= 0 && i > destroyed + 20) {
                     break;
                  }
               }

               DamageSource source = pilot.getLastDamageSource();
               Component message = source == null ? null : source.getLocalizedDeathMessage(pilot);
               String key = message != null && message.getContents() instanceof TranslatableContents t ? t.getKey() : String.valueOf(message);
               LOG.info(
                  String.format(
                     Locale.ROOT,
                     "SU25 crash test: fall at up to %.1f m/s, destroyed after %.2f s, wreck %s, pilot alive %s health %.1f, last damage %s, death message %s, removed %s",
                     top,
                     destroyed / 20.0,
                     e.wreckStage(),
                     pilot.isAlive(),
                     pilot.getHealth(),
                     source == null ? "none" : source.getMsgId(),
                     key,
                     e.isRemoved()
                  )
               );
               h.assertTrue(destroyed > 0, "the crash destroys the aircraft");
               h.assertTrue(e.wreckStage() == Su25Wreck.Stage.BLAZING, "a 50 m/s impact breaks it up and the fuel goes up at once: " + e.wreckStage());
               h.assertTrue(!e.isRemoved(), "the wreck stays where it fell");
               h.assertTrue(!pilot.isAlive(), "the pilot is killed: health " + pilot.getHealth());
               h.assertTrue(source != null && source.getMsgId().equals("ivf_su25_crash"), "by the crash: " + (source == null ? "none" : source.getMsgId()));
               h.assertTrue("death.attack.ivf_su25_crash".equals(key), "with the crash's death message: " + key);
               h.assertTrue(pilot.getVehicle() == null, "and no longer sits in the wreck");
               CompoundTag saved = new CompoundTag();
               e.saveWithoutId(saved);
               h.assertTrue(saved.getByte("Wreck") == Su25Wreck.Stage.BLAZING.ordinal(), "the wreck is saved: " + saved.getByte("Wreck"));
               Su25Entity loaded = (Su25Entity)((EntityType)Su25Registry.SU25.get()).create(level);
               loaded.load(saved);
               h.assertTrue(loaded.wreckStage() == Su25Wreck.Stage.BLAZING && !loaded.controls().enginesOn(), "and comes back a wreck with dead engines");
               Player other = h.makeMockPlayer();
               InteractionResult result = e.interact(other, InteractionHand.MAIN_HAND);
               h.assertTrue(result == InteractionResult.FAIL && other.getVehicle() == null, "nobody flies a wreck: " + result);
               h.succeed();
            } finally {
               if (e != null) {
                  e.discard();
               }

               VehicleTestTerrain.release();
            }
         }
      );
   }
}
