package ivf.forge.client;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.platform.InputConstants.Type;
import ivf.forge.aircraft.frame.client.FlightCoach;
import ivf.forge.client.particle.VehicleParticleClient;
import ivf.forge.client.sight.GuiSightPen;
import ivf.forge.client.sight.SightArt;
import ivf.forge.client.sight.SightPen;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleWorld;
import ivf.forge.vehicle.WeaponItems;
import ivf.forge.vehicle.WeaponNetwork;
import ivf.humvee.GunLaying;
import ivf.humvee.HumveeTurretAim;
import ivf.humvee.HumveeWeaponSystem;
import ivf.humvee.RocketTruck;
import ivf.physics.body.BodyState;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.InputEvent.Key;
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre;
import net.minecraftforge.client.event.ViewportEvent.ComputeFov;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT},
   bus = Bus.MOD
)
public final class WeaponClient {
   static final KeyMapping SELECT = new SeatKeyMapping("key.ivf.weapon_select", VehicleKeyContext.ANY_VEHICLE, Type.KEYSYM, 90, "key.categories.ivf");
   static final KeyMapping RELOAD = new SeatKeyMapping("key.ivf.weapon_reload", VehicleKeyContext.ANY_VEHICLE, Type.KEYSYM, 66, "key.categories.ivf");
   static final KeyMapping SEAT = new SeatKeyMapping("key.ivf.seat_change", VehicleKeyContext.ANY_VEHICLE, Type.KEYSYM, 86, "key.categories.ivf");
   private static final int EDGE = 6;
   private static final int KEYS_WIDTH = 270;
   private static final int BORDER = -1;
   private static final int TEXT = -1;
   private static final int WARN = -43691;
   private static final int WAIT = -171;
   private static final int HEAT = -22016;
   private static final Map<UUID, WeaponNetwork.State> PENDING = new LinkedHashMap<>();
   private static final Map<UUID, Long> RECEIVED = new HashMap<>();
   private static HumveeEntity active;
   private static int previousSeat = -1;
   private static double worldFov = 70.0;
   private static long sequence;
   private static HumveeWeaponSystem.Weapon selected = HumveeWeaponSystem.Weapon.NONE;
   private static double scrollRemainder;
   private static final GunLaying.Lay SEND_LAY = new GunLaying.Lay();
   static final KeyMapping BELT = new KeyMapping("key.ivf.seat_belt", VehicleKeyContext.ANY_VEHICLE, Type.KEYSYM, 66, "key.categories.ivf");
   private static final WeaponClient.Station HUMVEE = new WeaponClient.Station() {
      @Override
      public Entity vehicle() {
         return WeaponClient.riding();
      }

      @Override
      public int size() {
         return WeaponClient.choices(WeaponClient.riding()).size();
      }

      @Override
      public int selected() {
         return WeaponClient.choices(WeaponClient.riding()).indexOf(WeaponClient.selected);
      }

      @Override
      public WeaponClient.Cell cell(int index) {
         return WeaponClient.humveeCell(WeaponClient.riding(), WeaponClient.choices(WeaponClient.riding()).get(index));
      }

      @Override
      public void choose(int index) {
         List<HumveeWeaponSystem.Weapon> c = WeaponClient.choices(WeaponClient.riding());
         if (index >= 0 && index < c.size()) {
            WeaponClient.choose(c.get(index));
         }
      }

      @Override
      public Component keys() {
         Minecraft mc = Minecraft.getInstance();
         return Component.translatable(
            "hud.ivf.weapon_keys",
            new Object[]{WeaponClient.SELECT.getTranslatedKeyMessage(), WeaponClient.RELOAD.getTranslatedKeyMessage(), mc.options.keyAttack.getTranslatedKeyMessage(), WeaponClient.SEAT.getTranslatedKeyMessage()}
         );
      }
   };
   private static boolean sentFiring;
   static final int CELL_TEXT = -1;
   static final int CELL_WARN = -43691;
   static final int CELL_WAIT = -171;
   static final int CELL_BAR = -1;
   private static final List<SightArt.Load> LOADS = new ArrayList<>();

   static KeyMapping seatKey() {
      return SEAT;
   }

   static int keysWidth() {
      return 270;
   }

   private WeaponClient() {
   }

   @SubscribeEvent
   public static void setup(FMLClientSetupEvent event) {
      event.enqueueWork(() -> {
         MinecraftForge.EVENT_BUS.addListener(WeaponClient.Events::tick);
         MinecraftForge.EVENT_BUS.addListener(WeaponClient.Events::interaction);
         MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGH, WeaponClient.Events::scroll);
         MinecraftForge.EVENT_BUS.addListener(WeaponClient.Events::key);
         MinecraftForge.EVENT_BUS.addListener(WeaponClient.Events::unload);
         MinecraftForge.EVENT_BUS.addListener(WeaponClient.Events::crosshair);
         MinecraftForge.EVENT_BUS.addListener(WeaponClient.Events::frame);
         MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, WeaponClient.Events::frameEnd);
         MinecraftForge.EVENT_BUS.addListener(WeaponClient.Events::hand);
         MinecraftForge.EVENT_BUS.addListener(WeaponClient.Events::arm);
      });
   }

   @SubscribeEvent
   public static void keys(RegisterKeyMappingsEvent e) {
      WeaponNetwork.projectileReceiver = ProjectileClient::receive;
      e.register(SELECT);
      e.register(RELOAD);
      e.register(SEAT);
      e.register(BELT);
      WeaponNetwork.clientReceiver = state -> {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null) {
            if (mc.level.getEntity(state.entity()) instanceof HumveeEntity vehicle && vehicle.getUUID().equals(state.uuid())) {
               receive(vehicle, state);
            } else {
               PENDING.put(state.uuid(), state);

               while (PENDING.size() > 128) {
                  PENDING.remove(PENDING.keySet().iterator().next());
               }
            }
         }
      };
      WeaponNetwork.effectsReceiver = packet -> ProjectileClient.schedule(packet.effect(), effect -> {
         WeaponRecoilClient.shot(effect);
         VehicleParticleClient.effect(effect);
      });
      WeaponNetwork.lateReceiver = late -> VehicleParticleClient.late(late.effect(), late.elapsed());
      WeaponNetwork.marksReceiver = HitMarkRenderer::receive;
      WeaponNetwork.glassReceiver = GlassRenderer::receive;
      WeaponNetwork.entityHitReceiver = GunScope::entityHit;
   }

   @SubscribeEvent
   public static void overlays(RegisterGuiOverlaysEvent event) {
      event.registerAboveAll("mounted_weapons", (gui, graphics, partial, width, height) -> {
         gui.setupOverlayRenderState(true, false);
         WeaponClient.Events.overlay(graphics, width, height);
         graphics.flush();
      });
   }

   private static Vec3 mcPoint(ivf.physics.math.Vec3 point) {
      return new Vec3(point.x(), point.y(), point.z());
   }

   private static void receive(HumveeEntity vehicle, WeaponNetwork.State state) {
      if (state.tick() >= RECEIVED.getOrDefault(state.uuid(), -1L)) {
         RECEIVED.put(state.uuid(), state.tick());
         vehicle.receiveWeapons(state.snapshot());
         WeaponAimClient.receive(vehicle, state);
      }
   }

   private static HumveeEntity riding() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null && mc.player.getVehicle() instanceof HumveeEntity h ? h : null;
   }

   public static boolean operating(HumveeEntity h) {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null
         && h != null
         && (h.isGunner(mc.player) || h.seat(mc.player) == 0 && h.variant().armored() && h.getPassengers().stream().noneMatch(h::isGunner));
   }

   private static List<HumveeWeaponSystem.Weapon> choices(HumveeEntity h) {
      return Minecraft.getInstance().player != null && h.isGunner(Minecraft.getInstance().player)
         ? h.weaponSystem().available()
         : (h.variant().armored() ? List.of(HumveeWeaponSystem.Weapon.SMOKE) : List.of());
   }

   static int listedChoices(HumveeEntity h) {
      return choices(h).size();
   }

   private static String label(HumveeWeaponSystem.Weapon weapon) {
      return Component.translatable(weapon.translationKey()).getString();
   }

   private static String tr(String key) {
      return Component.translatable(key).getString();
   }

   private static void syncOperator(HumveeEntity h) {
      Minecraft mc = Minecraft.getInstance();
      int seat = h == null ? -1 : h.seat(mc.player);
      if (h == active && seat == previousSeat) {
         if (h != null && !choices(h).contains(selected)) {
            chooseFirst(h);
         }
      } else {
         active = h;
         previousSeat = seat;
         sequence = 0L;
         scrollRemainder = 0.0;
         selected = h == null ? HumveeWeaponSystem.Weapon.NONE : h.weaponSnapshot().selected();
         if (h != null && !choices(h).contains(selected)) {
            chooseFirst(h);
         }
      }
   }

   private static void chooseFirst(HumveeEntity h) {
      List<HumveeWeaponSystem.Weapon> all = choices(h);
      selected = all.isEmpty() ? HumveeWeaponSystem.Weapon.NONE : all.get(0);
   }

   private static void choose(HumveeWeaponSystem.Weapon weapon) {
      HumveeEntity h = riding();
      syncOperator(h);
      if (operating(h) && choices(h).contains(weapon)) {
         selected = weapon;
         send(false, false);
      }
   }

   private static void cycle(double delta) {
      syncOperator(riding());
      WeaponClient.Station station = station();
      if (station != null && Double.isFinite(delta)) {
         int size = station.size();
         if (size != 0) {
            if (scrollRemainder * delta < 0.0) {
               scrollRemainder = 0.0;
            }

            scrollRemainder = scrollRemainder + Mth.clamp(delta, -64.0, 64.0);
            int steps = (int)scrollRemainder;
            if (steps != 0) {
               scrollRemainder -= steps;
               station.choose(Math.floorMod(Math.max(0, station.selected()) - steps, size));
            }
         }
      }
   }

   static WeaponClient.Station station() {
      HumveeEntity h = riding();
      return h != null ? (operating(h) ? HUMVEE : null) : Bmp2Gunner.station();
   }

   public static int listPixels() {
      WeaponClient.Station station = station();
      if (station != null && station.size() != 0) {
         Window window = Minecraft.getInstance().getWindow();
         return (SightArt.listHeight(station.size(), station.selected()) + (GunScope.hideKeys() ? 0 : 12) + 4)
            * SightArt.unit(window.getWidth(), window.getHeight());
      } else {
         return 0;
      }
   }

   private static void send(boolean firing, boolean reload) {
      Minecraft mc = Minecraft.getInstance();
      HumveeEntity h = riding();
      syncOperator(h);
      if (operating(h) && choices(h).contains(selected)) {
         double yaw = -Mth.wrapDegrees(mc.player.getYRot() - h.getYRot());
         float elevation = -mc.player.getXRot();
         if (VehicleAim.mountLocal(mc.player, mc.player.getYRot(), mc.player.getXRot(), SEND_LAY)) {
            yaw = SEND_LAY.yaw;
            elevation = (float)SEND_LAY.elevation;
         }

         ivf.physics.math.Vec3 target = h.isGunner(mc.player) ? VehicleAim.target() : null;
         if (GradClient.launcher(h) && !GradClient.laying(h)) {
            target = null;
            WeaponAimClient.Laid hold = WeaponAimClient.laid(h);
            boolean rolling = GradClient.rolling(h);
            yaw = !rolling && hold != null ? hold.yaw() : 0.0;
            elevation = !rolling && hold != null ? hold.elevation() : 0.0F;
         }

         WeaponAimClient.Laid laid = target == null ? null : WeaponAimClient.laid(h);
         WeaponNetwork.CHANNEL
            .sendToServer(
               new WeaponNetwork.Controls(
                  h.getId(),
                  sequence++,
                  selected,
                  yaw,
                  Mth.clamp(elevation, -90.0F, 90.0F),
                  firing,
                  reload,
                  target,
                  laid == null ? Double.NaN : laid.yaw(),
                  laid == null ? 0.0F : Mth.clamp(laid.elevation(), -90.0F, 90.0F)
               )
            );
         sentFiring = firing;
      }
   }

   private static void triggerChanged() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && mc.player != null && !mc.isPaused() && active != null) {
         HumveeEntity h = riding();
         if (h == active && operating(h)) {
            boolean firing = mc.screen == null && mc.options.keyAttack.isDown();
            if (firing != sentFiring) {
               send(firing, false);
            }
         }
      }
   }

   private static WeaponClient.Reading reading(HumveeEntity h, HumveeWeaponSystem.Weapon weapon) {
      HumveeWeaponSystem.Snapshot s = h.weaponSnapshot();
      if (weapon == s.selected()) {
         return new WeaponClient.Reading(
            true, s.ammo(), s.reserve(), s.reloadTicks(), Math.max(1, h.weaponSystem().spec(weapon).reloadTicks()), s.heat(), s.overheated()
         );
      } else {
         return weapon == h.weaponSystem().installed()
            ? new WeaponClient.Reading(
               true, s.installedAmmo(), -1, s.installedReloadTicks(), Math.max(1, h.weaponSystem().spec(weapon).reloadTicks()), 0.0F, false
            )
            : new WeaponClient.Reading(false, 0, -1, 0, 1, 0.0F, false);
      }
   }

   private static WeaponClient.Cell humveeCell(HumveeEntity h, HumveeWeaponSystem.Weapon weapon) {
      WeaponClient.Reading r = reading(h, weapon);
      String status = Component.translatable(WeaponItems.forWeapon(h.weaponSystem(), weapon).getDescriptionId()).getString();
      int color = -1;
      if (weapon != HumveeWeaponSystem.Weapon.SMOKE && !h.mainWeaponOperational()) {
         status = tr("hud.ivf.mount_broken");
         color = -43691;
      } else if (r.known() && r.reloadTicks() > 0) {
         status = tr("hud.ivf.reloading")
            + " "
            + Component.translatable("hud.ivf.seconds", new Object[]{String.format(Locale.ROOT, "%.1f", r.reloadTicks() / 20.0F)}).getString();
         color = -171;
      } else if (r.known() && r.overheated()) {
         status = tr("hud.ivf.overheated");
         color = -43691;
      } else if (r.known() && r.ammo() == 0) {
         status = tr("hud.ivf.empty");
         color = -43691;
      }

      String count = !r.known() ? null : (r.reserve() >= 0 ? r.ammo() + "/" + r.reserve() : String.valueOf(r.ammo()));
      float bar = 0.0F;
      int barColor = -1;
      if (r.known() && r.reloadTicks() > 0) {
         bar = 1.0F - (float)r.reloadTicks() / r.reloadTotal();
      } else if (r.known() && r.heat() > 0.01F) {
         bar = Mth.clamp(r.heat(), 0.0F, 1.0F);
         barColor = r.overheated() ? -43691 : -22016;
      }

      return new WeaponClient.Cell(
         weapon == HumveeWeaponSystem.Weapon.MK19 && h.weaponSystem().ags30() ? tr("weapon.ivf.ags30") : label(weapon),
         status,
         color,
         count,
         bar,
         barColor,
         GunScope.label(h, weapon),
         GunScope.round(weapon)
      );
   }

   static void list(SightPen pen, int w, int h, WeaponClient.Station station, int hover) {
      if (station != null && station.size() != 0) {
         LOADS.clear();

         for (int i = 0; i < station.size(); i++) {
            LOADS.add(station.cell(i).load());
         }

         SightArt.list(pen, LOADS, station.selected(), hover, w - GunScope.bezel(h), h - GunScope.bezel(h), SightArt.unit(w, h));
      }
   }

   private static int cellAt(WeaponClient.Station s, double mouseX, double mouseY) {
      Window window = Minecraft.getInstance().getWindow();
      double k = window.getGuiScale();
      int w = window.getWidth();
      int h = window.getHeight();
      return s == null ? -1 : SightArt.rowAt(s.size(), s.selected(), mouseX * k, mouseY * k, w - GunScope.bezel(h), h - GunScope.bezel(h), SightArt.unit(w, h));
   }

   static boolean mark(HumveeEntity h, int width, int height, int[] out) {
      Minecraft mc = Minecraft.getInstance();
      HumveeWeaponSystem.Weapon weapon = h.weaponSnapshot().selected();
      if (weapon == HumveeWeaponSystem.Weapon.SMOKE || weapon == HumveeWeaponSystem.Weapon.NONE || !h.poseBuffer.ready() || !h.mainWeaponOperational()) {
         return false;
      } else if (RocketTruck.of(weapon) != null) {
         return GradClient.mark(h, width, height, out);
      } else {
         BodyState root = VehicleWorld.get(mc.level).rendered(h, mc.getFrameTime()).snapshot().bodies().get(h.rig().car().chassis().id());
         HumveeTurretAim.Angles gun = WeaponAimClient.sample(h);
         HumveeWeaponSystem.Spec spec = h.weaponSystem().spec(weapon);
         ivf.physics.math.Vec3 muzzle = root.worldPoint(
            weapon == HumveeWeaponSystem.Weapon.TOW
               ? h.weaponSystem().sightPosition(h.variant().weaponMount(), gun.yaw(), gun.elevation())
               : HumveeWeaponSystem.muzzle(h.variant().weaponMount(), spec, gun.yaw(), gun.elevation())
         );
         ivf.physics.math.Vec3 direction = root.rotation().rotate(HumveeWeaponSystem.direction(gun.yaw(), gun.elevation()));
         double speed = spec.velocity();
         double vx = (h.getX() - h.xo) * 20.0;
         double vy = (h.getY() - h.yo) * 20.0;
         double vz = (h.getZ() - h.zo) * 20.0;
         GunSight.impact(
            mc.level,
            h,
            muzzle.x(),
            muzzle.y(),
            muzzle.z(),
            direction.x() * speed + vx,
            direction.y() * speed + vy,
            direction.z() * speed + vz,
            weapon == HumveeWeaponSystem.Weapon.TOW
         );
         return GunSight.project(mc.gameRenderer.getMainCamera(), GunSight.fov(), width, height, GunSight.impactX(), GunSight.impactY(), GunSight.impactZ(), out);
      }
   }

   record Cell(String title, String status, int statusColor, String count, float bar, int barColor, String code, SightArt.Round round) {
      SightArt.Load load() {
         int slash = this.count == null ? -1 : this.count.indexOf(47);
         return new SightArt.Load(
            this.code,
            this.title,
            this.status,
            this.statusColor == -43691 ? 2 : (this.statusColor == -171 ? 1 : 0),
            slash < 0 ? this.count : this.count.substring(0, slash),
            slash < 0 ? null : this.count.substring(slash + 1),
            this.bar,
            this.barColor,
            this.round
         );
      }
   }

   public static final class Events {
      private static final int[] MARK = new int[2];

      private Events() {
      }

      private static boolean gunCamera() {
         Minecraft mc = Minecraft.getInstance();
         HumveeEntity h = WeaponClient.riding();
         return h != null && h.isGunner(mc.player) && mc.options.getCameraType().isFirstPerson() && !GradClient.cabView(h);
      }

      public static void hand(RenderHandEvent event) {
         if (gunCamera()) {
            event.setCanceled(true);
         }
      }

      public static void arm(RenderArmEvent event) {
         if (gunCamera()) {
            event.setCanceled(true);
         }
      }

      public static void frame(RenderTickEvent event) {
         if (event.phase == Phase.START) {
            WeaponRecoilClient.frame();
            WeaponClient.triggerChanged();
         }
      }

      public static void frameEnd(RenderTickEvent event) {
         if (event.phase == Phase.END) {
            WeaponRecoilClient.frameEnd();
         }
      }

      public static void fov(ComputeFov event) {
         if (event.usedConfiguredFov()) {
            WeaponClient.worldFov = event.getFOV();
         }
      }

      @SubscribeEvent
      public static void unload(Unload event) {
         if (event.getLevel().isClientSide()) {
            WeaponClient.PENDING.clear();
            WeaponClient.RECEIVED.clear();
            WeaponClient.active = null;
            WeaponClient.previousSeat = -1;
            WeaponClient.scrollRemainder = 0.0;
            WeaponAimClient.clear();
            WeaponRecoilClient.clear();
         }
      }

      @SubscribeEvent
      public static void tick(ClientTickEvent event) {
         if (event.phase == Phase.END) {
            Minecraft mc = Minecraft.getInstance();
            HumveeEntity h = WeaponClient.riding();
            WeaponRecoilClient.tick();
            if (mc.level == null) {
               WeaponClient.active = null;
               WeaponClient.previousSeat = -1;
               WeaponClient.PENDING.clear();
               WeaponClient.RECEIVED.clear();
            } else {
               Iterator<Entry<UUID, WeaponNetwork.State>> iterator = WeaponClient.PENDING.entrySet().iterator();

               while (iterator.hasNext()) {
                  WeaponNetwork.State state = iterator.next().getValue();
                  if (mc.level.getEntity(state.entity()) instanceof HumveeEntity vehicle && vehicle.getUUID().equals(state.uuid())) {
                     WeaponClient.receive(vehicle, state);
                     iterator.remove();
                  }
               }

               if (mc.level.getGameTime() % 100L == 0L) {
                  WeaponClient.RECEIVED.keySet().removeIf(id -> !hasEntity(id));
               }

               WeaponClient.syncOperator(h);
               boolean reload = false;

               while (WeaponClient.RELOAD.consumeClick()) {
                  reload = true;
               }

               if (reload && h == null && mc.screen == null) {
                  Bmp2Gunner.reload();
               }

               boolean belt = false;

               while (WeaponClient.BELT.consumeClick()) {
                  belt = true;
               }

               if (belt
                  && mc.screen == null
                  && (h != null || mc.player != null && mc.player.getVehicle() instanceof Bmp2Entity)
                  && (!WeaponClient.BELT.getKey().equals(WeaponClient.RELOAD.getKey()) || WeaponClient.station() == null)) {
                  WeaponNetwork.CHANNEL.sendToServer(new WeaponNetwork.BeltToggle());
               }

               while (WeaponClient.SEAT.consumeClick()) {
                  if (h != null && mc.screen == null) {
                     WeaponNetwork.CHANNEL.sendToServer(new WeaponNetwork.SeatRequest(h.getId()));
                  }
               }

               while (WeaponClient.SELECT.consumeClick()) {
                  WeaponClient.Station station = WeaponClient.station();
                  if (station != null && mc.screen == null) {
                     mc.setScreen(new WeaponClient.Selector(station.vehicle()));
                  }
               }

               if (WeaponClient.operating(h)) {
                  WeaponClient.send(mc.screen == null && mc.options.keyAttack.isDown(), mc.screen == null && reload);
               }
            }
         }
      }

      public static void scroll(MouseScrollingEvent event) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.screen == null && WeaponClient.station() != null && event.getScrollDelta() != 0.0) {
            WeaponClient.cycle(event.getScrollDelta());
            event.setCanceled(true);
         }
      }

      public static void key(Key event) {
         Minecraft mc = Minecraft.getInstance();
         WeaponClient.Station station = WeaponClient.station();
         if (mc.screen == null && station != null && event.getAction() == 1) {
            for (int i = 0; i < station.size() && i < mc.options.keyHotbarSlots.length; i++) {
               if (mc.options.keyHotbarSlots[i].matches(event.getKey(), event.getScanCode())) {
                  while (mc.options.keyHotbarSlots[i].consumeClick()) {
                  }

                  station.choose(i);
                  return;
               }
            }
         }
      }

      private static void passengerHint(GuiGraphics graphics, int width, int height, int seat, int seats, boolean menu) {
         if (!FlightCoach.drawnElsewhere) {
            Minecraft mc = Minecraft.getInstance();
            String hint = (menu
                  ? Component.translatable("hud.ivf.seat_hint", new Object[]{seat + 1, seats, WeaponClient.SEAT.getTranslatedKeyMessage(), SeatScreen.KEY.getTranslatedKeyMessage()})
                  : Component.translatable("hud.ivf.seat_hint_short", new Object[]{seat + 1, seats, WeaponClient.SEAT.getTranslatedKeyMessage()}))
               .getString();
            graphics.drawString(mc.font, hint, width - 6 - mc.font.width(hint), height - 6 - 9, -1, true);
         }
      }

      private static boolean hasEntity(UUID id) {
         for (Entity e : Minecraft.getInstance().level.entitiesForRendering()) {
            if (e.getUUID().equals(id)) {
               return true;
            }
         }

         return false;
      }

      @SubscribeEvent
      public static void interaction(InteractionKeyMappingTriggered event) {
         Minecraft mc = Minecraft.getInstance();
         if (WeaponClient.operating(WeaponClient.riding()) && mc.screen == null && event.isAttack()) {
            event.setCanceled(true);
            event.setSwingHand(false);
         }
      }

      @SubscribeEvent
      public static void crosshair(Pre event) {
         HumveeEntity h = WeaponClient.riding();
         Minecraft mc = Minecraft.getInstance();
         if (h != null && h.isGunner(mc.player) && event.getOverlay() == VanillaGuiOverlay.CROSSHAIR.type()) {
            event.setCanceled(true);
         }
      }

      public static void overlay(GuiGraphics graphics, int width, int height) {
         Minecraft mc = Minecraft.getInstance();
         if (!mc.options.hideGui && mc.screen == null && mc.player != null) {
            WeaponClient.Station station = WeaponClient.station();
            if (station != null && station.size() > 0) {
               Window window = mc.getWindow();
               int w = window.getWidth();
               int h = window.getHeight();
               int unit = SightArt.unit(w, h);
               GuiSightPen pen = GuiSightPen.begin(graphics);

               try {
                  WeaponClient.list(pen, w, h, station, -1);
                  if (!GunScope.hideKeys()) {
                     int cell = Math.max(1, Math.round(unit * 0.7F));
                     String keys = SightPen.fit(station.keys().getString(), cell, w * 0.6F);
                     pen.bold(
                        keys,
                        w - 8 * unit - SightPen.boldWidth(keys, cell),
                        h - (8 + SightArt.listHeight(station.size(), station.selected()) + 12) * unit,
                        cell,
                        -1778481,
                        true
                     );
                  }
               } finally {
                  pen.end();
               }
            } else if (mc.player.getVehicle() instanceof Bmp2Entity b && b.seat(mc.player) > 1) {
               passengerHint(graphics, width, height, b.seat(mc.player), Bmp2Gunner.seats(), SeatScreen.offered(b));
            }

            HumveeEntity h = WeaponClient.riding();
            if (h != null) {
               if (WeaponClient.operating(h)) {
                  if (h.isGunner(mc.player)) {
                     sight(graphics, width, height, h);
                  }
               } else {
                  passengerHint(graphics, width, height, h.seat(mc.player), h.variant().seats().size(), SeatScreen.offered(h));
               }
            }
         }
      }

      static void sight(GuiGraphics graphics, int width, int height, HumveeEntity h) {
         if (GradClient.launcher(h)) {
            GradClient.sight(graphics, width, height, h);
         } else {
            GunSight.aimMark(graphics, width, height);
            if (WeaponClient.mark(h, width, height, MARK)) {
               HumveeWeaponSystem.Weapon weapon = h.weaponSnapshot().selected();
               if (weapon == HumveeWeaponSystem.Weapon.TOW && AtgmScope.shown() && !GunScope.ENABLED) {
                  AtgmScope.draw(graphics, width, height);
               }

               AtgmClient.sight(
                  graphics,
                  width,
                  height,
                  h.getUUID(),
                  weapon == HumveeWeaponSystem.Weapon.TOW ? MARK[0] : width / 2,
                  weapon == HumveeWeaponSystem.Weapon.TOW ? MARK[1] : height / 2
               );
               GunSight.gunMark(graphics, MARK[0], MARK[1], WeaponAimClient.atStop(h));
            }
         }
      }
   }

   private record Reading(boolean known, int ammo, int reserve, int reloadTicks, int reloadTotal, float heat, boolean overheated) {
   }

   static final class Selector extends Screen {
      private final Entity vehicle;

      Selector(Entity vehicle) {
         super(Component.translatable("hud.ivf.choose_weapon"));
         this.vehicle = vehicle;
      }

      public boolean isPauseScreen() {
         return false;
      }

      private WeaponClient.Station station() {
         WeaponClient.Station s = WeaponClient.station();
         return s != null && s.vehicle() == this.vehicle ? s : null;
      }

      public void tick() {
         if (this.station() == null) {
            this.onClose();
         }
      }

      public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
         WeaponClient.Station s = this.station();
         if (s != null) {
            Window window = Minecraft.getInstance().getWindow();
            GuiSightPen pen = GuiSightPen.begin(g);

            try {
               WeaponClient.list(pen, window.getWidth(), window.getHeight(), s, WeaponClient.cellAt(s, (double)mouseX, (double)mouseY));
            } finally {
               pen.end();
            }
         }
      }

      public boolean mouseClicked(double mouseX, double mouseY, int button) {
         WeaponClient.Station s = this.station();
         int index = WeaponClient.cellAt(s, mouseX, mouseY);
         if (button == 0 && index >= 0) {
            s.choose(index);
            this.onClose();
            return true;
         } else {
            return super.mouseClicked(mouseX, mouseY, button);
         }
      }

      public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
         WeaponClient.cycle(delta);
         return true;
      }

      public boolean keyPressed(int key, int scan, int modifiers) {
         if (WeaponClient.SELECT.matches(key, scan)) {
            this.onClose();
            return true;
         } else {
            WeaponClient.Station s = this.station();
            int number = key - 49;
            if (s != null && number >= 0 && number < s.size()) {
               s.choose(number);
               this.onClose();
               return true;
            } else {
               return super.keyPressed(key, scan, modifiers);
            }
         }
      }
   }

   interface Station {
      Entity vehicle();

      int size();

      int selected();

      WeaponClient.Cell cell(int var1);

      void choose(int var1);

      Component keys();
   }
}
