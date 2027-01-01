package ru.front.field.client;

import ivf.humvee.*;
import ivf.physics.math.*;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.player.AbstractClientPlayer;
import ru.front.field.CometRig;

public final class CometCabin {
    public static final Vec3 PIVOT=new Vec3(-.86,2.114,2.901);
    public static final Vec3 AXIS=new Vec3(0,Math.sin(Math.toRadians(23)),-Math.cos(Math.toRadians(23)));
    public static final HumveeDriverPose.Wheel WHEEL=new HumveeDriverPose.Wheel(PIVOT,AXIS,AXIS,.204,false,Double.NaN);
    private static final HumveeDriverPose.Hands PASSIVE=new HumveeDriverPose.Motion(WHEEL).update(0,0);
    private static final Map<CometRig,Motion> MOTION=new WeakHashMap<>();
    private static final class Motion {final HumveeDriverPose.Motion hands=new HumveeDriverPose.Motion(WHEEL);long nanos;}
    public static Vec3 hip(int seat){return new Vec3(seat==0?-.86:.86,1.68,2.453);}
    public static long poses;
    public static HumveeDriverPose.Pose pose(CometRig rig,AbstractClientPlayer person,float partial){
        poses++;
        int seat=rig.seat(person);
        if(seat!=0){
            // First person uses the grip endpoints as well as the seated bones.
            return HumveeCabinPose.sample(WHEEL,hip(seat),0,false,person.getModelName().equals("slim"),
                    PASSIVE,HumveeCabinPose.State.REST,seat);
        }
        var m=MOTION.computeIfAbsent(rig,e->new Motion());long now=System.nanoTime();
        double dt=m.nanos==0?0:Math.min(.1,(now-m.nanos)*1e-9);m.nanos=now;
        var hands=m.hands.update(rig.steeringWheel(partial),dt);
        return HumveeDriverPose.sample(WHEEL,hip(rig.seat(person)),rig.seat(person)==0,person.getModelName().equals("slim"),hands);
    }
    public static BoardingPath.Seat seat(int index){
        Vec3 hip=hip(index);Vec3 origin=hip.add(new Vec3(0,-.75,0));
        var rest=new HumveeDriverPose.Motion(WHEEL).update(0,0);
        var pose=HumveeDriverPose.sample(WHEEL,hip,false,false,rest);
        return new BoardingPath.Seat(origin,0,1,
            HumveeDriverPose.vehiclePoint(hip,pose.leftLeg().start().add(pose.rightLeg().start()).multiply(.5)),
            HumveeDriverPose.vehiclePoint(hip,pose.leftLeg().end()),
            HumveeDriverPose.vehiclePoint(hip,pose.rightLeg().end()),-pose.torsoPitch(),false);
    }
    public static BoardingPath.Way way(int index){
        int side=index==0?-1:1;
        return new BoardingPath.Way(BoardingPath.Kind.DOOR,new Vec3(side,0,0),1.58,2.82,1.09,2.75,Vec3.ZERO,0);
    }
    public static Vec3 riderOrigin(CometRig rig,net.minecraft.world.entity.Entity rider,double partial){
        if(rig.seat(rider)<0)return null;
        var climb=ivf.forge.client.BoardingClient.place(rider,partial);
        if(climb!=null)return climb.origin();
        var root=rig.chassis.rendered(rig.chassis.car.chassis().id(),partial);
        return root.worldPoint(hip(rig.seat(rider)).add(new Vec3(0,-.75,0)));
    }
    public static void pre(CometRig rig,net.minecraft.world.entity.Entity person,
        com.mojang.blaze3d.vertex.PoseStack stack,double partial){
        var root=rig.chassis.rendered(rig.chassis.car.chassis().id(),partial);
        var forward=root.rotation().rotate(Vec3.Z);
        var yaw=Quat.axisAngle(Vec3.Y,Math.atan2(forward.x(),forward.z()));
        var tilt=root.rotation().multiply(yaw.conjugate());
        stack.pushPose();
        var actual=riderOrigin(rig,person,partial);
        var shown=new Vec3(person.xOld+(person.getX()-person.xOld)*partial,
            person.yOld+(person.getY()-person.yOld)*partial,person.zOld+(person.getZ()-person.zOld)*partial);
        var correction=actual.subtract(shown);
        stack.translate(correction.x(),correction.y(),correction.z());
        var climb=ivf.forge.client.BoardingClient.place(person,partial);
        if(climb!=null){tilt=climb.tilt();float scale=(float)climb.scale();stack.scale(scale,scale,scale);}
        stack.mulPose(new org.joml.Quaternionf((float)tilt.x(),(float)tilt.y(),(float)tilt.z(),(float)tilt.w()));
    }
}
