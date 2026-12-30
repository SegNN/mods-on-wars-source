package ivf.forge.aircraft.mi8.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import ivf.aircraft.mi8.Mi8Stores;
import ivf.aircraft.stores.StoreType;
import ivf.forge.aircraft.frame.client.CockpitKeyGuard;
import ivf.forge.aircraft.frame.client.FlightCoach;
import ivf.forge.aircraft.loadout.StoreItem;
import ivf.forge.aircraft.mi8.Mi8Entity;
import ivf.forge.aircraft.weapons.AircraftWeaponNetwork;
import ivf.forge.aircraft.weapons.client.AircraftWeaponsClient;
import ivf.forge.client.SeatKeyMapping;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public final class Mi8WeaponsClient {
   private static final String CATEGORY = "key.categories.ivf_mi8";
   static final KeyMapping FIRE = key("fire", Type.MOUSE, 0);
   static final KeyMapping RELEASE = key("release", Type.KEYSYM, 71);
   static final KeyMapping WEAPON = key("weapon", Type.KEYSYM, 80);
   static final KeyMapping RELEASE_MODE = key("release_mode", Type.KEYSYM, 39);
   static final KeyMapping FLARES = key("flares", Type.KEYSYM, 70);
   private static final List<KeyMapping> KEYS = List.of(FIRE, RELEASE, WEAPON, RELEASE_MODE, FLARES);
   private static final Map<KeyMapping, Boolean> WAS_DOWN = new HashMap<>();
   static volatile boolean scriptedFire;
   private static long sequence;
   private static boolean sentFire;
   private static boolean sentRelease;
   private static Mi8Entity last;

   private Mi8WeaponsClient() {
   }

   private static KeyMapping key(String name, Type type, int code) {
      return new SeatKeyMapping("key.ivf_mi8." + name, Mi8WeaponsClient.Context.COMMANDER, type, code, "key.categories.ivf_mi8");
   }

   static Mi8Entity commanded() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null && mc.player.getVehicle() instanceof Mi8Entity e && e.crewStation(mc.player) == 0 ? e : null;
   }

   private static boolean pressed(KeyMapping k, boolean menu) {
      boolean clicked = false;

      while (k.consumeClick()) {
         clicked = true;
      }

      boolean down = !menu && k.isDown();
      boolean was = WAS_DOWN.getOrDefault(k, false);
      WAS_DOWN.put(k, down);
      return !menu && !was && (clicked || down);
   }

   public static Object[] weaponsNow() {
      Mi8Entity e = commanded();
      AircraftWeaponNetwork.Status s = e == null ? null : AircraftWeaponsClient.status(e.getId());
      if (s == null) {
         return null;
      } else {
         StoreType type = e.loadout().stations() != 0 && !s.selected().isEmpty() ? Mi8Stores.byId(s.selected()) : null;
         return new Object[]{
            type == null ? null : Component.translatable(StoreItem.key(type)).getString(),
            s.count(),
            type == null ? 0 : 1,
            -1,
            s.flares(),
            type == null ? null : Component.translatable("hud.ivf_su25.mode." + new String[]{"single", "pair", "salvo"}[Math.max(0, Math.min(2, s.mode()))]),
            null,
            false,
            e.standsOnWheels()
         };
      }
   }

   static Component line(Mi8Entity e) {
      AircraftWeaponNetwork.Status s = AircraftWeaponsClient.status(e.getId());
      if (s == null) {
         return null;
      } else {
         MutableComponent out = Component.empty();
         if (e.loadout().stations() > 0) {
            StoreType type = s.selected().isEmpty() ? null : Mi8Stores.byId(s.selected());
            if (type == null) {
               out.append(Component.translatable("hud.ivf_mi8.weapon_none"));
            } else {
               out.append(Component.translatable(StoreItem.key(type))).append(" ×" + s.count());
            }

            out.append("  ")
               .append(Component.translatable("hud.ivf_su25.mode." + new String[]{"single", "pair", "salvo"}[Math.max(0, Math.min(2, s.mode()))]))
               .append("  ");
         }

         return out.append(Component.translatable("hud.ivf_su25.flares", new Object[]{s.flares()}));
      }
   }

   static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         Mi8Entity e = commanded();
         if (e != last) {
            last = e;
            sentRelease = false;
            sentFire = false;
            WAS_DOWN.clear();
         }

         if (e != null && !mc.isPaused()) {
            boolean menu = mc.screen != null;
            boolean fire = scriptedFire || !menu && FIRE.isDown();
            boolean release = !menu && RELEASE.isDown();
            int weapon = pressed(WEAPON, menu) ? 1 : 0;
            int mode = pressed(RELEASE_MODE, menu) ? 1 : 0;
            boolean flares = pressed(FLARES, menu);
            AircraftWeaponNetwork.CHANNEL
               .sendToServer(new AircraftWeaponNetwork.Input(e.getId(), sequence++, fire, release, weapon, mode, 0, false, flares, 0.0F, 0.0F));
            sentFire = fire;
            sentRelease = release;
         }
      }
   }

   static enum Context implements IKeyConflictContext {
      COMMANDER;

      public boolean isActive() {
         return Minecraft.getInstance().screen == null && Mi8WeaponsClient.commanded() != null;
      }

      public boolean conflicts(IKeyConflictContext other) {
         return this == other;
      }
   }

   @EventBusSubscriber(
      modid = "ivf",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class Setup {
      @SubscribeEvent
      public static void keys(RegisterKeyMappingsEvent event) {
         Mi8WeaponsClient.KEYS.forEach(event::register);
      }

      @SubscribeEvent
      public static void overlay(RegisterGuiOverlaysEvent event) {
         event.registerAboveAll("mi8_weapons", (gui, graphics, partial, width, height) -> {
            Mi8Entity e = Mi8WeaponsClient.commanded();
            Minecraft mc = Minecraft.getInstance();
            if (e != null && !mc.options.hideGui && !FlightCoach.drawnElsewhere) {
               Component line = Mi8WeaponsClient.line(e);
               if (line != null) {
                  int w = mc.font.width(line);
                  int x = (width - w) / 2;
                  int y = height - 58;
                  graphics.fill(x - 3, y - 2, x + w + 3, y + 10, 1879048192);
                  graphics.drawString(mc.font, line, x, y, 15263976, false);
               }
            }
         });
      }

      @SubscribeEvent
      public static void setup(FMLClientSetupEvent event) {
         event.enqueueWork(() -> {
            CockpitKeyGuard.register(Mi8Entity.class, new CockpitKeyGuard.Exceptions() {
               @Override
               public Set<String> categories() {
                  return Set.of("key.categories.ivf_mi8");
               }
            });
            MinecraftForge.EVENT_BUS.addListener(Mi8WeaponsClient::tick);
         });
      }
   }
}
