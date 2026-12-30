package com.flpv.client.hud;

import com.flpv.FLPV;
import com.flpv.client.gui.menu.FLPVControlsScreen;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import mcinterface1201.WrapperEntity;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.entities.instances.PartSeat;
import minecrafttransportsimulator.jsondefs.JSONVehicle;
import minecrafttransportsimulator.systems.ControlSystem.ControlsKeyboard;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVVehicleHintsHud {
   private static final Path FILE = Path.of("config", "flpv", "vehicle_hints.txt");
   private static final int TOTAL = 180;
   private static final int CHIP = 90;
   private static final int STABLE = 4;
   private static final int HELD = 3;
   private static final String UP = "↑";
   private static final String DOWN = "↓";
   private static final String LEFT = "←";
   private static final String RIGHT = "→";
   private static final String IVF_CAR_DRIVER = "ivf_car:driver";
   private static final String IVF_CAR_GUNNER = "ivf_car:gunner";
   private static final String IVF_CAR_PASSENGER = "ivf_car:passenger";
   private static final String IVF_BIKE_DRIVER = "ivf_bike:driver";
   private static final String IVF_BIKE_PASSENGER = "ivf_bike:passenger";
   private static final String IVF_TRACKED_DRIVER = "ivf_tracked:driver";
   private static final String IVF_TRACKED_GUNNER = "ivf_tracked:gunner";
   private static final String IVF_TRACKED_PASSENGER = "ivf_tracked:passenger";
   private static final String IVF_HELI_PILOT = "ivf_heli:pilot";
   private static final String IVF_HELI_ARCADE = "ivf_heli:arcade";
   private static final String IVF_HELI_AH1Z_GUNNER = "ivf_heli_ah1z:gunner";
   private static final String IVF_HELI_MI8_GUNNER = "ivf_heli_mi8:gunner";
   private static final String IVF_HELI_PASSENGER = "ivf_heli:passenger";
   private static final String IVF_PLANE_PILOT = "ivf_plane:pilot";
   private static final String IVF_PLANE_F16 = "ivf_plane:f16";
   private static final String IVF_GUN = "ivf_gun:gunner";
   private static final String MTS_CAR_DRIVER = "mts_car:driver";
   private static final String MTS_CAR_GUNNER = "mts_car:gunner";
   private static final String MTS_CAR_PASSENGER = "mts_car:passenger";
   private static final String MTS_AIR_PILOT = "mts_air:pilot";
   private static final String MTS_AIR_GUNNER = "mts_air:gunner";
   private static final String MTS_AIR_PASSENGER = "mts_air:passenger";
   private static FLPVVehicleHintsHud.Card card = new FLPVVehicleHintsHud.Card();
   private static FLPVVehicleHintsHud.Card previewCard;
   private static int ticksLeft;
   private static int chipLeft;
   private static int heldTicks;
   private static float cardUp;
   private static float cardUpO;
   private static float chipUp;
   private static float chipUpO;
   private static float allUp;
   private static float allUpO;
   static int heldX;
   static int heldFoot;
   private static int weaponList;
   private static Class<?> weapons;
   private static String role = "";
   private static String pending = "";
   private static int pendingTicks;
   private static boolean loaded;
   private static boolean enabled = true;
   private static final Set<String> SEEN = new LinkedHashSet<>();
   private static Map<String, KeyMapping> byName;
   private static int byNameSize = -1;
   private static final Map<String, Method> METHODS = new HashMap<>();
   private static final Class<?>[] ENTITY = new Class[]{Entity.class};
   private static final int ROW = 14;
   private static final int PAD = 9;

   private static int weaponList(Minecraft var0) {
      Entity var1 = var0.player.getVehicle();
      if (var1 != null && var1.getClass().getName().startsWith("ivf.")) {
         if (weapons == null) {
            try {
               weapons = Class.forName("ivf.forge.client.WeaponClient");
            } catch (LinkageError | ClassNotFoundException var4) {
               weapons = Void.class;
            }
         }

         return invoke(null, weapons, "listPixels", new Class[0]) instanceof Integer var2 && var2 > 0 ? Mth.positiveCeilDiv(var2, BattleHud.unit()) : 0;
      } else {
         return 0;
      }
   }

   private FLPVVehicleHintsHud() {
   }

   private static void load() {
      if (!loaded) {
         loaded = true;

         try {
            if (!Files.exists(FILE)) {
               return;
            }

            for (String var1 : Files.readAllLines(FILE)) {
               String var2 = var1.trim();
               if (!var2.isEmpty()) {
                  if (var2.startsWith("enabled=")) {
                     enabled = !var2.equals("enabled=false");
                  } else {
                     SEEN.add(var2);
                  }
               }
            }
         } catch (Exception var3) {
            FLPV.LOGGER.warn("Vehicle hints: cannot read {}: {}", FILE, var3.toString());
         }
      }
   }

   private static void save() {
      try {
         Files.createDirectories(FILE.getParent());
         StringBuilder var0 = new StringBuilder("enabled=").append(enabled).append('\n');

         for (String var2 : SEEN) {
            var0.append(var2).append('\n');
         }

         Files.writeString(FILE, var0.toString());
      } catch (Exception var3) {
         FLPV.LOGGER.warn("Vehicle hints: cannot write {}: {}", FILE, var3.toString());
      }
   }

   public static boolean enabled() {
      load();
      return enabled;
   }

   public static void toggle() {
      load();
      enabled = !enabled;
      if (!enabled) {
         chipLeft = 0;
         ticksLeft = 0;
      }

      save();
   }

   public static void resetSeen() {
      load();
      SEEN.clear();
      enabled = true;
      role = "";
      pending = "";
      save();
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();
         cardUpO = cardUp;
         chipUpO = chipUp;
         allUpO = allUp;
         if (var1.player == null || var1.level == null) {
            pending = "";
            role = "";
            heldTicks = 0;
            chipLeft = 0;
            ticksLeft = 0;
            allUpO = 0.0F;
            allUp = 0.0F;
            chipUpO = 0.0F;
            chipUp = 0.0F;
            cardUpO = 0.0F;
            cardUp = 0.0F;
         } else if (!var1.isPaused()) {
            load();
            heldTicks = !role.isEmpty() && holdDown(var1) ? heldTicks + 1 : 0;
            boolean var2 = heldTicks >= 3;
            if (var2 && ticksLeft > 0) {
               ticksLeft = 0;
               chipLeft = 0;
            }

            if (ticksLeft > 0 && --ticksLeft == 0) {
               chipLeft = 90;
            } else if (chipLeft > 0) {
               chipLeft--;
            }

            allUp = toward(allUp, var2, 0.25F);
            cardUp = toward(cardUp, ticksLeft > 0 && !var2, 0.2F);
            chipUp = toward(chipUp, chipLeft > 0 && !var2 && cardUp <= 0.0F, 0.2F);
            weaponList = weaponList(var1);
            if (var1.player.tickCount % 2 == 0) {
               String var3 = var1.player.isSpectator() ? "" : roleOf(var1.player, var1.player.getVehicle());
               if (!var3.equals(pending)) {
                  pending = var3;
                  pendingTicks = 0;
                  if (var3.isEmpty()) {
                     chipLeft = 0;
                     ticksLeft = 0;
                  }
               } else {
                  if (pendingTicks < 4) {
                     pendingTicks += 2;
                  }

                  if (pendingTicks >= 4 && !var3.equals(role)) {
                     role = var3;
                     chipLeft = 0;
                     ticksLeft = 0;
                     if (!var3.isEmpty()) {
                        card = build(var1, var3);
                        if (enabled) {
                           if (SEEN.contains(var3)) {
                              chipLeft = 90;
                           } else {
                              SEEN.add(var3);
                              save();
                              ticksLeft = 180;
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static float toward(float var0, boolean var1, float var2) {
      return var1 ? Math.min(1.0F, var0 + var2) : Math.max(0.0F, var0 - var2);
   }

   static String seat() {
      return role;
   }

   static boolean shown() {
      return ticksLeft > 0 || heldTicks >= 3;
   }

   private static boolean holdDown(Minecraft var0) {
      if (var0.screen == null && card.hold != null && card.id.equals(role)) {
         Key var1 = card.hold.getKey();
         return var1.getType() == Type.KEYSYM && var1.getValue() >= 0
            ? InputConstants.isKeyDown(var0.getWindow().getWindow(), var1.getValue()) || card.hold.isDown()
            : card.hold.isDown();
      } else {
         return false;
      }
   }

   private static Method method(Class<?> var0, String var1, Class<?>... var2) {
      String var3 = var0.getName() + "#" + var1;
      if (METHODS.containsKey(var3)) {
         return METHODS.get(var3);
      } else {
         Method var4 = null;

         try {
            var4 = var0.getMethod(var1, var2);
         } catch (Throwable var6) {
         }

         METHODS.put(var3, var4);
         return var4;
      }
   }

   private static Object invoke(Object var0, Class<?> var1, String var2, Class<?>[] var3, Object... var4) {
      Method var5 = method(var1, var2, var3);
      if (var5 == null) {
         return null;
      } else {
         try {
            return var5.invoke(var0, var4);
         } catch (Throwable var7) {
            return null;
         }
      }
   }

   private static String roleOf(Player var0, Entity var1) {
      if (var1 == null) {
         return "";
      } else {
         String var2 = var1.getClass().getName();

         try {
            if (var2.startsWith("ivf.")) {
               return ivfRole(var0, var1, var2);
            } else {
               return var2.startsWith("mcinterface") && ModList.get().isLoaded("mts") ? FLPVVehicleHintsHud.Mts.role(var0) : "";
            }
         } catch (Throwable var4) {
            return "";
         }
      }
   }

   private static String ivfRole(Player var0, Entity var1, String var2) {
      Class var3 = var1.getClass();
      boolean var4 = var1.getControllingPassenger() == var0;
      if (var2.equals("ivf.forge.vehicle.HumveeEntity")) {
         if (invoke(var1, var3, "seat", ENTITY, var0) instanceof Integer var11 && var11 >= 0) {
            Object var15 = invoke(var1, var3, "variant", new Class[0]);
            boolean var17 = var15 != null && Boolean.TRUE.equals(invoke(var15, var15.getClass(), "bike", new Class[0]));
            if (var17) {
               return var4 ? "ivf_bike:driver" : "ivf_bike:passenger";
            } else if (var4) {
               return "ivf_car:driver";
            } else {
               return Boolean.TRUE.equals(invoke(var1, var3, "isGunner", ENTITY, var0)) ? "ivf_car:gunner" : "ivf_car:passenger";
            }
         } else {
            return "";
         }
      } else if (var2.equals("ivf.forge.vehicle.Bmp2Entity")) {
         if (!(invoke(var1, var3, "seat", ENTITY, var0) instanceof Integer var10 && var10 >= 0)) {
            return "";
         } else if (var10 == 0) {
            return "ivf_tracked:driver";
         } else {
            return invoke(var1, var3, "gunnerSeat", new Class[0]) instanceof Integer var13 && var13 == var10 ? "ivf_tracked:gunner" : "ivf_tracked:passenger";
         }
      } else if (!var2.startsWith("ivf.forge.aircraft.")) {
         return var2.startsWith("ivf.forge.launcher.") ? "ivf_gun:gunner" : "";
      } else {
         Class var5 = helicopters();
         boolean var6 = var5 != null && Boolean.TRUE.equals(invoke(null, var5, "isHelicopter", ENTITY, var1));
         int var8 = invoke(var1, var3, "crewStation", ENTITY, var0) instanceof Integer var9 ? var9 : -1;
         if (var6) {
            if (var5 != null && invoke(null, var5, "flownBy", ENTITY, var0) != null) {
               return ExamKeys.mi8Arcade() ? "ivf_heli:arcade" : "ivf_heli:pilot";
            } else if (var2.endsWith(".Ah1zEntity") && var8 >= 0) {
               return "ivf_heli_ah1z:gunner";
            } else {
               return var2.endsWith(".Mi8Entity") && active(Minecraft.getInstance(), "key.ivf_mi8.fire") ? "ivf_heli_mi8:gunner" : "ivf_heli:passenger";
            }
         } else {
            return !var4 && var8 < 0 ? "" : (var2.endsWith(".F16Entity") ? "ivf_plane:f16" : "ivf_plane:pilot");
         }
      }
   }

   private static Class<?> helicopters() {
      try {
         return Class.forName("ivf.forge.aircraft.helictl.Helicopters");
      } catch (Throwable var1) {
         return null;
      }
   }

   private static boolean active(Minecraft var0, String var1) {
      KeyMapping var2 = mapping(var0, var1);
      return var2 != null && var2.getKeyConflictContext().isActive();
   }

   private static String mts(String var0, String var1) {
      return !ModList.get().isLoaded("mts") ? var1 : FLPVVehicleHintsHud.Mts.key(var0, var1);
   }

   private static KeyMapping mapping(Minecraft var0, String var1) {
      KeyMapping[] var2 = var0.options.keyMappings;
      if (byName == null || byNameSize != var2.length) {
         byName = new HashMap<>();

         for (KeyMapping var6 : var2) {
            byName.put(var6.getName(), var6);
         }

         byNameSize = var2.length;
      }

      return byName.get(var1);
   }

   static String label(Type var0, int var1) {
      if (var0 == Type.MOUSE) {
         return switch (var1) {
            case 0 -> "ЛКМ";
            case 1 -> "ПКМ";
            case 2 -> "СКМ";
            default -> "М" + (var1 + 1);
         };
      } else if ((var1 < 65 || var1 > 90) && (var1 < 48 || var1 > 57)) {
         if (var1 >= 290 && var1 <= 314) {
            return "F" + (var1 - 290 + 1);
         } else if (var1 >= 320 && var1 <= 329) {
            return "NUM" + (var1 - 320);
         } else {
            switch (var1) {
               case 32:
                  return "ПРОБЕЛ";
               case 39:
                  return "'";
               case 44:
                  return ",";
               case 45:
                  return "-";
               case 46:
                  return ".";
               case 47:
                  return "/";
               case 59:
                  return ";";
               case 61:
                  return "=";
               case 91:
                  return "[";
               case 93:
                  return "]";
               case 96:
                  return "`";
               case 257:
                  return "ENTER";
               case 258:
                  return "TAB";
               case 259:
                  return "BKSP";
               case 260:
                  return "INS";
               case 261:
                  return "DEL";
               case 262:
                  return "→";
               case 263:
                  return "←";
               case 264:
                  return "↓";
               case 265:
                  return "↑";
               case 266:
                  return "PGUP";
               case 267:
                  return "PGDN";
               case 268:
                  return "HOME";
               case 269:
                  return "END";
               case 340:
               case 344:
                  return "SHIFT";
               case 341:
                  return "CTRL";
               case 342:
               case 346:
                  return "ALT";
               case 345:
                  return "П.CTRL";
               default:
                  String var2 = InputConstants.getKey(var1, 0).getDisplayName().getString().toUpperCase(Locale.ROOT);
                  return var2.length() > 6 ? var2.substring(0, 6) : var2;
            }
         }
      } else {
         return String.valueOf((char)var1);
      }
   }

   private static String label(KeyMapping var0) {
      if (var0 != null && !var0.isUnbound()) {
         Key var1 = var0.getKey();
         if (var1.getType() == Type.SCANCODE) {
            String var2 = var1.getDisplayName().getString().toUpperCase(Locale.ROOT);
            return var2.length() > 6 ? var2.substring(0, 6) : var2;
         } else {
            return label(var1.getType(), var1.getValue());
         }
      } else {
         return null;
      }
   }

   private static String key(Minecraft var0, String var1, String var2) {
      KeyMapping var3 = mapping(var0, var1);
      return var3 == null ? var2 : label(var3);
   }

   private static FLPVVehicleHintsHud.Card build(Minecraft var0, String var1) {
      Options var2 = var0.options;
      FLPVVehicleHintsHud.Card var3 = new FLPVVehicleHintsHud.Card();
      var3.id = var1;
      String var4 = label(var2.keyShift);
      String var5 = label(var2.keyAttack);
      String var6 = label(var2.keyUp);
      String var7 = label(var2.keyLeft);
      String var8 = label(var2.keyDown);
      String var9 = label(var2.keyRight);
      String var10 = key(var0, "key.ivf.view", "F6");
      String var11 = key(var0, "key.ivf.zoom", "C");
      String var12 = key(var0, "key.ivf.seat_change", "V");
      String var13 = key(var0, "key.ivf.seat_menu", "G");
      String var14 = label(FLPVVehicleFlipHud.ACTION);
      String var15 = key(var0, "key.ivf.engine", "I");
      String var16 = var1.substring(0, var1.indexOf(58));
      switch (var1) {
         case "ivf_car:driver":
         case "ivf_bike:driver":
            String var42 = key(var0, "key.ivf.park", "ПРОБЕЛ");
            var3.first("ехать", var6, var7, var8, var9).first("завести", var15).first("ручник", var42).first("вид", var10).first("выйти", var4);
            var3.group("ЕЗДА")
               .add("газ, тормоз", var6, var8)
               .add("руль", var7, var9)
               .add("двигатель", var15)
               .add("ручник", var42)
               .add("вперёд, назад", key(var0, "key.ivf.reverse", "R"));
            if (var1.equals("ivf_bike:driver")) {
               var3.add("на заднее колесо", key(var0, "key.ivf.stunt", "CTRL"));
            } else {
               var3.add("пониженная", key(var0, "key.ivf.range", "J"));
            }

            var3.group("МАШИНА").add("фары", key(var0, "key.ivf.lights", "L"));
            if (!var1.equals("ivf_bike:driver")) {
               var3.add("двери", key(var0, "key.ivf.doors", "H"));
            }

            var3.add("вид", var10).add("приближение", var11).add("другое место", var12).add("выйти", var4).add("снаружи: перевернуть", var14);
            break;
         case "ivf_car:gunner":
            String var41 = key(var0, "key.ivf.weapon_select", "Z");
            String var53 = key(var0, "key.ivf.weapon_reload", "B");
            String var61 = key(var0, "key.ivf.gun_optics", "O");
            var3.first("огонь", var5).first("оружие", var41).first("зарядить", var53).first("прицел", var61).first("выйти", var4);
            var3.group("ОГОНЬ")
               .add("огонь", var5)
               .add("наведение", "МЫШЬ")
               .add("оружие", var41)
               .add("оружие по номеру", "1-9")
               .add("зарядить", var53)
               .add("прицел", var61)
               .add("приближение", var11);
            var3.group("МЕСТО").add("вид", var10).add("другое место", var12).add("выйти", var4);
            break;
         case "ivf_car:passenger":
         case "ivf_bike:passenger":
            var3.first("другое место", var12).first("вид", var10).first("выйти", var4);
            var3.group("МЕСТО").add("другое место", var12).add("выбор места", var13).add("вид", var10).add("приближение", var11);
            if (var1.equals("ivf_car:passenger")) {
               var3.add("двери", key(var0, "key.ivf.doors", "H"));
            }

            var3.add("выйти", var4);
            break;
         case "ivf_tracked:driver":
            String var40 = key(var0, "key.ivf.bmp2_hatch", "H");
            String var52 = label(var2.keyJump);
            var3.first("ехать", var6, var7, var8, var9).first("завести", var15).first("тормоз", var52).first("люк", var40).first("выйти", var4);
            var3.group("ЕЗДА")
               .add("вперёд, назад", var6, var8)
               .add("поворот", var7, var9)
               .add("двигатель", var15)
               .add("тормоз", var52)
               .add("фары", key(var0, "key.ivf.lights", "L"));
            var3.group("МЕСТО").add("люк", var40).add("вид", var10).add("другое место", var12).add("выйти", var4).add("снаружи: на гусеницы", var14);
            break;
         case "ivf_tracked:gunner":
            String var39 = key(var0, "key.ivf.weapon_select", "Z");
            String var51 = key(var0, "key.ivf.weapon_reload", "B");
            String var60 = key(var0, "key.ivf.bmp2_optics", "O");
            String var67 = key(var0, "key.ivf.bmp2_hatch", "H");
            var3.first("огонь", var5).first("снаряд", var39).first("зарядить", var51).first("оптика", var60).first("выйти", var4);
            var3.group("ОГОНЬ")
               .add("огонь", var5)
               .add("наведение", "МЫШЬ")
               .add("снаряд", var39)
               .add("снаряд по номеру", "1-9")
               .add("зарядить", var51)
               .add("оптика", var60);
            var3.group("МЕСТО").add("люк", var67).add("другое место", var12).add("выйти", var4);
            break;
         case "ivf_tracked:passenger":
            String var38 = key(var0, "key.ivf.bmp2_hatch", "H");
            var3.first("люк", var38).first("другое место", var12).first("выйти", var4);
            var3.group("МЕСТО")
               .add("люк", var38)
               .add("оптика, если есть", key(var0, "key.ivf.bmp2_optics", "O"))
               .add("другое место", var12)
               .add("выбор места", var13)
               .add("вид", var10)
               .add("выйти", var4);
            break;
         case "ivf_heli:arcade":
            String var37 = "key.ivf_helicopter.";
            String var50 = key(var0, var37 + "collective_up", "ПРОБЕЛ");
            String var59 = key(var0, var37 + "collective_down", "CTRL");
            String var66 = label(var2.keyUp);
            String var71 = label(var2.keyDown);
            String var74 = label(var2.keyLeft);
            String var76 = label(var2.keyRight);
            String var78 = key(var0, var37 + "engine_1", "HOME");
            String var27 = key(var0, var37 + "engine_2", "END");
            var3.first("завести", var78, var27)
               .first("куда лететь", "МЫШЬ")
               .first("вперёд, тормоз", var66, var71)
               .first("вверх, вниз", var50, var59)
               .first("выйти", var4);
            var3.group("ПОЛЁТ")
               .add("куда лететь", "МЫШЬ")
               .add("вперёд, тормоз", var66, var71)
               .add("боком", var74, var76)
               .add("вверх, вниз", var50, var59)
               .add("довернуть", key(var0, var37 + "cyclic_left", "Q"), key(var0, var37 + "cyclic_right", "E"))
               .add("режим полёта", key(var0, "key.ivf_aircraft.flight_mode", "K"));
            var3.group("ВЕРТОЛЁТ")
               .add("двигатели", var78, var27)
               .add("ловушки", key(var0, "key.ivf_mi8.flares", "F"))
               .add("осмотреться", key(var0, var37 + "free_look", "ALT"))
               .add("выйти", var4);
            break;
         case "ivf_heli:pilot":
            String var36 = "key.ivf_helicopter.";
            String var49 = key(var0, var36 + "collective_up", "ПРОБЕЛ");
            String var58 = key(var0, var36 + "collective_down", "CTRL");
            String var65 = key(var0, var36 + "pedal_left", "A");
            String var70 = key(var0, var36 + "pedal_right", "D");
            String var73 = key(var0, var36 + "engine_1", "HOME");
            String var75 = key(var0, var36 + "engine_2", "END");
            String var77 = key(var0, var36 + "hover_hold", "H");
            var3.first("завести", var73, var75)
               .first("вверх, вниз", var49, var58)
               .first("развернуться", var65, var70)
               .first("висеть", var77)
               .first("выйти", var4);
            var3.group("ПОЛЁТ")
               .add("вверх, вниз", var49, var58)
               .add("нос вниз, вверх", key(var0, var36 + "cyclic_forward", "W"), key(var0, var36 + "cyclic_aft", "S"))
               .add("крен", key(var0, var36 + "cyclic_left", "Q"), key(var0, var36 + "cyclic_right", "E"))
               .add("развернуться", var65, var70)
               .add("управление мышью", key(var0, var36 + "mouse_stick", "M"))
               .add("режим полёта", key(var0, "key.ivf_aircraft.flight_mode", "K"))
               .add("висеть", var77);
            var3.group("ВЕРТОЛЁТ")
               .add("двигатели", var73, var75)
               .add("рычаги: полёт, малый газ", key(var0, var36 + "levers_up", "PGUP"), key(var0, var36 + "levers_down", "PGDN"))
               .add("ловушки", key(var0, active(var0, "key.ivf_ah1z.flares") ? "key.ivf_ah1z.flares" : "key.ivf_mi8.flares", "F"))
               .add("осмотреться", key(var0, var36 + "free_look", "ALT"))
               .add("выйти", var4);
            break;
         case "ivf_heli_ah1z:gunner":
            String var35 = "key.ivf_ah1z.";
            String var48 = key(var0, var35 + "fire", "ЛКМ");
            String var57 = key(var0, var35 + "release", "ПКМ");
            String var64 = key(var0, var35 + "weapon", "P");
            String var69 = key(var0, var35 + "arm", "B");
            String var72 = key(var0, var35 + "tss", "V");
            var3.first("боевая готовность", var69).first("огонь", var48).first("ракета", var57).first("оружие", var64).first("камера", var72);
            var3.group("ОГОНЬ")
               .add("боевая готовность", var69)
               .add("огонь", var48)
               .add("ракета", var57)
               .add("оружие", var64)
               .add("ловушки", key(var0, var35 + "flares", "F"));
            var3.group("КАМЕРА")
               .add("камера, кабина", var72)
               .add("захват цели", key(var0, var35 + "track", "СКМ"))
               .add("лазер", key(var0, var35 + "laser", "L"))
               .add("тепловизор", key(var0, var35 + "image", "I"))
               .add("выйти", var4);
            break;
         case "ivf_heli_mi8:gunner":
            String var34 = "key.ivf_mi8.";
            String var47 = key(var0, var34 + "fire", "ЛКМ");
            String var56 = key(var0, var34 + "release", "ПКМ");
            String var63 = key(var0, var34 + "weapon", "P");
            String var68 = key(var0, var34 + "flares", "F");
            var3.first("огонь", var47).first("пуск", var56).first("оружие", var63).first("ловушки", var68).first("выйти", var4);
            var3.group("ОГОНЬ")
               .add("огонь", var47)
               .add("пуск, сброс", var56)
               .add("оружие", var63)
               .add("по одной, залпом", key(var0, var34 + "release_mode", "'"))
               .add("ловушки", var68)
               .add("выйти", var4);
            break;
         case "ivf_heli:passenger":
            var3.first("осмотреться", "МЫШЬ").first("вид", label(var2.keyTogglePerspective)).first("выйти", var4);
            var3.group("МЕСТО").add("осмотреться", "МЫШЬ").add("вид", label(var2.keyTogglePerspective)).add("выйти", var4);
            break;
         case "ivf_plane:pilot":
         case "ivf_plane:f16":
            boolean var33 = var1.equals("ivf_plane:f16");
            String var46 = var33 ? "key.ivf_f16." : "key.ivf_su25.";
            String var55 = key(var0, var46 + (var33 ? "engine" : "engines"), "HOME");
            String var62 = key(var0, var46 + "throttle_up", "PGUP");
            String var23 = key(var0, var46 + "throttle_down", "PGDN");
            String var24 = key(var0, var46 + "gear", "N");
            String var25 = key(var0, var46 + "gun", "ЛКМ");
            String var26 = key(var0, var46 + "release", "ПКМ");
            var3.first("завести", var55).first("газ", var62, var23).first("куда лететь", "МЫШЬ").first("пушка, пуск", var25, var26).first("выйти", var4);
            var3.group("ПОЛЁТ")
               .add("куда лететь", "МЫШЬ")
               .add("режим полёта", key(var0, "key.ivf_aircraft.flight_mode", "K"))
               .add("газ", var62, var23)
               .add("нос вниз, вверх", key(var0, var46 + "stick_forward", "↑"), key(var0, var46 + "stick_back", "↓"))
               .add("крен", key(var0, var46 + "stick_left", "←"), key(var0, var46 + "stick_right", "→"))
               .add("педали", key(var0, var46 + "pedal_left", ","), key(var0, var46 + "pedal_right", "."))
               .add("тормоза на земле", key(var0, var46 + "brakes", "B"));
            var3.group("ОРУЖИЕ")
               .add("пушка", var25)
               .add("пуск, сброс", var26)
               .add("следующее оружие", key(var0, var46 + "weapon", "P"))
               .add("по одной, залпом", key(var0, var46 + "release_mode", "'"))
               .add("захват цели", key(var0, var46 + "lock", "СКМ"))
               .add("ловушки", key(var0, var46 + "flares", "П.CTRL"));
            if (var33) {
               var3.add(
                     "пушка, AIM-9M, AIM-120C", key(var0, var46 + "pick_gun", "1"), key(var0, var46 + "pick_aim9", "2"), key(var0, var46 + "pick_aim120", "3")
                  )
                  .add("Mk 82, GBU-12, баки", key(var0, var46 + "pick_mk82", "4"), key(var0, var46 + "pick_gbu12", "5"), key(var0, var46 + "pick_tank", "6"));
            }

            var3.group("САМОЛЁТ")
               .add("двигатель", var55)
               .add("шасси", var24)
               .add("закрылки", var33 ? key(var0, var46 + "alt_flaps", "Y") : key(var0, var46 + "flaps", "Y"))
               .add("воздушный тормоз", key(var0, var46 + (var33 ? "speedbrake" : "airbrake"), "G"))
               .add("осмотреться", key(var0, var46 + "free_look", "ALT"))
               .add("фонарь кабины", key(var0, "key.ivf_aircraft.canopy", null))
               .add("катапульта", key(var0, var46 + "eject", null))
               .add("выйти на земле", var4);
            break;
         case "ivf_gun:gunner":
            String var32 = key(var0, "key.ivf.launcher_reload", "R");
            var3.first("наведение", "МЫШЬ").first("огонь", var5).first("зарядить", var32).first("выйти", var4);
            var3.group("ОРУДИЕ").add("наведение", "МЫШЬ").add("огонь", var5).add("зарядить, выбрать заряд", var32).add("выйти", var4);
            break;
         case "mts_car:driver":
            var3.first("ехать", mts("CAR_GAS", "W"), mts("CAR_TURN_L", "A"), mts("CAR_BRAKE", "S"), mts("CAR_TURN_R", "D"))
               .first("панель: завести", mts("CAR_PANEL", "U"))
               .first("ручник", mts("CAR_PARK", "N"))
               .first("выйти", var4);
            var3.group("ЕЗДА")
               .add("газ, тормоз", mts("CAR_GAS", "W"), mts("CAR_BRAKE", "S"))
               .add("руль", mts("CAR_TURN_L", "A"), mts("CAR_TURN_R", "D"))
               .add("ручник", mts("CAR_PARK", "N"))
               .add("передача", mts("CAR_SHIFT_U", "R"), mts("CAR_SHIFT_D", "F"));
            var3.group("МАШИНА")
               .add("панель: двигатель, фары", mts("CAR_PANEL", "U"))
               .add("фары", mts("CAR_LIGHTS", "G"))
               .add("гудок", mts("CAR_HORN", "C"))
               .add("вид", mts("CAR_CHANGEVIEW", "X"))
               .add("выйти", var4)
               .add("снаружи: перевернуть", var14);
            break;
         case "mts_car:gunner":
         case "mts_air:gunner":
            boolean var31 = var1.equals("mts_air:gunner");
            String var45 = mts(var31 ? "AIRCRAFT_GUN_FIRE" : "CAR_GUN_FIRE", "ПРОБЕЛ");
            String var54 = mts(var31 ? "AIRCRAFT_GUN_SWITCH" : "CAR_GUN_SWITCH", "V");
            String var22 = mts("GENERAL_RELOAD", "R");
            var3.first("огонь", var45).first("оружие", var54).first("зарядить", var22).first("выйти", var4);
            var3.group("ОГОНЬ")
               .add("огонь", var45)
               .add("наведение", "МЫШЬ")
               .add("оружие", var54)
               .add("зарядить", var22)
               .add("вид", mts(var31 ? "AIRCRAFT_CHANGEVIEW" : "CAR_CHANGEVIEW", "X"))
               .add("выйти", var4);
            break;
         case "mts_car:passenger":
         case "mts_air:passenger":
            String var30 = mts(var1.equals("mts_air:passenger") ? "AIRCRAFT_CHANGEVIEW" : "CAR_CHANGEVIEW", "X");
            var3.first("вид", var30).first("выйти", var4);
            var3.group("МЕСТО").add("вид", var30).add("выйти", var4);
            break;
         case "mts_air:pilot":
            String var19 = mts("AIRCRAFT_THROTTLE_U", "I");
            String var20 = mts("AIRCRAFT_THROTTLE_D", "K");
            String var21 = mts("AIRCRAFT_PANEL", "U");
            var3.first("панель: завести", var21).first("газ", var19, var20).first("управление мышью", mts("AIRCRAFT_MOUSEYOKE", "C")).first("выйти", var4);
            var3.group("ПОЛЁТ")
               .add("нос вниз, вверх", mts("AIRCRAFT_PITCH_D", "W"), mts("AIRCRAFT_PITCH_U", "S"))
               .add("крен", mts("AIRCRAFT_ROLL_L", "A"), mts("AIRCRAFT_ROLL_R", "D"))
               .add("рыскание", mts("AIRCRAFT_YAW_L", "J"), mts("AIRCRAFT_YAW_R", "L"))
               .add("газ", var19, var20)
               .add("управление мышью", mts("AIRCRAFT_MOUSEYOKE", "C"));
            var3.group("МАШИНА")
               .add("панель: двигатель", var21)
               .add("тормоз", mts("AIRCRAFT_BRAKE", "B"))
               .add("огонь", mts("AIRCRAFT_GUN_FIRE", "ПРОБЕЛ"))
               .add("вид", mts("AIRCRAFT_CHANGEVIEW", "X"))
               .add("выйти", var4);
            break;
         default:
            var3.first("выйти", var4);
            var3.group("МЕСТО").add("выйти", var4);
      }
      String var17 = switch (var16) {
         case "ivf_car", "mts_car" -> "МАШИНА";
         case "ivf_bike" -> "МОТОЦИКЛ";
         case "ivf_tracked" -> "БРОНЕТЕХНИКА";
         case "ivf_heli", "ivf_heli_ah1z", "ivf_heli_mi8" -> "ВЕРТОЛЁТ";
         case "ivf_plane" -> var1.equals("ivf_plane:f16") ? "F-16" : "СУ-25";
         case "mts_air" -> "АВИАЦИЯ";
         case "ivf_gun" -> "ОРУДИЕ";
         default -> "ТЕХНИКА";
      };
      String var28 = var1.substring(var1.indexOf(58) + 1);

      var3.title = var17
         + ", "
         + switch (var28) {
            case "driver" -> "ВОДИТЕЛЬ";
            case "pilot", "f16", "arcade" -> "ПИЛОТ";
            case "gunner" -> var16.equals("ivf_gun")
               ? "РАСЧЁТ"
               : (var16.equals("ivf_tracked") ? "НАВОДЧИК" : (var16.equals("ivf_heli_mi8") ? "КОМАНДИР" : "СТРЕЛОК"));
            default -> "ПАССАЖИР";
         };
      var3.hold = var16.equals("ivf_plane")
         ? mapping(var0, "key.ivf_aircraft.controls_card")
         : (!var16.startsWith("ivf_heli") && !var16.equals("mts_air") ? mapping(var0, "key.ivf.controls") : null);
      var28 = var3.hold == null ? null : label(var3.hold);
      if (var28 == null) {
         var3.hold = null;
      }

      var3.holdCap = var28 != null ? var28 : label(FLPVControlsScreen.OPEN);
      if (var3.holdCap == null) {
         var3.holdCap = "";
      }

      return var3;
   }

   private static int capsWidth(FLPVVehicleHintsHud.Row var0) {
      int var1 = 0;

      for (int var2 = 0; var2 < var0.caps().length; var2++) {
         var1 += CockpitHud.capWidth(var0.caps()[var2]) + (var2 > 0 ? 2 : 0);
      }

      return var1;
   }

   private static void measure(FLPVVehicleHintsHud.Card var0) {
      if (var0.unit != BattleHud.unit()) {
         var0.unit = BattleHud.unit();
         var0.capsW = var0.textW = 0;

         for (FLPVVehicleHintsHud.Row var2 : var0.first) {
            var0.capsW = Math.max(var0.capsW, capsWidth(var2));
            var0.textW = Math.max(var0.textW, BattleHud.smallWidth(var2.text()));
         }

         var0.colCaps = new int[var0.all.size()];
         var0.colW = new int[var0.all.size()];

         for (int var5 = 0; var5 < var0.colW.length; var5++) {
            int var6 = 0;

            for (FLPVVehicleHintsHud.Row var4 : var0.all.get(var5).rows()) {
               var0.colCaps[var5] = Math.max(var0.colCaps[var5], capsWidth(var4));
               var6 = Math.max(var6, BattleHud.smallWidth(var4.text()));
            }

            var0.colW[var5] = Math.max(BattleHud.smallWidth(var0.all.get(var5).title()), var0.colCaps[var5] + 7 + var6);
         }

         var0.holdW = var0.holdCap.isEmpty() ? 0 : CockpitHud.capWidth(var0.holdCap);
      }
   }

   public static void render(Minecraft var0, GuiGraphics var1, float var2) {
      heldFoot = 0;
      heldX = 0;
      if (!var0.options.hideGui && var0.player != null) {
         float var3 = CockpitHud.ease(Mth.lerp(var2, cardUpO, cardUp));
         float var4 = CockpitHud.ease(Mth.lerp(var2, chipUpO, chipUp));
         float var5 = CockpitHud.ease(Mth.lerp(var2, allUpO, allUp));
         if (!(var3 <= 0.02F) || !(var4 <= 0.02F) || !(var5 <= 0.02F)) {
            BattleHud.push(var1);

            try {
               draw(var1, card, var3, var4, var5, var2);
            } finally {
               BattleHud.pop(var1);
            }
         }
      }
   }

   public static void preview(GuiGraphics var0, String var1, String var2, boolean var3) {
      Minecraft var4 = Minecraft.getInstance();
      String var5 = var1 + ":" + var2;
      if (previewCard == null || !previewCard.id.equals(var5)) {
         previewCard = build(var4, var5);
      }

      BattleHud.push(var0);

      try {
         draw(var0, previewCard, var3 ? 0.0F : 1.0F, 0.0F, var3 ? 1.0F : 0.0F, 1.0F);
      } finally {
         BattleHud.pop(var0);
      }
   }

   private static void draw(GuiGraphics var0, FLPVVehicleHintsHud.Card var1, float var2, float var3, float var4, float var5) {
      measure(var1);
      int var6 = BattleHud.width() - 8;
      int var7 = BattleHud.height() - 8 - (var1.id.endsWith(":passenger") ? 46 : Math.max(CockpitHud.cornerTaken(var5), weaponList));
      if (var2 > 0.02F) {
         drawFirst(var0, var1, var2, var6, var7);
      }

      if (var3 > 0.02F && var1.holdW > 0) {
         String var8 = var1.hold != null ? "держи: клавиши" : "клавиши";
         int var9 = var1.holdW + BattleHud.smallWidth(var8) + 16;
         int var10 = var6 - var9;
         int var11 = var7 - 17 + Math.round((1.0F - var3) * 5.0F);
         CockpitHud.plate(var0, var10, var11, var9, 17, var3, 620756991);
         CockpitHud.keycap(var0, var1.holdCap, var10 + 5, var11 + 3, var3);
         BattleHud.small(var0, var8, var10 + 5 + var1.holdW + 5, var11 + 6, BattleHud.fade(-3094857, var3), true);
      }

      if (var4 > 0.02F) {
         drawAll(var0, var1, var4);
      }
   }

   private static void drawFirst(GuiGraphics var0, FLPVVehicleHintsHud.Card var1, float var2, int var3, int var4) {
      String var5 = var1.hold != null ? "держи: все клавиши" : "все клавиши";
      int var6 = Math.max(
            Math.max(BattleHud.smallWidth(var1.title), var1.capsW + 7 + var1.textW), var1.holdW == 0 ? 0 : var1.holdW + 5 + BattleHud.smallWidth(var5)
         )
         + 18;
      int var7 = 19 + var1.first.size() * 14 + (var1.holdW == 0 ? 3 : 21);
      int var8 = var3 - var6 + Math.round((1.0F - var2) * 14.0F);
      int var9 = var4 - var7;
      CockpitHud.plate(var0, var8, var9, var6, var7, var2, -2307672);
      BattleHud.small(var0, var1.title, var8 + 9, var9 + 7, BattleHud.fade(-2307672, var2), true);

      for (int var10 = 0; var10 < var1.first.size(); var10++) {
         row(var0, var1.first.get(var10), var8 + 9, var9 + 17 + var10 * 14, var1.capsW, var2);
      }

      if (var1.holdW != 0) {
         int var11 = var9 + 17 + var1.first.size() * 14 + 2;
         var0.fill(var8 + 9, var11, var8 + var6 - 9, var11 + 1, BattleHud.fade(956301311, var2));
         CockpitHud.keycap(var0, var1.holdCap, var8 + 9, var11 + 5, var2);
         BattleHud.small(var0, var5, var8 + 9 + var1.holdW + 5, var11 + 8, BattleHud.fade(-3094857, var2), true);
      }
   }

   private static void drawAll(GuiGraphics var0, FLPVVehicleHintsHud.Card var1, float var2) {
      int var3 = 8;
      int var4 = 0;

      for (int var5 = 0; var5 < var1.colW.length; var5++) {
         var3 += var1.colW[var5] + 20;
         var4 = Math.max(var4, var1.all.get(var5).rows().size());
      }

      var3 = Math.max(var3, BattleHud.smallWidth(var1.title) + 28);
      int var13 = 44 + var4 * 14;
      int var6 = (BattleHud.width() - var3) / 2;
      int var7 = (BattleHud.height() - var13) / 2 + Math.round((1.0F - var2) * 6.0F);
      heldX = var6;
      heldFoot = BattleHud.height() - var7 - var13;
      var0.fill(var6 + 2, var7 + 2, var6 + var3 - 2, var7 + var13 - 2, BattleHud.fade(2014252299, var2));
      CockpitHud.plate(var0, var6, var7, var3, var13, var2, -2307672);
      BattleHud.small(var0, var1.title, var6 + 14, var7 + 9, BattleHud.fade(-1, var2), true);
      int var8 = var6 + 14;

      for (int var9 = 0; var9 < var1.colW.length; var9++) {
         FLPVVehicleHintsHud.Group var10 = var1.all.get(var9);
         BattleHud.small(var0, var10.title(), var8, var7 + 24, BattleHud.fade(-2307672, var2), true);
         var0.fill(var8, var7 + 32, var8 + var1.colW[var9], var7 + 33, BattleHud.fade(956301311, var2));

         for (int var11 = 0; var11 < var10.rows().size(); var11++) {
            row(var0, var10.rows().get(var11), var8, var7 + 37 + var11 * 14, var1.colCaps[var9], var2);
         }

         var8 += var1.colW[var9] + 20;
      }
   }

   private static void row(GuiGraphics var0, FLPVVehicleHintsHud.Row var1, int var2, int var3, int var4, float var5) {
      int var6 = var2;

      for (String var10 : var1.caps()) {
         CockpitHud.keycap(var0, var10, var6, var3, var5);
         var6 += CockpitHud.capWidth(var10) + 2;
      }

      BattleHud.small(var0, var1.text(), var2 + var4 + 7, var3 + 3, BattleHud.fade(-1, var5), true);
   }

   public static String describe() {
      return "role="
         + role
         + " pending="
         + pending
         + " ticksLeft="
         + ticksLeft
         + " chip="
         + chipLeft
         + " card="
         + card.id
         + " enabled="
         + enabled
         + " seen="
         + SEEN.size();
   }

   private static final class Card {
      String id = "";
      String title = "";
      final List<FLPVVehicleHintsHud.Row> first = new ArrayList<>();
      final List<FLPVVehicleHintsHud.Group> all = new ArrayList<>();
      KeyMapping hold;
      String holdCap = "";
      int unit;
      int capsW;
      int textW;
      int holdW;
      int[] colCaps = new int[0];
      int[] colW = new int[0];

      FLPVVehicleHintsHud.Card first(String var1, String... var2) {
         for (String var6 : var2) {
            if (var6 == null) {
               return this;
            }
         }

         this.first.add(new FLPVVehicleHintsHud.Row(var2, var1));
         return this;
      }

      FLPVVehicleHintsHud.Card group(String var1) {
         this.all.add(new FLPVVehicleHintsHud.Group(var1, new ArrayList<>()));
         return this;
      }

      FLPVVehicleHintsHud.Card add(String var1, String... var2) {
         for (String var6 : var2) {
            if (var6 == null) {
               return this;
            }
         }

         this.all.get(this.all.size() - 1).rows().add(new FLPVVehicleHintsHud.Row(var2, var1));
         return this;
      }
   }

   private record Group(String title, List<FLPVVehicleHintsHud.Row> rows) {
   }

   private static final class Mts {
      static String role(Player var0) {
         if (WrapperEntity.getWrapperFor(var0).getEntityRiding() instanceof PartSeat var2 && var2.vehicleOn != null) {
            EntityVehicleF_Physics var3 = var2.vehicleOn;
            boolean var4 = var3.definition != null && ((JSONVehicle)var3.definition).motorized != null && ((JSONVehicle)var3.definition).motorized.isAircraft;
            boolean var5 = var2.placementDefinition != null && var2.placementDefinition.isController;
            if (var5) {
               return var4 ? "mts_air:pilot" : "mts_car:driver";
            } else if (var2.canControlGuns) {
               return var4 ? "mts_air:gunner" : "mts_car:gunner";
            } else {
               return var4 ? "mts_air:passenger" : "mts_car:passenger";
            }
         } else {
            return "";
         }
      }

      static String key(String var0, String var1) {
         try {
            ControlsKeyboard var2 = ControlsKeyboard.valueOf(var0);
            if (var2.config == null) {
               return var1;
            } else {
               return var2.config.isMouseButton
                  ? FLPVVehicleHintsHud.label(Type.MOUSE, var2.config.keyCode)
                  : FLPVVehicleHintsHud.label(Type.KEYSYM, var2.config.keyCode);
            }
         } catch (Throwable var3) {
            return var1;
         }
      }
   }

   private record Row(String[] caps, String text) {
   }
}
