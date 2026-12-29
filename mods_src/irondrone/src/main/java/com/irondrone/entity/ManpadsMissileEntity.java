package com.irondrone.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animation.RawAnimation;

public class ManpadsMissileEntity extends StrelaMissileEntity {
    public static final StrelaMissileEntity.Flight TOR_COLD = ManpadsMissileEntity.Kind.TOR.flight.with(StrelaMissileEntity.Start.cold(14, 7.0));
    public final ManpadsMissileEntity.Kind kind;

    public ManpadsMissileEntity(EntityType<? extends ManpadsMissileEntity> type, Level level, ManpadsMissileEntity.Kind kind) {
        super(type, level);
        this.kind = kind;
    }

    @Override
    protected StrelaMissileEntity.Flight flight() {
        return this.kind == ManpadsMissileEntity.Kind.TOR && this.wasThrownOut() ? TOR_COLD : this.kind.flight;
    }

    @Override
    protected RawAnimation flightAnimation() {
        return this.kind.animation;
    }

    @Override
    protected float motorSize() {
        return switch (this.kind) {
            case AIM9, AIM120, R73, R27, S300, PATRIOT -> this.kind.drawn;
            default -> this.kind.drawn * 0.6F;
        };
    }

    @Override
    public boolean torchFlame() {
        return this.kind != ManpadsMissileEntity.Kind.S300
            && this.kind != ManpadsMissileEntity.Kind.PATRIOT
            && this.kind != ManpadsMissileEntity.Kind.AIM9
            && this.kind != ManpadsMissileEntity.Kind.AIM120
            && this.kind != ManpadsMissileEntity.Kind.R73
            && this.kind != ManpadsMissileEntity.Kind.R27;
    }

    @Override
    protected float trailThickness() {
        return switch (this.kind) {
            case IGLA, STINGER, AVENGER, AIM9, R73 -> 1.0F;
            case TOR, ROLAND, OSA, AIM120, R27, IRIS_T, TUNGUSKA -> 1.7F;
            case BUK, BUK_M3 -> 2.2F;
            case S300 -> 2.8F;
            case PATRIOT -> 2.4F;
        };
    }

    public static enum Kind {
        IGLA(
            "igla_missile",
            new StrelaMissileEntity.Flight(1.0, 28.0, 26.0, 1.1, 0.03, 45, 75, Math.toRadians(12.0), 2.5, 0.75F, 1.0, 0.25F, Signature.Seeker.HEAT, 18.0, 1.0F)
                .with(StrelaMissileEntity.Start.EJECTED),
            1.0F
        ),
        STINGER(
            "stinger_missile",
            new StrelaMissileEntity.Flight(1.0, 36.0, 33.0, 1.4, 0.03, 40, 60, Math.toRadians(13.0), 2.5, 0.8F, 0.95, 0.2F, Signature.Seeker.HEAT, 20.0, 1.0F)
                .with(StrelaMissileEntity.Start.EJECTED),
            1.0F
        ),
        TOR(
            "tor_missile",
            new StrelaMissileEntity.Flight(
                1.0, 44.0, 38.0, 2.0, 0.03, 30, 120, Math.toRadians(14.0), 4.0, 0.5F, 1.45625, 0.37F, Signature.Seeker.COMMAND, 35.0, 1.6F
            ),
            2.5F
        ),
        ROLAND(
            "roland_missile",
            new StrelaMissileEntity.Flight(
                1.5, 30.0, 26.0, 1.4, 0.03, 35, 110, Math.toRadians(11.0), 3.5, 0.65F, 1.20625, 0.45F, Signature.Seeker.COMMAND, 25.0, 1.5F
            ),
            2.5F
        ),
        OSA(
            "osa_missile",
            new StrelaMissileEntity.Flight(
                    1.2, 38.0, 32.0, 1.7, 0.03, 32, 120, Math.toRadians(12.0), 4.0, 0.6F, 1.65625, 0.42F, Signature.Seeker.COMMAND, 30.0, 1.6F
                )
                .with(StrelaMissileEntity.Start.HOT),
            2.5F
        ),
        AVENGER(
            "avenger_missile",
            new StrelaMissileEntity.Flight(
                1.0, 36.0, 33.0, 1.4, 0.03, 40, 60, Math.toRadians(13.0), 2.5, 0.55F, 0.534375, 0.55F, Signature.Seeker.HEAT, 20.0, 1.0F
            ),
            2.5F
        ),
        AIM9(
            "aim9_missile",
            new StrelaMissileEntity.Flight(
                1.0, 40.0, 34.0, 1.6, 0.03, 45, 110, Math.toRadians(14.0), 3.0, 0.6F, 1.34375, 0.4F, Signature.Seeker.HEAT, 30.0, 1.5F
            ),
            2.5F
        ),
        AIM120(
            "aim120_missile",
            new StrelaMissileEntity.Flight(
                1.0, 46.0, 40.0, 1.8, 0.02, 80, 220, Math.toRadians(11.0), 4.0, 0.7F, 1.84375, 0.3F, Signature.Seeker.RADAR, 60.0, 2.0F
            ),
            2.5F
        ),
        R73(
            "r73_missile",
            new StrelaMissileEntity.Flight(1.0, 41.0, 34.0, 1.6, 0.03, 45, 110, Math.toRadians(16.0), 3.0, 0.62F, 1.5, 0.4F, Signature.Seeker.HEAT, 32.0, 1.5F),
            2.5F
        ),
        R27(
            "r27_missile",
            new StrelaMissileEntity.Flight(
                1.0, 44.0, 38.0, 1.7, 0.02, 80, 220, Math.toRadians(10.0), 4.0, 0.68F, 2.09375, 0.3F, Signature.Seeker.RADAR, 58.0, 2.3F
            ),
            2.5F
        ),
        BUK(
            "buk_missile",
            new StrelaMissileEntity.Flight(
                1.0, 42.0, 36.0, 1.6, 0.02, 70, 230, Math.toRadians(10.0), 6.0, 0.6F, 2.7875, 0.3F, Signature.Seeker.RADAR, 60.0, 2.6F
            ),
            2.5F
        ),
        BUK_M3(
            "buk_m3_missile",
            new StrelaMissileEntity.Flight(
                1.0, 50.0, 44.0, 2.0, 0.02, 80, 260, Math.toRadians(11.0), 6.0, 0.7F, 2.60625, 0.25F, Signature.Seeker.RADAR, 70.0, 2.8F
            ),
            2.5F
        ),
        IRIS_T(
            "iris_t_missile",
            new StrelaMissileEntity.Flight(
                    1.0, 48.0, 42.0, 1.9, 0.02, 70, 210, Math.toRadians(15.0), 4.0, 0.75F, 1.51875, 0.25F, Signature.Seeker.HEAT, 65.0, 2.2F
                )
                .with(StrelaMissileEntity.Start.HOT),
            2.5F
        ),
        S300(
            "s300_missile",
            new StrelaMissileEntity.Flight(1.0, 58.0, 50.0, 2.2, 0.02, 100, 340, Math.toRadians(9.0), 7.0, 0.8F, 3.75, 0.2F, Signature.Seeker.RADAR, 90.0, 3.4F)
                .with(StrelaMissileEntity.Start.cold(18, 11.0)),
            2.5F
        ),
        PATRIOT(
            "patriot_missile",
            new StrelaMissileEntity.Flight(
                1.0, 62.0, 54.0, 2.4, 0.02, 100, 360, Math.toRadians(10.0), 7.0, 0.8F, 2.625, 0.2F, Signature.Seeker.RADAR, 90.0, 3.2F
            ),
            2.5F
        ),
        TUNGUSKA(
            "tunguska_missile",
            new StrelaMissileEntity.Flight(
                1.0, 45.0, 34.0, 2.2, 0.035, 44, 120, Math.toRadians(13.0), 3.5, 0.45F, 1.2875, 0.25F, Signature.Seeker.COMMAND, 25.0, 1.2F
            ),
            2.5F,
            RawAnimation.begin()
                .thenPlay("animation.tunguska_missile.launch")
                .thenPlayXTimes("animation.tunguska_missile.fly", 2)
                .thenPlay("animation.tunguska_missile.separate")
                .thenLoop("animation.tunguska_missile.fly_dart")
        );

        public final String model;
        public final StrelaMissileEntity.Flight flight;
        public final float drawn;
        private final RawAnimation animation;

        private Kind(String model, StrelaMissileEntity.Flight flight, float drawn) {
            this(model, flight, drawn, RawAnimation.begin().thenPlay("animation." + model + ".launch").thenLoop("animation." + model + ".fly"));
        }

        private Kind(String model, StrelaMissileEntity.Flight flight, float drawn, RawAnimation animation) {
            this.model = model;
            this.flight = !model.startsWith("aim") && !model.startsWith("r73") && !model.startsWith("r27") ? StrelaMissileEntity.slowed(flight) : flight;
            this.drawn = drawn;
            this.animation = animation;
        }
    }
}
