package ru.front.field.physics;

/** Визуальный профиль. Не участвует в расчёте серверного урона или блоков. */
public final class BlastModel {
    private BlastModel(){}
    public static double scale(double power){
        return Double.isFinite(power)&&power>0?ImpactModel.clamp(Math.cbrt(power/5.0),.24,5.6):0;
    }
    public static double range(double distance){
        return ImpactModel.clamp(1.0/(1+Math.pow(Math.max(0,distance)/152.0,1.48)),.12,1);
    }
    public static double density(double distance,int active,int budget){
        return range(distance)*ImpactModel.clamp(1-.8*active/Math.max(1.0,budget),.18,1);
    }
    public static int smokeLife(int seconds,double fraction){
        return (int)Math.round(20*ImpactModel.clamp(seconds*(.76+.46*ImpactModel.clamp(fraction,0,1)),15,45));
    }
    public static double shake(double distance,double scale){
        if(!Double.isFinite(distance+scale)||distance<0||scale<=0)return 0;
        double f=Math.max(0,1-distance/(32+33*scale));
        return Math.min(1.4,.48+.41*scale)*f*f;
    }
    private static double smooth(double value){
        double r=ImpactModel.clamp(value,0,1);
        return r*r*(3-2*r);
    }
    /** Условная шкала модов. У маленьких взрывов остаётся контрольная настройка Humvee.
     * Профиль выбирается по игровому заряду, не по радиусу полного урона. */
    public static double heavy(double power){
        return Double.isFinite(power)?smooth((power-3.5)/4.0):0;
    }
    public static double dronePower(double shove){
        if(!Double.isFinite(shove)||shove<=0)return 0;
        return 3.5*Math.min(1,Math.sqrt(shove/2500.0))+4.5*smooth((shove-2500)/30000);
    }
    public static double mineExposure(double power,double gap,double visibility,boolean underneath){
        if(!Double.isFinite(power+gap+visibility)||power<=0)return 0;
        if(underneath)return 1;
        double f=ImpactModel.clamp(1-Math.max(0,gap-1.42)/Math.max(1,3.2*Math.cbrt(power)-1.42),0,1);
        return f*f*(.18+.82*ImpactModel.clamp(visibility,0,1));
    }
    public static double chassisKick(double power,double falloff,double mass){
        return chassisKick(power,falloff,mass,false);
    }
    public static double chassisKick(double power,double falloff,double mass,boolean under){
        if(!Double.isFinite(power+falloff+mass)||power<=0||falloff<=0||mass<=0)return 0;
        double exposure=Math.min(1,falloff), scale=Math.min(1,Math.sqrt(power/1.3));
        double strength=scale*(1+heavy(power)*(under?.065:.77));
        return Math.min(7.5,Math.sqrt(3.5)*strength*(1.55+.97*exposure)*exposure
            * Math.pow(2500/Math.max(520,mass),.62));
    }
    public record Kick(double x,double y,double z,double armX,double armY,double armZ) {
        public static final Kick ZERO=new Kick(0,0,0,0,0,0);
    }
    public static Kick reaction(double dx,double dy,double dz,double intensity,boolean beneath){
        return reaction(dx,dy,dz,intensity,beneath,3.5,.5,.5);
    }
    /** X поперёк шасси, Z вдоль, Y строго по вертикали. У центра варьируем
     * только точку приложения. Линейный импульс в этой зоне всегда вертикальный. */
    public static Kick reaction(double dx,double dy,double dz,double intensity,boolean beneath,
                                double power,double rollVariation,double pitchVariation){
        if(!Double.isFinite(dx+dy+dz+intensity+power+rollVariation+pitchVariation)||intensity<=0)return Kick.ZERO;
        double distance=Math.hypot(dx,dz),strong=heavy(power);
        double width=smooth((distance-.14)/1.08);
        double floor=beneath?1:smooth((-dy+.18)/1.18);
        double close=strong*(1-smooth((distance-1.10)/.68));
        // На грунте тяжёлый боковой толчок должен преодолеть сопротивление колёс.
        double lateral=beneath?.112:(.73-(.47-.654*strong)*floor);
        double horizontal=intensity*lateral*width/Math.max(.14,distance);
        double lift=dy>.72&&!beneath?-.125: (beneath?.765:.095+.47*floor+strong*(.02-.396*floor)+.105*close);
        double lever=ImpactModel.clamp(.82/Math.max(.55,distance),.04,.85);
        double ax=ImpactModel.clamp(dx*lever,-.88,.88),az=ImpactModel.clamp(dz*lever,-.88,.88);
        double height=beneath?-.15:ImpactModel.clamp(.21+dy*.17+strong*(.062+.164*floor)+close*.422,.025,1.15);
        if(beneath){
            double center=1-smooth((distance-.12)/.58);
            double roll=ImpactModel.clamp(rollVariation,-1,1);
            double pitch=ImpactModel.clamp(pitchVariation,-1,1);
            double rx=Math.copySign(.17+.15*Math.abs(roll),Math.abs(dx)>.055?dx:roll);
            double rz=Math.copySign(.21+.19*Math.abs(pitch),Math.abs(dz)>.075?dz:pitch);
            ax=ax*(1-center)+rx*center;
            az=az*(1-center)+rz*center;
            if(center<1){
                // Отрыв у ступицы даёт кивок носа/кормы и небольшой разворот.
                ax+=.164*Math.signum(dx)*smooth(Math.abs(dx))*(1-center);
                az+=.16*Math.copySign(1,Math.abs(dz)>.08?dz:pitch)*(1-center);
            }
        }else if(strong>0){
            az+=strong*.235*Math.copySign(1,Math.abs(dz)>.15?dz:pitchVariation)*width;
        }
        return new Kick(-dx*horizontal,intensity*lift,-dz*horizontal,ax,height,az);
    }
    /** Один физический толчок на событие, даже если его выдали несколько обработчиков.
     * Разные источники с собственными ID могут сработать в одной точке в один тик. */
    public static final class PushHistory {
        private final long[] ticks=new long[12];
        private final int[] ids=new int[12];
        private final double[] x=new double[12],y=new double[12],z=new double[12];
        private int size,cursor;
        public boolean accept(long now,int source,double px,double py,double pz){
            if(!Double.isFinite(px+py+pz))return false;
            for(int i=0;i<size;i++){
                long dt=now-ticks[i];if(dt<0||dt>2)continue;
                if(source!=0&&ids[i]!=0){
                    if(ids[i]==source)return false;
                }else if(dt==0){
                    double a=x[i]-px,b=y[i]-py,c=z[i]-pz;
                    if(a*a+b*b+c*c<.0625)return false;
                }
            }
            x[cursor]=px;y[cursor]=py;z[cursor]=pz;ticks[cursor]=now;ids[cursor]=source;
            cursor=(cursor+1)%ticks.length;size=Math.min(ticks.length,size+1);return true;
        }
    }
    public static final class Recent {
        private final double[] x=new double[48],y=new double[48],z=new double[48];
        private final int[] sources=new int[48];
        private final long[] ticks=new long[48];
        private int cursor;
        public void clear(){java.util.Arrays.fill(sources,0);cursor=0;}
        /** Каналы одного события от IVF, FLPV, ShadedWar. Соседние выстрелы одного источника остаются раздельными. */
        public boolean accept(long now,double px,double py,double pz,int source){
            if(!Double.isFinite(px+py+pz)||source==0)return false;
            for(int i=0;i<ticks.length;i++){
                if(sources[i]==0||now<ticks[i]||now-ticks[i]>3)continue;
                double dx=px-x[i],dy=py-y[i],dz=pz-z[i];
                double d=dx*dx+dy*dy+dz*dz;
                boolean repeat=(sources[i]&source)!=0;
                if(d<(repeat?.0036:1.55)&&(!repeat||now==ticks[i])){sources[i]|=source;return false;}
            }
            x[cursor]=px;y[cursor]=py;z[cursor]=pz;ticks[cursor]=now;sources[cursor]=source;
            cursor=(cursor+1)%ticks.length;return true;
        }
    }
}
