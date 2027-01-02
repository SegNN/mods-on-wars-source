package ru.front.field;

import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import ru.front.field.client.FieldClient;
import ru.front.field.physics.Trauma;

public final class FieldNetwork {
    private static final String VERSION="8";
    private static final SimpleChannel NET=NetworkRegistry.newSimpleChannel(FieldDynamics.key("state"),
            ()->VERSION,VERSION::equals,VERSION::equals);
    private FieldNetwork(){}
    public record Status(int subject,int broken,int splints,int bleed,int pain,int concussion,int arms,
                         boolean crawl,boolean limp,int pulling,int pulledBy,int wounds,int progress,int operation){
        static Status read(FriendlyByteBuf b) {
            return new Status(b.readVarInt(),b.readUnsignedByte(),b.readUnsignedByte(),b.readVarInt(),b.readVarInt(),
                b.readVarInt(),b.readUnsignedByte(),b.readBoolean(),b.readBoolean(),b.readInt(),b.readInt(),
                b.readUnsignedByte(),b.readUnsignedByte(),b.readByte());
        }
        void write(FriendlyByteBuf b){
            b.writeVarInt(subject);b.writeByte(broken);b.writeByte(splints);b.writeVarInt(bleed);b.writeVarInt(pain);
            b.writeVarInt(concussion);b.writeByte(arms);b.writeBoolean(crawl);b.writeBoolean(limp);
            b.writeInt(pulling);b.writeInt(pulledBy);b.writeByte(wounds);b.writeByte(progress);b.writeByte(operation);
        }
        static Status of(ServerPlayer p, Trauma t,int pull,int by,int progress,int op){
            int wounds=0;for(int i=0;i<6;i++)if(t.injury[i]>0)wounds|=1<<i;
            return new Status(p.getId(),t.broken,t.splinted,t.totalBleeding(),(t.pain+19)/20,(t.concussion+19)/20,t.armStress(),
                    t.mustCrawl(),t.limp(),pull,by,wounds,progress,op);
        }
    }
    public record Glass(double x,double y,double z,float radius,int count){}
    public static void glass(net.minecraft.world.entity.Entity v,ivf.physics.math.Vec3 at,double radius,int count){
        if(!v.level().isClientSide&&at!=null)
            NET.send(PacketDistributor.TRACKING_ENTITY.with(()->v),new Glass(at.x(),at.y(),at.z(),(float)radius,count));
    }
    public record Line(int tow,int lead){}
    static void cable(net.minecraft.world.entity.Entity tow,net.minecraft.world.entity.Entity lead){
        NET.send(PacketDistributor.TRACKING_ENTITY.with(()->tow),new Line(tow.getId(),lead==null?-1:lead.getId()));
    }
    public record MarkerTarget(int entity,java.util.UUID marker){}
    public static void markerTarget(int vehicle,java.util.UUID marker){NET.sendToServer(new MarkerTarget(vehicle,marker));}
    public record Console(int entity,int action){}
    public static void select(int vehicle,int action){NET.sendToServer(new Console(vehicle,action));}
    static void rig(CometRig entity,CometChassis.Packet packet){
        NET.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(()->entity),packet);
    }
    public record MapPoint(int entity,net.minecraft.core.BlockPos point){}
    public static void mapPoint(int entity,net.minecraft.core.BlockPos point){NET.sendToServer(new MapPoint(entity,point));}
    public record TargetNote(int entity,String message){}
    public static void targetNote(ServerPlayer p,int entity,String message){NET.send(PacketDistributor.PLAYER.with(()->p),new TargetNote(entity,message));}
    public static void init(){
        NET.registerMessage(7,TargetNote.class,(m,b)->{b.writeVarInt(m.entity());b.writeUtf(m.message(),512);},
            b->new TargetNote(b.readVarInt(),b.readUtf(512)),(m,supplier)->{
                var ctx=supplier.get();ctx.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->ru.front.field.client.CometConsole.note(m.entity(),m.message())));ctx.setPacketHandled(true);
            },Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        NET.registerMessage(6,MapPoint.class,(m,b)->{b.writeVarInt(m.entity());b.writeBlockPos(m.point());},
            b->new MapPoint(b.readVarInt(),b.readBlockPos()),(m,supplier)->{
                var ctx=supplier.get();ctx.enqueueWork(()->{
                    var p=ctx.getSender();if(p!=null&&p.serverLevel().getEntity(m.entity()) instanceof CometRig rig)rig.choosePoint(p,m.point());
                });ctx.setPacketHandled(true);
            },Optional.of(NetworkDirection.PLAY_TO_SERVER));
        NET.registerMessage(5,MarkerTarget.class,(m,b)->{b.writeVarInt(m.entity());b.writeUUID(m.marker());},
            b->new MarkerTarget(b.readVarInt(),b.readUUID()),(m,supplier)->{
                var ctx=supplier.get();ctx.enqueueWork(()->{
                    var p=ctx.getSender();if(p!=null&&p.serverLevel().getEntity(m.entity()) instanceof CometRig rig)rig.chooseMarker(p,m.marker());
                });ctx.setPacketHandled(true);
            },Optional.of(NetworkDirection.PLAY_TO_SERVER));
        NET.registerMessage(4,CometChassis.Packet.class,(m,b)->{
            b.writeVarInt(m.entity());b.writeUUID(m.uuid());b.writeLong(m.step());b.writeVarInt(m.poses().size());
            for(var p:m.poses()){
                b.writeDouble(p.at().x());b.writeDouble(p.at().y());b.writeDouble(p.at().z());
                b.writeFloat((float)p.rotation().x());b.writeFloat((float)p.rotation().y());
                b.writeFloat((float)p.rotation().z());b.writeFloat((float)p.rotation().w());
            }
            for(var v:java.util.List.of(m.velocity(),m.omega())){b.writeFloat((float)v.x());b.writeFloat((float)v.y());b.writeFloat((float)v.z());}
        },b->{
            int id=b.readVarInt();var uuid=b.readUUID();long step=b.readLong();int count=b.readVarInt();
            if(count<1||count>48)throw new IllegalArgumentException("Invalid body count");
            var list=new java.util.ArrayList<CometChassis.Pose>();
            for(int i=0;i<count;i++)list.add(new CometChassis.Pose(
                new ivf.physics.math.Vec3(b.readDouble(),b.readDouble(),b.readDouble()),
                new ivf.physics.math.Quat(b.readFloat(),b.readFloat(),b.readFloat(),b.readFloat())));
            return new CometChassis.Packet(id,uuid,step,java.util.List.copyOf(list),
                new ivf.physics.math.Vec3(b.readFloat(),b.readFloat(),b.readFloat()),
                new ivf.physics.math.Vec3(b.readFloat(),b.readFloat(),b.readFloat()));
        },(m,supplier)->{
            var ctx=supplier.get();
            ctx.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->{
                var mc=net.minecraft.client.Minecraft.getInstance();
                if(mc.level!=null&&mc.level.getEntity(m.entity()) instanceof CometRig rig){rig.ensureChassis();rig.receive(m);}
            }));
            ctx.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        NET.registerMessage(3,Console.class,(m,b)->{b.writeVarInt(m.entity);b.writeByte(m.action);},
            b->new Console(b.readVarInt(),b.readUnsignedByte()),(m,supplier)->{
                var ctx=supplier.get();
                ctx.enqueueWork(()->{
                    var p=ctx.getSender();
                    if(p==null || !(p.serverLevel().getEntity(m.entity) instanceof CometRig rig))return;
                    if(m.action==19)rig.touchHook(p);
                    else if(p.getVehicle()==rig||m.action==14||m.action==15)rig.command(p,m.action);
                });
                ctx.setPacketHandled(true);
            },Optional.of(NetworkDirection.PLAY_TO_SERVER));
        NET.registerMessage(2,Glass.class,(m,b)->{
            b.writeDouble(m.x);b.writeDouble(m.y);b.writeDouble(m.z);b.writeFloat(m.radius);b.writeByte(m.count);
        },b->new Glass(b.readDouble(),b.readDouble(),b.readDouble(),b.readFloat(),b.readUnsignedByte()),
            (m,supplier)->{
                var ctx=supplier.get();
                ctx.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->ru.front.field.client.FieldBlast.glass(m)));
                ctx.setPacketHandled(true);
            },Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        NET.registerMessage(1,Line.class,(m,b)->{b.writeInt(m.tow);b.writeInt(m.lead);},
            b->new Line(b.readInt(),b.readInt()),(m,supplier)->{
                var ctx=supplier.get();
                ctx.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->ru.front.field.client.CableView.accept(m)));
                ctx.setPacketHandled(true);
            },Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        NET.registerMessage(0,Status.class,Status::write,Status::read,(s,supplier)->{
            var ctx=supplier.get();
            ctx.enqueueWork(()-> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->FieldClient.accept(s)));
            ctx.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
    static void send(ServerPlayer p,Status s){NET.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(()->p),s);}
    static void direct(ServerPlayer p,Status s){NET.send(PacketDistributor.PLAYER.with(()->p),s);}
}
