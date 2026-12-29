package com.irondrone.entity;

import com.irondrone.client.ClientHooks;
import com.irondrone.item.VehicleItem;
import com.irondrone.network.DistantSoundPayload;
import com.irondrone.registry.ModItems;
import com.irondrone.registry.ModParticles;
import com.irondrone.registry.ModSounds;
import java.util.Arrays;
import java.util.UUID;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.MoveFunction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animation.keyframe.event.builtin.AutoPlayingSoundKeyframeHandler;
import software.bernie.geckolib.util.GeckoLibUtil;

public class ArmyTruckEntity extends WheeledVehicle implements GeoEntity, Packable {
    private static final WheeledVehicle.Axles KAMAZ_AXLES = new WheeledVehicle.Axles(
        new double[]{2.5, -1.1875, -2.5}, new double[]{1.0, 0.0, 0.0}, 1.0, 0.625, 32.0F
    );
    private static final Vec3[] KAMAZ_CAB = new Vec3[]{new Vec3(-0.6875, 1.5375, 2.625), new Vec3(0.6875, 1.5375, 2.625)};
    private static final WheeledVehicle.Axles MAN_AXLES = new WheeledVehicle.Axles(
        new double[]{3.25, 1.45, -2.0, -3.4}, new double[]{1.0, 0.6, 0.0, 0.0}, 1.03125, 0.625, 30.0F
    );
    private static final Vec3[] MAN_CAB = new Vec3[]{new Vec3(-0.6, 1.7125000000000001, 2.93125), new Vec3(0.6, 1.7125000000000001, 2.93125)};
    private static final Vec3[] KAMAZ_CONSOLES = new Vec3[]{
        new Vec3(-0.46875, 1.7437500000000001, 0.0625),
        new Vec3(-0.46875, 1.7437500000000001, -1.81875),
        new Vec3(0.46875, 1.7437500000000001, 0.0625),
        new Vec3(0.46875, 1.7437500000000001, -1.81875)
    };
    private static final Vec3[] MAN_CONSOLES = new Vec3[]{new Vec3(-0.5, 1.8625000000000003, 0.34375), new Vec3(0.5, 1.8625000000000003, 0.34375)};
    private static final ArmyTruckEntity.Door[] KAMAZ_DOORS = new ArmyTruckEntity.Door[]{
        new ArmyTruckEntity.Door(new AABB(-1.34, 1.5, 2.5, -1.09, 2.69, 3.5), "cab_door_l"),
        new ArmyTruckEntity.Door(new AABB(1.09, 1.5, 2.5, 1.34, 2.69, 3.5), "cab_door_r")
    };
    private static final AABB KAMAZ_TAILGATE = new AABB(-1.26, 1.44, -4.7, 1.26, 1.94, -4.5);
    private static final AABB KAMAZ_TENT = new AABB(-1.2, 1.44, -4.75, 1.2, 3.1, -4.45);
    private static final AABB KAMAZ_KP_DOOR = new AABB(-0.47, 1.4, -4.4, 0.44, 3.25, -4.1);
    private static final ArmyTruckEntity.Door[] MAN_DOORS = new ArmyTruckEntity.Door[]{
        new ArmyTruckEntity.Door(new AABB(-1.37, 1.55, 2.86, -1.03, 3.1, 3.99), "cab_door_l"),
        new ArmyTruckEntity.Door(new AABB(1.03, 1.55, 2.86, 1.37, 3.1, 3.99), "cab_door_r")
    };
    private static final WheeledVehicle.Axles HMMWV_AXLES = new WheeledVehicle.Axles(
        new double[]{1.6875, -1.6875}, new double[]{1.0, 0.0}, 0.9375, 0.46875, 32.0F
    );
    private static final GroundVehicle.Body HMMWV_BODY = new GroundVehicle.Body(
        2.5625, 2.9375, 1.15625, 1.95F, 5, 2.0, 1.15, 0.28, 0.018, 0.05, 0.985, 0.002, 38.0
    );
    private static final Vec3[] HMMWV_SEATS = new Vec3[]{
        new Vec3(-0.71875, 0.475, 0.0625), new Vec3(0.71875, 0.475, 0.0625), new Vec3(-0.71875, 0.475, -0.6875), new Vec3(0.71875, 0.475, -0.6875)
    };
    private static final ArmyTruckEntity.Door[] HMMWV_DOORS = new ArmyTruckEntity.Door[]{
        new ArmyTruckEntity.Door(new AABB(-1.2, 0.56, -0.125, -0.95, 1.69, 0.75), "door_fl"),
        new ArmyTruckEntity.Door(new AABB(0.95, 0.56, -0.125, 1.2, 1.69, 0.75), "door_fr"),
        new ArmyTruckEntity.Door(new AABB(-1.2, 0.56, -0.875, -0.95, 1.69, -0.19), "door_rl"),
        new ArmyTruckEntity.Door(new AABB(0.95, 0.56, -0.875, 1.2, 1.69, -0.19), "door_rr"),
        new ArmyTruckEntity.Door(new AABB(-0.75, 0.75, -2.95, 0.75, 1.45, -2.42), "trunk")
    };
    private static final WheeledVehicle.Axles TIGR_AXLES = new WheeledVehicle.Axles(
        new double[]{1.65625, -1.65625}, new double[]{1.0, 0.0}, 0.921875, 0.53125, 32.0F
    );
    private static final GroundVehicle.Body TIGR_BODY = new GroundVehicle.Body(
        2.6875, 2.875, 1.15625, 2.2F, 6, 2.4, 1.1, 0.28, 0.016, 0.045, 0.985, 0.002, 35.0
    );
    private static final Vec3[] TIGR_SEATS = new Vec3[]{
        new Vec3(-0.5625, 0.725, 0.1875), new Vec3(0.5625, 0.725, 0.1875), new Vec3(-0.5625, 0.725, -0.625), new Vec3(0.5625, 0.725, -0.625)
    };
    private static final ArmyTruckEntity.Door[] TIGR_DOORS = new ArmyTruckEntity.Door[]{
        new ArmyTruckEntity.Door(new AABB(-1.15, 0.69, 0.0, -0.95, 2.0, 0.94), "door_fl"),
        new ArmyTruckEntity.Door(new AABB(0.95, 0.69, 0.0, 1.15, 2.0, 0.94), "door_fr"),
        new ArmyTruckEntity.Door(new AABB(-1.15, 0.69, -1.06, -0.95, 2.0, -0.06), "door_rl"),
        new ArmyTruckEntity.Door(new AABB(0.95, 0.69, -1.06, 1.15, 2.0, -0.06), "door_rr"),
        new ArmyTruckEntity.Door(new AABB(-1.05, 0.9, -3.0, 1.05, 2.02, -2.38), new AABB(-0.9, 0.96, -2.6, 0.9, 1.93, -2.4), "rear_door")
    };
    private static final int[] TIGR_SEAT_DOORS = new int[]{0, 1, 2, 3};
    private static final WheeledVehicle.Axles TYPHOON_AXLES = new WheeledVehicle.Axles(
        new double[]{2.34375, 0.34375, -2.34375}, new double[]{1.0, 0.0, 0.0}, 1.03125, 0.6875, 32.0F
    );
    private static final GroundVehicle.Body TYPHOON_BODY = new GroundVehicle.Body(
        4.0625, 4.075, 1.21875, 2.8F, 8, 3.1, 0.95, 0.22, 0.011, 0.035, 0.985, 0.002, 32.0
    );
    private static final Vec3[] TYPHOON_SEATS = typhoonSeats();
    private static final int[] TYPHOON_SEAT_DOORS = new int[]{0, 1, 1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2};
    private static final ArmyTruckEntity.Door[] TYPHOON_DOORS = new ArmyTruckEntity.Door[]{
        new ArmyTruckEntity.Door(new AABB(-1.25, 1.75, 2.75, -1.0, 2.69, 3.5), "door_l"),
        new ArmyTruckEntity.Door(new AABB(1.0, 1.75, 2.75, 1.25, 2.69, 3.5), "door_r"),
        new ArmyTruckEntity.Door(new AABB(-0.66, 1.2, -4.15, 0.66, 2.69, -3.75), "rear_door")
    };
    private static final WheeledVehicle.Axles HIMARS_AXLES = new WheeledVehicle.Axles(
        new double[]{2.5, -1.3125, -2.75}, new double[]{1.0, 0.0, 0.0}, 1.03125, 0.6875, 30.0F
    );
    private static final GroundVehicle.Body HIMARS_BODY = new GroundVehicle.Body(4.25, 4.0625, 1.28, 3.2F, 10, 3.1, 0.8, 0.2, 0.011, 0.028, 0.985, 0.002, 30.0);
    private static final Vec3[] HIMARS_CAB = new Vec3[]{new Vec3(-0.45625, 1.5375, 2.8125), new Vec3(0.45625, 1.5375, 2.8125)};
    private static final ArmyTruckEntity.Door[] HIMARS_DOORS = new ArmyTruckEntity.Door[]{
        new ArmyTruckEntity.Door(new AABB(-1.35, 1.62, 2.56, -1.0, 2.88, 3.44), "cab_door_l"),
        new ArmyTruckEntity.Door(new AABB(1.0, 1.62, 2.56, 1.35, 2.88, 3.44), "cab_door_r")
    };
    private static final WheeledVehicle.Axles TORNADO_AXLES = new WheeledVehicle.Axles(
        new double[]{3.375, 1.1875, -2.0625, -4.25}, new double[]{1.0, 0.6, 0.0, 0.0}, 1.25, 0.75, 26.0F
    );
    private static final WheeledVehicle.Axles MAZ543_AXLES = new WheeledVehicle.Axles(
        new double[]{3.5, 1.3125, -1.9375, -4.125}, new double[]{1.0, 0.6, 0.0, 0.0}, 1.1875, 0.78125, 26.0F
    );
    private static final GroundVehicle.Body S300_RADAR_BODY = new GroundVehicle.Body(
        6.09375, 7.125, 1.55, 3.9F, 14, 3.9, 0.7, 0.2, 0.009, 0.026, 0.985, 0.002, 30.0
    );
    private static final Vec3[] S300_RADAR_CAB = new Vec3[]{new Vec3(-1.015625, 1.5375, 4.9375), new Vec3(-1.015625, 1.725, 3.875)};
    private static final GroundVehicle.Body TORNADO_BODY = new GroundVehicle.Body(6.375, 6.25, 1.6, 3.2F, 14, 3.3, 0.75, 0.2, 0.009, 0.026, 0.985, 0.002, 30.0);
    private static final Vec3[] TORNADO_CAB = new Vec3[]{new Vec3(-1.0, 1.6, 5.21875), new Vec3(-1.0, 1.6, 4.34375)};
    private static final GroundVehicle.Body REPELLENT_BODY = new GroundVehicle.Body(
        4.8125, 4.8125, 1.25, 3.4F, 10, 4.2, 0.75, 0.18, 0.01, 0.028, 0.985, 0.002, 30.0
    );
    private static final WheeledVehicle.Axles REPELLENT_AXLES = new WheeledVehicle.Axles(
        new double[]{3.375, 1.5, -1.9375, -3.3125}, new double[]{1.0, 0.6, 0.0, 0.0}, 1.03125, 0.625, 32.0F
    );
    private static final Vec3[] REPELLENT_CAB = new Vec3[]{new Vec3(-0.6875, 1.5375, 3.5), new Vec3(0.6875, 1.5375, 3.5)};
    private static final Vec3[] REPELLENT_OPERATOR = new Vec3[]{new Vec3(-0.5, 1.9125, -1.625)};
    private static final ArmyTruckEntity.Door[] REPELLENT_DOORS = new ArmyTruckEntity.Door[]{
        new ArmyTruckEntity.Door(new AABB(-1.34, 1.5, 3.37, -1.09, 2.69, 4.38), "cab_door_l"),
        new ArmyTruckEntity.Door(new AABB(1.09, 1.5, 3.37, 1.34, 2.69, 4.38), "cab_door_r")
    };
    private static final AABB REPELLENT_BODY_DOOR = new AABB(1.09, 1.62, -2.44, 1.34, 3.25, -1.62);
    private static final ArmyTruckEntity.Door[] S300_RADAR_DOORS = new ArmyTruckEntity.Door[]{
        new ArmyTruckEntity.Door(new AABB(-1.7, 1.69, 4.5, -1.35, 3.06, 5.7), "cab_door_l")
    };
    private static final ArmyTruckEntity.Door[] TORNADO_DOORS = new ArmyTruckEntity.Door[]{
        new ArmyTruckEntity.Door(new AABB(-1.65, 1.45, 4.75, -1.35, 2.75, 5.65), "cab_door_l1"),
        new ArmyTruckEntity.Door(new AABB(-1.65, 1.45, 3.85, -1.35, 2.75, 4.7), "cab_door_l2"),
        new ArmyTruckEntity.Door(new AABB(1.05, 1.8, 1.95, 1.35, 3.0, 3.3), "cab_door_r")
    };
    private static final WheeledVehicle.Axles NEPTUNE_AXLES = new WheeledVehicle.Axles(
        new double[]{3.4375, 1.4375, -1.9375, -3.375}, new double[]{1.0, 0.6, 0.0, 0.0}, 1.03125, 0.6875, 28.0F
    );
    private static final GroundVehicle.Body NEPTUNE_BODY = new GroundVehicle.Body(5.125, 4.5, 1.28, 3.6F, 12, 3.6, 0.75, 0.2, 0.01, 0.027, 0.985, 0.002, 30.0);
    private static final Vec3[] NEPTUNE_CAB = new Vec3[]{new Vec3(-0.5, 1.475, 3.8125), new Vec3(0.5, 1.475, 3.8125)};
    private static final ArmyTruckEntity.Door[] NEPTUNE_DOORS = new ArmyTruckEntity.Door[]{
        new ArmyTruckEntity.Door(new AABB(-1.45, 1.5, 3.75, -1.15, 2.6, 4.65), "cab_door_l"),
        new ArmyTruckEntity.Door(new AABB(1.15, 1.5, 3.75, 1.45, 2.6, 4.65), "cab_door_r")
    };
    private static final WheeledVehicle.Axles ISKANDER_AXLES = new WheeledVehicle.Axles(
        new double[]{3.25, 1.0625, -2.375, -4.5625}, new double[]{1.0, 0.6, 0.0, 0.0}, 1.1875, 0.78125, 26.0F
    );
    private static final GroundVehicle.Body ISKANDER_BODY = new GroundVehicle.Body(
        6.46875, 6.3125, 1.55, 3.3F, 14, 3.3, 0.7, 0.2, 0.009, 0.026, 0.985, 0.002, 30.0
    );
    private static final Vec3[] ISKANDER_CAB = new Vec3[]{new Vec3(-0.75, 1.6625, 5.1875), new Vec3(0.75, 1.6625, 5.1875)};
    private static final ArmyTruckEntity.Door[] ISKANDER_DOORS = new ArmyTruckEntity.Door[]{
        new ArmyTruckEntity.Door(new AABB(-1.7, 1.35, 4.7, -1.4, 2.95, 5.9), "cab_door_l"),
        new ArmyTruckEntity.Door(new AABB(1.4, 1.35, 4.7, 1.7, 2.95, 5.9), "cab_door_r")
    };
    private static final WheeledVehicle.Axles TOS2_AXLES = new WheeledVehicle.Axles(
        new double[]{3.5, -1.5625, -3.0625}, new double[]{1.0, 0.0, 0.0}, 1.03125, 0.6875, 30.0F
    );
    private static final GroundVehicle.Body TOS2_BODY = new GroundVehicle.Body(5.25, 5.125, 1.3, 3.2F, 11, 3.4, 0.78, 0.2, 0.01, 0.027, 0.985, 0.002, 30.0);
    private static final Vec3[] TOS2_CAB = new Vec3[]{new Vec3(-0.625, 1.6625, 2.40625), new Vec3(0.625, 1.6625, 2.40625)};
    private static final ArmyTruckEntity.Door[] TOS2_DOORS = new ArmyTruckEntity.Door[]{
        new ArmyTruckEntity.Door(new AABB(-1.45, 1.5, 1.8, -1.1, 2.95, 2.85), "cab_door_l"),
        new ArmyTruckEntity.Door(new AABB(1.1, 1.5, 1.8, 1.45, 2.95, 2.85), "cab_door_r")
    };
    private static final AABB MAN_TAILGATE = new AABB(-1.25, 1.75, -5.15, 1.25, 2.31, -4.95);
    private static final AABB MAN_TENT = new AABB(-1.3, 1.75, -5.2, 1.3, 3.4, -4.95);
    private static final AABB MAN_KP_DOOR = new AABB(1.15, 1.66, -3.63, 1.4, 3.06, -2.75);
    private static final WheeledVehicle.Axles MAN_HX_AXLES = new WheeledVehicle.Axles(
        new double[]{3.625, 1.75, -1.75, -3.25}, new double[]{1.0, 0.6, 0.0, 0.0}, 1.0625, 0.6875, 30.0F
    );
    private static final Vec3[] MAN_HX_CAB = new Vec3[]{new Vec3(-0.6875, 1.9, 3.90625), new Vec3(0.6875, 1.9, 3.90625)};
    private static final ArmyTruckEntity.Door[] MAN_HX_DOORS = new ArmyTruckEntity.Door[]{
        new ArmyTruckEntity.Door(new AABB(-1.42, 1.69, 3.75, -1.07, 3.25, 4.88), "cab_door_l"),
        new ArmyTruckEntity.Door(new AABB(1.07, 1.69, 3.75, 1.42, 3.25, 4.88), "cab_door_r")
    };
    private static final WheeledVehicle.Axles HEMTT_AXLES = new WheeledVehicle.Axles(
        new double[]{2.9375, 1.5, -1.75, -3.125}, new double[]{1.0, 0.6, 0.0, 0.0}, 1.0625, 0.6875, 30.0F
    );
    private static final GroundVehicle.Body PATRIOT_RADAR_BODY = new GroundVehicle.Body(
        5.125, 4.5, 1.3, 3.0F, 6, 3.4, 0.75, 0.2, 0.009, 0.028, 0.985, 0.002, 30.0
    );
    private static final GroundVehicle.Body HEMTT_KP_BODY = new GroundVehicle.Body(5.125, 5.0, 1.3, 3.7F, 10, 4.7, 0.8, 0.2, 0.011, 0.028, 0.985, 0.002, 32.0);
    private static final Vec3[] HEMTT_CAB = new Vec3[]{new Vec3(-0.7625, 1.56875, 3.875), new Vec3(0.7625, 1.56875, 3.875)};
    private static final Vec3[] HEMTT_CONSOLES = new Vec3[]{new Vec3(-0.5, 1.8625000000000003, -1.59375), new Vec3(0.5, 1.8625000000000003, -1.59375)};
    private static final ArmyTruckEntity.Door[] HEMTT_DOORS = new ArmyTruckEntity.Door[]{
        new ArmyTruckEntity.Door(new AABB(-1.4, 1.31, 3.56, -1.05, 2.63, 4.56), "cab_door_l"),
        new ArmyTruckEntity.Door(new AABB(1.05, 1.31, 3.56, 1.4, 2.63, 4.56), "cab_door_r")
    };
    private static final AABB HEMTT_KP_DOOR = new AABB(-0.875, 1.66, -4.78, -0.125, 3.16, -4.55);
    private static final float ROLLOVER_DAMAGE = 0.15F;
    private static final float BLAST_FACTOR = 2.0F;
    public static final int WRECK_TICKS = 3600;
    public static final int LEFT = 0;
    public static final int RIGHT = 1;
    public static final int REAR = 2;
    private static final int DOORS = 8;
    private static final int DOOR_TICKS = 30;
    private static final int SHUT_BEHIND = 15;
    private static final int LEFT_OPEN = 200;
    private static final double SEAT_HALF = 0.3;
    private static final double SEAT_BELOW = 0.5;
    private static final double SEAT_ABOVE = 0.45;
    public static final byte EVENT_DESTROYED = 84;
    private static final EntityDataAccessor<Float> DATA_HEALTH = SynchedEntityData.defineId(ArmyTruckEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<CompoundTag> DATA_SEATS = SynchedEntityData.defineId(ArmyTruckEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Byte> DATA_DOORS = SynchedEntityData.defineId(ArmyTruckEntity.class, EntityDataSerializers.BYTE);
    public final ArmyTruckEntity.Kind kind;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    @Nullable
    private UUID owner;
    private float health;
    private final int[] shutAt = new int[8];
    private final boolean[] doorUsed = new boolean[8];
    private byte doorsSeen;
    public static final int CONSOLES = 0;
    public static final int WHEEL = 1;
    public static final int PASSENGERS = 2;
    private static final Vec3[] KAMAZ_HEADLAMPS = new Vec3[]{new Vec3(-0.90625, 1.46875, 3.8125), new Vec3(0.90625, 1.46875, 3.8125)};
    private static final Vec3[] KAMAZ_TAILLAMPS = new Vec3[]{new Vec3(-0.984375, 1.05625, -4.546875), new Vec3(0.984375, 1.05625, -4.546875)};
    private static final Vec3[] MAN_HEADLAMPS = new Vec3[]{
        new Vec3(-0.775, 0.86875, 4.1375), new Vec3(-0.9875, 0.86875, 4.1375), new Vec3(0.775, 0.86875, 4.1375), new Vec3(0.9875, 0.86875, 4.1375)
    };
    private static final Vec3[] MAN_TAILLAMPS = new Vec3[]{new Vec3(-0.96875, 0.65625, -5.525), new Vec3(0.96875, 0.65625, -5.525)};
    private static final Vec3 KAMAZ_EXHAUST = new Vec3(1.1125, 0.5875, 1.2375);
    private static final Vec3 MAN_EXHAUST = new Vec3(1.0, 3.325, 1.875);
    private static final Vec3[] MAN_HX_HEADLAMPS = new Vec3[]{
        new Vec3(-0.625, 1.03125, 5.375), new Vec3(-0.96875, 1.03125, 5.375), new Vec3(0.625, 1.03125, 5.375), new Vec3(0.96875, 1.03125, 5.375)
    };
    private static final Vec3[] MAN_HX_TAILLAMPS = new Vec3[]{new Vec3(-0.984375, 1.0875, -5.1625), new Vec3(0.984375, 1.0875, -5.1625)};
    private static final Vec3 MAN_HX_EXHAUST = new Vec3(-0.9375, 3.5, 1.9375);
    private static final Vec3[] HEMTT_HEADLAMPS = new Vec3[]{new Vec3(-0.8, 1.55, 5.1), new Vec3(0.8, 1.55, 5.1)};
    private static final Vec3 HEMTT_EXHAUST = new Vec3(-1.0, 2.75, 1.28125);
    private static final Vec3[] HMMWV_HEADLAMPS = new Vec3[]{new Vec3(-0.59375, 0.90625, 2.3125), new Vec3(0.59375, 0.90625, 2.3125)};
    private static final Vec3[] HMMWV_TAILLAMPS = new Vec3[]{new Vec3(-0.90625, 1.0, -2.5625), new Vec3(0.90625, 1.0, -2.5625)};
    private static final Vec3 HMMWV_EXHAUST = new Vec3(0.65625, 0.28125, -2.5625);
    private static final Vec3[] TIGR_HEADLAMPS = new Vec3[]{new Vec3(-0.71875, 1.09375, 2.5), new Vec3(0.71875, 1.09375, 2.5)};
    private static final Vec3[] TIGR_TAILLAMPS = new Vec3[]{new Vec3(-0.875, 0.84375, -2.5), new Vec3(0.875, 0.84375, -2.5)};
    private static final Vec3 TIGR_EXHAUST = new Vec3(0.59375, 0.46875, -2.5);
    private static final Vec3[] TYPHOON_HEADLAMPS = new Vec3[]{new Vec3(-0.84375, 1.15625, 4.125), new Vec3(0.84375, 1.15625, 4.125)};
    private static final Vec3[] TYPHOON_TAILLAMPS = new Vec3[]{new Vec3(-1.0, 1.28125, -3.9375), new Vec3(1.0, 1.28125, -3.9375)};
    private static final Vec3 TYPHOON_EXHAUST = new Vec3(0.25, 0.8125, -3.5625);
    private static final Vec3[] REPELLENT_HEADLAMPS = new Vec3[]{new Vec3(-0.90625, 1.46875, 4.6875), new Vec3(0.90625, 1.46875, 4.6875)};
    private static final Vec3[] REPELLENT_TAILLAMPS = new Vec3[]{new Vec3(-0.96875, 1.6875, -4.875), new Vec3(0.96875, 1.6875, -4.875)};
    private static final Vec3 REPELLENT_EXHAUST = new Vec3(0.8125, 0.5625, -0.8125);

    private static ArmyTruckEntity.Door[] rear(ArmyTruckEntity.Door[] cab, ArmyTruckEntity.Door back) {
        ArmyTruckEntity.Door[] all = Arrays.copyOf(cab, cab.length + 1);
        all[cab.length] = back;
        return all;
    }

    private static int[] cabAndBack(int seats) {
        int[] doors = new int[seats];

        for (int seat = 0; seat < seats; seat++) {
            doors[seat] = Math.min(seat, 2);
        }

        return doors;
    }

    private static int[] eachOwn(int seats) {
        int[] doors = new int[seats];
        int seat = 0;

        while (seat < seats) {
            doors[seat] = seat++;
        }

        return doors;
    }

    private static Vec3[] seats(Vec3[] cab, Vec3[] back) {
        Vec3[] all = Arrays.copyOf(cab, cab.length + back.length);
        System.arraycopy(back, 0, all, cab.length, back.length);
        return all;
    }

    private static Vec3[] typhoonSeats() {
        Vec3[] seats = new Vec3[13];
        seats[0] = new Vec3(-0.6875, 1.475, 2.84375);
        seats[1] = new Vec3(0.6875, 1.475, 2.84375);
        seats[2] = new Vec3(0.0, 1.475, 2.84375);
        double[] behind = new double[]{7.845, 19.67, 31.49, 43.31, 55.13};

        for (int k = 0; k < behind.length; k++) {
            seats[3 + k] = new Vec3(-0.5, 1.4125, -behind[k] / 16.0);
            seats[8 + k] = new Vec3(0.5, 1.4125, -behind[k] / 16.0);
        }

        return seats;
    }

    private static GroundVehicle.Body manHxBody(float height, double roof) {
        return new GroundVehicle.Body(5.375, 5.25, 1.3, height, 10, roof, 0.8, 0.2, 0.011, 0.028, 0.985, 0.002, 32.0);
    }

    private static GroundVehicle.Body kamazBody(float height, double roof) {
        return new GroundVehicle.Body(3.9375, 4.625, 1.25, height, 9, roof, 0.85, 0.2, 0.012, 0.03, 0.985, 0.002, 30.0);
    }

    private static GroundVehicle.Body manBody(float height, double roof) {
        return new GroundVehicle.Body(4.4625, 5.6625, 1.25, height, 10, roof, 0.8, 0.2, 0.011, 0.028, 0.985, 0.002, 32.0);
    }

    private static Vec3[] kamazBenches() {
        Vec3[] s = new Vec3[8];

        for (int i = 0; i < 4; i++) {
            double forward = -(i * 16) / 16.0;
            s[2 * i] = new Vec3(-1.03125, 1.81875, forward);
            s[2 * i + 1] = new Vec3(1.03125, 1.81875, forward);
        }

        return s;
    }

    private static Vec3[] manBenches() {
        Vec3[] s = new Vec3[8];

        for (int i = 0; i < 4; i++) {
            double forward = (4 - i * 20) / 16.0;
            s[2 * i] = new Vec3(-0.28125, 2.075, forward);
            s[2 * i + 1] = new Vec3(0.28125, 2.075, forward);
        }

        return s;
    }

    public ArmyTruckEntity(EntityType<? extends ArmyTruckEntity> type, Level level, ArmyTruckEntity.Kind kind) {
        this(type, level, kind, 0);
    }

    protected ArmyTruckEntity(EntityType<? extends ArmyTruckEntity> type, Level level, ArmyTruckEntity.Kind kind, int extraParts) {
        super(type, level, kind.body, kind.axles, true, kind.massHeight, extraParts);
        this.kind = kind;
        this.health = kind.maxHealth;
        this.suspension.steadyInTurns();
    }

    public void setOwner(@Nullable UUID owner) {
        this.owner = owner;
    }

    @Nullable
    public UUID owner() {
        return this.owner;
    }

    @Override
    protected void defineSynchedData(Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_HEALTH, 100.0F);
        builder.define(DATA_SEATS, new CompoundTag());
        builder.define(DATA_DOORS, (byte)0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_DOORS.equals(key) && this.doorUsed != null) {
            byte now = (Byte)this.entityData.get(DATA_DOORS);

            for (int door = 0; door < this.kind.doors.length; door++) {
                this.doorUsed[door] = this.doorUsed[door] | ((now ^ this.doorsSeen) >> door & 1) != 0;
            }

            this.doorsSeen = now;
        }
    }

    @Override
    public float integrity() {
        return Mth.clamp((Float)this.entityData.get(DATA_HEALTH) / this.kind.maxHealth, 0.0F, 1.0F);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            boolean drivingOff = Math.abs(this.speed()) > 0.12;

            for (int door = 0; door < this.kind.doors.length; door++) {
                if (this.shutAt[door] > 0 && this.tickCount >= this.shutAt[door] || drivingOff && this.doorOpen(door)) {
                    this.shutAt[door] = 0;
                    this.setDoor(door, false);
                }
            }

            if (this.isWreck() && this.wreckAge() > 3600L) {
                this.discard();
            }
        }
    }

    public boolean doorOpen(int door) {
        return ((Byte)this.entityData.get(DATA_DOORS) >> door & 1) != 0;
    }

    public void setDoor(int door, boolean open) {
        byte doors = (Byte)this.entityData.get(DATA_DOORS);
        this.entityData.set(DATA_DOORS, (byte)(open ? doors | 1 << door : doors & ~(1 << door)));
    }

    public int doorOf(int seat) {
        return seat < 0 ? -1 : this.kind.seatDoors[seat];
    }

    @Nullable
    protected ArmyTruckEntity.Use pick(Vec3 eye, Vec3 look) {
        Vec3 from = this.toHull(eye);
        Vec3 to = this.toHull(eye.add(look.scale(6.0)));
        ArmyTruckEntity.Use use = null;
        double best = Double.MAX_VALUE;

        for (int seat = 0; seat < this.kind.seats.length; seat++) {
            int door = this.doorOf(seat);
            AABB opening = this.kind.doors[door].opening();
            if (this.occupant(seat) < 0 && this.doorOpen(door)) {
                double at = hit(this.seatBox(seat), from, to);
                if (at < best && hit(opening, from, to) <= at) {
                    best = at;
                    use = new ArmyTruckEntity.Use(seat, door, true, at);
                }
            }
        }

        for (int door = 0; door < this.kind.doors.length; door++) {
            int seatx = !this.doorOpen(door) || use != null && use.door() == door ? -1 : this.freeSeatBehind(door);
            double at = seatx < 0 ? Double.MAX_VALUE : hit(this.kind.doors[door].opening(), from, to);
            if (at < best) {
                best = at;
                use = new ArmyTruckEntity.Use(seatx, door, true, at);
            }
        }

        for (int doorx = 0; doorx < this.kind.doors.length; doorx++) {
            AABB toggle = this.kind.doors[doorx].toggle();
            double at = this.doorOpen(doorx) ? Double.MAX_VALUE : hit(toggle, from, to);
            if (at < best) {
                best = at;
                use = new ArmyTruckEntity.Use(-1, doorx, true, at);
            }
        }

        if (use != null) {
            return use;
        } else {
            for (int doorxx = 0; doorxx < this.kind.doors.length; doorxx++) {
                AABB toggle = this.kind.doors[doorxx].toggle();
                double at = !this.doorOpen(doorxx) ? Double.MAX_VALUE : hit(toggle, from, to);
                if (at < best) {
                    best = at;
                    use = new ArmyTruckEntity.Use(-1, doorxx, false, at);
                }
            }

            return use;
        }
    }

    private AABB seatBox(int seat) {
        Vec3 s = this.kind.seats[seat];
        return new AABB(s.x - 0.3, s.y - 0.5, s.z - 0.3, s.x + 0.3, s.y + 0.45, s.z + 0.3);
    }

    private int freeSeatBehind(int door) {
        Vec3 c = this.kind.doors[door].opening().getCenter();
        int best = -1;
        double nearest = Double.MAX_VALUE;

        for (int seat = 0; seat < this.kind.seats.length; seat++) {
            double d = this.kind.seats[seat].distanceToSqr(c);
            if (this.doorOf(seat) == door && this.occupant(seat) < 0 && d < nearest) {
                nearest = d;
                best = seat;
            }
        }

        return best;
    }

    private void use(Player player, ArmyTruckEntity.Use use) {
        if (use.seat() >= 0) {
            this.board(player, use.seat());
        } else {
            this.setDoor(use.door(), use.open());
            this.shutAt[use.door()] = use.open() ? this.tickCount + 200 : 0;
        }
    }

    public boolean useAt(Player player, Vec3 eye, Vec3 look) {
        ArmyTruckEntity.Use use = this.pick(eye, look);
        if (use != null) {
            this.use(player, use);
        }

        return use != null;
    }

    protected boolean useOther(Player player, Vec3 from, Vec3 to, double nearer) {
        return false;
    }

    public boolean board(Player player) {
        for (int seat = 0; seat < this.kind.seats.length; seat++) {
            if (this.occupant(seat) < 0) {
                return this.board(player, seat);
            }
        }

        return false;
    }

    protected int firstConsole() {
        return this.kind.seats.length;
    }

    public int roleOf(int seat) {
        return seat < 0 ? -1 : (seat == 0 ? 1 : (seat < this.firstConsole() ? 2 : 0));
    }

    public boolean hasSeats(int role) {
        return role == 1 || (role == 0 ? this.firstConsole() < this.kind.seats.length : this.firstConsole() > 1);
    }

    public int seatCount() {
        return this.kind.seats.length;
    }

    public int freeSeats() {
        int free = 0;

        for (int seat = 0; seat < this.kind.seats.length; seat++) {
            free += this.occupant(seat) < 0 ? 1 : 0;
        }

        return free;
    }

    public int freeSeat(int role) {
        for (int seat = 0; seat < this.kind.seats.length; seat++) {
            if (this.roleOf(seat) == role && this.occupant(seat) < 0) {
                return seat;
            }
        }

        return -1;
    }

    public boolean boardAs(Player player, int role) {
        return this.board(player, this.freeSeat(role));
    }

    public boolean switchSeat(Player player) {
        int from = this.seatOf(player);
        int n = this.kind.seats.length;

        for (int i = 1; from >= 0 && i < n; i++) {
            int seat = (from + i) % n;
            if (this.occupant(seat) < 0) {
                return this.board(player, seat);
            }
        }

        return false;
    }

    public boolean board(Player player, int seat) {
        if (!this.isWreck() && seat >= 0 && seat < this.kind.seats.length && this.occupant(seat) < 0) {
            if (player.getVehicle() == this) {
                int from = this.seatOf(player);
                this.seat(from, -1);
                if (from == 0) {
                    this.entityData.set(DATA_DRIVER, -1);
                }

                this.take(player, seat);
                return true;
            } else {
                this.take(player, seat);
                if (!player.startRiding(this)) {
                    this.seat(seat, -1);
                    if (seat == 0) {
                        this.entityData.set(DATA_DRIVER, -1);
                    }

                    return false;
                } else {
                    return true;
                }
            }
        } else {
            return false;
        }
    }

    private void take(Player player, int seat) {
        this.seat(seat, player.getId());
        if (seat == 0) {
            this.entityData.set(DATA_DRIVER, player.getId());
        }
    }

    protected int occupant(int seat) {
        CompoundTag seats = (CompoundTag)this.entityData.get(DATA_SEATS);
        String key = Integer.toString(seat);
        return seats.contains(key) ? seats.getInt(key) : -1;
    }

    private void seat(int seat, int id) {
        CompoundTag seats = ((CompoundTag)this.entityData.get(DATA_SEATS)).copy();
        if (id < 0) {
            seats.remove(Integer.toString(seat));
        } else {
            seats.putInt(Integer.toString(seat), id);
        }

        this.entityData.set(DATA_SEATS, seats);
    }

    private boolean manHx() {
        return "man_hx77".equals(this.kind.family);
    }

    @Override
    public Vec3[] headlamps() {
        String var1 = this.kind.family;

        return switch (var1) {
            case "kamaz43118" -> KAMAZ_HEADLAMPS;
            case "hmmwv" -> HMMWV_HEADLAMPS;
            case "tigr" -> TIGR_HEADLAMPS;
            case "typhoon" -> TYPHOON_HEADLAMPS;
            case "repellent" -> REPELLENT_HEADLAMPS;
            case "hemtt", "patriot_radar" -> HEMTT_HEADLAMPS;
            default -> this.manHx() ? MAN_HX_HEADLAMPS : MAN_HEADLAMPS;
        };
    }

    @Override
    public Vec3[] taillamps() {
        String var1 = this.kind.family;

        return switch (var1) {
            case "kamaz43118" -> KAMAZ_TAILLAMPS;
            case "man_hx77" -> this.manHx() ? MAN_HX_TAILLAMPS : MAN_TAILLAMPS;
            case "hmmwv" -> HMMWV_TAILLAMPS;
            case "tigr" -> TIGR_TAILLAMPS;
            case "typhoon" -> TYPHOON_TAILLAMPS;
            case "repellent" -> REPELLENT_TAILLAMPS;
            default -> NO_LAMPS;
        };
    }

    @Override
    public Vec3 exhaust() {
        String var1 = this.kind.family;

        return switch (var1) {
            case "kamaz43118" -> KAMAZ_EXHAUST;
            case "hmmwv" -> HMMWV_EXHAUST;
            case "tigr" -> TIGR_EXHAUST;
            case "typhoon" -> TYPHOON_EXHAUST;
            case "repellent" -> REPELLENT_EXHAUST;
            case "hemtt", "patriot_radar" -> HEMTT_EXHAUST;
            default -> this.manHx() ? MAN_HX_EXHAUST : MAN_EXHAUST;
        };
    }

    @Override
    public Vec3 exhaustDirection() {
        String var1 = this.kind.family;

        return switch (var1) {
            case "kamaz43118", "repellent" -> new Vec3(1.0, -0.4, 0.0);
            case "hmmwv", "tigr", "typhoon" -> new Vec3(0.0, -0.15, -1.0);
            default -> new Vec3(0.0, 1.0, 0.0);
        };
    }

    @Override
    protected void rolledOver() {
        this.health = this.health - this.kind.maxHealth * 0.15F;
        this.entityData.set(DATA_HEALTH, Math.max(0.0F, this.health));
        if (this.health <= 0.0F) {
            this.knockOut();
        }
    }

    protected boolean canAddPassenger(Entity passenger) {
        if (passenger instanceof Player && !this.overturned()) {
            for (int seat = 0; seat < this.kind.seats.length; seat++) {
                if (this.occupant(seat) < 0 || this.occupant(seat) == passenger.getId()) {
                    return true;
                }
            }

            return false;
        } else {
            return false;
        }
    }

    public int seatOf(Entity passenger) {
        CompoundTag seats = (CompoundTag)this.entityData.get(DATA_SEATS);

        for (String key : seats.getAllKeys()) {
            if (seats.getInt(key) == passenger.getId()) {
                return Integer.parseInt(key);
            }
        }

        return -1;
    }

    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        if (!this.level().isClientSide && passenger instanceof Player player && this.seatOf(player) < 0) {
            for (int seat = 0; seat < this.kind.seats.length; seat++) {
                if (this.occupant(seat) < 0) {
                    this.take(player, seat);
                    break;
                }
            }
        }

        this.door(passenger, true);
    }

    @Override
    protected void removePassenger(Entity passenger) {
        this.door(passenger, false);
        if (!this.level().isClientSide) {
            int seat = this.seatOf(passenger);
            this.leaving(passenger, seat >= 0 ? this.kind.doors[this.doorOf(seat)].opening() : null);
            if (seat >= 0) {
                this.seat(seat, -1);
            }
        }

        super.removePassenger(passenger);
    }

    private void door(Entity passenger, boolean in) {
        if (!this.level().isClientSide && passenger instanceof Player && !this.isWreck()) {
            int seat = this.seatOf(passenger);
            int door = this.doorOf(seat);
            if (seat >= 0) {
                this.setDoor(door, true);
                this.shutAt[door] = this.tickCount + (in ? 15 : 30);
            }
        }
    }

    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        int index = Mth.clamp(this.seatOf(passenger), 0, this.kind.seats.length - 1);
        Vec3 seat = this.kind.seats[index];
        return this.onHull(seat.x, seat.y + this.eyeLift(index), seat.z + this.eyeAhead(index));
    }

    private boolean himarsCab(int seat) {
        return (this.kind == ArmyTruckEntity.Kind.HIMARS || this.kind == ArmyTruckEntity.Kind.HIMARS_ATACMS) && seat < 2;
    }

    private double eyeAhead(int seat) {
        return this.himarsCab(seat) ? 0.25 : 0.0;
    }

    private double eyeLift(int seat) {
        return this.himarsCab(seat)
            ? 0.03125
            : (
                this.kind == ArmyTruckEntity.Kind.TYPHOON && seat < 3
                    ? 0.0
                    : (
                        this.kind == ArmyTruckEntity.Kind.TYPHOON || this.hemttCab(seat)
                            ? -0.25
                            : (
                                this.kind == ArmyTruckEntity.Kind.TORNADO
                                    ? 0.0625
                                    : (
                                        this.manHxCab(seat)
                                            ? -0.125
                                            : (
                                                this.kind == ArmyTruckEntity.Kind.TIGR
                                                    ? 0.0625
                                                    : (
                                                        this.kind == ArmyTruckEntity.Kind.HMMWV && seat < 2
                                                            ? 0.0625
                                                            : (this.kind == ArmyTruckEntity.Kind.S300_RADAR && seat == 0 ? 0.125 : 0.0)
                                                    )
                                            )
                                    )
                            )
                    )
            );
    }

    private float riderScale(int seat) {
        return this.kind == ArmyTruckEntity.Kind.TYPHOON
            ? 0.64F
            : (
                this.hemttCab(seat)
                    ? 0.68F
                    : (
                        this.kind == ArmyTruckEntity.Kind.TORNADO
                            ? 0.7F
                            : (
                                !this.kamazCab(seat) && !this.repellentCab(seat)
                                    ? (
                                        this.kind != ArmyTruckEntity.Kind.HMMWV && this.kind != ArmyTruckEntity.Kind.TIGR
                                            ? (this.manHxCab(seat) ? 0.8F : 1.0F)
                                            : 0.75F
                                    )
                                    : 0.72F
                            )
                    )
            );
    }

    private boolean kamazCab(int seat) {
        return "kamaz43118".equals(this.kind.family) && seat < 2;
    }

    private boolean repellentCab(int seat) {
        return this.kind == ArmyTruckEntity.Kind.REPELLENT && seat < 2;
    }

    private boolean hemttCab(int seat) {
        return ("hemtt".equals(this.kind.family) || this.kind == ArmyTruckEntity.Kind.PATRIOT_RADAR) && seat < 2;
    }

    private boolean manHxCab(int seat) {
        return this.manHx() && seat < 2;
    }

    protected void positionRider(Entity passenger, MoveFunction callback) {
        super.positionRider(passenger, callback);
        float turned = this.getYRot() - this.yRotO;
        passenger.setYRot(passenger.getYRot() + turned);
        passenger.setYHeadRot(passenger.getYHeadRot() + turned);
    }

    @Override
    public GroundVehicle.SeenSeat seenSeat(Entity rider) {
        int seat = Mth.clamp(this.seatOf(rider), 0, this.kind.seats.length - 1);
        Vec3 at = this.kind.seats[seat];
        boolean cab = seat < (this.kind == ArmyTruckEntity.Kind.TYPHOON ? 3 : 2)
            || this.kind == ArmyTruckEntity.Kind.HMMWV
            || this.kind == ArmyTruckEntity.Kind.TIGR
            || this.kind == ArmyTruckEntity.Kind.HEMTT_KP
            || this.kind == ArmyTruckEntity.Kind.MAN_KP;
        float in = at.x < 0.0 ? 90.0F : -90.0F;
        return new GroundVehicle.SeenSeat(
            at.add(0.0, 0.15, 0.0),
            cab ? 0.0F : (this.kind != ArmyTruckEntity.Kind.KAMAZ && this.kind != ArmyTruckEntity.Kind.TYPHOON ? -in : in),
            this.riderScale(seat)
        );
    }

    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Vec3 out = this.dismountByDoor(passenger);
        return out != null ? out : super.getDismountLocationForPassenger(passenger);
    }

    @Override
    public float engineTone() {
        return this.kind == ArmyTruckEntity.Kind.HMMWV
            ? 1.2F
            : (this.kind == ArmyTruckEntity.Kind.TIGR ? 1.1F : (this.kind == ArmyTruckEntity.Kind.TYPHOON ? 0.95F : 1.0F));
    }

    @Override
    public void packUp() {
        this.ejectPassengers();
        this.spawnAtLocation(this.withMarkings(new ItemStack(this.kind.item())));
        this.discard();
    }

    @Override
    protected boolean armoured() {
        return this.kind == ArmyTruckEntity.Kind.TIGR
            || this.kind == ArmyTruckEntity.Kind.TYPHOON
            || this.kind == ArmyTruckEntity.Kind.HMMWV
            || this.kind == ArmyTruckEntity.Kind.HIMARS
            || this.kind == ArmyTruckEntity.Kind.HIMARS_ATACMS;
    }

    @Override
    public boolean searchlightOn() {
        return this.kind == ArmyTruckEntity.Kind.TYPHOON && this.lightsOn();
    }

    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && !this.isInvulnerableTo(source) && !this.isRemoved() && !this.isWreck() && !this.hasPassenger(source.getEntity())) {
            this.blastTyres(source);
            this.health = this.health - (source.is(DamageTypeTags.IS_EXPLOSION) ? amount * 2.0F : amount);
            this.entityData.set(DATA_HEALTH, Math.max(0.0F, this.health));
            if (this.health <= 0.0F) {
                this.knockOut();
            }

            return true;
        } else {
            return false;
        }
    }

    protected void knockOut() {
        Vec3 c = this.position().add(0.0, 1.5, 0.0);
        this.markWrecked();
        this.level().broadcastEntityEvent(this, (byte)84);
        this.ejectPassengers();
        this.level()
            .explode(
                this,
                null,
                null,
                c.x,
                c.y,
                c.z,
                3.0F,
                false,
                ExplosionInteraction.NONE,
                (ParticleOptions)ModParticles.FLASH.get(),
                (ParticleOptions)ModParticles.FLASH.get(),
                ModSounds.SILENT
            );
        PacketDistributor.sendToPlayersNear(
            (ServerLevel)this.level(), null, c.x, c.y, c.z, 3200.0, DistantSoundPayload.explosion(this, c.x, c.y, c.z, 5.0F), new CustomPacketPayload[0]
        );
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 84) {
            ClientHooks.blast(this.level(), this.position().add(0.0, 1.5, 0.0), 5.0F);
        } else {
            super.handleEntityEvent(id);
        }
    }

    public ItemStack getPickResult() {
        return new ItemStack(this.kind.item());
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Health", this.health);
        tag.putByte("Doors", (Byte)this.entityData.get(DATA_DOORS));
        if (this.owner != null) {
            tag.putUUID("Owner", this.owner);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.health = tag.contains("Health") ? tag.getFloat("Health") : this.kind.maxHealth;
        this.entityData.set(DATA_HEALTH, this.health);
        this.entityData.set(DATA_DOORS, tag.getByte("Doors"));
        this.owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }

    protected String anim(String name) {
        return "animation." + this.kind.family + "." + name;
    }

    public void registerControllers(ControllerRegistrar controllers) {
        RawAnimation idle = RawAnimation.begin().thenLoop(this.anim("idle"));
        RawAnimation destroy = RawAnimation.begin().thenPlay(this.anim("destroy")).thenLoop(this.anim("wreck"));
        RawAnimation burning = RawAnimation.begin().thenLoop(this.anim("wreck"));
        controllers.add(CamoNet.controller(this, this.kind.family));
        controllers.add(
            new AnimationController(this, "main", 4, state -> {
                    if (this.isWreck()) {
                        return state.setAndContinue(this.wreckAge() < 30L ? destroy : burning);
                    } else {
                        return this.driver() != null ? state.setAndContinue(idle) : PlayState.STOP;
                    }
                })
                .setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler())
                .setParticleKeyframeHandler(
                    event -> ClientHooks.vehicleParticle(this, event.getKeyframeData().getEffect(), event.getKeyframeData().getLocator())
                )
        );

        for (int door = 0; door < this.kind.doors.length; door++) {
            this.door(controllers, door, "door_" + door, this.kind.doors[door].anim());
        }

        if (this.kind == ArmyTruckEntity.Kind.TYPHOON) {
            RawAnimation scan = RawAnimation.begin().thenLoop(this.anim("searchlight_scan"));
            controllers.add(
                new AnimationController(this, "searchlight", 10, state -> !this.isWreck() && this.searchlightOn() ? state.setAndContinue(scan) : PlayState.STOP)
            );
        }
    }

    private void door(ControllerRegistrar controllers, int door, String name, String animation) {
        RawAnimation open = RawAnimation.begin().thenPlayAndHold(this.anim(animation + "_open"));
        RawAnimation close = RawAnimation.begin().thenPlayAndHold(this.anim(animation + "_close"));
        controllers.add(
            new AnimationController(
                    this,
                    name,
                    0,
                    state -> !this.isWreck() && (this.doorUsed[door] || this.doorOpen(door))
                        ? state.setAndContinue(this.doorOpen(door) ? open : close)
                        : PlayState.STOP
                )
                .setSoundKeyframeHandler(new AutoPlayingSoundKeyframeHandler())
        );
    }

    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    protected double cullTop() {
        return this.kind == ArmyTruckEntity.Kind.KAMAZ_KASTA ? Math.max(super.cullTop(), 10.5) : super.cullTop();
    }

    public record Door(AABB toggle, AABB opening, String anim) {
        Door(AABB doorway, String anim) {
            this(doorway, doorway, anim);
        }
    }

    public static enum Kind {
        KAMAZ(
            "kamaz43118",
            "kamaz43118",
            ArmyTruckEntity.kamazBody(3.2F, 3.3),
            ArmyTruckEntity.KAMAZ_AXLES,
            100.0F,
            1.2,
            ArmyTruckEntity.rear(ArmyTruckEntity.KAMAZ_DOORS, new ArmyTruckEntity.Door(ArmyTruckEntity.KAMAZ_TAILGATE, ArmyTruckEntity.KAMAZ_TENT, "tailgate")),
            ArmyTruckEntity.cabAndBack(10),
            ArmyTruckEntity.seats(ArmyTruckEntity.KAMAZ_CAB, ArmyTruckEntity.kamazBenches())
        ),
        KAMAZ_KP(
            "kamaz43118_kp",
            "kamaz43118",
            ArmyTruckEntity.kamazBody(3.7F, 3.8),
            ArmyTruckEntity.KAMAZ_AXLES,
            110.0F,
            1.2,
            ArmyTruckEntity.rear(ArmyTruckEntity.KAMAZ_DOORS, new ArmyTruckEntity.Door(ArmyTruckEntity.KAMAZ_KP_DOOR, ArmyTruckEntity.KAMAZ_KP_DOOR, "door")),
            ArmyTruckEntity.cabAndBack(6),
            ArmyTruckEntity.seats(ArmyTruckEntity.KAMAZ_CAB, ArmyTruckEntity.KAMAZ_CONSOLES)
        ),
        MAN(
            "man_hx77",
            "man_hx77",
            ArmyTruckEntity.manHxBody(3.85F, 4.0),
            ArmyTruckEntity.MAN_HX_AXLES,
            130.0F,
            1.2,
            ArmyTruckEntity.rear(ArmyTruckEntity.MAN_HX_DOORS, new ArmyTruckEntity.Door(ArmyTruckEntity.MAN_TAILGATE, ArmyTruckEntity.MAN_TENT, "tailgate")),
            ArmyTruckEntity.cabAndBack(10),
            ArmyTruckEntity.seats(ArmyTruckEntity.MAN_HX_CAB, ArmyTruckEntity.manBenches())
        ),
        MAN_KP(
            "man_hx77_kp",
            "man_hx77",
            ArmyTruckEntity.manHxBody(3.9F, 4.6),
            ArmyTruckEntity.MAN_HX_AXLES,
            140.0F,
            1.2,
            ArmyTruckEntity.rear(ArmyTruckEntity.MAN_HX_DOORS, new ArmyTruckEntity.Door(ArmyTruckEntity.MAN_KP_DOOR, ArmyTruckEntity.MAN_KP_DOOR, "door")),
            ArmyTruckEntity.cabAndBack(4),
            ArmyTruckEntity.seats(ArmyTruckEntity.MAN_HX_CAB, ArmyTruckEntity.MAN_CONSOLES)
        ),
        HEMTT_KP(
            "hemtt_kp",
            "hemtt",
            ArmyTruckEntity.HEMTT_KP_BODY,
            ArmyTruckEntity.HEMTT_AXLES,
            140.0F,
            1.2,
            ArmyTruckEntity.rear(ArmyTruckEntity.HEMTT_DOORS, new ArmyTruckEntity.Door(ArmyTruckEntity.HEMTT_KP_DOOR, ArmyTruckEntity.HEMTT_KP_DOOR, "door")),
            ArmyTruckEntity.cabAndBack(4),
            ArmyTruckEntity.seats(ArmyTruckEntity.HEMTT_CAB, ArmyTruckEntity.HEMTT_CONSOLES)
        ),
        MAN_TRML(
            "man_hx77_trml",
            "man_hx77",
            ArmyTruckEntity.manHxBody(3.3F, 4.2),
            ArmyTruckEntity.MAN_HX_AXLES,
            120.0F,
            1.2,
            ArmyTruckEntity.MAN_HX_DOORS,
            ArmyTruckEntity.cabAndBack(2),
            ArmyTruckEntity.MAN_HX_CAB
        ),
        KAMAZ_KASTA(
            "kamaz43118_kasta",
            "kamaz43118",
            ArmyTruckEntity.kamazBody(2.8F, 4.65),
            ArmyTruckEntity.KAMAZ_AXLES,
            100.0F,
            1.2,
            ArmyTruckEntity.KAMAZ_DOORS,
            ArmyTruckEntity.cabAndBack(2),
            ArmyTruckEntity.KAMAZ_CAB
        ),
        S300_RADAR(
            "s300_30n6",
            "s300_30n6",
            ArmyTruckEntity.S300_RADAR_BODY,
            ArmyTruckEntity.MAZ543_AXLES,
            140.0F,
            1.2,
            ArmyTruckEntity.S300_RADAR_DOORS,
            new int[]{0, 0},
            ArmyTruckEntity.S300_RADAR_CAB
        ),
        PATRIOT_RADAR(
            "patriot_radar",
            "patriot_radar",
            ArmyTruckEntity.PATRIOT_RADAR_BODY,
            ArmyTruckEntity.HEMTT_AXLES,
            130.0F,
            1.2,
            ArmyTruckEntity.HEMTT_DOORS,
            ArmyTruckEntity.cabAndBack(2),
            ArmyTruckEntity.HEMTT_CAB
        ),
        HMMWV(
            "hmmwv",
            "hmmwv",
            ArmyTruckEntity.HMMWV_BODY,
            ArmyTruckEntity.HMMWV_AXLES,
            80.0F,
            0.8,
            ArmyTruckEntity.HMMWV_DOORS,
            ArmyTruckEntity.eachOwn(4),
            ArmyTruckEntity.HMMWV_SEATS
        ),
        TIGR(
            "tigr",
            "tigr",
            ArmyTruckEntity.TIGR_BODY,
            ArmyTruckEntity.TIGR_AXLES,
            90.0F,
            0.9,
            ArmyTruckEntity.TIGR_DOORS,
            ArmyTruckEntity.TIGR_SEAT_DOORS,
            ArmyTruckEntity.TIGR_SEATS
        ),
        TYPHOON(
            "typhoon",
            "typhoon",
            ArmyTruckEntity.TYPHOON_BODY,
            ArmyTruckEntity.TYPHOON_AXLES,
            140.0F,
            1.25,
            ArmyTruckEntity.TYPHOON_DOORS,
            ArmyTruckEntity.TYPHOON_SEAT_DOORS,
            ArmyTruckEntity.TYPHOON_SEATS
        ),
        HIMARS(
            "himars",
            "himars",
            ArmyTruckEntity.HIMARS_BODY,
            ArmyTruckEntity.HIMARS_AXLES,
            120.0F,
            1.2,
            ArmyTruckEntity.HIMARS_DOORS,
            ArmyTruckEntity.cabAndBack(2),
            ArmyTruckEntity.HIMARS_CAB
        ),
        HIMARS_ATACMS(
            "himars",
            "himars",
            ArmyTruckEntity.HIMARS_BODY,
            ArmyTruckEntity.HIMARS_AXLES,
            120.0F,
            1.2,
            ArmyTruckEntity.HIMARS_DOORS,
            ArmyTruckEntity.cabAndBack(2),
            ArmyTruckEntity.HIMARS_CAB
        ),
        TORNADO(
            "tornado",
            "tornado",
            ArmyTruckEntity.TORNADO_BODY,
            ArmyTruckEntity.TORNADO_AXLES,
            150.0F,
            1.2,
            ArmyTruckEntity.TORNADO_DOORS,
            new int[]{0, 1},
            ArmyTruckEntity.TORNADO_CAB
        ),
        TOS2(
            "tos2",
            "tos2",
            ArmyTruckEntity.TOS2_BODY,
            ArmyTruckEntity.TOS2_AXLES,
            130.0F,
            1.2,
            ArmyTruckEntity.TOS2_DOORS,
            ArmyTruckEntity.cabAndBack(2),
            ArmyTruckEntity.TOS2_CAB
        ),
        ISKANDER(
            "iskander",
            "iskander",
            ArmyTruckEntity.ISKANDER_BODY,
            ArmyTruckEntity.ISKANDER_AXLES,
            150.0F,
            1.2,
            ArmyTruckEntity.ISKANDER_DOORS,
            ArmyTruckEntity.cabAndBack(2),
            ArmyTruckEntity.ISKANDER_CAB
        ),
        REPELLENT(
            "repellent",
            "repellent",
            ArmyTruckEntity.REPELLENT_BODY,
            ArmyTruckEntity.REPELLENT_AXLES,
            130.0F,
            1.2,
            ArmyTruckEntity.rear(ArmyTruckEntity.REPELLENT_DOORS, new ArmyTruckEntity.Door(ArmyTruckEntity.REPELLENT_BODY_DOOR, "kung_door")),
            ArmyTruckEntity.cabAndBack(3),
            ArmyTruckEntity.seats(ArmyTruckEntity.REPELLENT_CAB, ArmyTruckEntity.REPELLENT_OPERATOR)
        ),
        NEPTUNE(
            "neptune",
            "neptune",
            ArmyTruckEntity.NEPTUNE_BODY,
            ArmyTruckEntity.NEPTUNE_AXLES,
            140.0F,
            1.2,
            ArmyTruckEntity.NEPTUNE_DOORS,
            ArmyTruckEntity.cabAndBack(2),
            ArmyTruckEntity.NEPTUNE_CAB
        );

        public final String model;
        public final String family;
        public final GroundVehicle.Body body;
        public final WheeledVehicle.Axles axles;
        public final float maxHealth;
        public final double massHeight;
        public final ArmyTruckEntity.Door[] doors;
        public final int[] seatDoors;
        public final Vec3[] seats;

        private Kind(
            String model,
            String family,
            GroundVehicle.Body body,
            WheeledVehicle.Axles axles,
            float maxHealth,
            double massHeight,
            ArmyTruckEntity.Door[] doors,
            int[] seatDoors,
            Vec3... seats
        ) {
            this.model = model;
            this.family = family;
            this.body = body;
            this.axles = axles;
            this.maxHealth = maxHealth;
            this.massHeight = massHeight;
            this.doors = doors;
            this.seatDoors = Arrays.copyOf(seatDoors, seats.length);
            this.seats = seats;
        }

        public Item item() {
            return switch (this) {
                case KAMAZ -> (VehicleItem)ModItems.KAMAZ.get();
                case KAMAZ_KP -> (VehicleItem)ModItems.KAMAZ_KP.get();
                case MAN -> (VehicleItem)ModItems.MAN.get();
                case MAN_KP -> (VehicleItem)ModItems.MAN_KP.get();
                case HEMTT_KP -> (VehicleItem)ModItems.HEMTT_KP.get();
                case MAN_TRML -> (VehicleItem)ModItems.MAN_TRML.get();
                case KAMAZ_KASTA -> (VehicleItem)ModItems.KAMAZ_KASTA.get();
                case S300_RADAR -> (VehicleItem)ModItems.S300_RADAR.get();
                case PATRIOT_RADAR -> (VehicleItem)ModItems.PATRIOT_RADAR.get();
                case HMMWV -> (VehicleItem)ModItems.HMMWV.get();
                case TIGR -> (VehicleItem)ModItems.TIGR.get();
                case TYPHOON -> (VehicleItem)ModItems.TYPHOON.get();
                case HIMARS -> (VehicleItem)ModItems.HIMARS.get();
                case HIMARS_ATACMS -> (VehicleItem)ModItems.HIMARS_ATACMS.get();
                case TORNADO -> (VehicleItem)ModItems.TORNADO.get();
                case TOS2 -> (VehicleItem)ModItems.TOS2.get();
                case ISKANDER -> (VehicleItem)ModItems.ISKANDER.get();
                case REPELLENT -> (VehicleItem)ModItems.REPELLENT.get();
                case NEPTUNE -> (VehicleItem)ModItems.NEPTUNE.get();
            };
        }
    }

    protected record Use(int seat, int door, boolean open, double distance) {
    }
}
