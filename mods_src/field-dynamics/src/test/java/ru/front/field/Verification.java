package ru.front.field;

import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeDamage.Part;
import ivf.humvee.ImpactWatch;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ru.front.field.physics.*;
import ru.front.field.voxel.*;
import java.util.*;
import static ru.front.field.physics.Trauma.*;
import static ru.front.field.physics.Trauma.Care.*;

/** Tests use the pack's actual IVF jar for contact detection, masks, energy and repair. */
public final class Verification {
    private static int checks;
    private static void ok(boolean b,String name){if(!b)throw new AssertionError(name);checks++;}
    private static boolean eq(double a,double b){return Math.abs(a-b)<1e-5;}
    public static void main(String[] args) throws Exception{
        CometCheck.run();
        ivf.forge.client.SurfaceClimateTest.verify();
        ivf.forge.aircraft.helictl.RotorStrikeTest.verify();
        com.flpv.compat.PuskCheck.verify();
        com.fullfud.fullfud.common.entity.FlightPoseCheck.verify();
        impacts(); recovery(); suspension(); medicine(); voxels(); recoil(); blast(); randomized();
        System.out.println("FIELD CHECK OK "+checks);
    }
    private static ImpactWatch.Impact sample(boolean fall,boolean jump,boolean suppress) {
        ImpactWatch watch=new ImpactWatch(.05,new Vec3(-1,0,-2),new Vec3(1,2,2));
        Vec3 pos=Vec3.ZERO;
        for(int i=0;i<38;i++){
            Vec3 v=i<30?(fall?new Vec3(0,-9,0):new Vec3(0,0,14)):Vec3.ZERO;
            if(i==30&&jump)pos=pos.add(new Vec3(50,0,0));
            watch.observe(pos,Quat.IDENTITY,v,suppress,false,false);
            var hit=watch.take();
            if(hit!=null)return hit;
            pos=pos.add(v.multiply(.05));
        }
        return null;
    }
    private static void compressedLanding(double dt,double speed,boolean hard) {
        ImpactWatch watch=new ImpactWatch(dt,new Vec3(-1,0,-2),new Vec3(1,2,2));
        Vec3 pos=Vec3.ZERO;
        int contacts=0;
        for(int i=0;i<Math.round(1.7/dt);i++){
            double t=i*dt;
            Vec3 v=new Vec3(0,-speed*Math.min(1,Math.max(0,1-(t-.5)/.22)),0);
            watch.observe(pos,Quat.IDENTITY,v,false,false,false);
            var impact=watch.take();
            if(impact!=null){
                contacts++;
                ok(impact.kind()==ImpactWatch.Kind.LANDING,"vertical deceleration is a landing");
                ok(impact.deltaV()>=speed-.72&&impact.deltaV()<=speed+.01,"integrated compression "+dt);
                ok(ImpactModel.estimate(speed,impact.deltaV(),3100,true,false,.3,.2,0,0,1).active()==hard,"landing threshold");
            }
            pos=pos.add(v.multiply(dt));
        }
        ok(contacts==1,"one landing, no rebound damage");
    }
    private static void impacts(){
        for(double dt:new double[]{1.0/120.0,1.0/60.0,.05}){
            compressedLanding(dt,10.8,true);
            compressedLanding(dt,4.4,false);
        }
        ImpactWatch acceleration=new ImpactWatch(.05,new Vec3(-1,0,-2),new Vec3(1,2,2));
        Vec3 pos=Vec3.ZERO;
        for(int i=0;i<42;i++){
            Vec3 v=new Vec3(0,0,Math.min(18,Math.max(0,i-24)*2.85));
            acceleration.observe(pos,Quat.IDENTITY,v,false,false,false);
            ok(acceleration.take()==null,"acceleration is not an impact "+i);
            pos=pos.add(v.multiply(.05));
        }
        var landing=new ImpactModel.Landing();
        double[] lossTrace={-3.8,-4.28,-4.77,-5.26,-5.75,-6.24,-6.73,-7.22,-7.71,-8.19,-8.68,-9.17,-9.66,
            -10.15,-10.637,-9,-7.6,-6.33,-5.74,-4.27,-1.91,-.523,.53,.45,.12,0};
        int recorded=0;
        for(double vy:lossTrace){
            double dv=landing.observe(.05,vy*.05,vy,false);
            if(dv>0){recorded++;ok(dv>10&&dv<11,"measured spring compression");}
        }
        ok(recorded==1,"one crash across 7 suspension ticks");
        for(double vy:lossTrace)ok(landing.observe(.05,0,vy,false)==0,"no vertical travel");
        for(double vy:lossTrace)ok(landing.observe(.05,vy*.05,vy,vy < -5)==0,"suppression resets old fall");
        for(double vy:lossTrace)ok(landing.observe(.05,vy*.025,vy/2,false)==0,"small landing");
        for(double vy:lossTrace)ok(landing.observe(.05,vy*.05,vy,vy == -4.27)==0,"teleport in rebound");
        for(int i=0;i<45;i++){
            double vy=-11+.25*i;
            ok(landing.observe(.05,vy*.05,vy,false)==0,"no sustained slope damage");
        }
        var h=sample(false,false,false);
        ok(h!=null&&h.kind()==ImpactWatch.Kind.HIT&&eq(h.deltaV(),14),"IVF frontal impulse");
        var l=sample(true,false,false);
        ok(l!=null&&l.kind()==ImpactWatch.Kind.LANDING&&eq(l.deltaV(),9),"IVF landing");
        ok(sample(false,true,false)==null&&sample(false,false,true)==null,"no teleport damage");
        var d=new HumveeDamage();
        var loss=ImpactModel.estimate(14,9,2500,false,false,1,.95,0,0,1);
        var fatigue=ImpactModel.estimate(14,9,2500,false,false,1,.95,8,.7,1);
        var glancing=ImpactModel.estimate(14,9,2500,false,false,.1,.05,0,0,1);
        var heavy=ImpactModel.estimate(14,9,28000,false,true,1,.95,0,0,1);
        ok(loss.active()&&loss.engine()>glancing.engine()&&loss.cooling()>glancing.cooling(),"front takes engine and radiator");
        ok(fatigue.separationChance()>loss.separationChance()&&loss.separationChance()>glancing.separationChance(),"fatigue & proximity");
        ok(heavy.engine()<loss.engine()&&heavy.structure()<loss.structure(),"heavy vehicle");
        ok(!ImpactModel.estimate(35,2.1,1000,false,false,1,1,80,1,1).active(),"high speed scrape");
        ok(!ImpactModel.estimate(16,5.1,2000,true,false,1,1,0,0,1).active(),"gentle landing");
        ok(!ImpactModel.estimate(21,9,2500,false,false,1,1,0,0,0).active(),"disabled");
        ok(!d.absorb(Part.ENGINE,loss.engine()*Part.ENGINE.failureJoules)&&eq(d.integrity(Part.ENGINE),1-loss.engine()),"IVF engine");
        for(int k=0;k<8;k++)d.absorb(Part.ENGINE,loss.engine()*Part.ENGINE.failureJoules);
        ok(d.broken(Part.ENGINE)&&!d.broken(Part.TRANSMISSION),"accumulated engine failure");
        ok(d.absorb(Part.RIGHT_FRONT,Part.RIGHT_FRONT.failureJoules)&&!d.broken(Part.LEFT_FRONT),"only hit wheel");
        var state=d.snapshot(); d.repair(Part.ENGINE);
        ok(d.integrity(Part.ENGINE)==1&&d.broken(Part.RIGHT_FRONT),"service does not replace wheel");
        d.restore(state);ok(d.broken(Part.RIGHT_FRONT)&&d.broken(Part.ENGINE),"IVF damage survives save");
        double t=0;for(int i=0;i<60;i++)t=ImpactModel.heat(t,1,18,true);
        ok(t==1&&ImpactModel.heat(t,1,0,false)<1,"heat and cooldown");
        System.out.println("IVF CONTACT + DAMAGE OK");
    }
    private static void recovery(){
        ok(!Recovery.delivered(false,false,false,true,99,99,8),"workshop required");
        ok(!Recovery.delivered(true,false,false,false,99,99,8),"must enter on tow");
        ok(!Recovery.delivered(true,false,false,true,.2,.1,8),"static rope");
        ok(Recovery.delivered(true,false,false,true,1.51,1.2,8),"tow into workshop");
        ok(!Recovery.delivered(true,false,true,true,6.1,4,8),"mine inside workshop");
        ok(!Recovery.delivered(true,false,true,true,9,1,8),"circles");
        ok(Recovery.delivered(true,false,true,true,8,4,8),"recovered inside zone");
        ok(Recovery.delivered(true,true,false,false,2,2,8),"release before repair");
        ok(eq(Recovery.credit(0,24,1,.05,true),0),"teleport");
        ok(eq(Recovery.credit(3,.3,8,.05,true),3.3),"travel");
        ok(eq(Recovery.credit(3,.3,8,.05,false),3),"not towed");
        ok(Winch.dragScale(4,.05,true)>Winch.dragScale(4,.05,false),"locked hub drag");
        double coast=4;
        for(int n=0;n<26;n++)coast*=Winch.dragScale(coast,.05,false);
        ok(coast==0&&Winch.dragScale(.04,.05,true)==0,"stop without reverse");
        ok(Winch.solve(20,6,.1,2500,3500).broken(),"overstretch");
        ok(Winch.solve(7,6,.1,35000,2500).broken(),"cannot drag tank with bike");
        ok(Winch.solve(6.6,6,.1,2500,3500).acceleration()>0,"spring");
        ok(Winch.solve(5,6,.9,2500,3500).acceleration()==0,"slack");
        var wheel=Rolling.update(.5,-.33,0,true,true,false,false);
        var track=Rolling.update(.5,-.33,0,true,true,false,true);
        ok(wheel.bounce()&&wheel.x()<0&&wheel.y()>track.y(),"ricochet");
        ok(Rolling.update(.003,-.02,0,false,true,false,false).stopped(),"rest");
        System.out.println("TOW + DEBRIS OK");
    }
    private static void suspension(){
        int n=47;double[] h=new double[n],z=new double[n],w=new double[n],d=new double[n],delta=new double[n];
        for(int i=0;i<n;i++){
            h[i]=i<31?0:1;w[i]=TreadFlex.influence(1,0,h[i]);z[i]=i*.147;
            delta[i]=i<17&&i>12?.5:0;
        }
        TreadFlex.solve(h,z,delta,d,w,true);
        ok(d[15]>.46&&d[12]>.2&&d[9]<.12&&d[6]==0,"suspension and tension");
        for(int i=1;i<31;i++)ok(Math.abs(d[i]-d[i-1])<.111,"link pitch "+i);
        for(int i=31;i<n;i++)ok(d[i]==0,"upper branch "+i);
        Arrays.fill(delta,0);TreadFlex.solve(h,z,delta,d,w,false);
        ok(d[15]>.20&&d[15]<.4,"settling");
        for(int i=0;i<17;i++)TreadFlex.solve(h,z,delta,d,w,false);
        ok(d[15]==0,"return to neutral");
        ok(TreadFlex.tilt(0,1,.1)==-38&&TreadFlex.tilt(1,0,0)==0,"link angle cap");
        System.out.println("MTS TREAD OK");
    }
    private static void medicine(){
        ok(SPLINT.ticks(true)==160&&SPLINT.ticks(false)==80&&BANDAGE.ticks(false)<BANDAGE.ticks(true),"care durations");
        Trauma timer=new Trauma();timer.pain=1200;timer.injury[5]=34;
        for(int n=0;n<1199;n++)timer.timers(1);
        ok(!timer.limp()&&timer.pain==1&&timer.timers(1)&&timer.limp(),"1200 ticks exact");
        Trauma t=new Trauma();ok(!t.treat(SPLINT)&&!t.treat(PAINKILLER)&&!t.treat(BANDAGE),"no unnecessary treatment");
        t.fall(.8);ok(!t.active(),"safe fall");
        t.fall(10);ok(t.mustCrawl()&&t.totalBleeding()==0&&t.broken==48,"broken legs");
        ok(t.treat(PAINKILLER)&&t.mustCrawl(),"pain relief cannot set bones");
        ok(t.treat(SPLINT)&&t.treat(SPLINT)&&!t.treat(SPLINT)&&!t.mustCrawl()&&!t.limp(),"both splints");
        for(int i=1;i<=59;i++)t.second(false,false,i);
        ok(t.pain==20&&t.movement()==1,"59 seconds");
        t.second(false,false,60);ok(t.pain==0&&t.limp()&&t.movement()<1,"limp returns");
        for(int i=61;i<=330;i++)t.second(false,false,i);
        ok(!t.active(),"recovery with splint");
        t.hit(LEFT_LEG,11,Cause.ROUND,true);
        ok(t.mustCrawl()&&t.totalBleeding()>0&&t.treat(SPLINT)&&t.limp(),"severe single fracture");
        ok(t.treat(PAINKILLER)&&!t.limp()&&t.totalBleeding()>0,"no hemostasis by pain relief");
        t.hit(LEFT_LEG,6,Cause.ROUND,true);ok(t.mustCrawl(),"reinjury");
        int during=0;
        for(int i=1;i<=6;i++)during+=t.second(true,false,i);
        ok(during>0&&t.treat(BANDAGE)&&t.second(false,false,8)==0,"bleeding, bandage");
        t.hit(LEFT_ARM,10,Cause.ROUND,false);t.hit(TORSO,11,Cause.BLAST,false);
        ok(t.mostUrgent(BANDAGE)==TORSO&&t.treat(BANDAGE)&&t.totalBleeding()>0,"triage");
        ok(t.second(true,true,10)==0,"protected state");
        t.stabilize();ok(!t.mustCrawl()&&t.totalBleeding()==0,"kit");
        Trauma light=new Trauma(),heavy=new Trauma(),fast=new Trauma();
        light.ram(7,650,4,true,false);heavy.ram(7,22000,4,true,false);fast.ram(11,650,17,false,true);
        ok(light.injury[HEAD]<heavy.injury[HEAD]&&heavy.concussion>0,"mass affects head injury");
        ok(fast.injury[HEAD]>light.injury[HEAD]&&fast.injury[RIGHT_LEG]>0,"speed, prone, side");
        System.out.println("TRAUMA + CARE OK");
    }
    private static void voxels(){
        double[] x={0,0,-.34,.34,-.13,.13},y={1.68,1.2,1.20,1.20,.42,.42};
        for(int i=0;i<6;i++){
            var hit=BodyTrace.resolve(x[i],y[i],-.7,0,0,1,-1,false);
            ok(hit.part()==i&&hit.entrance()>=0,"voxel part "+i);
            var p=VoxelBodyPart.values()[i];int bones=0,flesh=0;
            for(double a=p.hitMinX()+.01;a<p.hitMaxX();a+=.03125)
                for(double b=p.hitMinY()+.01;b<p.hitMaxY();b+=.03125){
                    var h=BodyTrace.resolve(a,b,.55,0,0,-.001,-1,false);
                    ok(h.part()==i,"voxel grid "+i);
                    if(h.bone())bones++;else flesh++;
                }
            ok(bones>0&&flesh>0,"bone mask "+i+" bone="+bones+" flesh="+flesh);
        }
        ok(BodyTrace.resolve(0,1.34,.7,0,0,-1,1,true).part()==0,"TaCZ headshot");
        ok(BodyTrace.resolve(Double.NaN,1,1,0,0,0,3,false).part()==3,"invalid vectors");
        System.out.println("VOXELS OK");
    }
    private static void recoil(){
        ok(Recoil.profile("rifle","tacz:545x39")==Recoil.Style.ASSAULT,"AK74");
        ok(Recoil.profile("rifle","tacz:762x39")==Recoil.Style.BATTLE,"AKM");
        ok(Recoil.profile("mg","556x45")==Recoil.Style.SUPPORT,"M249");
        ok(Recoil.profile("smg","9mm")==Recoil.Style.SMG,"MP5");
        ok(Recoil.profile("sniper","50bmg")==Recoil.Style.HEAVY,"heavy");
        ok(Recoil.profile("sniper","762x54",false)==Recoil.Style.MARKSMAN,"SVD");
        ok(Recoil.profile("sniper","762x54",true)==Recoil.Style.BOLT,"manual");
        ok(Recoil.profile("smg","maxstuff:nails",false)==Recoil.Style.UTILITY,"nail gun");
        ok(Recoil.profile("pistol","12g",false)==Recoil.Style.HEAVY_PISTOL,"special pistol");
        ok(Recoil.profile(null,null)==Recoil.Style.ASSAULT,"fallback");
        double last=0;
        for(var s:Recoil.Style.values()){
            Recoil r=new Recoil();
            var first=r.shot(1,"a",s,false,false,false,0,0,1.0);last=first.pitch();
            for(int i=1;i<=12;i++){
                var a=r.shot(1+i*.086,"a",s,false,false,false,0,0,1.0);
                ok(a.pitch()>=last&&a.pitch()<=first.pitch()*1.36&&Math.abs(a.roll())<=1,"burst "+s);
                last=a.pitch();
            }
            ok(first.pitch()*1.2<last,"sustained fire "+s);
            ok(eq(r.shot(2.06,"b",s,false,false,false,0,0,1.0).pitch(),first.pitch()),"switch");
            ok(r.shot(4,"b",s,true,false,false,0,0,1.0).yaw()<first.yaw(),"crouch");
            ok(r.shot(6,"b",s,false,true,true,0,0,1.0).kick()<first.kick(),"prone support");
            ok(r.shot(8,"b",s,false,false,false,.6,80,1.0).pitch()>first.pitch(),"injured arms");
            ok(eq(r.shot(10,"b",s,false,false,false,0,0,1.0).pitch(),first.pitch()),"recovery");
        }
        System.out.println("RECOIL "+Recoil.Style.values().length+" OK");
    }
    private static void blast(){
        var e=new BlastModel.Recent();
        ok(e.accept(1,1,1,1,1)&&!e.accept(1,1,1,1,1)&&!e.accept(2,1.2,1,1,2),"one visual per source");
        ok(e.accept(3,1,1,1,1)&&e.accept(4,4,1,1,1)&&e.accept(8,1,1,1,2),"successive impacts");
        e.clear();ok(e.accept(1,1,1,1,2),"new world");
        ok(BlastModel.smokeLife(24,0)>=300&&BlastModel.smokeLife(24,1)<=600,"smoke life");
        ok(BlastModel.shake(0,1)>BlastModel.shake(48,1)&&BlastModel.shake(200,1)==0,"distance");
        ok(BlastModel.density(50,0,480)>BlastModel.density(50,440,480),"budget");
        ok(BlastModel.density(300,0,480)<BlastModel.density(50,0,480),"distance LOD");
        ok(BlastModel.scale(-1)==0&&BlastModel.scale(Double.NaN)==0,"invalid VFX");
        ok(BlastModel.smokeLife(15,0)>=300&&BlastModel.smokeLife(45,1)<=900,"user smoke bounds");
        ok(BlastModel.chassisKick(4,.9,2000)>BlastModel.chassisKick(4,.9,13200),"blast by mass");
        ok(BlastModel.chassisKick(4,.1,2200)<BlastModel.chassisKick(4,.9,2200),"blast by distance");
        ok(BlastModel.chassisKick(4,Double.NaN,2000)==0&&BlastModel.chassisKick(4,1,-1)==0,"invalid blast");
        ok(BlastModel.chassisKick(100,10,12)<=7.5,"limit");
        var left=BlastModel.reaction(-1,-.8,0,2,true);
        var right=BlastModel.reaction(1,-.8,0,2,true);
        var centre=BlastModel.reaction(.001,-.8,.008,2,true);
        var side=BlastModel.reaction(2,0,0,2,false);
        ok(eq(left.y(),right.y())&&eq(left.x(),-right.x())&&left.x()>0&&left.armX()<0,"mirrored wave");
        ok(centre.x()==0&&centre.z()==0&&centre.y()>0,"centred mine");
        ok(Math.abs(side.x())>right.x()*-2&&Math.abs(side.y())<right.y(),"side thrust");
        ok(BlastModel.reaction(0,9,0,2,false).y()<0,"impulse from above");
        ok(BlastModel.reaction(0,0,Double.NaN,9,true)==BlastModel.Kick.ZERO,"invalid input");
        var pushes=new BlastModel.PushHistory();
        ok(pushes.accept(15,9,12,.1,.2),"first force");
        ok(!pushes.accept(15,9,12.4,.1,.2),"drone duplicate from displaced centre");
        ok(!pushes.accept(15,0,12.1,.1,.2),"duplicate without source");
        ok(!pushes.accept(17,9,12.1,.1,.2),"deferred hook");
        ok(pushes.accept(15,10,12,.1,.2),"different drone same coordinates");
        ok(pushes.accept(18,9,12,.1,.2),"new event after quiet");
        ok(!pushes.accept(19,5,0,Double.NaN,0),"invalid centre");
        double heavy=BlastModel.chassisKick(7.5,1,2900),light=BlastModel.chassisKick(1.3,1,2900);
        ok(heavy>light*1.6&&heavy<light*2,"heavy lateral kick");
        ok(BlastModel.chassisKick(7.5,1,2900,true)<light*1.1,"underbody kick limited");
        ok(BlastModel.dronePower(2500)<BlastModel.dronePower(32500),"drone scale");
        ok(BlastModel.mineExposure(7.5,1,1,false)>BlastModel.mineExposure(7.5,4,1,false),"ground attenuation");
        for(int i=0;i<101;i++){
            double t=i*.02-1;
            var vertical=BlastModel.reaction(0,-.8,0,heavy,true,7.5,t,-t);
            ok(vertical.x()==0&&vertical.z()==0&&vertical.y()>0,"no asymmetric translation");
            ok(Math.abs(vertical.armX())>.16&&Math.abs(vertical.armX())<.33,"bounded roll");
            ok(Math.abs(vertical.armZ())>.20&&Math.abs(vertical.armZ())<.41,"bounded pitch");
        }
        for(int k=1;k<7;k++)ok(!Recovery.snap(9.35,8,k,true),"short towing jerk");
        ok(Recovery.snap(8.0001,8,7,true)&&Recovery.snap(10.3,8,1,true),"real overload");
        ok(Recovery.snap(8.1,8,1,false)&&!Recovery.snap(8,8,12,true),"ordinary rope limit");
        ok(Recovery.snap(Double.NaN,8,1,true),"invalid rope length");
        var seat=new TrackBudget.Candidate(1,true,false,false,80,false);
        var bot=new TrackBudget.Candidate(2,false,true,true,1,true);
        var near=new TrackBudget.Candidate(3,false,false,false,4,true);
        var far=new TrackBudget.Candidate(4,false,false,false,51,true);
        var occupied=new TrackBudget.Candidate(5,true,false,true,0,true);
        var budget=new TrackBudget(2);
        ok(budget.select(List.of(seat,bot,near,far,occupied)).equals(Set.of(1,5)),"crew priority");
        ok(budget.select(List.of(bot,near,far)).equals(Set.of(3)),"convoys stay light");
        for(int k=0;k<15;k++)budget.observe(22,2);
        ok(!budget.observe(71,2)&&budget.current()==2,"single spike");
        budget.observe(22,2);
        for(int k=0;k<5;k++)budget.observe(43,2);
        ok(budget.current()==1&&budget.select(List.of(bot,near,seat)).equals(Set.of(1)),"last occupied vehicle");
        for(int k=0;k<139;k++)budget.observe(19,2);
        ok(budget.current()==1&&budget.observe(19,2)&&budget.current()==2,"restore slowly");
        ok(budget.observe(51,2,23)&&budget.select(List.of(seat)).isEmpty(),"emergency protection");
        for(int k=0;k<64;k++)budget.observe(17,2,0);
        ok(budget.current()==0&&budget.observe(17,2)&&budget.current()==1,"temporary relief");
        var single=new TrackBudget(1);
        var entrant=new TrackBudget.Candidate(0,true,false,false,0,true);
        ok(single.select(List.of(entrant,occupied)).equals(Set.of(5)),"driver keeps chain on equal distance");
        ok(single.select(List.of(entrant,near)).equals(Set.of(0)),"player replaces unoccupied");
        var four=new TrackBudget(4);
        var group=new ArrayList<TrackBudget.Candidate>();
        for(int k=0;k<16;k++)group.add(new TrackBudget.Candidate(k,k>=12,k<10,false,k,true));
        ok(four.select(group).equals(Set.of(12,13,14,15)),"upper limit with columns");
        System.out.println("Blast, convoy and recovery OK");
        System.out.println("VFX OK");
    }
    private static void randomized(){
        Random rng=new Random(5214);
        for(int i=0;i<20000;i++){
            double speed=rng.nextDouble()*70,delta=rng.nextDouble()*53,mass=410+rng.nextDouble()*80000;
            double front=rng.nextDouble(),proximity=rng.nextDouble(),wear=rng.nextDouble();
            int hits=rng.nextInt(20);boolean track=rng.nextBoolean(),landing=rng.nextBoolean();
            var a=ImpactModel.estimate(speed,delta,mass,landing,track,front,proximity,hits,wear,1);
            var b=ImpactModel.estimate(speed+2,delta+.5,mass,landing,track,front,proximity,hits+1,wear,1);
            ok(a.separationChance()>=0&&a.separationChance()<=.94&&a.engine()>=0&&a.transmission()>=0&&a.cooling()>=0,"bounded");
            ok(a.engine()<=b.engine()&&a.separationChance()<=b.separationChance(),"monotone");
            var t=new Trauma();t.hit(rng.nextInt(6),rng.nextDouble()*22,Cause.values()[rng.nextInt(5)],rng.nextBoolean());
            t.treat(Care.values()[rng.nextInt(3)]);t.sanitize();
            ok((t.splinted&~t.broken)==0&&t.movement()<=1&&t.movement()>0&&!(t.mustCrawl()&&t.limp()),"status invariants");
            double x=rng.nextDouble(),y=-rng.nextDouble(),z=rng.nextDouble();
            var d=Rolling.update(x,y,z,rng.nextBoolean(),true,rng.nextBoolean(),track);
            ok(d.x()*d.x()+d.y()*d.y()+d.z()*d.z()<=x*x+y*y+z*z,"passive rebound");
        }
        System.out.println("20,000 deterministic cases OK");
    }
}
