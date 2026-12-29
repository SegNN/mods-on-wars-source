package com.irondrone.registry;

import com.irondrone.IronDrone;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> REGISTRY = DeferredRegister.create(Registries.SOUND_EVENT, "irondrone");
    public static final DeferredHolder<SoundEvent, SoundEvent> GERAN_ENGINE = register("geran_engine");
    public static final DeferredHolder<SoundEvent, SoundEvent> GERAN_ENGINE_FAR = register("geran_engine_far");
    public static final DeferredHolder<SoundEvent, SoundEvent> BANDEROL_ENGINE = register("banderol_engine");
    public static final DeferredHolder<SoundEvent, SoundEvent> BANDEROL_ENGINE_FAR = register("banderol_engine_far");
    public static final DeferredHolder<SoundEvent, SoundEvent> BANDEROL_ENGINE_WHISTLE = register("banderol_engine_whistle");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRUISE_ENGINE = register("cruise_engine");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRUISE_ENGINE_FAR = register("cruise_engine_far");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRUISE_ENGINE_WHISTLE = register("cruise_engine_whistle");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRUISE_FLYBY = register("cruise_flyby");
    public static final DeferredHolder<SoundEvent, SoundEvent> JET_ENGINE = register("jet_engine");
    public static final DeferredHolder<SoundEvent, SoundEvent> JET_ENGINE_FAR = register("jet_engine_far");
    public static final DeferredHolder<SoundEvent, SoundEvent> JET_FLYBY = register("jet_flyby");
    public static final DeferredHolder<SoundEvent, SoundEvent> STINGER_LAUNCH = register("stinger_launch");
    public static final DeferredHolder<SoundEvent, SoundEvent> STINGER_LAUNCH_FAR = register("stinger_launch_far");
    public static final DeferredHolder<SoundEvent, SoundEvent> GERAN4_ENGINE = register("geran4_engine");
    public static final DeferredHolder<SoundEvent, SoundEvent> GERAN4_ENGINE_FAR = register("geran4_engine_far");
    public static final DeferredHolder<SoundEvent, SoundEvent> GERAN4_ENGINE_WHISTLE = register("geran4_engine_whistle");
    public static final DeferredHolder<SoundEvent, SoundEvent> HORNET_ENGINE = register("hornet_engine");
    public static final DeferredHolder<SoundEvent, SoundEvent> HORNET_ENGINE_FAR = register("hornet_engine_far");
    public static final DeferredHolder<SoundEvent, SoundEvent> P1_SUN_ENGINE = register("p1_sun_engine");
    public static final DeferredHolder<SoundEvent, SoundEvent> P1_SUN_ENGINE_FAR = register("p1_sun_engine_far");
    public static final DeferredHolder<SoundEvent, SoundEvent> YOLKA_SPIN = register("yolka_spin");
    public static final DeferredHolder<SoundEvent, SoundEvent> YOLKA_LAUNCH = register("yolka_launch");
    public static final DeferredHolder<SoundEvent, SoundEvent> YOLKA_ENGINE = register("yolka_engine");
    public static final DeferredHolder<SoundEvent, SoundEvent> YOLKA_ENGINE_FAR = register("yolka_engine_far");
    public static final boolean YOLKA_OWN = false;
    public static final DeferredHolder<SoundEvent, SoundEvent> EXPLOSION = register("explosion");
    public static final DeferredHolder<SoundEvent, SoundEvent> EXPLOSION_FAR = register("explosion_far");
    public static final DeferredHolder<SoundEvent, SoundEvent> EXPLOSION_POP = register("explosion_pop");
    public static final DeferredHolder<SoundEvent, SoundEvent> EXPLOSION_POP_FAR = register("explosion_pop_far");
    public static final DeferredHolder<SoundEvent, SoundEvent> INTERCEPT = register("intercept");
    public static final DeferredHolder<SoundEvent, SoundEvent> INTERCEPT_FAR = register("intercept_far");
    public static final DeferredHolder<SoundEvent, SoundEvent> STRELA_LAUNCH = register("strela_launch");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRONE_LAUNCH = register("drone_launch");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRONE_LAUNCH_FAR = register("drone_launch_far");
    public static final DeferredHolder<SoundEvent, SoundEvent> STRELA_LAUNCH_FAR = register("strela_launch_far");
    public static final DeferredHolder<SoundEvent, SoundEvent> STRELA_MOTOR = register("strela_motor");
    public static final DeferredHolder<SoundEvent, SoundEvent> STRELA_MOTOR_FAR = register("strela_motor_far");
    public static final DeferredHolder<SoundEvent, SoundEvent> CANNON_SHOT = register("cannon_shot");
    public static final DeferredHolder<SoundEvent, SoundEvent> CANNON_SHOT_FAR = register("cannon_shot_far");
    public static final DeferredHolder<SoundEvent, SoundEvent> CANNON_TAIL = register("cannon_tail");
    public static final DeferredHolder<SoundEvent, SoundEvent> CANNON_TAIL_FAR = register("cannon_tail_far");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKYNEX_SHOT = register("skynex_shot");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKYNEX_SHOT_FAR = register("skynex_shot_far");
    public static final DeferredHolder<SoundEvent, SoundEvent> M2_SHOT = register("m2_shot");
    public static final DeferredHolder<SoundEvent, SoundEvent> M2_SHOT_FAR = register("m2_shot_far");
    public static final DeferredHolder<SoundEvent, SoundEvent> M2_TAIL = register("m2_tail");
    public static final DeferredHolder<SoundEvent, SoundEvent> M2_TAIL_FAR = register("m2_tail_far");
    public static final DeferredHolder<SoundEvent, SoundEvent> DERIVATSIYA_SHOT = register("derivatsiya_shot");
    public static final DeferredHolder<SoundEvent, SoundEvent> DERIVATSIYA_SHOT_FAR = register("derivatsiya_shot_far");
    public static final DeferredHolder<SoundEvent, SoundEvent> DERIVATSIYA_ENGINE = register("derivatsiya_engine");
    public static final DeferredHolder<SoundEvent, SoundEvent> AIRBURST = register("airburst");
    public static final DeferredHolder<SoundEvent, SoundEvent> AIRBURST_FAR = register("airburst_far");
    public static final DeferredHolder<SoundEvent, SoundEvent> SILENT = register("silent");
    public static final DeferredHolder<SoundEvent, SoundEvent> HIMARS_LAUNCH = register("himars_launch");
    public static final DeferredHolder<SoundEvent, SoundEvent> HIMARS_LAUNCH_FAR = register("himars_launch_far");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOWITZER_SHOT = register("howitzer_shot");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOWITZER_SHOT_FAR = register("howitzer_shot_far");
    public static final DeferredHolder<SoundEvent, SoundEvent> TOR_LAUNCH = register("tor_launch");
    public static final DeferredHolder<SoundEvent, SoundEvent> TOR_LAUNCH_FAR = register("tor_launch_far");
    public static final DeferredHolder<SoundEvent, SoundEvent> ROLAND_LAUNCH = register("roland_launch");
    public static final DeferredHolder<SoundEvent, SoundEvent> ROLAND_LAUNCH_FAR = register("roland_launch_far");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELL_WHISTLE = register("shell_whistle");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELL_EXPLOSION = register("shell_explosion");
    public static final DeferredHolder<SoundEvent, SoundEvent> CONCUSSION_RINGING = register("concussion_ringing");
    public static final DeferredHolder<SoundEvent, SoundEvent> SIREN_WAIL = register("siren_wail");
    public static final DeferredHolder<SoundEvent, SoundEvent> SIREN_YELLOW = register("siren_yellow");
    public static final DeferredHolder<SoundEvent, SoundEvent> SIREN_RADIATION = register("siren_radiation");
    public static final DeferredHolder<SoundEvent, SoundEvent> SIREN_ARTILLERY = register("siren_artillery");
    public static final DeferredHolder<SoundEvent, SoundEvent> SIREN_STREET = register("siren_street");
    public static final DeferredHolder<SoundEvent, SoundEvent> SIREN_CHEMICAL = register("siren_chemical");
    public static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> SIREN_VOICE = new HashMap<>();

    private ModSounds() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return REGISTRY.register(name, () -> SoundEvent.createVariableRangeEvent(IronDrone.id(name)));
    }

    static {
        for (String alert : new String[]{"yellow", "red_missile", "red_ballistic", "nuclear", "radiation", "artillery", "street", "chemical", "green"}) {
            for (String lang : new String[]{"ru", "en"}) {
                SIREN_VOICE.put(alert + "_" + lang, register("siren_voice_" + alert + "_" + lang));
            }
        }
    }
}
