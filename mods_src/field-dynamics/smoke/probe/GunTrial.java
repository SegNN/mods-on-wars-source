package probe;
import com.tacz.guns.api.TimelessAPI;
import ru.front.field.physics.Recoil;
import com.tacz.guns.resource.pojo.data.gun.GunRecoilKeyFrame;
import java.util.*;
import java.nio.file.*;

final class GunTrial {
    static float peak(GunRecoilKeyFrame[] y){
        float peak=0;if(y==null)return 0;
        for(var f:y)for(float v:f.getValue())peak=Math.max(peak,Math.abs(v));
        return peak;
    }
    static void client(net.minecraft.client.Minecraft mc){
        try{
            int ok=0,bad=0;
            var ids=new TreeSet<String>();
            for(var e:TimelessAPI.getAllCommonGunIndex())ids.add(e.getKey().toString());
            for(String raw:ids){
                var id=new net.minecraft.resources.ResourceLocation(raw);
                var item=com.tacz.guns.api.item.builder.GunItemBuilder.create().setId(id).setAmmoCount(1).build();
                if(item.isEmpty()){bad++;Smoke.LOG.error("BENCH EMPTY GUN {}",raw);continue;}
                var event=new com.tacz.guns.api.event.common.GunFireEvent(mc.player,item,net.minecraftforge.fml.LogicalSide.CLIENT);
                com.flpv.client.view.FpRecoil.shot(event);
                var scale=ru.front.field.client.GunFeel.current();
                double p=com.flpv.client.view.FpView.recoil(),y=com.flpv.client.view.FpView.recoilYaw();
                if(!Double.isFinite(p+y)||p<=0||y<=0||scale.decay()==26){
                    bad++;Smoke.LOG.error("BENCH BAD GUN {} {} {} {}",raw,scale,p,y);
                }else ok++;
            }
            Smoke.LOG.info("BENCH LIVE GUN events={} bad={}",ok,bad);
        }catch(Throwable failure){Smoke.LOG.error("BENCH LIVE GUN FAILED",failure);}
    }
    static void run(){
        try{
            Map<Recoil.Style,Integer> counts=new EnumMap<>(Recoil.Style.class);
            var guns=new TreeMap<String,String>();
            for(var entry:TimelessAPI.getAllCommonGunIndex()){
                String id=entry.getKey().toString();
                var idx=entry.getValue();
                var data=idx.getGunData();var recoil=data.getRecoil();
                String ammo=data.getAmmoId()==null?"":data.getAmmoId().toString();
                var style=Recoil.profile(idx.getType(),ammo,data.getBolt()==com.tacz.guns.resource.pojo.data.gun.Bolt.MANUAL_ACTION);
                counts.merge(style,1,Integer::sum);
                var model=new Recoil();int rpm=Math.max(1,data.getRoundsPerMinute());
                float one=0,four=0,ten=0,hor=0,brace=0;
                for(int n=0;n<10;n++){
                    var shot=model.shot(n*60.0/rpm,id,style,false,false,false,0,0,1.0);
                    if(n==0){one=shot.pitch();hor=shot.yaw();}
                    if(n==3)four=shot.pitch();
                    if(n==9)ten=shot.pitch();
                }
                brace=model.shot(700,id,style,false,true,true,0,0,1.0).pitch();
                guns.put(id,String.format(Locale.ROOT,"%s;%s;%s;%s;%d;%.3f;%.3f;%.3f;%.3f;%.3f;%.3f;%.3f",
                      id,idx.getType(),ammo,style,rpm,recoil==null?0:peak(recoil.getPitch()),recoil==null?0:peak(recoil.getYaw()),one,hor,four,ten,brace));
            }
            Path file=Path.of("weapons.csv");
            if(!Files.exists(file)){
                var lines=new ArrayList<String>();lines.add("id;type;ammo;profile;rpm;rawPitch;rawYaw;shot1;side1;shot4;shot10;rested");lines.addAll(guns.values());
                Files.write(file,lines);
            }
            Smoke.LOG.info("BENCH GUN indexes {} profiles {}",guns.size(),counts);
        }catch(Exception e){Smoke.LOG.error("BENCH GUN FAILED",e);}
    }
}
