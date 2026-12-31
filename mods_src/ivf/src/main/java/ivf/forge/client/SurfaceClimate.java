package ivf.forge.client;

import ivf.physics.math.Vec3;

/** Bounded surface reservoirs. Time in seconds, temperature in C, relative wind in m/s.
 * Liquid is measured in mm of water equivalent; the display snow depth is 10x SWE. */
public final class SurfaceClimate {
    public static final Vec3[] DIRECTIONS = {Vec3.X, Vec3.Y, Vec3.Z,
        Vec3.X.multiply(-1), Vec3.Y.multiply(-1), Vec3.Z.multiply(-1)};
    public final Film[] faces = new Film[6];
    public final Film heated = new Film();
    public double cabin, fog, motor, brakes, lamps, wiper, humidity, sweepRate, vibration;
    public double airflowCoupling;
    public Vec3 drift = Vec3.ZERO, flow = Vec3.ZERO;
    private double remainingSweep;
    private boolean initial = true;

    public SurfaceClimate() {
        for (int i=0;i<6;i++) faces[i]=new Film();
    }
    public static double sat(double x) { return Math.min(1,Math.max(0,x)); }
    static double response(double a,double b,double dt,double seconds) {
        return b+(a-b)*Math.exp(-dt/seconds);
    }

    public static final class Film {
        public double water,snow,ice;
        public void step(double dt, double temperature, double rain, double flakes, double speed, double up) {
            double flat=sat(up);
            double retention=0.07+0.93*flat*flat;
            double incoming=flakes*retention*dt;
            snow+=incoming;
            water+=rain*dt;
            // Phase changes conserve water equivalent before drainage/evaporation.
            double heat=dt*Math.max(0,temperature)*(0.004+0.00006*speed);
            double thaw=Math.min(snow,heat);
            snow-=thaw;
            double melt=Math.min(ice,(heat-thaw)*0.45);
            ice-=melt;
            water+=thaw+melt;
            double freeze=Math.min(water,dt*Math.max(0,-temperature)*0.009);
            water-=freeze;
            ice+=freeze;
            double scour=Math.max(0,speed-12)*0.012;
            snow=Math.min(4.5,snow*Math.exp(-dt*(scour+0.025*(1-flat)+0.0004)));
            ice=Math.min(1.0,ice);
            double capacity=0.17+0.95*flat*flat;
            water=Math.min(capacity,water*Math.exp(-dt*(0.012+speed*0.003+0.105*(1-flat))));
            water=Math.max(0,water-dt*(0.0015+0.00055*Math.max(0,temperature)));
        }
        public double wet(){return sat(water/0.28);}
        public double cover(){return sat(snow/4.5);}
        public double glaze(){return sat(ice/0.48);}
    }

    public void step(double dt, double temp, double rain, double snow, Vec3 air, Vec3 up,
                     double throttle, double brake, boolean lit, boolean occupied, boolean sealed) {
        step(dt,temp,rain,snow,air,up,throttle,brake,lit,occupied,sealed,air.length());
    }

    public void step(double dt, double temp, double rain, double snow, Vec3 air, Vec3 up,
                     double throttle, double brake, boolean lit, boolean occupied, boolean sealed,double travelSpeed) {
        double speed=Math.min(220,air.length());
        if(initial){cabin=temp;initial=false;}
        motor=response(motor,throttle,dt,throttle>motor?14:55);
        vibration=response(vibration,throttle,dt,.19);
        brakes=response(brakes,brake,dt,brake>brakes?1.8:28);
        lamps=response(lamps,lit?1:0,dt,lit?5:12);
        double target=occupied && sealed ? Math.min(24,temp+7+motor*24) : temp;
        cabin=response(cabin,target,dt,sealed?14:1.6);
        humidity=response(humidity,occupied&&sealed?sat(0.65+rain*0.35-motor*0.45):0,dt,sealed?8:1);
        double glass=temp+(cabin-temp)*0.24+motor*4;
        double dew=cabin-(1-humidity)*14;
        fog=response(fog,sat((dew-glass)/9),dt,dew>glass?6:2);
        Vec3 drops=air.subtract(up.multiply(7)), flakes=air.subtract(up.multiply(1.6));
        for(int i=0;i<6;i++) {
            Vec3 n=DIRECTIONS[i];
            double r=rain*Math.min(2.4,Math.max(0,-drops.dot(n)/7)+0.16*(1-Math.abs(n.dot(up))));
            double s=snow*Math.min(2.0,Math.max(0,-flakes.dot(n)/1.6));
            faces[i].step(dt,temp,r*0.085,s*0.067,speed,n.dot(up));
        }
        heated.step(dt,temp+52,rain*0.085,snow*0.067,speed,1);
        // Ambient wind alone should not drive a stream uphill on a parked vehicle.
        double coupling=airflowCoupling=sat((travelSpeed-1)/9);
        Vec3 drag=air.multiply(0.0025*Math.min(speed,45));
        Vec3 pull=drag.multiply(coupling+(1-coupling)*Math.min(1,.008/Math.max(.0001,drag.length())))
                .subtract(up.multiply(.065));
        flow=pull.multiply(1/Math.max(1,pull.length()/1.6));
        drift=drift.add(flow.multiply(dt));
        if(rain+snow>0.045 && occupied) remainingSweep=1.5;
        else remainingSweep=Math.max(0,remainingSweep-dt);
        if(remainingSweep>0 || wiper>0) {
            sweepRate=0.45+0.55*sat(rain+snow);
            wiper+=dt*sweepRate;
            if(wiper>=1) wiper=remainingSweep>0?wiper-1:0;
        }
    }

    public boolean visible() {
        if(fog>0.008 || motor>0.04 || lamps>0.04) return true;
        for(Film f:faces) if(f.water+f.snow+f.ice>0.002) return true;
        return false;
    }
}
