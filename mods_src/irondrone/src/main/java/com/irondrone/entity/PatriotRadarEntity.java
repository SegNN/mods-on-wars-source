package com.irondrone.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class PatriotRadarEntity extends RadarTruckEntity implements Trailer.Carrier {
    static final double HITCH = 2.4375;
    static final double TRAILER = 4.96875;
    static final float LOCK = 40.0F;
    static final double BODY_FROM = -1.0625;
    static final double BODY_TO = 7.9375;
    static final double BODY_HALF = 1.1875;
    static final int BODY_ROWS = 5;
    private final Trailer trailer = new Trailer(this, 2.4375, 4.96875, 40.0F);

    public PatriotRadarEntity(EntityType<? extends PatriotRadarEntity> type, Level level) {
        super(type, level, ArmyTruckEntity.Kind.PATRIOT_RADAR, 10);
    }

    @Override
    public Trailer trailer() {
        return this.trailer;
    }

    @Override
    public void tick() {
        super.tick();
        this.trailer.tick();
    }

    @Override
    protected void placeExtraParts(HullPart<GroundVehicle>[] parts, int from) {
        if (this.trailer != null) {
            this.trailer.place(parts, from, 5, -1.0625, 7.9375, 1.1875, 3.6F);
        }
    }

    @Override
    protected double cullReach() {
        return Math.max(super.cullReach(), 11.375);
    }

    @Override
    protected double cullTop() {
        return Math.max(super.cullTop(), 6.5);
    }
}
