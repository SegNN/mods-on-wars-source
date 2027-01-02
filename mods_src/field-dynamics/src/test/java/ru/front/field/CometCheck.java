package ru.front.field;

import static ru.front.field.CometMotion.*;

final class CometCheck {
    private static void require(boolean value,String what){if(!value)throw new AssertionError(what);}
    private static void mesh(){
        var expected=new java.util.HashSet<>(java.util.List.of("tractor","windows","trim","cab","steer",
                "dashTrim","dashPrint","dashNeedle","dashKey","dashToggle","dashSelector",
                "dashPark","dashHorn","dashGreen","dashAmber","dashRed",
                "tire","tread","farwheel","hull","platform","canister","cover","doorLeft","doorRight","doorGlassLeft","doorGlassRight","leg","comet"));
        try(var in=java.nio.file.Files.newBufferedReader(java.nio.file.Path.of(
                "src/main/resources/assets/fielddynamics/models/entity/sever.obj"))){
            var obj=new ivf.render.model.ObjParser().parse(in,"sever.obj");
            require(obj.diagnostics().isEmpty(),"bad mesh");
            for(var part:obj.meshes()){
                require(expected.remove(part.name()),part.name());
                require(!part.vertices().isEmpty() && part.vertices().size()%3==0,"bad faces");
                if(part.name().equals("cab")){
                    require(part.bounds().min().x()-.29 > -1.5 && part.bounds().max().x()-.29 < 1.5,"cab width");
                    require(part.bounds().max().z()+.28 < 3.75,"cab windshield clearance");
                }
                var ring=new java.util.HashSet<Double>();
                for(var v:part.vertices()){
                    require(v.u()>0 && v.u()<1 && v.v()>0 && v.v()<1,"UV outside atlas");
                    require(Math.abs(v.normal().length()-1)<1e-5,"bad normal");
                    if((part.name().equals("aurora")||part.name().equals("comet")) && v.position().z()==.63){
                        var p=v.position();
                        double r=Math.hypot(p.x(),p.y());
                        require(Math.abs(r-.72)<.00001,"round section");
                        require((v.normal().x()*p.x()+v.normal().y()*p.y())/r>.99999,"smooth normals");
                        ring.add(Math.atan2(p.x(),p.y()));
                    }
                }
                if(part.name().equals("comet")){
                    require(ring.size()>=96,"round profile");
                    require(Math.abs(part.bounds().max().z()-10.6)<.002,"rocket length");
                    require(part.bounds().max().x()<.80 && part.bounds().min().x()>-.80,"canister clearance");
                }
            }
            require(expected.isEmpty(),"missing parts "+expected);
        }catch(java.io.IOException e){throw new AssertionError(e);}
    }

    static void run(){
        mesh();
        require(Double.isInfinite(tireHit(-2,.7,.7,4,0,0)),"empty corner intercepted");
        require(Double.isInfinite(tireHit(.3,-2,0,0,4,0)),"outside tire width");
        require(Math.abs(tireHit(-2,.1,.1,4,0,0)-1.735/4)<1e-6,"sidewall");
        require(Math.abs(tireHit(0,-2,0,0,4,0)-(2-WHEEL)/4)<1e-6,"tread");
        for(boolean heavy:new boolean[]{false,true}){
            int frames=duration(heavy),crests=0;
            double prior=0;
            for(int i=1;i<=frames;i++){
                double t=(double)i/frames,last=(double)(i-1)/frames;
                double x=forward(t,heavy)-forward(last,heavy);
                double y=up(t,heavy)-up(last,heavy);
                require(x>=0 && Math.hypot(x,y)<2.5,"discontinuous frame "+i);
                if(prior>0&&y<0)crests++;
                prior=y;
            }
            require(crests==1&&up(1,heavy)<0,"arc must return below start");
        }
        require(vertical((double)CometFlight.EXIT/duration(false),-9)>11.2,"ignition after tube clearance");
        require(horizontal(.35)==0 && Math.abs(vertical(.36,-9)-75)<.001,"vertical first phase");
        require(Math.abs(vertical(.52,-9)-105)<.001,"second climb");
        require(Math.abs(horizontal(1)-1)<1e-8 && vertical(1,12)==12,"target endpoint");
        try(var in=java.nio.file.Files.newBufferedReader(java.nio.file.Path.of("src/main/resources/assets/fielddynamics/models/entity/oreshnik.obj"))){
            var mesh=new ivf.render.model.ObjParser().parse(in,"oreshnik.obj");
            require(mesh.diagnostics().isEmpty()&&mesh.meshes().size()==1,"imported mesh");
            var rocket=mesh.meshes().get(0);require(rocket.name().equals("oreshnik"),"imported name");
            require(Math.abs(rocket.bounds().max().z()-ROCKET_LENGTH)<.002,"imported length");
            for(var v:rocket.vertices())require(Math.hypot(v.position().x(),v.position().y())<.811,"imported canister clearance");
        }catch(java.io.IOException e){throw new AssertionError(e);}
        require(AXLES==6,"six axles");
        for(int i=1;i<AXLES;i++)require(axle(i-1)-axle(i)>2*WHEEL,"wheel overlap");
        require(Math.abs(slide(0)+11.35)<.001 && capAngle(0)==0,"transport pose");
        for(int i=0;i<=100;i++){
            double t=i*.01;
            require(height(t)-1.324*Math.sin(Math.PI*t*.5)-.986*Math.cos(Math.PI*t*.5)>-.11,"below ground");
            require(slide(t)+12.984*Math.cos(Math.PI*t*.5)<2.03,"cab clearance");
        }
        require(ease(-1)==0 && ease(1)==1 && ease(2)==1,"pose clamp");
        var steering=new CometSteering();
        double previous=0;
        for(int i=0;i<120;i++){
            double angle=steering.update(11,1d/120);
            require(angle>=previous&&angle<=11,"steering overshoot");previous=angle;
        }
        require(previous>10.99,"steering response");
        double prior=previous;
        for(int i=0;i<240;i++){
            double angle=steering.update(-11,1d/120);
            require(Math.abs(angle-prior)<.7&&angle>=-11,"steering reversal jump");prior=angle;
        }
        require(prior< -10.99,"steering full rotation");
        var low=new CometSteering();var high=new CometSteering();
        for(int i=0;i<30;i++)low.update(7,1d/30);
        for(int i=0;i<144;i++)high.update(7,1d/144);
        require(Math.abs(low.angle()-high.angle())<1e-8,"frame rate dependent steering");
        System.out.println("COMET CHECK OK");
    }
}
