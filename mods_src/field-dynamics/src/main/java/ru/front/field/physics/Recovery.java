package ru.front.field.physics;

/** Засчитывается движение на буксире. Телепорт, просто прицепленный трос и езда по кругу не считаются. */
public final class Recovery {
    private Recovery(){}
    /** Краткий рывок на пороге/плите не обрывает эвакуацию. Телепорту нет послабления. */
    public static boolean snap(double distance,double limit,int strained,boolean recovery){
        if(!Double.isFinite(distance+limit)||distance<0||limit<=0)return true;
        return distance>limit&&(!recovery||distance>limit+2.25||strained>=7);
    }
    public static double credit(double last,double travelled,double speed,double seconds,boolean pulled){
        if(!pulled||!Double.isFinite(last+travelled+speed+seconds)||travelled<.0005
            || ImpactModel.discontinuity(seconds,travelled,speed)||travelled>4)return last;
        return Math.max(0,last)+travelled;
    }
    public static boolean delivered(boolean workshop,boolean arrived,boolean beganInside,boolean pulled,
                                    double credited,double furthest,int minimum){
        if(!workshop)return false;
        if(arrived)return true;
        if(!pulled||!Double.isFinite(credited+furthest))return false;
        if(beganInside)return credited>=minimum && furthest>=minimum*.5;
        return credited>=1.5 && furthest>=1;
    }
}
