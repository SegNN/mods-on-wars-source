package ivf.forge.client;

import ivf.physics.math.Vec3;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Random;

/** A liquid thickness field in the material coordinates of one moving pane.
 * Only the mobile front sees the current force. Its deposited film stays put. */
public final class Rivulets {
    public static final int LIMIT=512;
    public final int width,height;
    private final double sx,sy;
    private final byte[] wake, image;
    private final Drop[] drops;
    private final Random random;
    private double last=Double.NaN, decayClock;
    private static final class Drop {
        double x,y,life,scale,phase,turn;
    }
    private static int resolution(double metres) {
        return Math.max(16,Math.min(LIMIT,8*(int)Math.ceil(metres*71)));
    }
    public Rivulets(double w,double h,long seed) {
        width=resolution(w);height=resolution(h);
        sx=width/w;sy=height/h;
        wake=new byte[width*height];image=new byte[wake.length];
        random=new Random(seed);
        drops=new Drop[Math.max(1,Math.min(96,(int)Math.ceil(42*w*h)))];
        for(int i=0;i<drops.length;i++) {
            Drop d=drops[i]=new Drop();
            d.life=-random.nextDouble()*.82;
        }
    }
    private void start(Drop d,double x,double y) {
        d.scale=.58+random.nextDouble()*.70;
        d.phase=random.nextDouble()*6.283;
        d.turn=0;
        d.life=.55+random.nextDouble()*2.2;
        d.x=random.nextDouble()*width;
        d.y=random.nextDouble()*height;
        if(random.nextDouble()<.32) {
            if(Math.abs(x)>Math.abs(y))d.x=x>0?0:width-1;
            else d.y=y>0?0:height-1;
        }
    }
    private void stamp(byte[] field,double x,double y,double radius,double peak) {
        double rx=Math.max(1.25,sx*radius),ry=Math.max(1.25,sy*radius);
        int right=Math.min(width-1,(int)(x+rx)),top=Math.min(height-1,(int)(y+ry));
        for(int j=Math.max(0,(int)(y-ry));j<=top;j++){
            double dy=(j-y)/ry;
            for(int i=Math.max(0,(int)(x-rx));i<=right;i++) {
                double dx=(i-x)/rx;
                double z=1-dx*dx-dy*dy;
                if(z<=0)continue;
                int index=j*width+i, value=(int)(peak*z*z);
                if(value>(field[index]&255))field[index]=(byte)value;
            }
        }
    }
    // Both axes rotate with the pane. No projection of old displacements into a new pose.
    public void advance(double time,Vec3 flow,Vec3 right,Vec3 up,double wet) {
        double dt=time-last;
        if(!(dt>=0) || dt>1) {
            Arrays.fill(wake,(byte)0);
            dt=1.0/60;
        }
        last=time;
        if(dt==0)return;
        double x=flow.dot(right),y=flow.dot(up);
        double speed=Math.hypot(x,y);
        double dx=x/Math.max(.0001,speed),dy=y/Math.max(.0001,speed);
        decayClock+=dt;
        if(decayClock>=.04) {
            int fade=(int)Math.round(256*Math.exp(-decayClock*(wet>.08?.68:2.6)));
            for(int i=0;i<wake.length;i++)wake[i]=(byte)(((wake[i]&255)*fade)>>8);
            decayClock=0;
        }
        int count=Math.max(1,(int)Math.ceil(dt*60));
        for(int k=0;k<count;k++) {
            double step=dt/count;
            for(int i=0;i<drops.length;i++) {
                Drop d=drops[i];
                if(wet*1.85<(i+.25)/drops.length) {d.life=Math.min(d.life,0);continue;}
                if(d.life<=0) {
                    d.life+=step;
                    if(d.life<=0 || speed<.002){d.life=Math.min(0,d.life);continue;}
                    start(d,x,y);
                }
                d.phase+=step*(4.4+4*d.scale);
                double slip=.84+.26*Math.sin(d.phase)+.23*Math.sin(2.42*d.phase);
                double travel=Math.min(.92,speed*3.1)*d.scale*slip*step;
                d.turn+=Math.min(1,step*17)*(.32*Math.sin(d.phase*2.7)+.25*Math.sin(d.phase*5.2)-d.turn);
                double bend=d.turn/(1+speed*4);
                double ax=travel*(dx-bend*dy)*sx,ay=travel*(dy+bend*dx)*sy;
                double radius=(.0046+.0011*Math.sin(d.phase*4.8))*d.scale;
                int samples=Math.max(1,(int)Math.ceil(Math.hypot(ax,ay)*1.25));
                for(int n=0;n<samples;n++) {
                    d.x+=ax/samples;d.y+=ay/samples;
                    stamp(wake,d.x,d.y,radius,138*d.scale);
                }
                d.life-=step;
                if(d.life<=0 || d.x<0 || d.x>=width || d.y<0 || d.y>=height)
                    d.life=-.10-random.nextDouble()*.65;
            }
        }
        System.arraycopy(wake,0,image,0,image.length);
        for(Drop d:drops)if(d.life>0) {
            for(int k=0;k<5;k++) {
                double r=.0061*d.scale*(1-.09*k);
                stamp(image,d.x-dx*sx*r*k*.52,d.y-dy*sy*r*k*.52,r,255-21*k);
            }
        }
    }
    public void write(ByteBuffer buffer){buffer.clear();buffer.put(image).flip();}
    int thickness(int x,int y){return image[y*width+x]&255;}
}
