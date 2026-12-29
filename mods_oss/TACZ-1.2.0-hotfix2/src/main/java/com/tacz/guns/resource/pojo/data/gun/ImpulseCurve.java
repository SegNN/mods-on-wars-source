package com.tacz.guns.resource.pojo.data.gun;

import org.apache.commons.math3.analysis.polynomials.PolynomialFunction;
import org.apache.commons.math3.analysis.polynomials.PolynomialSplineFunction;
import java.util.concurrent.ThreadLocalRandom;

/** Camera travel in game degrees. Keep the pack author's amplitudes and TaCZ multipliers. */
final class ImpulseCurve {
    enum Family {
        SIDEARM(1.09,43,285), COMPACT(.92,39,240), CARBINE(1.02,52,345),
        RIFLE(1.15,59,414), SHOTGUN(1.21,73,520), HEAVY(1.25,79,620),
        SUPPORT(.97,57,386), OTHER(1.0,56,380);
        final double force, rise, duration;
        Family(double force, double rise, double duration) {
            this.force=force; this.rise=rise; this.duration=duration;
        }
    }

    static Family select(String key, int rate) {
        return switch (key) {
            case "9mm","45acp","acp45","57x28","46x30","9x18","380acp" ->
                rate>=650 ? Family.COMPACT : Family.SIDEARM;
            case "357mag","50ae","500","44mag" -> Family.SIDEARM;
            case "12g","12ga","12gauge","20g" -> Family.SHOTGUN;
            case "50bmg","338","416barrett","300winmag","127x108","40mm","daffas_40mm","rpg_rocket" -> Family.HEAVY;
            case "556x45","545x39","300blk" -> Family.CARBINE;
            case "762x54","308","30_06","762x51","762x39" -> rate>740 ? Family.SUPPORT : Family.RIFLE;
            default -> Family.OTHER;
        };
    }

    static PolynomialSplineFunction sample(GunRecoilKeyFrame[] frames, float modifier, Family family, boolean yaw) {
        return curve(frames, modifier, family, yaw, ThreadLocalRandom.current().nextDouble());
    }

    static PolynomialSplineFunction curve(GunRecoilKeyFrame[] frames, float modifier, Family family, boolean yaw, double random) {
        if (frames==null || frames.length==0 || !Float.isFinite(modifier)) return null;
        double peak=0, strength=-1;
        for (GunRecoilKeyFrame frame : frames) {
            if (frame==null || frame.getValue()==null || frame.getValue().length<2) continue;
            float[] range=frame.getValue();
            double weight=Math.max(Math.abs(range[0]),Math.abs(range[1]));
            if (Double.isFinite(weight) && weight>strength) {
                strength=weight;
                peak=range[0]+(range[1]-range[0])*random;
            }
        }
        if (strength<0) return null;
        double amount=modifier*family.force*peak*(yaw ? .94 : .96+.08*random);
        double rise=family.rise*(yaw?1.19:1), end=family.duration;
        // Zero slopes at extrema, with a continuous tangential velocity during the return.
        // Leave an exact zero plateau to ensure the last camera delta is sampled at low FPS.
        double[] t={0,rise*.46,rise,rise+(end-rise)*.29,end*.76,end,end+250};
        double[] v={0,.50*amount,amount,.59*amount,-.051*amount,0,0};
        double[] m={0,1.58*amount/rise,0,-2.14*amount/(end-rise),0,0,0};
        PolynomialFunction[] pieces=new PolynomialFunction[t.length-1];
        for(int i=0;i<pieces.length;i++){
            double h=t[i+1]-t[i], slope=(v[i+1]-v[i])/h;
            pieces[i]=new PolynomialFunction(new double[]{v[i],m[i],(3*slope-2*m[i]-m[i+1])/h,(m[i]+m[i+1]-2*slope)/(h*h)});
        }
        return new PolynomialSplineFunction(t,pieces);
    }
}