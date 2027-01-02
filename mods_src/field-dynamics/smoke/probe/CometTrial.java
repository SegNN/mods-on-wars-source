package probe;

import net.minecraft.client.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.*;
import net.minecraft.core.Direction;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ru.front.field.*;
import ru.front.field.client.*;

@Mod.EventBusSubscriber(modid=FieldDynamics.ID,value=Dist.CLIENT)
public final class CometTrial {
    static boolean opened;
    static int menu,tick,warmup,boardWait,controlWait;
    static volatile boolean joined,done,nightSeen;
    static int nightWait,heldTurn;
    static boolean heldThrottle;
    static long darkStart;
    static final java.util.Queue<String> frames=new java.util.concurrent.ConcurrentLinkedQueue<>();
    static CometRig rig,trailer;
    static double fuelBefore;
    static volatile boolean passengerSeen,hookSelected;
    static int hookWait;
    static int aimClock=-1,aimWait;
    static volatile java.util.UUID teamMarker;
    static volatile boolean mapSeen,mapOpened,mapConfirmed;
    static boolean mapOpenQueued;
    static int driverRestoreAt=-1;
    static int mapClock,mapPhase;
    static volatile boolean controlsReady,controlsDone;
    static int cabClock,cabStep,beforeSwitch;
    static final int[] CAB_SEQUENCE={0,0,1,1,2,2,3,3,3,4,4,5};
    static int controlValue(CometRig c,int n){return switch(n){
        case 0 -> c.engine()?1:0;case 1 -> c.reverse()?1:0;case 2 -> c.lowRange()?1:0;
        case 3 -> c.highBeam()?2:c.lights()?1:0;case 4 -> c.parking()?1:0;default -> 0;};}
    static void clickTrial(Minecraft mc){
        if(!controlsReady||controlsDone||!(mc.player.getVehicle() instanceof CometRig c)||c.seat(mc.player)<0)return;
        if(ivf.forge.client.BoardingClient.climbs(mc.player)){cabClock=0;return;}
        int phase=cabClock++%20;
        int n=CAB_SEQUENCE[cabStep%CAB_SEQUENCE.length];
        var control=CometCabin.Control.values()[n];
        if(phase==0){
            var root=c.chassis.rendered(c.chassis.car.chassis().id(),mc.getFrameTime());
            var target=root.worldPoint(control.center());
            var eye=mc.gameRenderer.getMainCamera().getPosition();
            double dx=target.x()-eye.x,dy=target.y()-eye.y,dz=target.z()-eye.z;
            float yaw=(float)Math.toDegrees(Math.atan2(-dx,dz)),pitch=(float)-Math.toDegrees(Math.atan2(dy,Math.hypot(dx,dz)));
            mc.player.setYRot(yaw);mc.player.yRotO=yaw;mc.player.setYHeadRot(yaw);
            mc.player.setXRot(pitch);mc.player.xRotO=pitch;
        }
        if(phase==6){
            beforeSwitch=controlValue(c,n);
            if(cabStep<CAB_SEQUENCE.length){
                var event=new net.minecraftforge.client.event.InputEvent.MouseButton.Pre(1,1,0);
                CometConsole.cabMouse(event);
                if(!event.isCanceled())throw new IllegalStateException("Cab mouse missed "+control);
                report("physical click "+control);
            }else{
                String binding=new String[]{"key.ivf.engine","key.ivf.reverse","key.ivf.range","key.ivf.lights","key.ivf.park"}[n];
                var mapping=java.util.Arrays.stream(mc.options.keyMappings).filter(k->k.getName().equals(binding)).findFirst().orElseThrow();
                var key=mapping.getKey();
                CometConsole.vehicleKey(new net.minecraftforge.client.event.InputEvent.Key(key.getValue(),0,1,0));
                report("binding "+binding+" key="+key.getValue());
            }
        }
        if(phase==18){
            if(n!=5&&controlValue(c,n)==beforeSwitch)throw new IllegalStateException("Cab command did not change "+control);
            report("control state "+control+"="+controlValue(c,n));
            if(++cabStep==CAB_SEQUENCE.length*2-1){controlsDone=true;report("physical controls OK");}
        }
    }
    static void report(String s){System.out.println("COMETQA "+s);}
    @SubscribeEvent public static void client(TickEvent.ClientTickEvent e){
        if(!Boolean.getBoolean("comet.qa")||e.phase!=TickEvent.Phase.END)return;
        var mc=Minecraft.getInstance();
        if(done){mc.stop();return;}
        if(!opened&&mc.level==null&&mc.getOverlay()==null&&mc.screen!=null&&++menu>35){
            opened=true;mc.options.pauseOnLostFocus=false;
            report("start");
            mc.createWorldOpenFlows().createFreshLevel("CometTest"+System.currentTimeMillis(),new LevelSettings("CometTest",GameType.CREATIVE,false,Difficulty.PEACEFUL,true,
             new GameRules(),WorldDataConfiguration.DEFAULT),new WorldOptions(5214L,false,false),
             r->r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions());
        }
        if(opened&&mc.level!=null&&mc.player!=null&&mc.getOverlay()==null&&mc.getSingleplayerServer()!=null){
            if(mc.screen!=null&&mc.screen.getClass().getName().contains("AxiomIntroduction"))mc.setScreen(null);
            if(!joined && mc.getSingleplayerServer().getWorldData().getLevelName().startsWith("CometTest")){
                com.flpv.network.FLPVNetwork.CHANNEL.sendToServer(new com.flpv.network.FLPVAuthRequestPacket(java.util.UUID.randomUUID().toString()));
            }
            if(!joined){
                try{
                    var store=Class.forName("com.flpv.client.kpk.MapStore");
                    var image=store.getDeclaredField("testImage");image.setAccessible(true);
                    image.set(null,mc.gameDirectory.toPath().resolve("config/flpv/client_map.png"));
                    var area=store.getDeclaredField("testArea");area.setAccessible(true);area.set(null,new double[]{-2495,-1855,2495,1855});
                    var release=store.getDeclaredMethod("release");release.setAccessible(true);release.invoke(null);
                    report("flat QA world map bounds initialized around test vehicle");
                }catch(ReflectiveOperationException ex){throw new RuntimeException(ex);}
            }
            joined=true;
            if(mc.screen!=null && mc.screen.getClass().getName().startsWith("com.flpv.") && !(mc.screen instanceof com.flpv.client.kpk.TabletScreen) && tick>2)mc.setScreen(null);
            if(ivf.forge.vehicle.TowRopes.clientFirst()!=null)hookSelected=true;
            // Keep the inspection camera seated even if Shift is down when the test window gains focus.
            if(mc.player.getVehicle() instanceof CometRig)mc.options.keyShift.setDown(false);
            if(mc.player.getVehicle() instanceof CometRig)mc.options.keyUp.setDown(heldThrottle);
            if(heldTurn!=0){
                mc.options.keyLeft.setDown(heldTurn<0);
                mc.options.keyRight.setDown(heldTurn>0);
            }
            if(aimClock>=0&&--aimClock==0){
                var mapping=java.util.Arrays.stream(mc.options.keyMappings).filter(k->k.getName().equals("key.fielddynamics.target")).findFirst().orElseThrow().getKey();
                CometConsole.vehicleKey(new net.minecraftforge.client.event.InputEvent.Key(mapping.getValue(),0,1,0));aimClock=-1;
                report("aim key sent");
            }
            if(teamMarker!=null&&!mapSeen&&com.flpv.client.FLPVClientData.markers().stream().anyMatch(m->m.id().equals(teamMarker))){
                FieldNetwork.markerTarget(mc.player.getVehicle().getId(),teamMarker);mapSeen=true;report("shared marker received and selected");
            }
            clickTrial(mc);
            if(mapOpened&&!mapConfirmed){
                mapClock++;
                if(mapClock>=85){
                    if(!(mc.screen instanceof CometConsole console))throw new IllegalStateException("Mounted map console missing");
                    var map=console.tacticalMap();
                    if(!map.ready()){if(mapClock<300)return;throw new IllegalStateException("Mounted KPK map not ready");}
                    var confirm=console.children().stream().filter(w->w instanceof net.minecraft.client.gui.components.Button)
                        .map(w->(net.minecraft.client.gui.components.Button)w).filter(w->w.getMessage().getString().equals("Подтвердить")).findFirst().orElseThrow();
                    var truck=(CometRig)mc.player.getVehicle();
                    if(mapPhase==0){
                        console.chooseAt(map.screenX(truck.getX()+5),map.screenY(truck.getZ()+5));
                        if(confirm.active)throw new IllegalStateException("Near target confirmation enabled");
                        console.mouseClicked(map.screenX(110.5),map.screenY(40.5),0);
                        if(!confirm.active)throw new IllegalStateException("Own map point not selectable");
                        Screenshot.grab(mc.gameDirectory,"own-map-point.png",mc.getMainRenderTarget(),m->report("own map point frame"));
                        confirm.onPress();mapPhase=1;
                    }else if(mapPhase==1&&truck.target()!=null&&truck.target().getX()==110&&truck.target().getZ()==40){
                        report("own map point accepted by server");
                        var marker=com.flpv.client.FLPVClientData.markers().stream().filter(m->m.id().equals(teamMarker)).findFirst().orElseThrow();
                        console.mouseClicked(map.screenX(marker.x()),map.screenY(marker.z()),0);
                        if(!confirm.active)throw new IllegalStateException("Shared marker confirmation disabled");
                        confirm.onPress();mapPhase=2;
                    }else if(mapPhase==2&&truck.target()!=null&&truck.target().getX()==80&&truck.target().getZ()==120){
                        Screenshot.grab(mc.gameDirectory,"kpk-map.png",mc.getMainRenderTarget(),m->report("KPK map frame"));
                        mapConfirmed=true;report("KPK marker confirmation and 75-block exclusion OK");
                    }
                    if(mapClock>400)throw new IllegalStateException("Map target acknowledgement timed out");
                }
            }
            String name=frames.poll();
            if(name!=null){
                if(name.equals("openmap")&&mc.player.getVehicle() instanceof CometRig c){CometMap.open(c);mapOpened=true;}
                if(name.equals("aimtarget")){
                    float pitch=(float)Math.toDegrees(Math.atan2(mc.player.getEyePosition().y+60,120));
                    mc.player.setYRot(0);mc.player.yRotO=0;mc.player.setXRot(pitch);mc.player.xRotO=pitch;
                    aimClock=7;
                }
                if(name.equals("cab")||name.startsWith("steering-")||name.equals("night"))
                    report("camera="+mc.options.getCameraType()+" yaw="+mc.player.getYRot()+" climbing="+ivf.forge.client.BoardingClient.climbs(mc.player)+" eyes="+mc.gameRenderer.getMainCamera().getPosition());
                if(name.equals("boarding"))report("IVF boarding="+ivf.forge.client.BoardingClient.climbs(mc.player)+" enabled="+ivf.forge.IvfClientConfig.BOARDING_ANIMATION.get());
                if(name.equals("night"))nightSeen=true;
                if(name.equals("night"))report("native lights="+CometLamps.submitted+" driver poses="+CometCabin.poses);
                if(name.startsWith("steering-") && mc.player.getVehicle() instanceof CometRig vehicle){
                    double angle=vehicle.steeringWheel(mc.getFrameTime());
                    report(name+" angle="+Math.toDegrees(angle));
                    if(Math.abs(angle)<Math.PI*2)report("FAIL cab wheel did not complete a turn, turn="+vehicle.turn());
                }
                if(name.equals("cab")&&mc.player.getVehicle() instanceof CometRig truck){
                    var root=truck.chassis.rendered(truck.chassis.car.chassis().id(),mc.getFrameTime());
                    var eye=root.rotation().conjugate().rotate(ivf.forge.ForgeGeometry.physics(mc.gameRenderer.getMainCamera().getPosition()).subtract(root.position()));
                    for(var button:CometCabin.Control.values()){
                        var dir=button.center().subtract(eye).normalized();
                        if(CometCabin.pick(eye,dir)!=button)throw new IllegalStateException("Cab click missed "+button);
                        report("dashboard "+button+" id="+button.action);
                    }
                    if(CometCabin.pick(eye,ivf.physics.math.Vec3.Z)!=null)throw new IllegalStateException("Unintended control");
                }
                if(name.equals("passenger")&&mc.player.getVehicle() instanceof CometRig c){
                    if(c.seat(mc.player)!=1)throw new IllegalStateException("Passenger seat");
                    var pose=CometCabin.pose(c,mc.player,mc.getFrameTime());
                    var hip=CometCabin.hip(1);
                    double reach=Math.max(pose.leftGrip().point().subtract(hip).length(),pose.rightGrip().point().subtract(hip).length());
                    report("passenger hand reach="+reach+" camera="+mc.options.getCameraType());
                    if(reach>1)throw new IllegalStateException("Hands leave passenger seat");
                    passengerSeen=true;
                }
                if(name.equals("gap")||name.startsWith("hook")){
                    mc.player.setXRot(name.equals("gap")?34:4);
                    mc.player.setYRot(name.equals("gap")?90:name.equals("hook1")?0:180);
                    mc.player.xRotO=mc.player.getXRot();mc.player.yRotO=mc.player.getYRot();
                    mc.gameRenderer.pick(1);
                    report(name+" ray "+mc.player.getEyePosition()+" "+mc.hitResult.getType()+" at="+mc.hitResult.getLocation());
                }
                if(name.startsWith("inspect")){
                    mc.options.hideGui=true;
                    if(!(mc.player.getVehicle() instanceof CometRig seated)){
                        report("FAIL dismounted before "+name);
                        done=true;
                        return;
                    }
                    float yaw=seated.getYRot()+(name.equals("inspect-panel")?13:name.equals("inspect-center")?-48:0);
                    mc.player.setYRot(yaw);
                    mc.player.setYHeadRot(yaw);
                    mc.player.setXRot(name.equals("inspect-driver")?6:15);
                    mc.player.yRotO=yaw;
                    mc.player.xRotO=mc.player.getXRot();
                    report(name+" climbing="+ivf.forge.client.BoardingClient.climbs(mc.player));
                }
                else if(name.startsWith("hook")){
                    if(!(mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof CometRig))
                        {report("FAIL hook not picked "+mc.hitResult);return;}
                    report("hook picked="+hit.getEntity().getId());
                    KeyMapping.click(mc.options.keyUse.getKey());
                }
                else if(name.equals("gap")){
                    if(!(mc.hitResult instanceof BlockHitResult block)||block.getType()!=HitResult.Type.BLOCK||block.getBlockPos().getY()!=-61){report("FAIL ground ray");return;}
                    report("ground between wheels="+block.getBlockPos());
                    if(!mc.gameMode.startDestroyBlock(block.getBlockPos(),block.getDirection()))report("FAIL mining");
                }
                else if(name.equals("enter")){
                    if(!(mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof CometRig))
                        throw new IllegalStateException("Cab door out of reach "+mc.hitResult+" view="+mc.player.getLookAngle());
                    report("door pick="+hit.getLocation()+" ride="+mc.gameMode.interact(mc.player,hit.getEntity(),InteractionHand.MAIN_HAND));
                }
                else if(name.equals("hide"))mc.options.hideGui=true;
                else if(name.equals("show"))mc.options.hideGui=false;
                else if(name.equals("menu")&&mc.player.getVehicle() instanceof CometRig r)mc.setScreen(new CometConsole(r));
                else if(name.equals("close")){mc.setScreen(null);mc.options.setCameraType(CameraType.FIRST_PERSON);}
                else if(name.equals("first"))mc.options.setCameraType(CameraType.FIRST_PERSON);
                else if(name.equals("start")&&mc.player.getVehicle() instanceof CometRig r)FieldNetwork.select(r.getId(),3);
                else if(name.equals("ignition")||name.equals("parking")){
                    String bind=name.equals("ignition")?"key.ivf.engine":"key.ivf.park";
                    var key=java.util.Arrays.stream(mc.options.keyMappings).filter(k->k.getName().equals(bind)).findFirst().orElseThrow().getKey();
                    CometConsole.vehicleKey(new net.minecraftforge.client.event.InputEvent.Key(key.getValue(),0,1,0));
                }
                else if(name.equals("seat-cycle")){
                    var binding=java.util.Arrays.stream(mc.options.keyMappings).filter(k->k.getName().equals("key.ivf.seat_change")).findFirst().orElseThrow().getKey();
                    CometConsole.vehicleKey(new net.minecraftforge.client.event.InputEvent.Key(binding.getValue(),0,1,0));
                }
                else if(name.equals("left")){heldTurn=-1;mc.options.keyLeft.setDown(true);mc.options.keyRight.setDown(false);}
                else if(name.equals("right")){heldTurn=1;mc.options.keyLeft.setDown(false);mc.options.keyRight.setDown(true);}
                else if(name.equals("center")){heldTurn=0;mc.options.keyLeft.setDown(false);mc.options.keyRight.setDown(false);}
                else if(name.equals("go")){heldThrottle=true;mc.options.keyUp.setDown(true);}
                else if(name.equals("halt")){heldThrottle=false;mc.options.keyUp.setDown(false);}
                else Screenshot.grab(mc.gameDirectory,name+".png",mc.getMainRenderTarget(),m->report("frame "+name));
            }
        }
    }
    @SubscribeEvent public static void test(TickEvent.ServerTickEvent e){
        if(!Boolean.getBoolean("comet.qa")||!joined||e.phase!=TickEvent.Phase.END||done)return;
        var server=e.getServer();
        if(server.isDedicatedServer()||server.getPlayerList().getPlayers().isEmpty())return;
        var p=server.getPlayerList().getPlayers().get(0);
        var w=server.overworld();
        if(tick==0 && !com.flpv.server.FLPVAuthStorage.isAuthenticated(p.getUUID()))return;
        if(++warmup<180)return;
        if(tick==0||tick==25||tick==90)p.setGameMode(GameType.CREATIVE);
        if(tick==196&&p.getVehicle()!=rig){
            if(++boardWait>60)throw new IllegalStateException("Cabin boarding failed");
            return;
        }
        // The client may render several server ticks in a single frame on software GL.
        if((tick==207&&rig.engine())||(tick==216&&rig.parking())||(tick==224&&!rig.engine())
              ||(tick==270&&rig.drivePower()==0)){
            if(++controlWait>150)throw new IllegalStateException("Cab input not applied at "+tick);
            return;
        }
        // Keep the player at the fitting until the first click has reached the server.
        if(tick==844&&!hookSelected&&++hookWait<100)return;
        if(tick==861&&!ivf.forge.vehicle.TowRopes.live(trailer)&&++hookWait<200)return;
        if(tick==510)darkStart=CometLamps.submitted;
        if(tick==535&&CometLamps.submitted<darkStart+15&&++nightWait<500)return;
        if(tick==542&&!nightSeen&&++nightWait<650)return;
        if(tick==263&&rig.target()==null){if(++aimWait>200)throw new IllegalStateException("Target selection not applied");return;}
        tick++;
        if(tick==1){
            w.setDayTime(1000);w.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false,server);
            p.teleportTo(w,0,-60,-20,0,0);
        }
        if(tick==22)frames.add("hide");
        if(tick==117)p.teleportTo(w,5.65,-59.2,7.6,143,3);
        if(tick==133)frames.add("front");
        if(tick==111)p.teleportTo(w,-8,-56,-14,-42,15);
        if(tick==120)frames.add("rear");
        if(tick==161)p.teleportTo(w,-8,-54,5,-132,20);
        if(tick==178)frames.add("shell");
        if(tick==185)frames.add("show");
        if(tick==40){
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(FieldDynamics.CARRIER.get()));
            var hit=new BlockHitResult(new Vec3(.5,-60,.5),Direction.UP,new BlockPos(0,-61,0),false);
            report("kit "+p.getMainHandItem().getItem().useOn(new UseOnContext(p,InteractionHand.MAIN_HAND,hit)));
            p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            var all=w.getEntitiesOfClass(CometRig.class,new AABB(-10,-65,-10,10,-50,10));
            if(all.size()!=1){report("failed spawn");done=true;return;}
            rig=all.get(0);p.getAbilities().flying=true;p.onUpdateAbilities();
            p.teleportTo(w,7,-59.6,5.9,134,1);
        }
        if(tick==53){
            rig.fuelTank().set(45);
            double fill=ivf.forge.vehicle.FuelService.pour(rig,"diesel",3);
            fuelBefore=rig.fuelTank().litres();
            report("fuel fill="+fill+" tank="+fuelBefore);
            if(fill<=0||fuelBefore<=45)throw new IllegalStateException("Refuel failed");
        }
        if(tick==61)frames.add("truck");
        if(tick==69)p.teleportTo(w,9.7,-59.55,-3.69f,90,0);
        if(tick==86)frames.add("side");
        if(tick==94)p.teleportTo(w,7,-56,-16,34,14);
        if(tick==110)frames.add("back");
        if(tick==122){
            p.getAbilities().flying=false;p.onUpdateAbilities();
            p.teleportTo(w,3.8,-60,-5,90,0);
        }
        if(tick==126){
            p.move(net.minecraft.world.entity.MoverType.SELF,new Vec3(-4,0,0));
            report("collision x="+p.getX()+" body count="+rig.chassis.bodies().size());
            if(p.getX()<1.55)throw new IllegalStateException("Vehicle side is not solid");
            p.getAbilities().flying=true;p.onUpdateAbilities();
            p.teleportTo(w,5.65,-59.2,7.6,143,3);
        }
        if(tick==135){
            for(int x=0;x<3;x++)w.setBlockAndUpdate(new BlockPos(x,-60,0),Blocks.AIR.defaultBlockState());
            p.teleportTo(w,3.55,-60,.5,90,34);
        }
        if(tick==142)frames.add("gap");
        if(tick==148){
            boolean mined=false;
            for(int x=-1;x<=2;x++)if(w.isEmptyBlock(new BlockPos(x,-61,0)))mined=true;
            report("mined between wheels="+mined);
            if(mined)for(int x=-1;x<=2;x++)if(w.isEmptyBlock(new BlockPos(x,-61,0)))w.setBlockAndUpdate(new BlockPos(x,-61,0),Blocks.GRASS_BLOCK.defaultBlockState());
        }
        if(tick==149)p.teleportTo(w,-3.3,-60,2.8,-90,0);
        if(tick==151){
            if(rig.interact(p,InteractionHand.MAIN_HAND)!=InteractionResult.FAIL||p.getVehicle()!=null)throw new IllegalStateException("Closed door allowed boarding");
            var at=rig.chassis.root().worldPoint(new ivf.physics.math.Vec3(-1.58,1.94,2.83));
            rig.interactAt(p,ivf.forge.ForgeGeometry.minecraft(at).subtract(rig.position()),InteractionHand.MAIN_HAND);
            if(!rig.door(0))throw new IllegalStateException("Door right click failed");report("closed door blocks entry; right click opens door");
        }
        if(tick==162){p.teleportTo(w,3.3,-60,2.8,90,0);rig.command(p,15);report("right door="+rig.door(1));}
        if(tick==166)p.teleportTo(w,6,-59.6,6.1,140,1);
        if(tick==178){
            for(var h:rig.chassis.doors){
                double angle=rig.chassis.angle(h);
                report("door hinge="+angle);
                if(Math.abs(angle)<.8)throw new IllegalStateException("Door did not open");
            }
            frames.add("doors");
        }
        if(tick==185){p.teleportTo(w,-3.3,-60,2.8,-90,0);/* open door for boarding */}
        if(tick==191)rig.command(p,15);
        if(tick==202)frames.add("ignition");
        if(tick==208)report("engine="+rig.engine());
        if(tick==202)frames.add("parking");
        if(tick==217)report("parking="+rig.parking());
        if(tick==196)frames.add("enter");
        if(tick==209)frames.add("hide");
        if(tick==218)frames.add("boarding");
        if(tick==220)frames.add("ignition");
        if(tick==225)report("engine restarted="+rig.engine());
        if(tick==223)frames.add("show");
        if(tick==228)frames.add("menu");
        if(tick==240)frames.add("controls");
        if(tick==252)frames.add("close");
        if(tick==256)frames.add("first");
        if(tick==292)frames.add("step");
        if(tick==358)frames.add("cab");
        if(tick==259)frames.add("aimtarget");
        if(tick==264){
            if(rig.target()==null)throw new IllegalStateException("No selected target");report("selected target="+rig.target());
            com.flpv.server.FLPVTeams.setTeam(p,com.flpv.data.FLPVTeam.RED);
            var enemy=com.flpv.server.FLPVMarkers.addMarker(com.flpv.data.MapMarkerType.OBJECTIVE_ATTACK,80,120,"QA Enemy","test",com.flpv.data.FLPVTeam.BLUE,null);
            var tooClose=rig.target();rig.choosePoint(p,BlockPos.containing(rig.getX()+10,0,rig.getZ()+10));if(!tooClose.equals(rig.target()))throw new IllegalStateException("Server accepted a near point");
            var before=rig.target();rig.chooseMarker(p,enemy.id());if(!before.equals(rig.target()))throw new IllegalStateException("Enemy marker accepted");
            var friendly=com.flpv.server.FLPVMarkers.addMarker(com.flpv.data.MapMarkerType.OBJECTIVE_ATTACK,80,120,"QA Attack","Teammate",com.flpv.data.FLPVTeam.RED,null);
            teamMarker=friendly.id();com.flpv.server.network.ServerNetworkHelper.sendMarkersAndLinesTo(p);
            report("enemy marker rejected; friendly marker published");
        }
        if(Boolean.getBoolean("comet.mapqa")&&tick==275&&mapSeen){
            if(rig.target()==null||rig.target().getX()!=80)throw new IllegalStateException("Shared target missing");
            frames.add("halt");mapOpenQueued=true;frames.add("openmap");tick=1900;
        }
        if(tick==318){if(rig.target()==null||rig.target().getX()!=80||rig.target().getZ()!=120)throw new IllegalStateException("Shared target not selected");report("shared target verified");}
        if(tick==265)frames.add("go");
        if(tick==285)frames.add("halt");
        if(tick==302){rig.command(p,12);report("lights="+rig.lights());}
        if(tick==510){w.setDayTime(18000);rig.command(p,12);report("high beam="+rig.highBeam()+" lights="+rig.lights());}
        if(tick==540)frames.add("night");
        if(tick==555)report("native lamp frames="+CometLamps.submitted+" poses="+CometCabin.poses);

        if(tick==310)rig.command(p,13);
        if(tick==275)report("input power="+rig.drivePower()+" turn="+rig.driveTurn()+" velocity="+rig.chassis.root().linearVelocity());
        if(tick==315)rig.command(p,11);
        if(tick==325)frames.add("left");
        if(tick==386)frames.add("steering-left");
        if(tick==394)frames.add("right");
        if(tick==431)frames.add("inspect-driver");
        if(tick==455)frames.add("steering-right");
        if(tick==463)frames.add("inspect-center");
        if(tick==485)frames.add("console");
        if(tick==495)frames.add("inspect-driver");
        if(tick==463)frames.add("center");
        if(tick==319){
            if(rig.position().subtract(new Vec3(.5,rig.getY(),.5)).horizontalDistance()<.1)throw new IllegalStateException("Drive did not move");
            report("after drive "+rig.position()+" mounted="+(p.getVehicle()==rig)+" ground="+rig.onGround());
            var block=BlockPos.containing(rig.pedestal().add(0,4,0));
            w.setBlockAndUpdate(block,Blocks.STONE.defaultBlockState());rig.command(p,3);
            report("obstructed="+rig.cycle()+" reason="+rig.blocked());w.setBlockAndUpdate(block,Blocks.AIR.defaultBlockState());
        }
        if(tick==332){
            report("blocked "+rig.blocked()+" driver="+(rig.getFirstPassenger()==p)+" spectator="+p.isSpectator()+" alive="+p.isAlive());
            rig.command(p,3);report("accepted "+rig.cycle());
        }
        if(tick==334)report("still "+rig.cycle()+" "+rig.blocked());
        if(tick==346){report("before cancel="+rig.cycle());rig.command(p,0);}
        if(tick==369){report("cancel="+rig.cycle()+" load="+rig.load());frames.add("start");}
        if(tick>=375&&tick%10==0){
            var f=w.getEntitiesOfClass(CometFlight.class,rig.getBoundingBox().inflate(130));
            report(tick+" state="+rig.cycle()+" load="+rig.load()+" flights="+f.size()+(f.isEmpty()?"":" at="+f.get(0).position()));
        }
        if(tick==410)frames.add("lift");
        if(tick==330||tick==350||tick==370||tick==386||tick==455)report("steering check="+rig.chassis.car.steeringAngle(rig.chassis.car.wheels().get(0))+" input="+rig.driveTurn());
        if(tick==565){
            report("reload at "+rig.position()+" "+rig.blocked());
            rig.command(p,2);
        }
        if(tick==566&&rig.load()!=1)throw new IllegalStateException("Legacy action must load the single rocket");
        if(tick==580)rig.command(p,3);
        if(tick==644)frames.add("hide");
        if(tick==658){
            p.stopRiding();p.teleportTo(w,20,-60,5,107,-21);frames.add("first");
        }
        if(tick==663)frames.add("vertical");
        if(tick==668)frames.add("early");
        if(tick==673)frames.add("rise");
        if(tick==678)frames.add("plume");
        if(tick==710)frames.add("smoke");
        if(tick==735)frames.add("cloud");
        if(tick==740){
            w.setDayTime(1000);
            p.getAbilities().flying=true;p.onUpdateAbilities();
            p.teleportTo(w,9,-56,9,142,14);
        }
        if(tick==746)p.teleportTo(w,4.5,-58,15.4,147,14);
        if(tick==764)frames.add("return");
        if(tick==774)p.teleportTo(w,6,-58,10,102,13);
        if(tick==796)frames.add("detail");
        if(tick==805){
            net.minecraft.nbt.CompoundTag saved=new net.minecraft.nbt.CompoundTag();
            rig.saveWithoutId(saved);
            CometRig other=FieldDynamics.RIG.get().create(w);
            other.load(saved);
            if(Math.abs(other.fuelTank().litres()-rig.fuelTank().litres())>.001)throw new IllegalStateException("Lost fuel");
            report("persist load="+other.load()+" cycle="+other.cycle()+" yaw="+other.rear());
        }
        if(tick==810){
            if(rig.fuelTank().litres()>=fuelBefore)throw new IllegalStateException("No burn");
            report("fuel after drive="+rig.fuelTank().litres());
            trailer=FieldDynamics.RIG.get().create(w);
            trailer.moveTo(rig.getX(),-60,rig.getZ()-21.6,0,0);
            w.addFreshEntity(trailer);
            p.teleportTo(w,6,-59,rig.getZ()-14,90,8);
        }
        if(tick==827){
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ivf.forge.vehicle.VehicleRegistry.TOW_ROPE.get()));
            p.teleportTo(w,rig.getX(),-60,rig.getZ()-14.6,0,4);
        }
        if(tick==837||tick==854)frames.add(tick==837?"hook1":"hook2");
        if(tick==845)p.teleportTo(w,rig.getX(),-60,rig.getZ()-14.6,180,4);
        if(tick==862){
            p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            p.teleportTo(w,6,-59,rig.getZ()-14,90,8);
        }
        if(tick==877){
            if(!ivf.forge.vehicle.TowRopes.live(trailer))report("FAIL no joint");
            if(!trailer.chassis.towing())report("FAIL trailer brake locked");
            report("tow joint live, span="+ivf.forge.vehicle.TowRopes.span(rig));
            frames.add("tow");
        }
        if(tick==890){
            if(ivf.forge.vehicle.TowRopes.unlink(rig)!=1)report("FAIL unlink");
            p.getAbilities().flying=false;p.onUpdateAbilities();
            p.teleportTo(w,rig.getX()+3.6,-60,rig.getZ()+2.85,90,0);
        }
        if(tick==910&&!rig.door(1))rig.command(p,15);
        if(tick==912)frames.add("enter");
        if(tick==1050)frames.add("inspect");
        if(tick==1080)frames.add("passenger");
        if(tick==1085)frames.add("inspect-panel");

        if(tick==1115){controlsReady=false;cabClock=0;frames.add("panel");}
        if(tick==1120)frames.add("seat-cycle");
        if(tick==1128){if(rig.seat(p)!=0)throw new IllegalStateException("Seat bind did not select driver");report("seat bind -> driver");}
        if(tick==1130)frames.add("seat-cycle");
        if(tick==1138){if(rig.seat(p)!=1)throw new IllegalStateException("Seat bind did not select passenger");report("seat bind -> passenger");}
        if(tick==1140){
            var footprint=ivf.forge.vehicle.WinterGround.footprint(rig);
            if(footprint==null)throw new IllegalStateException("IVF winter footprint missing");
            for(var wheel:rig.chassis.car.wheels()){
                var hub=rig.chassis.root().worldPoint(wheel.definition().hub());
                var at=BlockPos.containing(hub.x(),-60,hub.z());
                w.setBlockAndUpdate(at,Blocks.SNOW.defaultBlockState().setValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS,8));
            }
            long now=w.getGameTime();now+=Math.floorMod(-now-rig.getId(),20);
            var root=rig.chassis.root();
            // Exercise the native moving-snow kernel with the actual chassis pose and wheel contacts.
            var moving=new ivf.physics.body.BodyState(root.position(),root.rotation(),root.centerOfMass(),
                new ivf.physics.math.Vec3(0,0,.6),root.angularVelocity(),true);
            int changed=ivf.forge.vehicle.WinterGround.tick(rig,footprint,moving,null,rig.chassis.mass,now);
            if(changed==0)throw new IllegalStateException("IVF winter did not press snow");
            report("native IVF winter changed="+changed);
        }
        if(tick==1210){cabClock=0;controlsReady=true;}
        if(controlsDone&&driverRestoreAt<0){
            if(rig.seat(p)==1)rig.command(p,21);
            driverRestoreAt=tick+30;
        }
        if(controlsDone&&tick>=driverRestoreAt&&!mapOpened&&!mapOpenQueued){
            if(rig.seat(p)!=0)throw new IllegalStateException("Driver not restored before map");
            mapOpenQueued=true;frames.add("openmap");
        }
        if(mapConfirmed){report("end");done=true;}
        if(tick==2350)throw new IllegalStateException("Map control trial incomplete");
    }
}
