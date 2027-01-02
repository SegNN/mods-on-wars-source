package ru.front.field;

/** Pure animation curves for the two arcade variants. Units are blocks and game ticks. */
public final class CometMotion {
    private CometMotion(){}
    public static final int RAISE=64, FLASH=12, RESET=50;
    public static final double ROCKET_LENGTH=10.6;
    public static final double WHEEL=.738;
    public static final int AXLES=6;
    public static double axle(int i){
        return switch(i){
            case 0 -> 1.34;
            case 1 -> -1.43;
            case 2,3,4,5 -> -4.87-1.56*(i-2);
            default -> throw new IllegalArgumentException("Invalid axle");
        };
    }
    /** Entry fraction of a ray segment through the wheel, in wheel-local coordinates. */
    public static double tireHit(double x,double y,double z,double dx,double dy,double dz){
        double lo=0,hi=1,miss=Double.POSITIVE_INFINITY;
        if(Math.abs(dx)<1e-10){
            if(Math.abs(x)>.265)return miss;
        }else{
            double a=(-.265-x)/dx,b=(.265-x)/dx;
            lo=Math.max(lo,Math.min(a,b));hi=Math.min(hi,Math.max(a,b));
        }
        double a=dy*dy+dz*dz,b=y*dy+z*dz,c=y*y+z*z-WHEEL*WHEEL;
        if(a<1e-16){
            if(c>0)return miss;
        }else{
            double det=b*b-a*c;
            if(det<0)return miss;
            double d=Math.sqrt(det);
            lo=Math.max(lo,(-b-d)/a);hi=Math.min(hi,(-b+d)/a);
        }
        return lo<=hi?lo:miss;
    }
    public static double slide(double lift){return -11.35-1.31*ease(lift*2.7);}
    public static double height(double lift){return 3.09-1.755*ease((lift-.6)/.4);}
    public static double capAngle(double lift){return 123*ease((lift-.84)/.16);}
    public static double ease(double x){
        x=Math.max(0,Math.min(x,1));
        return x*x*(3-2*x);
    }
    public static int duration(boolean heavy){return heavy?124:98;}
    public static double forward(double t,boolean heavy){
        return (heavy?78:60)*t*t*(2-t);
    }
    public static double up(double t,boolean heavy){
        return (heavy?50:34)*Math.sin(Math.PI*t)*(.32+.68*ease(3*t))-9*t*t;
    }
}
