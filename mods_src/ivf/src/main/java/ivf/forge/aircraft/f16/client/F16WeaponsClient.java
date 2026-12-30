package ivf.forge.aircraft.f16.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import ivf.aircraft.f16.F16Stores;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreType;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.frame.client.FlightCoach;
import ivf.forge.aircraft.loadout.StoreItem;
import ivf.forge.aircraft.weapons.AircraftWeaponNetwork;
import ivf.forge.aircraft.weapons.client.AircraftWeaponsClient;
import ivf.forge.client.SeatKeyMapping;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT},
   bus = Bus.MOD
)
public final class F16WeaponsClient {
   private static final String CATEGORY = "key.categories.ivf_f16";
   static final KeyMapping GUN = key("gun", Type.MOUSE, 0);
   static final KeyMapping RELEASE = key("release", Type.KEYSYM, 32);
   static final KeyMapping LOCK = key("lock", Type.MOUSE, 2);
   static final KeyMapping WEAPON = key("weapon", Type.KEYSYM, 82);
   static final KeyMapping RELEASE_MODE = key("release_mode", Type.KEYSYM, 39);
   static final KeyMapping FLARES = key("flares", Type.KEYSYM, 81);
   static final KeyMapping[] PICK = new KeyMapping[]{pick("gun", 1), pick("aim9", 2), pick("aim120", 3), pick("mk82", 4), pick("gbu12", 5), pick("tank", 6)};
   private static final List<List<StoreType>> PICKED = List.of(
      List.of(),
      List.of(F16Stores.AIM9M),
      List.of(F16Stores.AIM120C),
      List.of(F16Stores.MK82),
      List.of(F16Stores.GBU12),
      List.of(F16Stores.TANK370, F16Stores.TANK300)
   );
   private static final List<KeyMapping> KEYS;
   private static final Map<KeyMapping, Boolean> WAS_DOWN = new HashMap<>();
   static volatile boolean scriptedGun;
   static volatile boolean scriptedRelease;
   static volatile int scriptedSelect;
   static volatile int scriptedLock;
   static volatile int scriptedFlares;
   static volatile int scriptedMode;
   private static long sequence;
   private static F16Entity last;
   private static int tone;
   private static StoreType asked;
   private static int askedFor;

   private F16WeaponsClient() {
   }

   private static KeyMapping key(String name, Type type, int code) {
      return new SeatKeyMapping("key.ivf_f16." + name, F16Client.Context.PILOT, type, code, "key.categories.ivf_f16");
   }

   private static KeyMapping pick(String name, int digit) {
      return key("pick_" + name, Type.KEYSYM, 48 + digit);
   }

   @SubscribeEvent
   public static void keys(RegisterKeyMappingsEvent event) {
      KEYS.forEach(event::register);
   }

   @SubscribeEvent
   public static void setup(FMLClientSetupEvent event) {
      event.enqueueWork(() -> {
         MinecraftForge.EVENT_BUS.addListener(F16WeaponsClient::tick);
         F16Collimator.weapons = F16WeaponsHud.LAYER;
         F16Entity.openLoadout = e -> Minecraft.getInstance().setScreen(new F16LoadoutScreen(e));
      });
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

   private static StoreType chosen(F16Entity e) {
      if (askedFor > 0) {
         return asked;
      } else {
         AircraftWeaponNetwork.Status s = AircraftWeaponsClient.status(e.getId());
         return s == null ? null : F16Stores.byId(s.selected());
      }
   }

   private static int steps(F16Entity e, StoreType to) {
      List<StoreType> kinds = e.loadout().selectable();
      int gun = kinds.size();
      int from = kinds.indexOf(chosen(e));
      int at = to == null ? gun : kinds.indexOf(to);
      if (at < 0) {
         return 0;
      } else {
         asked = to;
         askedFor = 10;
         return Math.floorMod(at - (from < 0 ? gun : from), gun + 1);
      }
   }

   private static int next(F16Entity e) {
      ArrayList<StoreType> kinds = new ArrayList<>(e.loadout().selectable());
      kinds.removeIf(t -> t.kind() == StoreType.Kind.DROP_TANK);
      int i = kinds.indexOf(chosen(e)) + 1;
      return steps(e, i < kinds.size() ? kinds.get(i) : null);
   }

   private static int pick(Minecraft mc, F16Entity e, int i) {
      if (i == 0) {
         return steps(e, null);
      } else {
         List<StoreType> kinds = e.loadout().selectable();
         StoreType now = chosen(e);
         StoreType to = null;

         for (StoreType t : PICKED.get(i)) {
            if (kinds.contains(t) && (to == null || to == now)) {
               to = t;
            }
         }

         if (to != null) {
            return steps(e, to);
         } else {
            mc.player.displayClientMessage(Component.translatable("message.ivf_f16.not_hung", new Object[]{Component.translatable(StoreItem.key(PICKED.get(i).get(0)))}), true);
            return 0;
         }
      }
   }

   static Object[][] rows(F16Entity e, int gunRounds, StoreType now) {
      ArrayList<Object[]> out = new ArrayList<>();
      out.add(new Object[]{"M61A1", gunRounds, now == null, FlightCoach.key(PICK[0]).getString()});

      for (int i = 1; i < PICK.length; i++) {
         for (StoreType t : PICKED.get(i)) {
            boolean hung = false;

            for (Loadout.Slot s : e.loadout().slots()) {
               if (!s.empty() && s.type() == t) {
                  hung = true;
                  break;
               }
            }

            if (hung) {
               out.add(new Object[]{F16Stores.label(t), e.loadout().count(t), t == now, FlightCoach.key(PICK[i]).getString()});
            }
         }
      }

      return out.toArray(new Object[0][]);
   }

   private static int take(int n) {
      return Math.max(0, Math.min(8, n));
   }

   static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         F16Entity e = F16Client.piloted();
         if (e != last) {
            last = e;
            WAS_DOWN.clear();
            tone = 0;
            askedFor = 0;
         }

         if (e != null && !mc.isPaused()) {
            boolean menu = mc.screen != null;
            boolean gun = scriptedGun || !menu && GUN.isDown();
            boolean release = scriptedRelease || !menu && RELEASE.isDown();
            if (askedFor > 0) {
               askedFor--;
               AircraftWeaponNetwork.Status word = AircraftWeaponsClient.status(e.getId());
               if (word != null && F16Stores.byId(word.selected()) == asked) {
                  askedFor = 0;
               }
            }

            int select = pressed(WEAPON, menu) ? next(e) : 0;

            for (int i = 0; i < PICK.length; i++) {
               if (pressed(PICK[i], menu)) {
                  select += pick(mc, e, i);
               }
            }

            select = Math.floorMod(select, e.loadout().selectable().size() + 1) + take(scriptedSelect);
            int mode = (pressed(RELEASE_MODE, menu) ? 1 : 0) + take(scriptedMode);
            boolean lock = pressed(LOCK, menu) || scriptedLock > 0;
            boolean flares = pressed(FLARES, menu) || scriptedFlares > 0;
            scriptedSelect = 0;
            scriptedMode = 0;
            if (scriptedLock > 0) {
               scriptedLock--;
            }

            if (scriptedFlares > 0) {
               scriptedFlares--;
            }

            boolean first = mc.options.getCameraType().isFirstPerson() && !F16Client.mouseStick && !F16Client.arcadeOn();
            AircraftWeaponNetwork.CHANNEL
               .sendToServer(
                  new AircraftWeaponNetwork.Input(
                     e.getId(),
                     sequence++,
                     gun,
                     release,
                     Math.min(8, select),
                     Math.min(8, mode),
                     0,
                     lock,
                     flares,
                     first ? F16Client.lookYaw : 0.0F,
                     first ? F16Client.lookPitch : 0.0F
                  )
               );
            lockTone(mc, e);
         } else {
            if (e == null) {
               for (KeyMapping k : KEYS) {
                  while (k.consumeClick()) {
                  }
               }
            }
         }
      }
   }

   private static void lockTone(Minecraft mc, F16Entity e) {
      if (mc.screen != null) {
         tone = 0;
      } else {
         AircraftWeaponNetwork.Status s = AircraftWeaponsClient.status(e.getId());
         if (s != null) {
            boolean air = s.lockKind() == 3;
            boolean searching = !air && F16Stores.AIM9M.id().equals(s.selected());
            if (!air && !searching) {
               tone = 0;
            } else if (tone++ % (air ? 3 : 12) == 0) {
               mc.getSoundManager().play(SimpleSoundInstance.forUI((SoundEvent)SoundEvents.NOTE_BLOCK_BIT.value(), air ? 2.0F : 0.7F, air ? 0.35F : 0.2F));
            }
         }
      }
   }

   static {
      ArrayList<KeyMapping> all = new ArrayList<>(List.of(GUN, RELEASE, LOCK, WEAPON, RELEASE_MODE, FLARES));
      all.addAll(List.of(PICK));
      KEYS = List.copyOf(all);
   }
}
