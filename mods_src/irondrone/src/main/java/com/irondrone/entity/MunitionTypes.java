package com.irondrone.entity;

import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public enum MunitionTypes {
    GERAN2("geran2", 50.0, ModEntities.GERAN2::get, ModItems.GERAN2::get),
    GERAN4("geran4", 96.0, ModEntities.GERAN4::get, ModItems.GERAN4::get),
    GERAN5("geran5", 140.0, ModEntities.GERAN5::get, ModItems.GERAN5::get),
    BANDEROL("banderol", 120.0, ModEntities.BANDEROL::get, ModItems.BANDEROL::get),
    ORION("orion", 24.0, ModEntities.ORION::get, ModItems.ORION::get),
    MQ9("mq9", 32.0, ModEntities.MQ9::get, ModItems.MQ9::get),
    FP2("fp2", 46.0, ModEntities.FP2::get, ModItems.FP2::get),
    HORNET("hornet", 31.0, ModEntities.HORNET::get, ModItems.HORNET::get),
    LANCET("lancet", 31.0, ModEntities.LANCET::get, ModItems.LANCET::get),
    STORM_SHADOW("storm_shadow", 200.0, ModEntities.STORM_SHADOW::get, ModItems.STORM_SHADOW::get),
    SU24M("su24m", 88.0, () -> null, ModItems.SU24M::get),
    FP5("fp5", 160.0, ModEntities.FP5::get, ModItems.FP5::get),
    TAURUS("taurus", 200.0, ModEntities.TAURUS::get, ModItems.TAURUS::get),
    KH101("kh101", 200.0, ModEntities.KH101::get, ModItems.KH101::get),
    ATACMS("atacms", 480.0, () -> null, ModItems.HIMARS_POD_ATACMS::get),
    ISKANDER("iskander", 480.0, () -> null, ModItems.ISKANDER_MISSILES::get),
    TU95MS("tu95ms", 160.0, () -> null, ModItems.TU95MS::get),
    NEPTUNE("neptune", 180.0, ModEntities.NEPTUNE_MISSILE::get, ModItems.NEPTUNE_MISSILES::get),
    P1_SUN("p1_sun", 72.0, ModEntities.P1_SUN::get, ModItems.P1_SUN::get),
    YOLKA("yolka", 60.0, ModEntities.YOLKA::get, ModItems.YOLKA::get),
    FP1("fp1", 50.0, ModEntities.FP1::get, ModItems.FP1::get);

    public static final List<MunitionTypes> ALL = List.of(
        GERAN2, FP2, HORNET, LANCET, GERAN4, GERAN5, BANDEROL, STORM_SHADOW, TAURUS, KH101, FP5, ORION, MQ9, SU24M
    );
    public static final List<MunitionTypes> BALLISTIC = List.of(ATACMS, ISKANDER);
    public static final List<MunitionTypes> EXTRA = List.of(TU95MS, ATACMS, ISKANDER, NEPTUNE, P1_SUN, FP1);
    public static final double BALLISTIC_MIN = 2000.0;
    public static final double BALLISTIC_MAX = 40000.0;
    public final String id;
    public final double speed;
    private final Supplier<? extends EntityType<? extends GuidedMunition>> entity;
    private final Supplier<? extends Item> item;

    public boolean jet() {
        return this == SU24M || this == TU95MS;
    }

    private MunitionTypes(String id, double speed, Supplier<? extends EntityType<? extends GuidedMunition>> entity, Supplier<? extends Item> item) {
        this.id = id;
        this.speed = speed;
        this.entity = entity;
        this.item = item;
    }

    public EntityType<? extends GuidedMunition> entity() {
        return (EntityType<? extends GuidedMunition>)this.entity.get();
    }

    public Item item() {
        return this.item.get();
    }

    public boolean watchable() {
        return !this.jet() && this.group() != MunitionTypes.Group.BALLISTIC;
    }

    public boolean cameraFirst() {
        return this.hasCamera() || this == HORNET || this == LANCET || this == P1_SUN;
    }

    public boolean hasCamera() {
        return this == ORION || this == MQ9;
    }

    public MunitionTypes.Group group() {
        return switch (this) {
            case BANDEROL, STORM_SHADOW, FP5, TAURUS, KH101, NEPTUNE -> MunitionTypes.Group.MISSILE;
            case ORION, MQ9 -> MunitionTypes.Group.RECON;
            default -> MunitionTypes.Group.STRIKE;
            case SU24M, TU95MS -> MunitionTypes.Group.AIR;
            case ATACMS, ISKANDER -> MunitionTypes.Group.BALLISTIC;
        };
    }

    @Nullable
    public static MunitionTypes ofItem(ItemStack stack) {
        for (MunitionTypes t : ALL) {
            if (stack.is(t.item())) {
                return t;
            }
        }

        return stack.is(FP1.item()) ? FP1 : null;
    }

    public static MunitionTypes shown(GuidedMunition munition) {
        return munition instanceof NeptuneMissileEntity
            ? NEPTUNE
            : (munition instanceof YolkaEntity ? YOLKA : (munition instanceof P1SunEntity ? P1_SUN : (munition instanceof Fp1Entity ? FP1 : of(munition))));
    }

    public static MunitionTypes of(GuidedMunition munition) {
        if (munition instanceof NeptuneMissileEntity) {
            return TAURUS;
        } else if (munition instanceof P1SunEntity) {
            return HORNET;
        } else if (munition instanceof Fp1Entity) {
            return FP2;
        } else {
            for (MunitionTypes t : ALL) {
                if (t.entity() == munition.getType()) {
                    return t;
                }
            }

            return GERAN2;
        }
    }

    public static MunitionTypes byId(String id) {
        for (MunitionTypes t : values()) {
            if (t.id.equals(id)) {
                return t;
            }
        }

        return GERAN2;
    }

    public static enum Group {
        STRIKE("strike"),
        MISSILE("missile"),
        RECON("recon"),
        AIR("air"),
        BALLISTIC("ballistic");

        public final String id;

        private Group(String id) {
            this.id = id;
        }
    }
}
