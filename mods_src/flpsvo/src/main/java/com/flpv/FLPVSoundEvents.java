package com.flpv;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class FLPVSoundEvents {
   public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "flpv");
   public static final RegistryObject<SoundEvent> ON_SOUND_EVENT = SOUND_EVENTS.register(
      "walkietalkie_on", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "walkietalkie_on"))
   );
   public static final RegistryObject<SoundEvent> OFF_SOUND_EVENT = SOUND_EVENTS.register(
      "walkietalkie_off", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "walkietalkie_off"))
   );
   public static final RegistryObject<SoundEvent> EQUIP_SOUND_EVENT = SOUND_EVENTS.register(
      "equip", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "equip"))
   );
   public static final RegistryObject<SoundEvent> CLOTH4_SOUND_EVENT = SOUND_EVENTS.register(
      "cloth4", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "cloth4"))
   );
   public static final RegistryObject<SoundEvent> CLICK_SOUND_EVENT = SOUND_EVENTS.register(
      "click", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "click"))
   );
   public static final RegistryObject<SoundEvent> MAPCLICK = SOUND_EVENTS.register(
      "mapclick", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "mapclick"))
   );
   public static final RegistryObject<SoundEvent> SCOPE_ZOOM_IN = SOUND_EVENTS.register(
      "scope_zoom_in", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "scope_zoom_in"))
   );
   public static final RegistryObject<SoundEvent> SCOPE_ZOOM_OUT = SOUND_EVENTS.register(
      "scope_zoom_out", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "scope_zoom_out"))
   );
   public static final RegistryObject<SoundEvent> PLACEMENT = SOUND_EVENTS.register(
      "placement", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "placement"))
   );
   public static final RegistryObject<SoundEvent> DIG = SOUND_EVENTS.register("dig", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "dig")));
   public static final RegistryObject<SoundEvent> RADIAL_CLICK = SOUND_EVENTS.register(
      "radial_click", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "radial_click"))
   );
   public static final RegistryObject<SoundEvent> SELECT = SOUND_EVENTS.register("select", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "select")));
   public static final RegistryObject<SoundEvent> UI_HOVER = SOUND_EVENTS.register(
      "ui.hover", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "ui.hover"))
   );
   public static final RegistryObject<SoundEvent> UI_CLICK = SOUND_EVENTS.register(
      "ui.click", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "ui.click"))
   );
   public static final RegistryObject<SoundEvent> UI_CONFIRM = SOUND_EVENTS.register(
      "ui.confirm", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "ui.confirm"))
   );
   public static final RegistryObject<SoundEvent> UI_STEP = SOUND_EVENTS.register(
      "ui.step", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "ui.step"))
   );
   public static final RegistryObject<SoundEvent> UI_AMBIENT = SOUND_EVENTS.register(
      "ui.ambient", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "ui.ambient"))
   );
   public static final RegistryObject<SoundEvent> MENU_MUSIC = SOUND_EVENTS.register(
      "menu_music", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "menu_music"))
   );
   public static final RegistryObject<SoundEvent> AIRSTRIKE_FLYBY = SOUND_EVENTS.register(
      "airstrike_flyby", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "airstrike_flyby"))
   );
   public static final RegistryObject<SoundEvent> AIRSTRIKE_INCOMING_CLOSE = SOUND_EVENTS.register(
      "airstrike_incoming_close", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "airstrike_incoming_close"))
   );
   public static final RegistryObject<SoundEvent> AIRSTRIKE_MISSILE_ROAR = SOUND_EVENTS.register(
      "airstrike_missile_roar", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "airstrike_missile_roar"))
   );
   public static final RegistryObject<SoundEvent> AIRSTRIKE_BOOM_CORE = SOUND_EVENTS.register(
      "airstrike_boom_core", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "airstrike_boom_core"))
   );
   public static final RegistryObject<SoundEvent> AIRSTRIKE_BOOM_PLANE = SOUND_EVENTS.register(
      "airstrike_boom_plane", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "airstrike_boom_plane"))
   );
   public static final RegistryObject<SoundEvent> AIRSTRIKE_BOOM_MORTAR = SOUND_EVENTS.register(
      "airstrike_boom_mortar", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "airstrike_boom_mortar"))
   );
   public static final RegistryObject<SoundEvent> AIRSTRIKE_BOOM_MAIN = SOUND_EVENTS.register(
      "airstrike_boom_main", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "airstrike_boom_main"))
   );
   public static final RegistryObject<SoundEvent> AIRSTRIKE_BOOM_ECHO = SOUND_EVENTS.register(
      "airstrike_boom_echo", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "airstrike_boom_echo"))
   );
   public static final RegistryObject<SoundEvent> AIRSTRIKE_BOOM_DISTANT = SOUND_EVENTS.register(
      "airstrike_boom_distant", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "airstrike_boom_distant"))
   );
   public static final RegistryObject<SoundEvent> AIRSTRIKE_DEBRIS = SOUND_EVENTS.register(
      "airstrike_debris", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "airstrike_debris"))
   );
   public static final RegistryObject<SoundEvent> AIRSTRIKE_RING = SOUND_EVENTS.register(
      "airstrike_ring", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "airstrike_ring"))
   );
   public static final RegistryObject<SoundEvent> C4_PHONE_BEEP = SOUND_EVENTS.register(
      "c4_phone_beep", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "c4_phone_beep"))
   );
   public static final RegistryObject<SoundEvent> SIREN_TONE_HI = SOUND_EVENTS.register(
      "siren_tone_hi", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "siren_tone_hi"))
   );
   public static final RegistryObject<SoundEvent> SIREN_TONE_LO = SOUND_EVENTS.register(
      "siren_tone_lo", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "siren_tone_lo"))
   );
   public static final RegistryObject<SoundEvent> LATHE_RUN = SOUND_EVENTS.register(
      "lathe_run", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "lathe_run"))
   );
   public static final RegistryObject<SoundEvent> LATHE_CUT = SOUND_EVENTS.register(
      "lathe_cut", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "lathe_cut"))
   );
   public static final RegistryObject<SoundEvent> SAW_RUN = SOUND_EVENTS.register(
      "saw_run", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "saw_run"))
   );
   public static final RegistryObject<SoundEvent> SAW_CUT = SOUND_EVENTS.register(
      "saw_cut", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "saw_cut"))
   );

   public static void register(IEventBus var0) {
      SOUND_EVENTS.register(var0);
   }
}
