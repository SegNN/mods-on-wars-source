package ru.front.field.client;

import com.fullfud.fullfud.client.particle.DroneParticleManager;
import net.minecraft.world.phys.Vec3;

/** Uses ShadowWar's depth-softened explosion smoke atlas and bounded particle engine. */
public final class CometSmoke {
    private CometSmoke(){}
    public static void launch(Vec3 base){
        if(base==null)return;
        DroneParticleManager.spawnFlamingoLaunchPadCloud(base.x,base.y,base.z,new Vec3(0,1,0),1.7f);
    }
    public static void trail(Vec3 previous,Vec3 current,Vec3 direction,int age){
        float scale=age<30?1.2f:1f;
        DroneParticleManager.spawnFlamingoExhaustFromNozzle(previous,current,direction,true,
            (float)Math.min(3,current.distanceTo(previous)),scale);
    }
}
