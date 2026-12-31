package ivf.forge.client;
import ivf.physics.math.Vec3;

public final class SurfaceClimateTest {
    private static void run(SurfaceClimate c,int ticks,double temp,double rain,double snow,Vec3 air,boolean on) {
        for(int i=0;i<ticks;i++) c.step(0.05,temp,rain,snow,air,Vec3.Y,on?1:0,on?1:0,on,true,true);
    }
    private static void require(boolean b){if(!b)throw new AssertionError("surface climate");}
    public static void verify() {
        SurfaceClimate c=new SurfaceClimate();
        run(c,1000,-6,0,1,Vec3.ZERO,false);
        require(c.faces[1].snow>3 && c.faces[3].snow==0 && c.faces[4].snow==0 && c.fog>0);
        require(c.heated.snow==0 && c.heated.water>0);
        run(c,80,-6,0,0,new Vec3(0,0,-68),false);
        require(c.faces[1].snow<0.3 && c.drift.z()<0);
        run(c,400,7,1,0,new Vec3(-8,0,0),true);
        require(c.faces[0].wet()>0.5 && c.faces[3].wet()<0.25 && c.lamps>0.9 && c.brakes>0.9);
        run(c,500,-5,0,0,Vec3.ZERO,false);
        require(c.faces[1].ice>0.05 && c.wiper==0);
        run(c,3000,20,0,0,Vec3.ZERO,false);
        require(c.faces[1].water==0 && c.faces[1].ice==0 && c.faces[1].snow==0);
        System.out.println("IVF SURFACE CLIMATE OK");
    }
}
