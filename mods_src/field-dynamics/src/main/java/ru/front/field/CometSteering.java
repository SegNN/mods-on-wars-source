package ru.front.field;

/** Continuous critically damped steering presentation; angles are never wrapped. */
public final class CometSteering {
    private double angle,velocity;
    public double angle(){return angle;}
    public double update(double target,double dt){
        if(!Double.isFinite(target)||!Double.isFinite(dt)||dt<=0)return angle;
        dt=Math.min(.1,dt);
        double omega=10,offset=angle-target,term=velocity+omega*offset,decay=Math.exp(-omega*dt);
        angle=target+(offset+term*dt)*decay;
        velocity=(velocity-omega*term*dt)*decay;
        return angle;
    }
}
