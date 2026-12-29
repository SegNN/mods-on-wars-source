package minecrafttransportsimulator.entities.instances;

/** Calibrated to MTS speed units (the pack uses motion * 20).
 * One contact contributes once, irrespective of how many boxes hit the wall. */
public final class RoadDynamics {
    private RoadDynamics() {}
    public record Hit(double damage, double wear, double chance) {}
    public static Hit resolve(double normalSpeed, double safe, double limit, double previousHits) {
        double floor = Math.max(4.0, Math.min(9.0, safe*.52));
        if (!Double.isFinite(normalSpeed) || normalSpeed <= floor) return new Hit(0,0,0);
        double t = Math.min(1.25, (normalSpeed-floor)/(Math.max(limit,40)-floor));
        double severity = t*t;
        double fatigue = Math.min(12, Math.max(0, previousHits));
        double chance = Math.min(.82, Math.max(0,t-.11)*(.13+.055*fatigue+.39*severity));
        return new Hit(Math.min(1, .012+.48*severity+.047*t),
                Math.min(125, 4+94*severity+24*t+1.6*fatigue),chance);
    }
    public static double impulse(double power, double distance, double mass) {
        double falloff=Math.max(0,1-distance/(3.5+power*2.7));
        return Math.min(1.06, .22*power*falloff*falloff*Math.sqrt(1350/Math.max(500,mass)));
    }
    public static double repair(double wear) {
        return Math.max(0,wear-40);
    }
}