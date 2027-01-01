package ru.front.field;

import static ru.front.field.CometMotion.*;

final class CometCheck {
    private static void require(boolean value,String what){if(!value)throw new AssertionError(what);}
    private static void mesh(){
        var expected=new java.util.HashSet<>(java.util.List.of("tractor","windows","trim","cab","steer",
                "tire","tread","farwheel","trailer","platform","leg","comet","aurora"));
        try(var in=java.nio.file.Files.newBufferedReader(java.nio.file.Path.of(
                "src/main/resources/assets/fielddynamics/models/entity/sever.obj"))){
            var obj=new ivf.render.model.ObjParser().parse(in,"sever.obj");
            require(obj.diagnostics().isEmpty(),"bad mesh");
            for(var part:obj.meshes()){
                require(expected.remove(part.name()),part.name());
                require(!part.vertices().isEmpty() && part.vertices().size()%3==0,"bad faces");
                var ring=new java.util.HashSet<Double>();
                for(var v:part.vertices()){
                    require(v.u()>0 && v.u()<1 && v.v()>0 && v.v()<1,"UV outside atlas");
                    require(Math.abs(v.normal().length()-1)<1e-5,"bad normal");
                    if((part.name().equals("aurora")||part.name().equals("comet")) && v.position().z()==.48){
                        var p=v.position();
                        double r=Math.hypot(p.x(),p.y());
                        require(Math.abs(r-(part.name().equals("aurora")?.51:.406))<.00001,"round section");
                        require((v.normal().x()*p.x()+v.normal().y()*p.y())/r>.99999,"smooth normals");
                        ring.add(Math.atan2(p.x(),p.y()));
                    }
                }
                if(part.name().equals("aurora")||part.name().equals("comet"))require(ring.size()>=64,"round profile");
            }
            require(expected.isEmpty(),"missing parts "+expected);
        }catch(java.io.IOException e){throw new AssertionError(e);}
    }

    static void run(){
        mesh();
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
