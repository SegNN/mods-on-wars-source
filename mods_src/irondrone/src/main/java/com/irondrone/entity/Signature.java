package com.irondrone.entity;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

public record Signature(float heat, float radar, float size, float toughness) {
    public static final Signature GERAN2 = new Signature(1.0F, 1.0F, 1.0F, 1.0F);

    public static Signature of(Entity target) {
        if (target instanceof GuidedMunition m) {
            return switch (MunitionTypes.of(m)) {
                case GERAN4 -> new Signature(2.0F, 1.0F, 1.0F, 0.9F);
                case GERAN5 -> new Signature(2.0F, 1.6F, 1.4F, 1.3F);
                case FP2 -> new Signature(0.9F, 1.3F, 1.3F, 1.2F);
                case FP5 -> new Signature(1.8F, 3.0F, 2.5F, 2.2F);
                case BANDEROL -> new Signature(1.6F, 0.5F, 0.7F, 1.2F);
                case STORM_SHADOW -> new Signature(0.3F, 0.15F, 0.9F, 2.0F);
                case TAURUS -> new Signature(0.25F, 0.12F, 1.0F, 2.2F);
                case KH101 -> new Signature(0.5F, 0.2F, 1.1F, 2.4F);
                case ORION -> new Signature(0.8F, 2.5F, 2.0F, 1.5F);
                case MQ9 -> new Signature(1.4F, 3.0F, 2.6F, 1.8F);
                case HORNET -> new Signature(0.15F, 0.2F, 0.35F, 1.0F);
                case LANCET -> new Signature(0.15F, 0.3F, 0.35F, 1.0F);
                default -> GERAN2;
            };
        } else {
            return GERAN2;
        }
    }

    public float held(Signature.Seeker seeker, double height) {
        float s = seeker == Signature.Seeker.HEAT ? this.heat : this.radar;
        float k = seeker.faint;
        float mark = s * (1.0F + k) / (s + k);

        float low = switch (seeker) {
            case HEAT -> height < 10.0 ? 0.5F : (height < 25.0 ? 0.75F : 1.0F);
            case RADAR -> height < 30.0 ? 0.75F : 1.0F;
            case COMMAND -> height < 10.0 ? 0.7F : (height < 25.0 ? 0.9F : 1.0F);
        };
        return mark * low;
    }

    public float gunOdds() {
        return this.size / this.toughness;
    }

    public float lethal(float warhead) {
        return Math.min(1.0F, warhead / this.toughness);
    }

    public double visibility(boolean byRadar) {
        return Mth.clamp(Math.pow(byRadar ? this.radar : this.heat, 0.25), 0.4, 1.0);
    }

    public static float speedOdds(double speed, double fastest) {
        double r = speed / fastest;
        return r <= 0.5 ? 1.0F : (r >= 1.0 ? 0.15F : (float)(1.0 - 0.85 * (r - 0.5) / 0.5));
    }

    public static enum Seeker {
        HEAT(0.5F),
        RADAR(0.25F),
        COMMAND(0.15F);

        final float faint;

        private Seeker(float faint) {
            this.faint = faint;
        }
    }
}
