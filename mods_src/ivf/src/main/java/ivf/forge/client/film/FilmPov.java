package ivf.forge.client.film;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.authlib.minecraft.MinecraftProfileTexture.Type;
import ivf.physics.math.Vec3;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.registries.ForgeRegistries;

final class FilmPov {
   private static List<FilmPov.Key> keys = List.of();
   private static JsonObject def;
   private static volatile boolean on;
   private static double carryPitch;
   private static double carryYaw;
   private static double setPitch;
   private static double setYaw;
   private static double lastTime;
   private static double lastShot;
   private static boolean first;
   private static final List<Double> kickAt = new CopyOnWriteArrayList<>();
   private static int shots;
   private static boolean dressed;
   private static Method operator;
   private static Method aimM;
   private static Method shootM;
   private static Method reloadM;
   private static Method isAimM;
   private static boolean tried;
   private static boolean opened;
   private static Field blocked;
   private static Field mouse;
   private static Object holdToAim;
   private static boolean inputTried;

   private FilmPov() {
   }

   static boolean on() {
      return on;
   }

   private static double num(JsonObject o, String k, double f) {
      return o.has(k) ? o.get(k).getAsDouble() : f;
   }

   static void setup(ServerLevel level, ServerPlayer p, JsonObject pov, BiFunction<JsonElement, Boolean, Vec3> point, double heading, Consumer<String> note) {
      ArrayList<FilmPov.Key> list = new ArrayList<>();

      for (JsonElement e : pov.getAsJsonArray("keys")) {
         JsonObject d = e.getAsJsonObject();
         FilmPov.Key k = new FilmPov.Key();
         FilmPov.Key was = list.isEmpty() ? null : list.get(list.size() - 1);
         k.at = num(d, "at", 0.0);
         k.over = num(d, "over", 0.45);
         k.loose = num(d, "loose", was == null ? 0.5 : was.loose);
         k.fire = num(d, "fire", 0.0);
         k.every = num(d, "every", 0.1);
         k.ads = d.has("ads") ? d.get("ads").getAsBoolean() : was != null && was.ads;
         k.walk = d.has("walk") ? d.get("walk").getAsString() : "";
         k.reload = d.has("reload");
         if (d.has("look")) {
            if (d.get("look").isJsonArray()) {
               k.point = point.apply(d.get("look"), d.has("absolute"));
            } else {
               k.actor = d.get("look").getAsString();
            }
         } else if (was != null) {
            k.point = was.point;
            k.actor = was.actor;
         }

         list.add(k);
      }

      JsonArray at = pov.getAsJsonArray("at");
      JsonArray flat = new JsonArray();
      flat.add(at.get(0));
      flat.add(num(pov, "up", 0.0));
      flat.add(at.get(1));
      Vec3 here = point.apply(flat, false);
      p.setGameMode(GameType.CREATIVE);
      p.getAbilities().flying = false;
      p.onUpdateAbilities();
      p.getInventory().clearContent();
      Item item = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation("tacz:modern_kinetic_gun"));
      if (item != null && item != Items.AIR) {
         ItemStack stack = new ItemStack(item);
         CompoundTag tag = stack.getOrCreateTag();
         tag.putString("GunId", pov.has("gun") ? pov.get("gun").getAsString() : "tacz:ak74m");
         tag.putString("GunFireMode", pov.has("mode") ? pov.get("mode").getAsString() : "AUTO");
         tag.putInt("GunCurrentAmmoCount", (int)num(pov, "ammo", 30.0));
         tag.putBoolean("HasBulletInBarrel", true);
         if (pov.has("parts")) {
            for (Entry<String, JsonElement> part : pov.getAsJsonObject("parts").entrySet()) {
               CompoundTag piece = new CompoundTag();
               piece.putString("id", "tacz:attachment");
               piece.putByte("Count", (byte)1);
               CompoundTag inner = new CompoundTag();
               inner.putString("AttachmentId", part.getValue().getAsString());
               piece.put("tag", inner);
               tag.put("Attachment" + part.getKey(), piece);
            }
         }

         p.getInventory().setItem(0, stack);
         p.getInventory().selected = 0;
         p.connection.send(new ClientboundSetCarriedItemPacket(0));
      } else {
         note.accept("pov: no TaCZ gun item");
      }

      p.teleportTo(level, here.x(), here.y() + 0.05, here.z(), (float)heading, 0.0F);
      p.inventoryMenu.broadcastChanges();
      keys = list;
      def = pov;
      note.accept("pov at " + Math.round(here.x()) + " " + Math.round(here.y()) + " " + Math.round(here.z()) + ", " + list.size() + " keys");
   }

   static void begin(Minecraft mc, JsonObject pov) {
      on = true;
      dressed = false;
      kickAt.clear();
      carryYaw = 0.0;
      carryPitch = 0.0;
      first = true;
      lastShot = -10.0;
      shots = 0;
      lastTime = 0.0;
      mc.options.fov().set((int)num(pov, "fov", 85.0));
      mc.options.bobView().set(true);
   }

   private static void openGates(Consumer<String> note) {
      if (!opened) {
         opened = true;

         for (String name : List.of("GunShootEvent", "GunFireEvent", "GunReloadEvent")) {
            try {
               listen((Class)Class.forName("com.tacz.guns.api.event.common." + name));
            } catch (RuntimeException | ReflectiveOperationException var6) {
               note.accept("pov gate " + name + ": " + var6);
            }
         }

         try {
            blocked = Class.forName("com.flpv.client.FLPVLicenceClient").getDeclaredField("weaponBlocked");
            blocked.setAccessible(true);
         } catch (ReflectiveOperationException var5) {
            blocked = null;
         }
      }

      if (blocked != null) {
         try {
            blocked.setBoolean(null, false);
         } catch (IllegalAccessException var4) {
         }
      }
   }

   private static void grabbed(Minecraft mc, Consumer<String> note) throws ReflectiveOperationException {
      if (!inputTried) {
         inputTried = true;

         for (Field f : mc.mouseHandler.getClass().getDeclaredFields()) {
            if (f.getType() == boolean.class) {
               mouse = f;
            }
         }

         if (mouse != null) {
            mouse.setAccessible(true);
            mouse.setBoolean(mc.mouseHandler, true);
            if (!mc.mouseHandler.isMouseGrabbed()) {
               note.accept("pov: " + mouse.getName() + " is not the grabbed flag");
            }
         }

         try {
            holdToAim = Class.forName("com.tacz.guns.config.client.KeyConfig").getField("HOLD_TO_AIM").get(null);
         } catch (ReflectiveOperationException var6) {
            note.accept("pov: " + var6);
         }

         if (holdToAim instanceof BooleanValue v && (Boolean)v.get()) {
            v.set(false);
            note.accept("pov: aim is a toggle");
         }
      }

      if (mouse != null) {
         mouse.setBoolean(mc.mouseHandler, true);
      }
   }

   private static <T extends Event> void listen(Class<T> type) {
      MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, type, e -> {
         if (on && e.isCancelable() && e.isCanceled()) {
            e.setCanceled(false);
         }
      });
   }

   private static void dress(Minecraft mc, JsonObject pov, Consumer<String> note) {
      ResourceLocation skin = new ResourceLocation(pov.has("skin") ? pov.get("skin").getAsString() : "flpv:textures/entity/pendos_1.png");
      PlayerInfo info = mc.getConnection() != null && mc.player != null ? mc.getConnection().getPlayerInfo(mc.player.getUUID()) : null;
      if (info != null && !mc.getResourceManager().getResource(skin).isEmpty()) {
         info.getSkinLocation();

         for (Field f : info.getClass().getDeclaredFields()) {
            if (f.getType() == Map.class) {
               try {
                  f.setAccessible(true);
                  Map<Type, ResourceLocation> map = (Map<Type, ResourceLocation>)f.get(info);
                  map.put(Type.SKIN, skin);
               } catch (RuntimeException | ReflectiveOperationException var11) {
                  note.accept("pov skin: " + var11);
               }
            }
         }

         for (Field fx : info.getClass().getDeclaredFields()) {
            if (fx.getType() == String.class) {
               try {
                  fx.setAccessible(true);
                  fx.set(info, "default");
               } catch (ReflectiveOperationException var10) {
                  note.accept("pov arms: " + var10);
               }
            }
         }
      } else {
         note.accept("pov skin not set: " + skin);
      }
   }

   static void end(Minecraft mc) {
      if (on) {
         on = false;
         walk(mc, "");
         mc.options.bobView().set(false);
         mc.options.fov().set(70);
         keys = List.of();
      }
   }

   static int shots() {
      return shots;
   }

   private static FilmPov.Key key(double time) {
      FilmPov.Key k = null;

      for (FilmPov.Key q : keys) {
         if (k == null || q.at <= time) {
            k = q;
         }
      }

      return k;
   }

   private static double[] angles(LocalPlayer p, FilmPov.Key k, float partial) {
      Vec3 to = k.point;
      if (to == null && k.actor != null) {
         to = FilmDirector.where(k.actor, partial);
      }

      if (to == null) {
         return new double[]{p.getYRot(), 0.0};
      } else {
         net.minecraft.world.phys.Vec3 eye = p.getEyePosition(partial);
         double dx = to.x() - eye.x;
         double dy = to.y() - eye.y;
         double dz = to.z() - eye.z;
         return new double[]{Math.toDegrees(Math.atan2(-dx, dz)), -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)))};
      }
   }

   static void frame(Minecraft mc, double time, float partial) {
      LocalPlayer p = mc.player;
      if (on && p != null && !keys.isEmpty()) {
         FilmPov.Key k = key(time);
         int i = keys.indexOf(k);
         FilmPov.Key was = i > 0 ? keys.get(i - 1) : k;
         double q = Mth.clamp((time - k.at) / Math.max(0.05, k.over), 0.0, 1.0);
         q = q * q * (3.0 - 2.0 * q);
         double[] a = angles(p, was, partial);
         double[] b = angles(p, k, partial);
         double yaw = a[0] + Mth.wrapDegrees(b[0] - a[0]) * q;
         double pitch = a[1] + (b[1] - a[1]) * q;
         double loose = was.loose + (k.loose - was.loose) * q;
         double seed = num(def, "seed", 0.0);
         yaw += loose * (0.6 * Math.sin(1.3 * time + seed) + 0.3 * Math.sin(2.9 * time + 2.0 * seed) + 0.1 * Math.sin(7.1 * time));
         pitch += loose * 0.7 * (0.6 * Math.sin(1.7 * time + 1.0 + seed) + 0.3 * Math.sin(3.7 * time + seed) + 0.1 * Math.sin(8.3 * time));
         double dt = Mth.clamp(time - lastTime, 0.0, 0.1);
         lastTime = time;
         if (!first) {
            double lift = p.getXRot() - setPitch;
            double side = Mth.wrapDegrees(p.getYRot() - setYaw);
            if (Math.abs(lift) < 25.0) {
               carryPitch += lift;
            }

            if (Math.abs(side) < 25.0) {
               carryYaw += side;
            }

            double keep = Math.exp(-dt / num(def, "ease", 0.26));
            carryPitch *= keep;
            carryYaw *= keep;
         }

         double kick = num(def, "kick", 0.75);
         double up = 0.0;
         double aside = 0.0;

         for (double at : kickAt) {
            double age = time - at;
            if (!(age < 0.0) && !(age > 0.9)) {
               double rise = Math.min(1.0, age / 0.022);
               double q2 = Math.exp(-age / 0.11);
               up += kick * rise * q2;
               aside += kick * 0.55 * rise * q2 * Math.sin(at * 91.7);
            }
         }

         first = false;
         setYaw = yaw + carryYaw + aside;
         setPitch = Mth.clamp(pitch + carryPitch - up, -89.0, 89.0);
         p.setYRot((float)setYaw);
         p.yRotO = (float)setYaw;
         p.setXRot((float)setPitch);
         p.xRotO = (float)setPitch;
         p.yHeadRot = p.yHeadRotO = (float)setYaw;
         setYaw = p.getYRot();
         setPitch = p.getXRot();
      }
   }

   static void tick(Minecraft mc, double time, Consumer<String> note) {
      LocalPlayer p = mc.player;
      if (on && p != null && !keys.isEmpty()) {
         FilmPov.Key k = key(time);
         walk(mc, k.walk);
         openGates(note);
         if (!dressed) {
            dressed = true;
            dress(mc, def, note);
         }

         try {
            if (!tried) {
               tried = true;
               Class<?> op = Class.forName("com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator");
               operator = op.getMethod("fromLocalPlayer", LocalPlayer.class);
               aimM = op.getMethod("aim", boolean.class);
               shootM = op.getMethod("shoot");
               reloadM = op.getMethod("reload");
               isAimM = op.getMethod("isAim");
            }

            if (operator == null) {
               return;
            }

            Object gun = operator.invoke(null, p);
            mc.setWindowActive(true);
            grabbed(mc, note);
            if ((Boolean)isAimM.invoke(gun) != k.ads) {
               aimM.invoke(gun, k.ads);
            }

            if (k.reload && !k.reloaded) {
               k.reloaded = true;
               reloadM.invoke(gun);
            }

            if (k.fire > 0.0 && time >= k.at && time < k.at + k.fire && time - lastShot >= k.every - 0.001) {
               lastShot = time;
               String result = String.valueOf(shootM.invoke(gun));
               if (result.equals("SUCCESS")) {
                  shots++;
                  kickAt.add(time);
                  FilmDirector.povShot(p.getEyePosition(), p.getViewVector(1.0F));
               } else {
                  note.accept(String.format(Locale.ROOT, "pov: shot at %.2f: %s", time, result));
               }
            }
         } catch (ReflectiveOperationException var8) {
            note.accept("pov gun: " + var8 + " " + var8.getCause());
            operator = null;
         }
      }
   }

   private static void walk(Minecraft mc, String w) {
      Options o = mc.options;
      o.keyUp.setDown(w.contains("w"));
      o.keyDown.setDown(w.contains("s"));
      o.keyLeft.setDown(w.contains("a"));
      o.keyRight.setDown(w.contains("d"));
      o.keySprint.setDown(w.contains("+"));
      o.keyShift.setDown(w.contains("c"));
   }

   private static final class Key {
      double at;
      double over;
      double loose;
      double fire;
      double every;
      Vec3 point;
      String actor;
      boolean ads;
      boolean reload;
      boolean reloaded;
      String walk;
   }
}
