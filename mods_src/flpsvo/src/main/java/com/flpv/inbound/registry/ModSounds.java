package com.flpv.inbound.registry;

import com.flpv.inbound.Inbound;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
   public static final DeferredRegister<SoundEvent> REGISTER = DeferredRegister.create(Registries.SOUND_EVENT, "flpv");
   public static final RegistryObject<SoundEvent> DRONE_ENGINE = register("drone.engine");
   public static final RegistryObject<SoundEvent> DRONE_ENGINE_FAR = register("drone.engine.far");
   public static final RegistryObject<SoundEvent> MISSILE_ENGINE = register("missile.engine");
   public static final RegistryObject<SoundEvent> MISSILE_ENGINE_REAR = register("missile.engine.rear");
   public static final RegistryObject<SoundEvent> MISSILE_ENGINE_FAR = register("missile.engine.far");
   public static final RegistryObject<SoundEvent> MISSILE_DIVE = register("missile.dive");
   public static final RegistryObject<SoundEvent> MISSILE_WHISTLE = register("missile.whistle");
   public static final RegistryObject<SoundEvent> BOMBER_ENGINE = register("bomber.engine");
   public static final RegistryObject<SoundEvent> BOMBER_ENGINE_FAR = register("bomber.engine.far");
   public static final RegistryObject<SoundEvent> BOMB_FALL = register("bomb.fall");
   public static final RegistryObject<SoundEvent> BOMB_FALL_FAR = register("bomb.fall.far");
   public static final RegistryObject<SoundEvent> BOMB_DRILL = register("bomb.drill");
   public static final RegistryObject<SoundEvent> BOOSTER_ENGINE = register("booster.engine");
   public static final RegistryObject<SoundEvent> SIREN = register("siren");
   public static final RegistryObject<SoundEvent> LAUNCH_BOOSTER = register("launch.booster");
   public static final RegistryObject<SoundEvent> BOOSTER_SEPARATE = register("booster.separate");
   public static final RegistryObject<SoundEvent> ROCKET_LAUNCH = register("rocket.launch");
   public static final RegistryObject<SoundEvent> ROCKET_INBOUND = register("rocket.inbound");
   public static final RegistryObject<SoundEvent> SONIC_CRACK = register("sonic.crack");
   public static final RegistryObject<SoundEvent> SONIC_BOOM = register("sonic.boom");
   public static final RegistryObject<SoundEvent> LOITER_ENGINE = register("loiter.engine");
   public static final RegistryObject<SoundEvent> LOITER_ENGINE_FAR = register("loiter.engine.far");
   public static final RegistryObject<SoundEvent> LOITER_DIVE = register("loiter.dive");
   public static final RegistryObject<SoundEvent> LOITER_LAUNCH = register("loiter.launch");
   public static final RegistryObject<SoundEvent> BLAST_NEAR = register("blast.near");
   public static final RegistryObject<SoundEvent> BLAST_SUB = register("blast.sub");
   public static final RegistryObject<SoundEvent> BLAST_MID = register("blast.mid");
   public static final RegistryObject<SoundEvent> BLAST_FAR = register("blast.far");
   public static final RegistryObject<SoundEvent> DEBRIS_FALL = register("debris.fall");
   public static final RegistryObject<SoundEvent> BLAST_FIRE = register("blast.fire");
   public static final RegistryObject<SoundEvent> BLAST_RUMBLE = register("blast.rumble");
   public static final RegistryObject<SoundEvent> BOMB_IMPACT = register("bomb.impact");
   public static final RegistryObject<SoundEvent> BOMB_QUAKE = register("bomb.quake");
   public static final RegistryObject<SoundEvent> BOMB_DEEP = register("bomb.deep");
   public static final RegistryObject<SoundEvent> BOMB_VENT = register("bomb.vent");
   public static final RegistryObject<SoundEvent> BOMB_CAVE = register("bomb.cave");
   public static final RegistryObject<SoundEvent> DESIGNATOR_LOCK = register("designator.lock");
   public static final RegistryObject<SoundEvent> SILENT = register("silent");
   public static final RegistryObject<SoundEvent> NUKE_ALARM = register("nuke.alarm");
   public static final RegistryObject<SoundEvent> NUKE_LAUNCH = register("nuke.launch");
   public static final RegistryObject<SoundEvent> NUKE_CRACK = register("nuke.crack");
   public static final RegistryObject<SoundEvent> NUKE_BOOM_FAR = register("nuke.boom_far");
   public static final RegistryObject<SoundEvent> NUKE_WIND = register("nuke.wind");
   public static final RegistryObject<SoundEvent> NUKE_GLASS = register("nuke.glass");
   public static final RegistryObject<SoundEvent> NUKE_TINNITUS = register("nuke.tinnitus");
   public static final RegistryObject<SoundEvent> NUKE_RAIN = register("nuke.rain");
   public static final RegistryObject<SoundEvent> NUKE_CRACK_FAR = register("nuke.crack_far");
   public static final RegistryObject<SoundEvent> NUKE_FIRE = register("nuke.fire");
   public static final RegistryObject<SoundEvent> NUKE_FIRE_WIND = register("nuke.fire_wind");
   public static final RegistryObject<SoundEvent> NUKE_COLLAPSE = register("nuke.collapse");
   public static final RegistryObject<SoundEvent> NUKE_COUNTDOWN_MUSIC = register("nuke.countdown_music");
   public static final RegistryObject<SoundEvent> NUKE_DETONATION_MUSIC = register("nuke.detonation_music");
   public static final RegistryObject<SoundEvent> GEIGER_CLICK = register("geiger.click");
   public static final RegistryObject<SoundEvent> GRID_FAIL = register("grid.fail");
   public static final RegistryObject<SoundEvent> GRID_POWER_DOWN = register("grid.power_down");
   public static final RegistryObject<SoundEvent> GRID_POWER_UP = register("grid.power_up");
   public static final RegistryObject<SoundEvent> GRID_HUM = register("grid.hum");
   public static final RegistryObject<SoundEvent> GRID_SPARK = register("grid.spark");

   private ModSounds() {
   }

   private static RegistryObject<SoundEvent> register(String var0) {
      return REGISTER.register(var0, () -> SoundEvent.createVariableRangeEvent(Inbound.id(var0)));
   }
}
