package ivf.forge.aircraft.frame.client;

import com.mojang.blaze3d.platform.InputConstants;
import ivf.aircraft.frame.CockpitKeys;
import ivf.forge.IvfClientConfig;
import ivf.forge.aircraft.frame.AircraftEntity;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.client.event.InputEvent.MouseButton.Pre;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class CockpitKeyGuard {
   private static volatile CockpitKeyGuard.Hook[] hooks = new CockpitKeyGuard.Hook[0];
   private static CockpitKeyGuard.Table table;
   private static boolean holding;

   private CockpitKeyGuard() {
   }

   public static void register(Class<? extends AircraftEntity> type, CockpitKeyGuard.Exceptions exceptions) {
      register(type::isInstance, exceptions);
   }

   public static void register(Predicate<AircraftEntity> applies, CockpitKeyGuard.Exceptions exceptions) {
      synchronized (CockpitKeyGuard.class) {
         CockpitKeyGuard.Hook[] next = Arrays.copyOf(hooks, hooks.length + 1);
         next[hooks.length] = new CockpitKeyGuard.Hook(applies, exceptions);
         hooks = next;
      }
   }

   public static AircraftEntity seated() {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      return player != null && mc.screen == null && player.isAlive() && player.getVehicle() instanceof AircraftEntity a && !a.isRemoved() && enabled()
         ? a
         : null;
   }

   private static boolean enabled() {
      try {
         return (Boolean)IvfClientConfig.COCKPIT_KEY_GUARD.get();
      } catch (IllegalStateException var1) {
         return true;
      }
   }

   private static List<? extends String> owners() {
      try {
         return (List<? extends String>)IvfClientConfig.COCKPIT_KEYS_ALLOW.get();
      } catch (IllegalStateException var1) {
         return List.of();
      }
   }

   private static CockpitKeyGuard.Table table(Minecraft mc, AircraftEntity a) {
      KeyMapping[] mappings = mc.options.keyMappings;
      List<? extends String> allow = owners();
      CockpitKeyGuard.Table t = table;
      if (t == null || !t.valid(mappings, a.getClass(), allow, hooks)) {
         table = t = new CockpitKeyGuard.Table(mappings, a, allow, hooks);
      }

      return t;
   }

   public static boolean swallowsKey(int key, int scanCode, int action) {
      if (action == 0) {
         return false;
      } else {
         AircraftEntity a = seated();
         if (a == null) {
            return false;
         } else {
            Minecraft mc = Minecraft.getInstance();
            if (InputConstants.isKeyDown(mc.getWindow().getWindow(), 292)) {
               return false;
            } else {
               CockpitKeyGuard.Table t = table(mc, a);
               boolean held = false;

               for (int i = 0; i < t.all.length; i++) {
                  KeyMapping m = t.all[i];
                  if (m.matches(key, scanCode)) {
                     if (!t.allowed[i]) {
                        held = true;
                     } else if (m.getKeyConflictContext().isActive()) {
                        return false;
                     }
                  }
               }

               return held;
            }
         }
      }
   }

   public static boolean swallowsButton(int button, int action) {
      if (action == 0) {
         return false;
      } else {
         AircraftEntity a = seated();
         if (a == null) {
            return false;
         } else {
            CockpitKeyGuard.Table t = table(Minecraft.getInstance(), a);
            boolean held = false;

            for (int i = 0; i < t.all.length; i++) {
               KeyMapping m = t.all[i];
               if (m.matchesMouse(button)) {
                  if (!t.allowed[i]) {
                     held = true;
                  } else if (m.getKeyConflictContext().isActive()) {
                     return false;
                  }
               }
            }

            return held;
         }
      }
   }

   private static boolean usesWheel(AircraftEntity a) {
      if (!Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
         return true;
      } else {
         for (CockpitKeyGuard.Hook h : hooks) {
            if (h.applies.test(a) && h.exceptions.usesWheel(a)) {
               return true;
            }
         }

         return false;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.START) {
         Minecraft mc = Minecraft.getInstance();
         AircraftEntity a = seated();
         if (a == null) {
            if (holding) {
               holding = false;
               if (mc.screen == null) {
                  KeyMapping.setAll();
               }
            }
         } else {
            holding = true;

            for (KeyMapping m : table(mc, a).held) {
               while (m.consumeClick()) {
               }

               if (m.isDown()) {
                  m.setDown(false);
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void mouse(Pre event) {
      if (swallowsButton(event.getButton(), event.getAction())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void wheel(MouseScrollingEvent event) {
      AircraftEntity a = seated();
      if (a != null && event.getScrollDelta() != 0.0 && !usesWheel(a)) {
         event.setCanceled(true);
      }
   }

   public interface Exceptions {
      default Set<String> categories() {
         return Set.of();
      }

      default boolean allows(KeyMapping key) {
         return false;
      }

      default boolean usesWheel(AircraftEntity aircraft) {
         return false;
      }
   }

   private record Hook(Predicate<AircraftEntity> applies, CockpitKeyGuard.Exceptions exceptions) {
   }

   private static final class Table {
      final Object source;
      final int length;
      final Class<?> type;
      final List<? extends String> allow;
      final CockpitKeyGuard.Hook[] hooks;
      final KeyMapping[] all;
      final KeyMapping[] held;
      final boolean[] allowed;

      Table(KeyMapping[] mappings, AircraftEntity aircraft, List<? extends String> allow, CockpitKeyGuard.Hook[] hooks) {
         this.source = mappings;
         this.length = mappings.length;
         this.type = aircraft.getClass();
         this.allow = allow;
         this.hooks = hooks;
         this.all = (KeyMapping[])mappings.clone();
         this.allowed = new boolean[this.all.length];
         HashSet<String> own = new HashSet<>();
         ArrayList<CockpitKeyGuard.Hook> mine = new ArrayList<>();

         for (CockpitKeyGuard.Hook h : hooks) {
            if (h.applies.test(aircraft)) {
               mine.add(h);
               own.addAll(h.exceptions.categories());
            }
         }

         int n = 0;

         for (int i = 0; i < this.all.length; i++) {
            KeyMapping k = this.all[i];
            boolean ok = CockpitKeys.allowed(k.getName(), k.getCategory(), own, allow);

            for (CockpitKeyGuard.Hook hx : mine) {
               if (!ok && hx.exceptions.allows(k)) {
                  ok = true;
               }
            }

            this.allowed[i] = ok;
            if (!ok) {
               n++;
            }
         }

         this.held = new KeyMapping[n];
         n = 0;

         for (int i = 0; i < this.all.length; i++) {
            if (!this.allowed[i]) {
               this.held[n++] = this.all[i];
            }
         }
      }

      boolean valid(KeyMapping[] mappings, Class<?> type, List<? extends String> allow, CockpitKeyGuard.Hook[] hooks) {
         return this.source == mappings && this.length == mappings.length && this.type == type && this.allow == allow && this.hooks == hooks;
      }
   }
}
