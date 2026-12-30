package probe;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraftforge.client.event.RenderGuiEvent;
import ru.front.field.FieldNetwork.Status;
import ru.front.field.client.FieldClient;
import ru.front.field.FieldDynamics;

final class MedicalScene {
    private static RemotePlayer helper,other;
    private static Status hud;
    private static boolean bad,shown;
    private static RemotePlayer model(Minecraft mc,int id,int color) {
        UUID uuid=UUID.nameUUIDFromBytes(("FieldView"+id).getBytes());
        var ent=new RemotePlayer(mc.level,new GameProfile(uuid,id==310801?"Medic":"Scout")){
            @Override public ResourceLocation getSkinTextureLocation(){return DefaultPlayerSkin.getDefaultSkin(uuid);}
        };
        ent.setNoGravity(true);
        var vest=new ItemStack(Items.LEATHER_CHESTPLATE);
        ((DyeableLeatherItem)vest.getItem()).setColor(vest,color);
        ent.setItemSlot(EquipmentSlot.CHEST,vest);
        mc.level.putNonPlayerEntity(id,ent);
        return ent;
    }
    private static void place(RemotePlayer a,double x,float yaw,float pitch,Pose pose){
        a.setForcedPose(pose);a.setPose(pose);
        a.moveTo(x,-60,39.35,yaw,pitch);
        a.setYHeadRot(yaw);a.yHeadRotO=yaw;
        a.setYBodyRot(yaw);a.yBodyRotO=yaw;
        a.setOnGround(true);
    }
    static void update(Minecraft mc,int n){
        if(bad||n<801||n>945)return;
        try{
            if(other==null){
                helper=model(mc,310801,0xc0ad83);
                other=model(mc,310802,0x535f40);
            }
            boolean drag=n<849;
            boolean first=n<891;
            boolean treating=n>=849&&n<891;
            boolean crawl=n>=925;
            double offset=drag?(n-823)*.028:0;
            place(other,-.25+offset,-90,0,first||crawl?Pose.SWIMMING:Pose.STANDING);
            place(helper,treating?-1.78:1.26+offset+(crawl?7:0),treating?-90:90,drag||treating?32:1,treating?Pose.CROUCHING:Pose.STANDING);
            helper.setShiftKeyDown(treating);
            helper.setItemSlot(EquipmentSlot.MAINHAND,treating?new ItemStack(FieldDynamics.SPLINT.get()):ItemStack.EMPTY);
            if(crawl){other.walkAnimation.update(.45f,.65f);other.setPos(other.getX()+.025*(n-925),other.getY(),other.getZ());}
            var patient=new Status(other.getId(),48,first||crawl?0:48,n<836?36:0,first||crawl?0:58,0,0,
               first||crawl,false,-1,drag?helper.getId():-1,48,0,-1);
            var medic=new Status(helper.getId(),0,0,0,0,0,0,false,false,drag?other.getId():-1,-1,0,
                treating?(n-849)*100/42:0,treating?1:-1);
            FieldClient.accept(patient);FieldClient.accept(medic);
            hud=treating?medic:patient;
            if(n%22==0)Smoke.LOG.info("BENCH SCENE {} pose={} swim={} partner={} hud={}",n,other.getPose(),other.getSwimAmount(1),helper.getPose(),shown);
        }catch(Throwable problem){Smoke.LOG.error("BENCH SCENE failed",problem);bad=true;}
    }
    static void render(RenderGuiEvent.Post event){
        if(hud!=null&&Smoke.server<946){
            FieldClient.drawHud(event.getGuiGraphics(),hud);
            shown=true;
        }
    }
}