package ru.front.field.physics;

public final class Rolling {
    private Rolling(){}
    public record Velocity(double x,double y,double z,boolean bounce,boolean stopped){}
    /** Физика отдельного лома после восстановления машины. Скорости в блоках за тик. */
    public static Velocity update(double x,double y,double z,boolean wallX,boolean ground,boolean wallZ,boolean track){
        if(!Double.isFinite(x+y+z))return new Velocity(0,0,0,false,true);
        boolean bounce=ground&&y<-.105;
        double friction=ground?(track?.62:bounce?.83:.954):.994;
        x*=friction*(wallX?-.41:1);z*=friction*(wallZ?-.41:1);
        y=ground?(bounce?-y*(track?.19:.39):0):y*.996;
        boolean stopped=ground&&!bounce&&x*x+z*z<.000045;
        return new Velocity(stopped?0:x,y,stopped?0:z,bounce,stopped);
    }
}
