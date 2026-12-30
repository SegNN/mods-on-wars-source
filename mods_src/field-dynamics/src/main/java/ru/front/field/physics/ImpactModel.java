package ru.front.field.physics;

/** Баланс игры. Вход IVF в м/с, не в блоках за тик. Учитываем потерю скорости по нормали. */
public final class ImpactModel {
    private ImpactModel() {}
    public record Loss(double engine, double transmission, double cooling, double structure,
                       double separationChance, double track, double severity) {
        public boolean active() { return severity > 0; }
    }
    private static final Loss ZERO = new Loss(0,0,0,0,0,0,0);
    public static double clamp(double x, double lo, double hi) { return Math.min(hi, Math.max(lo,x)); }

    public static Loss estimate(double speed, double delta, double mass, boolean landing, boolean tracked,
                                double front, double proximity, int previousHits, double wear, double scale) {
        if (!Double.isFinite(speed+delta+mass+front+proximity+wear+scale) || mass<=0 || scale<=0) return ZERO;
        double normal = Math.min(Math.max(0,delta), Math.max(0,speed)*1.25);
        double threshold = landing ? 5.3 : 3.8;
        if (normal <= threshold || speed<2) return ZERO;
        front=clamp(front,0,1);
        proximity=clamp(proximity,0,1);
        double resistance = clamp(Math.pow(2500 / mass, 0.21),0.53,1.3) * (tracked ? .79 : 1);
        double intensity = clamp((normal*normal-threshold*threshold)/(landing ? 156.0 : 210.0),0,2.25)
                         * resistance * scale;
        double fatigue = 1 + .055*clamp(previousHits,0,12)+.28*clamp(wear,0,1);
        double engine = intensity*(landing ? .15 : .115 + .44*front) * fatigue;
        double transmission = intensity*(landing ? .46 : .17+.14*(1-front))*fatigue;
        double cooling = intensity*(landing ? .08 : .12+.65*front);
        double hull = intensity*(tracked ? 17 : 32);
        double wheel = normal < 5 ? 0 : clamp(intensity*(.052+.255*proximity)
                * (1+.145*clamp(previousHits,0,12)+.5*clamp(wear,0,1))
                * clamp(speed/13,.45,1.55),0,.94);
        double track = intensity*(landing ? .62 : .26+.32*proximity)*fatigue;
        return new Loss(engine,transmission,cooling,hull,wheel,track,intensity);
    }

    /**
     * Досчитывает посадку по серверным позам, даже когда IVF объединяет физические
     * шаги пустой машины и не возвращает событие от обработчика звука.
     * Пиковая скорость должна сопровождаться реальным спуском, затем торможением.
     */
    public static final class Landing {
        private double peak, descent, sincePeak;
        public void reset(){peak=descent=sincePeak=0;}
        public boolean falling(){return peak>0;}
        public double observe(double dt,double dy,double vy,boolean suppressed){
            if (suppressed || dt<=0 || dt>.16 || !Double.isFinite(dt+dy+vy)) {
                reset();return 0;
            }
            if (peak==0 && vy> -3.5)return 0;
            if (dy<0)descent+=Math.min(-dy,dt*(Math.max(peak,-vy)+1.5));
            if(-vy>=peak){peak=-vy;sincePeak=0;}else sincePeak+=dt;
            // Keep the entry speed across a long spring stroke, but not a gentle descent.
            if(sincePeak>.43){reset();return 0;}
            if(vy < -.7)return 0;
            double delta=peak>=5.3 && descent>=.9 && sincePeak>0
                ?Math.min(peak*1.12,peak+vy):0;
            reset();
            return delta>5.3?delta:0;
        }
    }

    /** Небольшой разрыв контура не выключает двигатель мгновенно. */
    public static double heat(double last,double cooling,double speed,boolean running) {
        if (!Double.isFinite(last+cooling+speed)) return 0;
        double rise = running && cooling>=.7 ? (.006+.025*clamp(speed/15,0,1))*clamp(cooling,.7,1) : -.028;
        return clamp(last+rise,0,1);
    }

    /** Используется только для снимков с реальной серверной позицией, без доверия пакету эффекта. */
    public static boolean discontinuity(double dt,double travel,double speed) {
        return !Double.isFinite(dt+travel+speed) || dt<=0 || dt>.16 || travel>Math.max(1.75,dt*speed*1.65+.65);
    }
}
