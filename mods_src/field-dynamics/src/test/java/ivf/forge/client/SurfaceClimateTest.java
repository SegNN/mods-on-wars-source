package ivf.forge.client;
import ivf.physics.math.Vec3;

public final class SurfaceClimateTest {
    private static void run(SurfaceClimate c,int ticks,double temp,double rain,double snow,Vec3 air,boolean on) {
        for(int i=0;i<ticks;i++) c.step(0.05,temp,rain,snow,air,Vec3.Y,on?1:0,on?1:0,on,true,true);
    }
    private static void require(boolean b){if(!b)throw new AssertionError("surface climate");}
    public static void verify() {
        SurfaceClimate parked=new SurfaceClimate();
        parked.step(.05,10,1,0,new Vec3(0,0,-15),Vec3.Y,0,0,false,true,true,0);
        require(parked.flow.y()<-.06 && Math.abs(parked.flow.z())<.01);
        // Same initial film on two panes. Reversing the pane's Y axis reverses
        // motion in its texture, not the gravitational direction in world space.
        for(int sign:new int[]{1,-1}) {
            Rivulets r=new Rivulets(.28,1,17);
            Vec3 up=ivf.physics.math.Quat.axisAngle(Vec3.X,sign==1?.44:Math.PI-.44).rotate(Vec3.Y);
            for(int i=0;i<100;i++)r.advance(i/60.0,parked.flow,Vec3.X,up,1);
            int peak=0,longest=0;
            for(int y=0;y<r.height;y++)for(int x=0;x<r.width;x++) {
                if(r.thickness(x,y)<225)continue;
                peak++;
                int trace=0;
                for(int j=y+sign;j>=0 && j<r.height;j+=sign) {
                    int w=0;
                    for(int k=Math.max(0,x-9);k<=Math.min(r.width-1,x+9);k++)w=Math.max(w,r.thickness(k,j));
                    if(w<18)break;
                    trace++;
                }
                longest=Math.max(longest,trace);
            }
            require(peak>0 && longest>=30);
            for(int i=100;i<280;i++)r.advance(i/60.0,Vec3.ZERO,Vec3.X,up,0);
            for(int y=0;y<r.height;y++)for(int x=0;x<r.width;x++)require(r.thickness(x,y)==0);
        }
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
