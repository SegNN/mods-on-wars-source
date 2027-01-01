package ru.front.field;

import static ru.front.field.CometMotion.*;

final class CometCheck {
    private static void require(boolean value,String what){if(!value)throw new AssertionError(what);}
    static void run(){
        for(boolean heavy:new boolean[]{false,true}){
            int frames=duration(heavy),crests=0;
            double prior=0;
            for(int i=1;i<=frames;i++){
                double t=(double)i/frames,last=(double)(i-1)/frames;
                double x=forward(t,heavy)-forward(last,heavy);
                double y=up(t,heavy)-up(last,heavy);
                require(x>0 && Math.hypot(x,y)<2.5,"discontinuous frame "+i);
                if(prior>0&&y<0)crests++;
                prior=y;
            }
            require(crests==1&&up(1,heavy)<0,"arc must return below start");
        }
        for(int i=-720;i<720;i++){
            double f=follow(i,i,i+357);
            require(Math.abs(steering(i,f)+3)<.001,"yaw seam");
            for(int a=-145;a<146;a+=7)require(Math.abs(steering(i,follow(i+50,i,i+a)))<=53.01,"articulation");
        }
        require(ease(-1)==0 && ease(1)==1 && ease(2)==1,"pose clamp");
        System.out.println("COMET CHECK OK");
    }
}
