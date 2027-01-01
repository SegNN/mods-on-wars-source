package ru.front.field;

/** Pure animation curves for the two arcade variants. Units are blocks and game ticks. */
public final class CometMotion {
    private CometMotion(){}
    public static final int RAISE=64, FLASH=12, RESET=50;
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
