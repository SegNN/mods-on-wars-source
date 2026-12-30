package ru.front.field.physics;

public final class Winch {
    private Winch(){}
    public record Pull(double acceleration,boolean broken){}
    // Сопротивление волочению становится заметнее, когда буксир перестаёт тянуть.
    public static double dragScale(double speed,double dt,boolean taut){
        if(!Double.isFinite(speed+dt)||speed<=.002)return 0;
        return Math.max(0,1-(taut?1.05:3.85)*ImpactModel.clamp(dt,0,.1)/speed);
    }
    public static Pull solve(double distance,double slack,double relativeSpeed,double towMass,double leadMass){
        if(!Double.isFinite(distance+slack+relativeSpeed+towMass+leadMass)||distance>slack+5.25
            ||slack<1||towMass<=0||leadMass<=0||towMass>leadMass*2.2)return new Pull(0,true);
        double extension=distance-slack;
        if(extension<0)return new Pull(0,false);
        double acceleration=ImpactModel.clamp(extension*6.4+relativeSpeed*3.1,0,Math.min(11,10.5*leadMass/towMass));
        return new Pull(acceleration,false);
    }
}
