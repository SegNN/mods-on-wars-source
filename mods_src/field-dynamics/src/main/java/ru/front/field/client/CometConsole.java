package ru.front.field.client;

import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;
import ru.front.field.*;

@Mod.EventBusSubscriber(modid=FieldDynamics.ID,value=Dist.CLIENT)
public final class CometConsole extends Screen {
    private static final KeyMapping OPEN=new KeyMapping("key.fielddynamics.console",GLFW.GLFW_KEY_END,"key.categories.misc");
    @Mod.EventBusSubscriber(modid=FieldDynamics.ID,value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Keys {
        @SubscribeEvent public static void register(RegisterKeyMappingsEvent event){event.register(OPEN);}
    }
    @SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void keyConflicts(TickEvent.ClientTickEvent event){
        var mc=Minecraft.getInstance();
        if(event.phase!=TickEvent.Phase.START||mc.screen!=null||mc.player==null||!(mc.player.getVehicle() instanceof CometRig))return;
        for(var mapping:mc.options.keyMappings)
            if(mapping.getName().equals("key.ivf.lights")&&mapping.getKey().equals(mc.options.keyAdvancements.getKey()))
                while(mc.options.keyAdvancements.consumeClick()){}
    }
    @SubscribeEvent public static void vehicleKey(InputEvent.Key event){
        var mc=Minecraft.getInstance();
        if(event.getAction()!=GLFW.GLFW_PRESS||mc.screen!=null||mc.player==null||!(mc.player.getVehicle() instanceof CometRig rig))return;
        for(var mapping:mc.options.keyMappings){
            int action=switch(mapping.getName()){
                case "key.ivf.engine" -> 10;
                case "key.ivf.park" -> 11;
                case "key.ivf.lights" -> 12;
                case "key.ivf.doors" -> 16;
                case "key.ivf.reverse" -> 17;
                case "key.ivf.range" -> 18;
                default -> -1;
            };
            if(action>=0&&mapping.matches(event.getKey(),event.getScanCode())){
                FieldNetwork.select(rig.getId(),action);return;
            }
        }
    }
    @SubscribeEvent public static void click(InputEvent.InteractionKeyMappingTriggered event){
        var mc=Minecraft.getInstance();
        if(!event.isUseItem()||mc.screen!=null||mc.player==null||!(mc.player.getVehicle() instanceof CometRig rig)||rig.chassis==null)return;
        var state=rig.chassis.rendered(rig.chassis.car.chassis().id(),mc.getFrameTime());
        var inv=state.rotation().conjugate();
        var camera=mc.gameRenderer.getMainCamera();
        if(camera.isDetached()||ivf.forge.client.BoardingClient.climbs(mc.player))return;
        var eye=camera.getPosition();
        var look=camera.getLookVector();
        var from=inv.rotate(new ivf.physics.math.Vec3(eye.x,eye.y,eye.z).subtract(state.position()));
        var direction=inv.rotate(new ivf.physics.math.Vec3(look.x(),look.y(),look.z()));
        if(Math.abs(direction.z())<.001)return;
        double t=(3.018-from.z())/direction.z();
        if(t<0||t>3)return;
        var hit=from.add(direction.multiply(t));
        int action=-1;
        if(hit.y()>2.18&&hit.y()<2.40){
            if(hit.x()>-.18&&hit.x()<.21)action=10;
            else if(hit.x()>.27&&hit.x()<.51)action=12;
            else if(hit.x()>.51&&hit.x()<.75)action=11;
            else if(hit.x()>.75&&hit.x()<1.04)action=13;
        }
        if(action>=0){FieldNetwork.select(rig.getId(),action);event.setCanceled(true);event.setSwingHand(false);}
    }
    private static final java.util.Map<CometRig,Motor> MOTORS=new java.util.IdentityHashMap<>();
    private static final class Motor extends net.minecraft.client.resources.sounds.AbstractTickableSoundInstance {
        final CometRig source;
        Motor(CometRig source){
            super(ivf.forge.vehicle.VehicleRegistry.IDLE.get(),
                net.minecraft.sounds.SoundSource.BLOCKS,net.minecraft.util.RandomSource.create());
            this.source=source;
            looping=true;delay=0;volume=.32f;pitch=.84f;tick();
        }
        @Override public void tick(){
            if(!source.isAlive()||!source.engine()||source.level()!=Minecraft.getInstance().level){stop();return;}
            x=source.getX();y=source.getY()+2;z=source.getZ();
            float speed=Math.min(1,source.rpm()/(float)ivf.humvee.HumveePowertrain.M939.limitRpm());
            pitch+=.13f*(.81f+speed*.45f-pitch);
            volume+=.18f*(.31f+speed*.25f-volume);
        }
    }
    private final CometRig rig;
    private Button start,swap,a,b;
    public CometConsole(CometRig rig){super(Component.translatable("key.fielddynamics.console"));this.rig=rig;}
    @SubscribeEvent public static void key(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        var mc=Minecraft.getInstance();
        if(mc.player!=null&&mc.player.getVehicle() instanceof CometRig rig&&mc.player.tickCount%2==0){
            int input=mc.screen==null?
                (mc.options.keyUp.isDown()?1:0)|(mc.options.keyDown.isDown()?2:0)|
                (mc.options.keyLeft.isDown()?4:0)|(mc.options.keyRight.isDown()?8:0):0;
            FieldNetwork.select(rig.getId(),32+input);
        }
        var manager=mc.getSoundManager();
        MOTORS.entrySet().removeIf(entry->{
            var v=entry.getKey();
            if(v.isAlive()&&v.level()==mc.level&&v.engine()&&manager.isActive(entry.getValue()))return false;
            manager.stop(entry.getValue());return true;
        });
        if(mc.level!=null&&mc.player!=null&&mc.player.tickCount%10==0)
            for(var entity:mc.level.getEntitiesOfClass(CometRig.class,mc.player.getBoundingBox().inflate(40)))
                if(entity.engine()&&!MOTORS.containsKey(entity)){
                    Motor motor=new Motor(entity);manager.play(motor);MOTORS.put(entity,motor);
                }
        while(OPEN.consumeClick())if(mc.screen==null&&mc.player!=null&&mc.player.getVehicle() instanceof CometRig r)
            mc.setScreen(new CometConsole(r));
    }
    private static String state(CometRig r){
        int n=r.cycle();
        if(n<0)return "Отмена · складывание";
        if(n>=CometMotion.RAISE+CometMotion.FLASH)return "Возврат платформы";
        if(n>0)return "Подъём · "+Math.min(100,n*100/CometMotion.RAISE)+"%";
        return r.load()==0?"Платформа свободна":r.load()==1?"Комета":"Аврора";
    }
    @SubscribeEvent public static void hud(RenderGuiEvent.Post event){
        var mc=Minecraft.getInstance();
        if(mc.options.hideGui||mc.screen!=null||mc.player==null||!(mc.player.getVehicle() instanceof CometRig r))return;
        String t="СЕВЕР   /   "+state(r)+"   ·   "+OPEN.getTranslatedKeyMessage().getString()+" — пульт";
        var g=event.getGuiGraphics();
        g.fill(7,7,22+mc.font.width(t),26,0xdb101c20);g.fill(7,7,9,26,0xffffa852);
        g.drawString(mc.font,t,15,13,0xffd5eeee,false);
        int kmh=r.chassis==null?0:(int)Math.round(r.chassis.root().linearVelocity().length()*3.6);
        String drive=kmh+" км/ч   "+(r.parking()?"P":r.reverse()?"R":"D"+r.gear())+
            (r.lowRange()?" LOW":"")+"   "+Math.round(r.rpm())+" об/мин";
        g.fill(7,28,22+mc.font.width(drive),45,0xdb101c20);
        g.drawString(mc.font,drive,15,33,0xffd5eeee,false);
    }
    private static final class Switch extends Button {
        private final boolean main;
        Switch(int x,int y,int w,String label,boolean main,OnPress handler){
            super(x,y,w,21,Component.literal(label),handler,DEFAULT_NARRATION);
            this.main=main;
        }
        @Override public void renderWidget(GuiGraphics g,int mx,int my,float dt){
            int x=getX(),y=getY(),w=getWidth();
            boolean hot=isHoveredOrFocused();
            int edge=!active?0xff34413f:main?0xfff0a853:hot?0xff8ad5b9:0xff50635f;
            int fill=!active?0xff1a2526:main?(hot?0xffffc567:0xffed9a46):hot?0xff33554e:0xff223533;
            g.fill(x,y,x+w,y+21,edge);
            g.fill(x+1,y+1,x+w-1,y+20,fill);
            int color=!active?0xff748380:main?0xff201c15:0xffe6f4ed;
            g.drawString(Minecraft.getInstance().font,getMessage(),x+9,y+7,color,false);
            g.drawString(Minecraft.getInstance().font,main?">>":"+",x+w-18,y+7,color,false);
        }
    }
    private Button control(String label,int dx,int dy,int w,int id){
        return addRenderableWidget(new Switch(width/2+dx,height/2+dy,w,label,id<0,bt->{
            FieldNetwork.select(rig.getId(),id<0?(rig.cycle()>0?0:3):id);if(id<10)onClose();
        }));
    }
    @Override protected void init(){
        a=control("Комета",-110,-5,107,1);b=control("Аврора",3,-5,107,2);
        swap=control("Снять ракету",-110,-5,220,4);
        start=control("Пуск",-110,22,220,-1);
        tick();
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void tick(){
        if(minecraft.player==null||minecraft.player.getVehicle()!=rig||!rig.isAlive()){onClose();return;}
        int n=rig.cycle();boolean empty=rig.load()==0;
        a.visible=b.visible=empty;swap.visible=!empty;
        a.active=b.active=swap.active=n==0;
        start.active=!empty&&n>=0&&n<CometMotion.RAISE+CometMotion.FLASH;
        start.setMessage(Component.literal(n>0&&start.active?"Отмена":"Пуск"));
    }
    @Override public void render(GuiGraphics g,int x,int y,float dt){
        int l=width/2-122,t=height/2-64;
        g.fill(0,0,width,height,0x77020509);
        g.fill(l-4,t-4,l+248,t+132,0xaa060a0c);
        g.fill(l-1,t-1,l+245,t+129,0xff58625a);g.fill(l,t,l+244,t+128,0xff111c20);
        for(int i=0;i<6;i++)g.fill(l+13+i*5,t+6,l+16+i*5,t+8,0xfff8a852);
        g.drawString(font,"SV  /  07",l+175,t+13,0xff7c9a95,false);
        g.fill(l+12,t+26,l+232,t+27,0xff33433f);
        g.drawString(font,"СЕВЕР   /   ПЛАТФОРМА",l+12,t+13,0xffffb563,false);
        g.drawString(font,state(rig),l+12,t+33,0xffb7ebe1,false);
        int color=rig.load()==2?0xff44ccc6:0xffffac55;
        if(rig.load()!=0){
            g.fill(l+168,t+35,l+211,t+39,0xffbdc8bc);g.fill(l+197,t+35,l+200,t+39,color);
            g.fill(l+211,t+36,l+216,t+38,color);
            g.fill(l+172,t+32,l+177,t+42,color);
        }
        g.fill(l+12,t+48,l+232,t+50,0xff304045);
        g.fill(l+12,t+48,l+12+Math.min(220,Math.abs(rig.cycle())*220/CometMotion.RAISE),t+50,0xff80d2bc);
        g.drawCenteredString(font,"WASD — движение    Esc — закрыть",width/2,t+113,0xff809698);
        super.render(g,x,y,dt);
    }
}
