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
    private static final KeyMapping TARGET=new KeyMapping("key.fielddynamics.target",GLFW.GLFW_KEY_HOME,"key.categories.misc");
    private static final KeyMapping OPEN=new KeyMapping("key.fielddynamics.console",GLFW.GLFW_KEY_END,"key.categories.misc");
    @Mod.EventBusSubscriber(modid=FieldDynamics.ID,value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Keys {
        @SubscribeEvent public static void register(RegisterKeyMappingsEvent event){event.register(OPEN);event.register(TARGET);}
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
        if(TARGET.matches(event.getKey(),event.getScanCode())){FieldNetwork.select(rig.getId(),20);return;}
        for(var mapping:mc.options.keyMappings){
            int action=switch(mapping.getName()){
                case "key.ivf.seat_change" -> 21;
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
        if(!event.isUseItem()||mc.screen!=null||mc.player==null)return;
        if(mc.player.getVehicle()==null && event.getHand()==net.minecraft.world.InteractionHand.MAIN_HAND
                && mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit && hit.getEntity() instanceof CometRig truck){
            var held=mc.player.getMainHandItem();
            if(ivf.forge.vehicle.VehicleRegistry.isTowRope(held)
                    ||(held.isEmpty()&&mc.player.isShiftKeyDown()&&ivf.forge.vehicle.TowRopes.roped(truck))){
                event.setCanceled(true);
                FieldNetwork.select(truck.getId(),19);
                return;
            }
        }
        if(event.getHand()!=net.minecraft.world.InteractionHand.MAIN_HAND)return;
        var control=target();
        if(control==null)return;
        activate((CometRig)mc.player.getVehicle(),control);
        event.setCanceled(true);
        event.setSwingHand(false);
    }
    private static long nextCabClick;
    private static CometRig soundCab;
    private static int[] heardSwitches;
    private static void cabSwitchSound(boolean on){
        var sound=net.minecraft.sounds.SoundEvent.createVariableRangeEvent(
            FieldDynamics.key(on?"cab.switch_on":"cab.switch_off"));
        Minecraft.getInstance().getSoundManager().play(
            net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(sound,1,.6f));
        if(Boolean.getBoolean("comet.qa"))System.out.println("COMETQA switch audio "+(on?"on":"off"));
    }
    private static void confirmedSwitchSounds(Minecraft mc){
        if(mc.player==null||!(mc.player.getVehicle() instanceof CometRig rig)){
            soundCab=null;heardSwitches=null;return;
        }
        int[] values={rig.engine()?1:0,rig.reverse()?1:0,rig.lowRange()?1:0,
            rig.highBeam()?2:rig.lights()?1:0,rig.parking()?1:0};
        if(soundCab==rig&&heardSwitches!=null){
            for(int i=0;i<values.length;i++)if(values[i]!=heardSwitches[i])cabSwitchSound(values[i]!=0);
        }
        soundCab=rig;heardSwitches=values;
    }
    static CometCabin.Control target(){
        var mc=Minecraft.getInstance();
        if(mc.screen!=null||mc.player==null||!(mc.player.getVehicle() instanceof CometRig rig)
            ||rig.chassis==null||rig.seat(mc.player)<0)return null;
        var camera=mc.gameRenderer.getMainCamera();
        if(camera.isDetached()||ivf.forge.client.BoardingClient.climbs(mc.player))return null;
        var state=rig.chassis.rendered(rig.chassis.car.chassis().id(),mc.getFrameTime());
        var inv=state.rotation().conjugate();
        var eye=camera.getPosition();var look=camera.getLookVector();
        return CometCabin.pick(inv.rotate(new ivf.physics.math.Vec3(eye.x,eye.y,eye.z).subtract(state.position())),
            inv.rotate(new ivf.physics.math.Vec3(look.x(),look.y(),look.z())));
    }
    private static void activate(CometRig rig,CometCabin.Control control){
        long now=System.nanoTime();
        if(now<nextCabClick)return;
        nextCabClick=now+180_000_000L;
        var mc=Minecraft.getInstance();
        if((control==CometCabin.Control.REVERSE||control==CometCabin.Control.RANGE)&&rig.chassis.root().linearVelocity().length()>.5){
            mc.player.displayClientMessage(Component.literal("Остановитесь для переключения трансмиссии."),true);return;
        }
        if(control==CometCabin.Control.HORN)CometCabin.instruments(rig).pressed=now+180_000_000L;
        if(control==CometCabin.Control.HORN)cabSwitchSound(true);
        FieldNetwork.select(rig.getId(),control.action);
    }
    @SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void cabMouse(InputEvent.MouseButton.Pre event){
        if(event.getButton()!=GLFW.GLFW_MOUSE_BUTTON_RIGHT||event.getAction()!=GLFW.GLFW_PRESS)return;
        var control=target();
        if(control==null){
            var mc=Minecraft.getInstance();
            if(mc.screen!=null||mc.player==null||!(mc.player.getVehicle() instanceof CometRig rig)||rig.chassis==null)return;
            var cam=mc.gameRenderer.getMainCamera();if(cam.isDetached())return;
            var look=cam.getLookVector();var eye=cam.getPosition();
            for(int i=0;i<2;i++){
                var body=rig.chassis.rendered(rig.chassis.doors.get(i).bodyB().id(),mc.getFrameTime());
                var inv=body.rotation().conjugate();
                var from=ivf.forge.ForgeGeometry.minecraft(inv.rotate(ivf.forge.ForgeGeometry.physics(eye).subtract(body.position())));
                var to=ivf.forge.ForgeGeometry.minecraft(inv.rotate(ivf.forge.ForgeGeometry.physics(eye.add(look.x()*3,look.y()*3,look.z()*3)).subtract(body.position())));
                if(new net.minecraft.world.phys.AABB(-.09,-.77,-.51,.09,.77,.51).clip(from,to).isPresent()){
                    long now=System.nanoTime();if(now>=nextCabClick){nextCabClick=now+180_000_000L;FieldNetwork.select(rig.getId(),14+i);}
                    event.setCanceled(true);return;
                }
            }
            return;
        }
        event.setCanceled(true);
        activate((CometRig)Minecraft.getInstance().player.getVehicle(),control);
    }
    @SubscribeEvent public static void cabHint(RenderGuiEvent.Post event){
        var mc=Minecraft.getInstance();
        if(mc.options.hideGui)return;
        var c=target();if(c==null)return;
        var rig=(CometRig)mc.player.getVehicle();
        String label=switch(c){
            case KEY -> "Зажигание · "+(rig.engine()?"ВКЛ":"ВЫКЛ");
            case REVERSE -> "Направление · "+(rig.reverse()?"Назад":"Вперёд");
            case RANGE -> "Диапазон · "+(rig.lowRange()?"Пониженный":"Обычный");
            case SELECTOR -> "Фары · "+(rig.highBeam()?"Дальний":rig.lights()?"Ближний":"ВЫКЛ");
            case BRAKE -> "Стояночный тормоз · "+(rig.parking()?"ВКЛ":"ВЫКЛ");
            case HORN -> "Звуковой сигнал";
        };
        var gui=event.getGuiGraphics();
        int x=mc.getWindow().getGuiScaledWidth()/2,y=mc.getWindow().getGuiScaledHeight()/2+17;
        String text=label+"  [ПКМ]";int w=mc.font.width(text);
        gui.fill(x-w/2-5,y-3,x+w/2+5,y+12,0xbb141714);
        gui.drawString(mc.font,text,x-w/2,y,0xffeee6ce,true);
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
    @SubscribeEvent public static void key(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        var mc=Minecraft.getInstance();
        confirmedSwitchSounds(mc);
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
    private final CometRig rig;
    private final CometMap tactical=new CometMap();
    private static final net.minecraft.resources.ResourceLocation PANEL=FieldDynamics.key("textures/entity/sever-console.png");
    private net.minecraft.core.BlockPos candidate;
    private java.util.UUID marker;
    private String label="Выберите точку",notice="";
    private long noticed;
    public static void note(int entity,String text){
        if(Minecraft.getInstance().screen instanceof CometConsole c&&c.rig.getId()==entity){c.notice=text;c.noticed=System.nanoTime();}
    }
    private Button start,load,confirm;
    private int left,top,pw,ph,mapX,mapY,mapW,mapH;
    public CometConsole(CometRig rig){
        super(Component.translatable("key.fielddynamics.console"));this.rig=rig;
        if(rig.target()!=null){candidate=rig.target();label="Выбранная точка";}
    }
    public CometMap tacticalMap(){return tactical;}
    private static final class Switch extends Button {
        final boolean main;
        Switch(int x,int y,int w,String text,boolean main,OnPress handler){super(x,y,w,21,Component.literal(text),handler,DEFAULT_NARRATION);this.main=main;}
        @Override public void renderWidget(GuiGraphics g,int mx,int my,float dt){
            int x=getX(),y=getY(),w=getWidth();boolean hot=isHoveredOrFocused();
            int edge=!active?0xff43463f:main?0xff9b8657:hot?0xffa4ac8b:0xff707763;
            g.fill(x,y,x+w,y+21,0xff11130f);g.fill(x+1,y+1,x+w-1,y+20,edge);
            g.fillGradient(x+2,y+2,x+w-2,y+19,!active?0xff2a2d28:hot?0xff525b49:0xff3a4034,0xff1a201b);
            g.fill(x+3,y+3,x+w-3,y+4,0x337f8c72);
            g.fill(x+5,y+9,x+8,y+12,!active?0xff4c5143:main?0xffe6a14c:0xffa1b47c);
            var font=Minecraft.getInstance().font;float scale=Math.min(1,(w-18f)/Math.max(1,font.width(getMessage())));
            g.pose().pushPose();g.pose().translate(x+w/2f+3,y+10,0);g.pose().scale(scale,scale,1);
            g.drawString(font,getMessage(),-font.width(getMessage())/2,-4,!active?0xff808774:0xffede9d6,false);g.pose().popPose();
        }
    }
    @Override protected void init(){
        ph=Math.min(height-16,(width-16)*2/3);pw=ph*3/2;left=(width-pw)/2;top=(height-ph)/2;
        mapX=left+(int)(pw*.03);mapY=top+(int)(ph*.14);mapW=(int)(pw*.68);mapH=(int)(ph*.705);
        int x=left+(int)(pw*.766),w=(int)(pw*.21),y=top+(int)(ph*.14)+58;
        load=addRenderableWidget(new Switch(x,y,w,"Установить",false,b->FieldNetwork.select(rig.getId(),rig.load()==0?1:4)));
        confirm=addRenderableWidget(new Switch(x,y+24,w,"Подтвердить",false,b->{
            if(candidate==null)return;
            if(marker!=null)FieldNetwork.markerTarget(rig.getId(),marker);else FieldNetwork.mapPoint(rig.getId(),candidate);
        }));
        start=addRenderableWidget(new Switch(x,y+48,w,"ПУСК",true,b->FieldNetwork.select(rig.getId(),rig.cycle()>0?0:3)));
        addRenderableWidget(new Switch(x,y+72,w,"К машине",false,b->tactical.center(rig)));
        addRenderableWidget(new Switch(x,y+96,w,"Закрыть",false,b->onClose()));
        tick();
    }
    private double distance(){return candidate==null?0:Math.hypot(candidate.getX()-rig.getX(),candidate.getZ()-rig.getZ());}
    private boolean accepted(){return candidate!=null&&rig.target()!=null&&candidate.getX()==rig.target().getX()&&candidate.getZ()==rig.target().getZ();}
    public void chooseAt(double mx,double my){
        if(!tactical.inside(mx,my)||!tactical.ready()||rig.seat(minecraft.player)!=0||rig.cycle()!=0)return;
        double x=tactical.worldX(mx),z=tactical.worldZ(my);if(!Double.isFinite(x)||!Double.isFinite(z))return;
        var nearest=tactical.nearest(x,z);marker=nearest==null?null:nearest.id();
        candidate=net.minecraft.core.BlockPos.containing(nearest==null?x:nearest.x(),0,nearest==null?z:nearest.z());
        notice="";
        label=nearest==null?"Своя точка":nearest.name().isBlank()?nearest.type().label():nearest.name();tick();
    }
    @Override public boolean mouseClicked(double x,double y,int button){
        if(super.mouseClicked(x,y,button))return true;
        if((button==0||button==2)&&tactical.inside(x,y)){chooseAt(x,y);return true;}
        return tactical.press(x,y,button);
    }
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){return tactical.drag(x,y,button,dx,dy)||super.mouseDragged(x,y,button,dx,dy);}
    @Override public boolean mouseReleased(double x,double y,int button){return tactical.release(button)||super.mouseReleased(x,y,button);}
    @Override public boolean mouseScrolled(double x,double y,double amount){return tactical.scroll(x,y,amount)||super.mouseScrolled(x,y,amount);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void tick(){
        if(minecraft.player==null||minecraft.player.getVehicle()!=rig||!rig.isAlive()){onClose();return;}
        boolean driver=rig.seat(minecraft.player)==0,idle=rig.cycle()==0;
        load.active=driver&&idle;load.setMessage(Component.literal(rig.load()==0?"Установить":"Снять ракету"));
        confirm.active=driver&&idle&&candidate!=null&&distance()>=75&&distance()<=256&&!accepted();
        start.active=driver&&(rig.cycle()>0&&rig.cycle()<CometMotion.RAISE+CometMotion.FLASH||idle&&rig.load()!=0&&accepted()&&distance()>=75&&distance()<=256);
        start.setMessage(Component.literal(rig.cycle()>0?"ОТМЕНА":"ПУСК"));
    }
    private void ring(GuiGraphics g,double x,double y,double radius,int color){
        for(int i=0;i<96;i++){
            double a=2*Math.PI*i/96;
            int px=(int)Math.round(x+Math.cos(a)*radius),py=(int)Math.round(y+Math.sin(a)*radius);
            g.fill(px,py,px+1,py+1,color);
        }
    }
    private void line(GuiGraphics g,double x,double y,double tx,double ty,int color){
        int steps=Math.min(1500,(int)Math.ceil(Math.hypot(tx-x,ty-y)));
        for(int i=0;i<=steps;i+=3){double t=steps==0?0:i/(double)steps;int px=(int)Math.round(x+(tx-x)*t),py=(int)Math.round(y+(ty-y)*t);g.fill(px,py,px+2,py+1,color);}
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        g.fill(0,0,width,height,0xcf080b09);
        g.blit(PANEL,left,top,pw,ph,0,0,1536,1024,1536,1024);
        tactical.render(g,mapX,mapY,mapW,mapH,mx,my);
        g.pose().pushPose();g.pose().translate(0,0,200);
        if(tactical.ready()){
            g.enableScissor(mapX,mapY,mapX+mapW,mapY+mapH);
            double x=tactical.screenX(rig.getX()),y=tactical.screenY(rig.getZ());
            ring(g,x,y,75*tactical.scale(),0xaadc8e63);
            g.fill((int)x-2,(int)y-2,(int)x+3,(int)y+3,0xffc7e4c1);
            if(candidate!=null){
                double tx=tactical.screenX(candidate.getX()+.5),ty=tactical.screenY(candidate.getZ()+.5);int tint=accepted()?0xffd5e79e:distance()<75||distance()>256?0xffee8e75:0xffffcd7b;
                line(g,x,y,tx,ty,tint);ring(g,tx,ty,7,tint);g.fill((int)tx-10,(int)ty,(int)tx+11,(int)ty+1,tint);g.fill((int)tx,(int)ty-10,(int)tx+1,(int)ty+11,tint);
            }
            g.disableScissor();
        }
        int rx=left+(int)(pw*.772),ry=top+(int)(ph*.14)+5,rw=(int)(pw*.20);
        g.drawString(font,"ОРЕШНИК",rx,ry,0xffe9ddbd,false);
        g.drawString(font,font.plainSubstrByWidth(label,rw),rx,ry+12,0xffb5c29f,false);
        if(candidate!=null){g.drawString(font,"X "+candidate.getX(),rx,ry+22,0xffd9dfc9,false);g.drawString(font,"Z "+candidate.getZ(),rx,ry+32,0xffd9dfc9,false);g.drawString(font,Math.round(distance())+" м · "+(accepted()?"ПРИНЯТО":"ВЫБРАНО"),rx,ry+43,accepted()?0xffb9d287:0xffe6bf82,false);}
        else g.drawString(font,"Цель не задана",rx,ry+26,0xffb9b69f,false);
        String header="СЕВЕР / БОРТОВАЯ СИСТЕМА";
        g.pose().pushPose();g.pose().translate(left+pw*.5,top+ph*.055,0);float hs=Math.min(1,pw*.45f/font.width(header));g.pose().scale(hs,hs,1);g.drawString(font,header,-font.width(header)/2,-4,0xffdfdfca,false);g.pose().popPose();
        String state=rig.cycle()!=0?"Подъём / возврат платформы":candidate!=null&&distance()<75?"Точка ближе 75 блоков — выберите дальше":candidate!=null&&distance()>256?"Точка дальше 256 блоков — выберите ближе":accepted()?"Координаты приняты сервером":"ЛКМ: цель · ПКМ: карта · колесо: масштаб";
        String alert=System.nanoTime()-noticed<8_000_000_000L&&!notice.isEmpty()?notice:candidate!=null&&(distance()<75||distance()>256)?state:"";
        if(!alert.isEmpty()){
            var lines=font.split(Component.literal(alert),mapW-18);int ah=lines.size()*10+8;
            g.fill(mapX+3,mapY+mapH-ah-3,mapX+mapW-3,mapY+mapH-3,0xe8111713);
            for(int i=0;i<lines.size();i++)g.drawString(font,lines.get(i),mapX+8,mapY+mapH-ah+1+i*10,0xffe4d7b6,false);
            state=accepted()?"Координаты приняты":"Диапазон цели: 75–256 м";
        }
        g.pose().pushPose();g.pose().translate(left+pw*.5,top+ph*.933,0);float bs=Math.min(1,pw*.46f/font.width(state));g.pose().scale(bs,bs,1);g.drawString(font,state,-font.width(state)/2,-4,0xffd1d6b7,false);g.pose().popPose();
        super.render(g,mx,my,partial);
        g.pose().popPose();
    }
}
