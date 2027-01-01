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
    private static final String VERSION="4";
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
    public record Console(int entity,int action){}
    public static void select(int vehicle,int action){NET.sendToServer(new Console(vehicle,action));}
    public static void init(){
        NET.registerMessage(3,Console.class,(m,b)->{b.writeVarInt(m.entity);b.writeByte(m.action);},
            b->new Console(b.readVarInt(),b.readUnsignedByte()),(m,supplier)->{
                var ctx=supplier.get();
                ctx.enqueueWork(()->{
                    var p=ctx.getSender();
                    if(p!=null && p.getVehicle() instanceof CometRig rig && rig.getId()==m.entity)
                        rig.command(p,m.action);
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
