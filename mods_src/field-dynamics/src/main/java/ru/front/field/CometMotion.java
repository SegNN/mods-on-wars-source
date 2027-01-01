package ru.front.field;

/** Pure animation curves for the two arcade variants. Units are blocks and game ticks. */
public final class CometMotion {
    private CometMotion(){}
    public static final int RAISE=64, FLASH=12, RESET=50;
    public static final double HITCH=4.15, LINK=4.7;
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
    public static double steering(double a,double b){
        double d=(b-a)%360;
        return d>180?d-360:d< -180?d+360:d;
    }
    public static double follow(double old,double yaw,double desired){
        double next=old+Math.max(-6,Math.min(6,steering(old,desired)));
        return yaw+Math.max(-53,Math.min(53,steering(yaw,next)));
    }
}
