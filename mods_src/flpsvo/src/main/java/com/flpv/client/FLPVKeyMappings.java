package com.flpv.client;

import com.flpv.FLPVSoundEvents;
import com.flpv.client.gui.FLPVRadialMenuScreen;
import com.flpv.client.hud.BattleHud;
import com.flpv.client.view.ThermalHelmet;
import com.flpv.client.voicechat.FLPVVoiceKeys;
import com.flpv.compat.voicechat.RadioMode;
import com.flpv.data.FLPVSquadMember;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVPlacePingPacket;
import com.flpv.network.RadioStatePacket;
import com.flpv.optics.OpticItem;
import com.flpv.util.FLPVUtils;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import java.lang.reflect.Field;
import java.util.Locale;
import minecrafttransportsimulator.baseclasses.ComputedVariable;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.jsondefs.JSONVehicle;
import minecrafttransportsimulator.mcinterface.InterfaceManager;
import minecrafttransportsimulator.packets.instances.PacketEntityVariableToggle;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

public final class FLPVKeyMappings {
   public static final KeyMapping QUICK_ACCESS = new KeyMapping("key.flpv.quick_access", KeyConflictContext.IN_GAME, Type.KEYSYM, 89, "key.categories.flpv");
   public static final KeyMapping SQUAD_RADIO = new KeyMapping("key.flpv.squad_radio", KeyConflictContext.IN_GAME, Type.KEYSYM, 66, "key.categories.flpv");
   public static final KeyMapping COMMANDER_RADIO = new KeyMapping(
      "key.flpv.commander_radio", KeyConflictContext.IN_GAME, Type.KEYSYM, 88, "key.categories.flpv"
   );
   public static final KeyMapping TOGGLE_LANDING_GEAR = new KeyMapping(
      "key.flpv.toggle_landing_gear", KeyConflictContext.IN_GAME, Type.KEYSYM, 71, "key.categories.flpv"
   );
   public static final KeyMapping PLACE_PING = new KeyMapping("key.flpv.place_ping", KeyConflictContext.IN_GAME, Type.MOUSE, 2, "key.categories.flpv");
   private static long lastPingTime = 0L;
   private static int placedPingsCount = 0;
   private static long pingCooldownEndTime = 0L;
   private static long lastSquadWarningTime = 0L;
   public static volatile boolean squadRadioDown = false;
   public static volatile boolean commanderRadioDown = false;
   private static boolean radioOffWarned;
   public static volatile RadioMode squadRadioMode = RadioMode.SQUAD;
   private static boolean pttForced;

   public static boolean isAnyRadioDown() {
      return squadRadioDown || commanderRadioDown;
   }

   public static long getPingCooldownEndTime() {
      return pingCooldownEndTime;
   }

   public static boolean isSquadRadioPressed() {
      return squadRadioDown;
   }

   public static boolean isCommanderRadioPressed() {
      return commanderRadioDown;
   }

   private FLPVKeyMappings() {
   }

   private static void sendRadio(RadioMode var0, boolean var1) {
      if (Minecraft.getInstance().getConnection() != null) {
         FLPVNetwork.CHANNEL.sendToServer(new RadioStatePacket(var0, var1));
      }
   }

   public static void handleTick() {
      Minecraft var0 = Minecraft.getInstance();
      FLPVVoiceKeys.tick(var0);
      NvgKey.tick(var0);
      ThermalHelmet.tick(var0);
      FLPVConstructionClient.tick();
      FLPVMaintenanceTerminalClient.tick();

      while (TOGGLE_LANDING_GEAR.consumeClick()) {
         if (var0.player != null && var0.screen == null) {
            handleAircraftGearToggle(var0.player);
         }
      }

      while (QUICK_ACCESS.consumeClick()) {
         if (var0.player != null && var0.screen == null) {
            var0.setScreen(new FLPVRadialMenuScreen());
         }
      }

      boolean var1 = SQUAD_RADIO.isDown() && var0.screen == null;
      RadioMode var2 = squadRadioDown ? squadRadioMode : FLPVRadioClient.transmitMode();
      if (!SQUAD_RADIO.isDown()) {
         radioOffWarned = false;
      }

      if (var1 && !squadRadioDown && !FLPVRadioClient.isOn(var2)) {
         if (var0.player != null && !radioOffWarned) {
            radioOffWarned = true;
            var0.player
               .displayClientMessage(Component.literal(BattleHud.sentence(FLPVRadioClient.label(var2)) + " рация выключена: включите её в быстром меню (Y)"), true);
         }

         var1 = false;
      } else if (var1 != squadRadioDown) {
         squadRadioMode = var2;
      }

      if (var1 != squadRadioDown) {
         squadRadioDown = var1;
         if (var0.player != null && var0.level != null) {
            var0.level
               .playLocalSound(
                  var0.player.getX(),
                  var0.player.getY(),
                  var0.player.getZ(),
                  var1 ? (SoundEvent)FLPVSoundEvents.ON_SOUND_EVENT.get() : (SoundEvent)FLPVSoundEvents.OFF_SOUND_EVENT.get(),
                  SoundSource.PLAYERS,
                  0.6F,
                  1.0F,
                  false
               );
         }

         sendRadio(var2, var1);
      }

      boolean var3 = COMMANDER_RADIO.isDown() && var0.screen == null;
      if (var3 != commanderRadioDown) {
         if (var3) {
            boolean var4 = FLPVClientData.localPlayerIsTeamLeader;
            if (!var4 && FLPVClientData.squad() != null && FLPVClientData.squad().members() != null) {
               String var5 = var0.player != null ? var0.player.getGameProfile().getName() : "";

               for (FLPVSquadMember var7 : FLPVClientData.squad().members()) {
                  if (var7.name().equalsIgnoreCase(var5) && var7.leader()) {
                     var4 = true;
                     break;
                  }
               }
            }

            if ((var4 || FLPVRadioClient.canUse(RadioMode.COMMANDER)) && FLPVRadioClient.isOn(RadioMode.COMMANDER)) {
               commanderRadioDown = true;
               if (var0.player != null && var0.level != null) {
                  var0.level
                     .playLocalSound(
                        var0.player.getX(),
                        var0.player.getY(),
                        var0.player.getZ(),
                        (SoundEvent)FLPVSoundEvents.ON_SOUND_EVENT.get(),
                        SoundSource.PLAYERS,
                        0.6F,
                        1.0F,
                        false
                     );
               }

               sendRadio(RadioMode.COMMANDER, true);
            }
         } else if (commanderRadioDown) {
            commanderRadioDown = false;
            if (var0.player != null && var0.level != null) {
               var0.level
                  .playLocalSound(
                     var0.player.getX(),
                     var0.player.getY(),
                     var0.player.getZ(),
                     (SoundEvent)FLPVSoundEvents.OFF_SOUND_EVENT.get(),
                     SoundSource.PLAYERS,
                     0.6F,
                     1.0F,
                     false
                  );
            }

            sendRadio(RadioMode.COMMANDER, false);
         }
      }

      boolean var8 = squadRadioDown || commanderRadioDown;
      updateVoiceChatPtt(var8);

      while (PLACE_PING.consumeClick()) {
         if (var0.player != null && var0.screen == null) {
            placePing();
         }
      }
   }

   private static void updateVoiceChatPtt(boolean var0) {
      if (var0 != pttForced) {
         pttForced = var0;
         Minecraft var1 = Minecraft.getInstance();
         if (var1 != null && var1.options != null && var1.options.keyMappings != null) {
            boolean var2 = false;

            for (KeyMapping var6 : var1.options.keyMappings) {
               if (var6 != null && var6.getName() != null) {
                  String var7 = var6.getName().toLowerCase(Locale.ROOT);
                  if (var7.contains("push_to_talk") || var7.contains("ptt") || var7.equals("key.push_to_talk")) {
                     boolean var8 = physicallyDown(var1, var6);
                     var2 |= var8;
                     var6.setDown(var0 || var8);
                  }
               }
            }

            var0 = var0 || var2;

            try {
               Class var11 = Class.forName("de.maxhenkel.voicechat.voice.client.ClientManager");
               Object var12 = var11.getMethod("instance").invoke(null);
               if (var12 != null) {
                  Object var13 = var12.getClass().getMethod("getPttKeyHandler").invoke(var12);
                  if (var13 != null) {
                     Field var14 = var13.getClass().getDeclaredField("pttKeyDown");
                     var14.setAccessible(true);
                     var14.setBoolean(var13, var0);
                  }
               }
            } catch (Throwable var9) {
            }
         }
      }
   }

   private static boolean physicallyDown(Minecraft var0, KeyMapping var1) {
      try {
         Key var2 = var1.getKey();
         if (var2 == null || var2.getValue() < 0) {
            return false;
         }

         long var3 = var0.getWindow().getWindow();
         if (var2.getType() == Type.MOUSE) {
            return GLFW.glfwGetMouseButton(var3, var2.getValue()) == 1;
         }

         if (var2.getType() == Type.KEYSYM) {
            return InputConstants.isKeyDown(var3, var2.getValue());
         }
      } catch (Throwable var5) {
      }

      return false;
   }

   public static void placePing() {
      Minecraft var0 = Minecraft.getInstance();
      if (var0.player != null && var0.level != null) {
         if (!FLPVClientData.isKnocked(var0.player.getUUID())) {
            if (OpticItem.isLookingThroughBinoculars(var0.player)) {
               long var1 = System.currentTimeMillis();
               if (pingReady(var1)) {
                  double var3 = 150.0;
                  Vec3 var5 = var0.player.getEyePosition(1.0F);
                  Vec3 var6 = var0.player.getViewVector(1.0F);
                  Vec3 var7 = var5.add(var6.x * var3, var6.y * var3, var6.z * var3);
                  ClipContext var8 = new ClipContext(var5, var7, Block.COLLIDER, Fluid.NONE, var0.player);
                  BlockHitResult var9 = var0.level.clip(var8);
                  if (var9.getType() != net.minecraft.world.phys.HitResult.Type.MISS) {
                     Vec3 var10 = var9.getLocation();
                     FLPVNetwork.CHANNEL.sendToServer(new FLPVPlacePingPacket(var10.x, var10.y, var10.z, false));
                     pingPlaced(var1);
                  }
               }
            }
         }
      }
   }

   public static boolean callOnMap(double var0, double var2) {
      Minecraft var4 = Minecraft.getInstance();
      long var5 = System.currentTimeMillis();
      if (var4.player != null && !FLPVClientData.isKnocked(var4.player.getUUID()) && pingReady(var5)) {
         FLPVNetwork.CHANNEL.sendToServer(new FLPVPlacePingPacket(var0, 0.0, var2, true));
         pingPlaced(var5);
         return true;
      } else {
         return false;
      }
   }

   private static boolean pingReady(long var0) {
      if (var0 < pingCooldownEndTime) {
         return false;
      } else {
         if (var0 - lastPingTime > 20000L) {
            placedPingsCount = 0;
         }

         return true;
      }
   }

   private static void pingPlaced(long var0) {
      lastPingTime = var0;
      if (++placedPingsCount >= 3) {
         pingCooldownEndTime = var0 + 20000L;
         placedPingsCount = 0;
      }
   }

   private static void handleAircraftGearToggle(Player var0) {
      if (var0.getVehicle() != null && FLPVUtils.getMtsVehicleFromEntity(var0.getVehicle()) instanceof EntityVehicleF_Physics var2) {
         if (var2.retractGearVar != null) {
            InterfaceManager.packetInterface.sendToServer(new PacketEntityVariableToggle(var2.retractGearVar));
            boolean var3 = var2.retractGearVar.currentValue > 0.5;
            var0.displayClientMessage(Component.literal(var3 ? "§6[САМОЛЕТ] §fШасси: §aВЫПУЩЕНЫ" : "§6[САМОЛЕТ] §fШасси: §cУБРАНЫ"), true);
         } else if (var2.definition != null && ((JSONVehicle)var2.definition).motorized != null && ((JSONVehicle)var2.definition).motorized.isAircraft) {
            ComputedVariable var5 = var2.getOrCreateVariable("gear");
            InterfaceManager.packetInterface.sendToServer(new PacketEntityVariableToggle(var5));
            boolean var4 = var5.currentValue > 0.5;
            var0.displayClientMessage(Component.literal(var4 ? "§6[САМОЛЕТ] §fШасси: §aВЫПУЩЕНЫ" : "§6[САМОЛЕТ] §fШасси: §cУБРАНЫ"), true);
         }
      }
   }
}
