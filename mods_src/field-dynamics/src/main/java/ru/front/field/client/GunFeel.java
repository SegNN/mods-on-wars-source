package ru.front.field.client;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import ru.front.field.FieldDynamics;
import ru.front.field.physics.Recoil;

public final class GunFeel {
    private static final Recoil MODEL=new Recoil();
    private static final Recoil.Scale BASE=new Recoil.Scale(1,1,1,26,0);
    private static Recoil.Scale shot=BASE;
    private static long at;
    private GunFeel(){}
    public static void trigger(LocalPlayer p,net.minecraft.world.item.ItemStack stack){
        at=System.nanoTime();shot=BASE;
        if(stack==null||!(stack.getItem() instanceof IGun gun))return;
        var id=gun.getGunId(stack);if(id==null)return;
        var idx=TimelessAPI.getCommonGunIndex(id).orElse(null);
        if(idx==null)return;
        var ammo=idx.getGunData().getAmmoId();
        var family=Recoil.profile(idx.getType(),ammo==null?"":ammo.getPath(),
            idx.getGunData().getBolt()==com.tacz.guns.resource.pojo.data.gun.Bolt.MANUAL_ACTION);
        double movement=p.getDeltaMovement().horizontalDistance();
        boolean prone=p.getPose()==Pose.SWIMMING&&!p.isInWater();
        boolean rest=false;
        if(movement<.065&&p.onGround()){
            Vec3 check=p.getEyePosition().add(p.getLookAngle().scale(.68));
            var trace=p.level().clip(new ClipContext(check,check.add(0,-.55,0),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));
            rest=trace.getType()==HitResult.Type.BLOCK && trace.getDirection()==net.minecraft.core.Direction.UP;
        }
        var trauma=FieldClient.status(p.getId());
        shot=MODEL.shot(at*1e-9,id.toString(),family,p.isCrouching(),prone,rest,movement*5,
            trauma==null?0:trauma.arms(),FieldDynamics.RECOIL.get());
    }
    public static Recoil.Scale current(){return System.nanoTime()-at<500_000_000L?shot:BASE;}
}
