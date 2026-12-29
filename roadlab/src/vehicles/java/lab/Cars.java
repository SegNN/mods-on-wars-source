package lab;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Display;
import net.minecraft.world.phys.AABB;
import net.marblednull.marbledsfirstaid.trauma.Injuries;
import mcinterface1201.WrapperWorld;
import mcinterface1201.WrapperPlayer;
import minecrafttransportsimulator.entities.instances.*;
import minecrafttransportsimulator.items.instances.ItemVehicle;
import minecrafttransportsimulator.packloading.PackParser;
import minecrafttransportsimulator.baseclasses.Point3D;

public class Cars {
    static final class Run {
        final EntityVehicleF_Physics v;
        final double x;
        double maxPitch,maxY,minY=50,maxRoll;
        Run(EntityVehicleF_Physics v,double x){this.v=v;this.x=x;}
    }
    static int time;
    static final java.util.List<Run> active=new java.util.ArrayList<>();
    static final java.util.List<ItemVehicle> catalog=new java.util.ArrayList<>();
    public static void parade(ServerLevel l){
        if(time==0){
            for(String id:new String[]{"mtsofficialpack","qmp_s","qmp_n"}){
                java.util.Set<String> seen=new java.util.TreeSet<>();
                for(var item:PackParser.getAllItemsForPack(id,false)){
                    if(item instanceof ItemVehicle model && model.definition.parts!=null && model.definition.parts.stream().anyMatch(p->p.treadPath!=null)
                            && seen.add(model.definition.systemName))catalog.add(model);
                }
            }
            System.out.println("PARADE CATALOG "+catalog.size());
            for(int x=-23;x<=23;x++)for(int z=-14;z<=19;z++){
                l.setBlockAndUpdate(new net.minecraft.core.BlockPos(x,-1,z),net.minecraft.world.level.block.Blocks.GRAY_CONCRETE.defaultBlockState());
                for(int y=0;y<4;y++)l.setBlockAndUpdate(new net.minecraft.core.BlockPos(x,y,z),(y==0 && (Preview.scene.contains("Offset") ? ((z==2&&Math.floorMod(x+4,9)<=3) || (z==6&&Math.floorMod(x+4,9)>=5)) : z==3)?net.minecraft.world.level.block.Blocks.STONE_SLAB:net.minecraft.world.level.block.Blocks.AIR).defaultBlockState());
            }
        }
        int batch=time/135,index=time%135;
        time++;
        if(batch*5>=catalog.size()){System.out.println("PARADE DONE "+catalog.size());Preview.finished=true;return;}
        if(index==0){
            var world=WrapperWorld.getWrapperFor(l);
            var owner=WrapperPlayer.getWrapperFor(local(l));
            for(int k=0;k<5 && batch*5+k<catalog.size();k++){
                var model=catalog.get(batch*5+k);
                var v=new EntityVehicleF_Physics(world,owner,model,null);
                double x=(k-2)*9+.5;
                v.position.set(x,1.52,-2);
                v.prevPosition.set(v.position);
                v.orientation.setToAngles(new Point3D(0,0,0));v.prevOrientation.set(v.orientation);
                world.spawnEntity(v);v.addPartsPostAddition(owner,null);
                if(model.definition.systemName.equals("ft17")){
                    var item=PackParser.getAllItemsForPack("mtsofficialpack",false).stream().filter(p->p.definition.systemName.equals("ft17track")).findFirst().orElseThrow();
                    for(int i=0;i<v.definition.parts.size();i++)if(v.definition.parts.get(i).treadPath!=null)
                        v.addPartFromStack(item.getNewStack(null),owner,i,true,false);
                }
                v.parkingBrakeVar.setTo(0,true);
                active.add(new Run(v,x));
            }
        }
        for(var test:active){
            var v=test.v;
            if(index==35){v.motion.set(0,0,.34);v.addToServerDeltas(new Point3D(),null,0);}
            if(index>=35){
                test.minY=Math.min(test.minY,v.position.y);test.maxY=Math.max(test.maxY,v.position.y);
                test.maxRoll=Math.max(test.maxRoll,Math.abs(v.orientation.angles.z));
                test.maxPitch=Math.max(test.maxPitch,Math.abs(v.orientation.angles.x));
            }
            if(index==134){
                long sides=v.allParts.stream().filter(p->p instanceof PartGroundDevice g && !g.isFake() && g.definition.ground.isTread).count();
                System.out.printf(java.util.Locale.ROOT,"PARADE %s %s z=%.2f pitch=%.2f travel=%.3f sides=%d damage=%.1f bank=%.2f%n",
                        v.isValid && v.position.z>6.25 && test.maxPitch<9 && sides>=2 && v.damageVar.currentValue==0?"PASS":"CHECK",
                        v.definition.systemName,v.position.z,test.maxPitch,test.maxY-test.minY,sides,v.damageVar.currentValue,test.maxRoll);
                v.remove();
            }
        }
        if(index==134)active.clear();
    }
    static EntityVehicleF_Physics car;
    public static double centre(){return car==null?-2:car.position.z;}
    static boolean track=Preview.scene.contains("tank");
    static boolean ramp=Preview.scene.contains("ramp");
    static boolean collide=Preview.scene.contains("drive");
    static final String variant=Preview.scene.contains("_q_")?Preview.scene.split("_q_")[1]:"";
    static final String pack=variant.isEmpty()?"mtsofficialpack":variant.split("-")[0].equals("s")?"qmp_s":"qmp_n";
    static long wheels() {
        return car.allParts.stream().filter(a->a instanceof PartGroundDevice g && !g.isFake() && g.definition.ground.isWheel).count();
    }
    static class Sample {
        @net.minecraftforge.eventbus.api.SubscribeEvent
        public void observe(net.minecraftforge.event.level.ExplosionEvent.Detonate e) {
            System.out.println("GARAGE arrivals "+e.getAffectedEntities().stream().map(t->t.getClass().getName()+"-"+t.getDisplayName().getString()).toList());
        }
    }
    static void injuries(ServerLevel level) {
        try {
            var p=FakePlayerFactory.getMinecraft(level);
            p.setPos(2,.2,-3);
            p.setHealth(20);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.living.LivingDamageEvent(p,p.damageSources().fall(),6.0f));
            var data=p.getPersistentData().getCompound("road_trauma");
            System.out.println("HEALTH fall "+data);
            if(data.getInt("crawl")<1)throw new AssertionError("crawl");
            Injuries.treat(p,false);
            if(data.getInt("crawl")<1)throw new AssertionError("bandage cured fracture");
            Injuries.treat(p,true);
            if(data.getInt("crawl")!=0)throw new AssertionError("kit");
            p.invulnerableTime=0;
            p.getPersistentData().putBoolean("mts_road_contact",true);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.living.LivingDamageEvent(p,p.damageSources().generic(),5.3f));
            p.getPersistentData().remove("mts_road_contact");
            System.out.println("HEALTH wheel "+data);
            if(data.getInt("bleed")<1)throw new AssertionError("bleed");
            Injuries.treat(p,false);
            if(data.getInt("bleed")!=0)throw new AssertionError("bandage");
            System.out.println("HEALTH PASS");
        }catch(Throwable failure){failure.printStackTrace();}
    }
    private static net.minecraft.server.level.ServerPlayer local(ServerLevel l){return l.players().get(0);}
    public static void survival(ServerLevel l){
        var p=local(l);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.teleportTo(.5,.1,-7);
    }
    public static void follow(ServerLevel l){
        var p=local(l);
        System.out.println("PATIENT "+p.getHealth()+" pose="+p.getPose()+" hurt="+p.getPersistentData().getCompound("road_trauma"));
    }
    public static void dragCheck(ServerLevel l){
        var h=local(l);
        var p=FakePlayerFactory.getMinecraft(l);
        p.setPos(h.getX(),h.getY(),h.getZ()+1.82);
        h.setShiftKeyDown(true);
        var data=new net.minecraft.nbt.CompoundTag();
        data.putInt("crawl",1100);
        data.putInt("leg",1100);
        p.getPersistentData().put("road_trauma",data);
        Injuries.help(new net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract(h,net.minecraft.world.InteractionHand.MAIN_HAND,p));
        var tick=new net.minecraftforge.event.TickEvent.PlayerTickEvent(net.minecraftforge.event.TickEvent.Phase.END,p);
        Injuries.tick(tick);
        if(!data.hasUUID("helper") || p.getDeltaMovement().z>=-.001)throw new AssertionError("pull failed "+p.getDeltaMovement()+" "+data);
        h.setShiftKeyDown(false);
        Injuries.tick(tick);
        if(data.hasUUID("helper"))throw new AssertionError("drop failed");
        Injuries.treat(p,true);
        Injuries.tick(tick);
        if(p.getForcedPose()!=null)throw new AssertionError("pose");
        System.out.println("DRAG PASS");
    }
    public static void injure(ServerLevel l){
        var p=local(l);
        p.getPersistentData().putBoolean("mts_road_contact",true);
        p.invulnerableTime=0;
        p.hurt(p.damageSources().generic(),5.9f);
        p.getPersistentData().remove("mts_road_contact");
        follow(l);
    }
    private static void use(ServerLevel l,String key){
        var p=local(l);
        follow(l);
        var item=net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("marbledsfirstaid",key));
        var hand=net.minecraft.world.InteractionHand.MAIN_HAND;
        p.setItemInHand(hand,new net.minecraft.world.item.ItemStack(item));
        item.use(l,p,hand);
    }
    public static void bandage(ServerLevel l){use(l,"bandages");}
    public static void kit(ServerLevel l){use(l,"first_aid_kit");}
    public static void setup(ServerLevel level){
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new Sample());
        injuries(level);
        var world=WrapperWorld.getWrapperFor(level);
        var owner=WrapperPlayer.getWrapperFor(level.players().get(0));
        var items=PackParser.getAllItemsForPack(pack,false);
        System.out.println("GARAGE items "+items.size());
        String id=variant.isEmpty()?(track?"ft17":"fordmustang69"):variant.split("-")[1];
        var model=(ItemVehicle)items.stream().filter(item->item instanceof ItemVehicle && item.definition.systemName.equals(id) && (!variant.isEmpty() || ((ItemVehicle)item).subDefinition.subName.equals(track?"_olive":"_redstripe"))).findFirst().orElseThrow();
        car=new EntityVehicleF_Physics(world,owner,model,null);
        car.position.set(.5,.91,-2);
        car.prevPosition.set(car.position);
        car.orientation.setToAngles(new Point3D(0,track||collide?0:-48,0));
        car.prevOrientation.set(car.orientation);
        world.spawnEntity(car);
        car.addPartsPostAddition(owner,null);
        if (variant.isEmpty()) {
        var wheel=items.stream().filter(item->item.definition.systemName.equals(track?"ft17track":"wheelmedium")).findFirst().orElseThrow();
        for(int i=0;i<car.definition.parts.size();i++){
            if(car.definition.parts.get(i).types.contains(track?"ground_tread":"ground_wheel"))
                car.addPartFromStack(wheel.getNewStack(null),owner,i,true,false);
        }
        if(track) for(int i=0;i<car.definition.parts.size();i++)if(car.definition.parts.get(i).types.contains("gun_turret_FT")){
            var turret=items.stream().filter(item->item.definition.systemName.equals("gunft17turret")).findFirst().orElseThrow();
            car.addPartFromStack(turret.getNewStack(null),owner,i,true,false);
        }
        }
        System.out.println("GARAGE parts "+car.allParts.stream().map(p->p.definition.systemName).toList());
        for(String key: new String[]{"door_l","door_r","door_hood","door_trunk","door_mainHatch"})car.getOrCreateVariable(key).setTo(0,true);
        if((track || collide) && !Preview.scene.contains("body")){
            car.parkingBrakeVar.setTo(0,true);
            if(Preview.scene.contains("offset")){
                for(int x=-3;x<=3;x++)for(int z:new int[]{2,6})
                    if((x<0 && z==2) || (x>0 && z==6))
                        level.setBlockAndUpdate(new net.minecraft.core.BlockPos(x,0,z),net.minecraft.world.level.block.Blocks.STONE_SLAB.defaultBlockState());
            }else if(ramp){
                for (int x=-3;x<=3;x++)for (int z=2;z<8;z++)for(int y=0;y<=(z-2)/2;y++)
                    level.setBlockAndUpdate(new net.minecraft.core.BlockPos(x,y,z), (z%2==0 && y==(z-2)/2?
                            net.minecraft.world.level.block.Blocks.STONE_SLAB:net.minecraft.world.level.block.Blocks.STONE).defaultBlockState());
            }else
            for (int x=(track && Preview.scene.contains("close")?(variant.isEmpty()?-1:-2):-3);x<=3;x++)for (int y=0;y<(track?1:4);y++)
                level.setBlockAndUpdate(new net.minecraft.core.BlockPos(x,y,track?3:7),(track?net.minecraft.world.level.block.Blocks.STONE_SLAB:net.minecraft.world.level.block.Blocks.OBSIDIAN).defaultBlockState());
        }
        System.out.println("GARAGE ready wheels="+wheels());
    }
    public static void service(ServerLevel level){
        var owner=WrapperPlayer.getWrapperFor(level.players().get(0));
        car.serviceRoadDamage(owner);
        inspect(level);
    }
    public static void inspect(ServerLevel level){
        if(track||ramp)System.out.printf(java.util.Locale.ROOT,"MOTION %d z=%.2f y=%.3f dy=%.4f pitch=%.1f grounded=%d%n",car.ticksExisted,car.position.z,car.position.y,car.motion.y,car.orientation.angles.x,car.groundDeviceCollective.groundedGroundDevices.size());
        System.out.println("GARAGE wheels="+wheels()+" wear="+car.roadWear.currentValue+" actual="+car.position+
                " chassis="+car.damageVar.currentValue+" fault="+car.engineDisabled()+" hits="+car.roadHits.currentValue+" wrecks="+level.getEntitiesOfClass(Display.ItemDisplay.class,new AABB(-32,-5,-32,32,28,32)).size());
    }
    public static void hit(ServerLevel level){
        if(track || collide) {
            car.motion.set(0,0,track?.34:ramp?1.12:1.75);
            car.addToServerDeltas(new Point3D(),null,0);
            inspect(level);
            return;
        }
        var wheel=car.allParts.stream().filter(a->a instanceof PartGroundDevice g && !g.isFake() && g.definition.ground.isWheel)
            .min(java.util.Comparator.comparingDouble(a->a.position.x)).orElseThrow();
        System.out.println("GARAGE wheel "+wheel.position+" permanent="+wheel.isPermanent+" spare="+wheel.isSpare+" children="+wheel.parts.size()+" ignore="+car.ignoreExplosiveDamage()+" stack="+wheel.getStack().getClass());
        System.out.println("GARAGE enabled "+minecrafttransportsimulator.systems.ConfigSystem.settings.damage.vehicleDestruction.value+" valid "+car.isValid+" "+wheel.isValid+" isAircraft "+car.definition.motorized.isAircraft+" isEmpty "+wheel.getStack().isEmpty());
        level.random.setSeed(619);
        level.explode(null,wheel.position.x,wheel.position.y+.04,wheel.position.z,1.7f,Level.ExplosionInteraction.NONE);
        inspect(level);
    }
}
