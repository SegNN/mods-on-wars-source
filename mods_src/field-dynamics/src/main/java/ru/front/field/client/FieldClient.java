package ru.front.field.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ru.front.field.FieldDynamics;
import ru.front.field.FieldNetwork.Status;

@Mod.EventBusSubscriber(modid=FieldDynamics.ID,value=Dist.CLIENT)
public final class FieldClient {
    private static final Map<Integer,Status> STATES=new HashMap<>();
    private static final String[] TASK={"Перевязка","Наложение шины","Обезболивание"};
    private static final String[] PART={"голова","грудь","правая рука","левая рука","правая нога","левая нога"};
    private static LocalPlayer forced;
    private static final Map<PlayerModel<?>,net.minecraft.client.model.geom.PartPose[]> PREVIOUS=new java.util.WeakHashMap<>();
    private static net.minecraft.client.model.geom.ModelPart[] parts(PlayerModel<?> m){
        return new net.minecraft.client.model.geom.ModelPart[]{m.body,m.head,m.leftArm,m.rightArm,m.leftLeg,m.rightLeg,
            m.hat,m.jacket,m.rightSleeve,m.leftSleeve,m.leftPants,m.rightPants};
    }
    private static void remember(PlayerModel<?> m){
        var pieces=parts(m);
        var poses=new net.minecraft.client.model.geom.PartPose[pieces.length];
        for(int i=0;i<poses.length;i++)poses[i]=pieces[i].storePose();
        PREVIOUS.put(m,poses);
    }
    // PlayerRenderer повторно использует одну модель для разных игроков.
    public static void restore(PlayerModel<?> m){
        var poses=PREVIOUS.remove(m);if(poses==null)return;
        var pieces=parts(m);
        for(int i=0;i<poses.length;i++)pieces[i].loadPose(poses[i]);
    }
    private record Direction(float angle,float oldAngle){}
    private static final Map<Player,Direction> SAVED=new java.util.WeakHashMap<>();
    // Face the hands towards their partner for this draw only. The player's
    // camera, movement angle and server entity are not changed by the pose.
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void facePartner(RenderPlayerEvent.Pre e){
        var p=e.getEntity();
        Status s=status(p.getId());if(s==null)return;
        int partner=s.pulling()>=0?s.pulling():s.pulledBy();
        if(partner<0)return;
        var q=p.level().getEntity(partner);if(q==null||p==q)return;
        var towards=q.getPosition(e.getPartialTick()).subtract(p.getPosition(e.getPartialTick()));
        if(towards.horizontalDistanceSqr()<.16)return;
        SAVED.putIfAbsent(p,new Direction(p.yBodyRot,p.yBodyRotO));
        p.yBodyRot=p.yBodyRotO=(float)Math.toDegrees(Math.atan2(-towards.x,towards.z));
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void restoreAngle(RenderPlayerEvent.Post e){
        var p=e.getEntity();var d=SAVED.remove(p);if(d==null)return;
        p.yBodyRot=d.angle();p.yBodyRotO=d.oldAngle();
    }
    public static Status status(int id){return STATES.get(id);}
    public static void accept(Status s){STATES.put(s.subject(),s);}
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){STATES.clear();SAVED.clear();clearPose();}
    @SubscribeEvent public static void leave(EntityLeaveLevelEvent e){
        if(e.getLevel().isClientSide&&e.getEntity() instanceof Player p){
            STATES.remove(p.getId());if(forced==p)clearPose();
        }
    }
    private static void clearPose(){
        if(forced!=null&&forced.getForcedPose()==Pose.SWIMMING)forced.setForcedPose(null);
        forced=null;
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        var mc=Minecraft.getInstance();var p=mc.player;
        if(p==null||!p.isAlive()||p.isCreative()||p.isSpectator()){clearPose();return;}
        Status s=status(p.getId());
        if(s==null){clearPose();return;}
        boolean crawl=s.crawl()&&!p.isPassenger()&&!p.isInWater()&&!p.isSleeping()&&!p.isFallFlying();
        if(crawl&&p.getForcedPose()==null){p.setForcedPose(Pose.SWIMMING);forced=p;}
        if(!crawl&&forced!=null)clearPose();
        if((crawl||s.limp()||s.pulling()>=0)&&!p.isInWater())p.setSprinting(false);
        if(crawl&&forced==p){p.setPose(Pose.SWIMMING);p.input.jumping=false;}
    }
    /** Позу туловища задаёт сам игрок. Руки проходят разные фазы гребка, ноги при волочении не плывут. */
    public static boolean pose(PlayerModel<?> model,LivingEntity player,float walk,float weight,float age){
        if(!(player instanceof Player)||player.isInWater()||player.isPassenger()||player.isSleeping()||player.isFallFlying())return false;
        Status s=status(player.getId());
        if(s==null||!(s.crawl()||s.pulledBy()>=0||s.pulling()>=0||s.limp()||s.operation()==0||s.operation()==1))return false;
        remember(model);
        float phase=walk*1.6f;
        boolean busy=true;
        if(s.crawl()||s.pulledBy()>=0){
            float sweep=s.pulledBy()>=0?0:Mth.sin(phase)*Mth.clamp(weight*3f,0f,1f);
            float reach=s.pulledBy()>=0?-4.12f:-2.82f;
            model.rightArm.xRot=reach+.54f*sweep;model.leftArm.xRot=reach-.54f*sweep;
            model.rightArm.yRot=-.15f-.23f*sweep;model.leftArm.yRot=.15f-.23f*sweep;
            model.rightArm.zRot=.13f;model.leftArm.zRot=-.13f;
            model.leftLeg.xRot=-.035f;model.rightLeg.xRot=.065f;
            model.leftLeg.zRot=-.035f;model.rightLeg.zRot=.035f;
        }else if(s.pulling()>=0){
            var patient=player.level().getEntity(s.pulling());
            float front=1;
            if(patient!=null){
                double dx=patient.getX()-player.getX(),dz=patient.getZ()-player.getZ();
                double view=player.yBodyRot*Mth.DEG_TO_RAD;
                front=(float)Mth.clamp((dz*Math.cos(view)-dx*Math.sin(view))/Math.max(.15,Math.hypot(dx,dz)),-1,1);
            }
            float extend=patient==null?0:Mth.clamp((float)player.distanceTo(patient)-1.56f,-.21f,.31f);
            float bend=Math.max(0,front)*(.622f+extend*.42f);
            model.body.xRot=bend;
            model.body.y=bend*8.15f;model.body.z=-bend*10.8f;
            model.head.y=model.body.y;model.head.z=model.body.z;
            model.leftArm.y=model.rightArm.y=2+model.body.y;
            model.leftArm.z=model.rightArm.z=model.body.z;
            model.rightArm.xRot=model.leftArm.xRot=-(.45f+extend*.91f)*front+.025f*Mth.sin(age*.35f);
            model.hat.copyFrom(model.head);model.jacket.copyFrom(model.body);
            model.rightArm.yRot=-.10f;model.leftArm.yRot=.10f;
            model.rightArm.zRot=model.leftArm.zRot=0;
        }else if(s.operation()==0||s.operation()==1){
            float bind=.12f*Mth.sin(age*.58f);
            model.rightArm.xRot=-.73f+bind;model.leftArm.xRot=-.61f-bind;
            model.rightArm.yRot=-.29f;model.leftArm.yRot=.29f;
            model.rightArm.zRot=model.leftArm.zRot=0;
        }else if(s.limp()){
            boolean right=(s.broken()&16)!=0||((s.broken()&32)==0&&(s.wounds()&16)!=0);
            var leg=right?model.rightLeg:model.leftLeg;
            leg.xRot=leg.xRot*.43f+.09f;
            model.body.zRot=(right?1:-1)*.07f*Mth.clamp(weight*2,0,1)*(.5f+.5f*Mth.sin(walk*.6662f));
            model.jacket.copyFrom(model.body);busy=false;
        }else return false;
        model.rightSleeve.copyFrom(model.rightArm);model.leftSleeve.copyFrom(model.leftArm);
        model.rightPants.copyFrom(model.rightLeg);model.leftPants.copyFrom(model.leftLeg);
        return busy;
    }
    private static int row(GuiGraphics g,int x,int y,String text,int color){
        var font=Minecraft.getInstance().font;
        g.fill(x,y,x+font.width(text)+10,y+12,0xa014191f);
        g.fill(x,y,x+2,y+12,color);g.drawString(font,text,x+5,y+2,0xfff0f2ed,false);return y+13;
    }
    @SubscribeEvent public static void render(RenderGuiEvent.Post event){
        var mc=Minecraft.getInstance();var p=mc.player;
        if(p==null||!p.isAlive()||mc.options.hideGui||p.isSpectator())return;
        Status s=status(p.getId());if(s==null)return;
        drawHud(event.getGuiGraphics(),s);
    }
    public static void drawHud(GuiGraphics g,Status s){
        var mc=Minecraft.getInstance();
        // Leave the middle of the view free at high GUI scales. Keep integral
        // physical pixels for the font whenever the window size allows it.
        int maxLine=mc.font.width("Тебя тащат  ·  Shift для выхода")+10;
        double gui=mc.getWindow().getGuiScale();
        float scale=(float)Math.min(1,Math.max(1,Math.floor(.36*g.guiWidth()*gui/maxLine))/gui);
        g.pose().pushPose();
        g.pose().scale(scale,scale,1);
        int x=7,y=Math.max(12,(int)(g.guiHeight()*.5/scale)-43);
        if(s.bleed()>0)y=row(g,x,y,"Кровотечение  ·  "+(s.bleed()>=65?"сильное":"нужен бинт"),0xfff76d5d);
        if(s.concussion()>0)y=row(g,x,y,"Контузия",0xffc7ac85);
        for(int i=2;i<6;i++)if((s.broken()&(1<<i))!=0){
            boolean fixed=(s.splints()&(1<<i))!=0;
            y=row(g,x,y,(fixed?"Шина  ·  ":"Перелом  ·  ")+PART[i],fixed?0xff80cbb2:0xffe6a14e);
        }
        if(s.pain()>0)y=row(g,x,y,"Обезболивание  "+s.pain()+" с",0xff8cc7f3);
        if(s.pulledBy()>=0)y=row(g,x,y,"Тебя тащат  ·  Shift для выхода",0xff8ad4c0);
        else if(s.crawl())y=row(g,x,y,"Ползком  ·  нужна шина",0xffdca266);
        else if(s.limp())y=row(g,x,y,"Хромота",0xffdca266);
        if(s.pulling()>=0)row(g,x,y,"Отпустить  ·  Shift + ПКМ",0xff8ad4c0);
        g.pose().popPose();
        if(s.operation()>=0&&s.operation()<TASK.length){
            x=g.guiWidth()/2;y=Math.max(g.guiHeight()/2+20,g.guiHeight()-74);
            g.fill(x-72,y-4,x+72,y+16,0xcc111a20);
            g.drawCenteredString(mc.font,TASK[s.operation()]+"  "+s.progress()+"%",x,y,0xffedf5f2);
            g.fill(x-67,y+11,x+67,y+13,0xff445257);
            g.fill(x-67,y+11,x-67+134*s.progress()/100,y+13,0xff7cddbb);
        }
    }
}
