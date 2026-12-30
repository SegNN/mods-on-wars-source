package ru.front.field;

import java.util.*;
import minecrafttransportsimulator.jsondefs.AJSONPartProvider;
import minecrafttransportsimulator.packloading.PackParser;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

/** Совместимость с Q.M.P 0.0.4.9 и MTS 24. Только при отсутствии объекта в конкретной модели. */
final class PackCompat {
    private PackCompat(){}
    static void setup(FMLCommonSetupEvent event){event.enqueueWork(PackCompat::reconcile);}
    private static void reconcile(){
        Set<AJSONPartProvider> checked=Collections.newSetFromMap(new IdentityHashMap<>());
        for(var item:PackParser.getAllPackItems()){
            if(!(item.definition instanceof AJSONPartProvider d)||d.packID==null||!d.packID.startsWith("qmp_")
                    ||!checked.add(d)||d.systemName==null)continue;
            Set<String> names=new HashSet<>();
            if(d.rendering!=null&&d.rendering.animatedObjects!=null){
                for(var object:d.rendering.animatedObjects){
                    if(object.animations!=null||object.applyAfter!=null)names.add(object.objectName);
                }
                for(var o:d.rendering.animatedObjects)
                    o.applyAfter=resolve(d,o.applyAfter,names);
            }
            if(d.parts!=null)for(var slot:d.parts)slot.applyAfter=resolve(d,slot.applyAfter,names);
        }
    }
    private static String resolve(AJSONPartProvider d,String key,Set<String> names){
        if(key==null||names.contains(key))return key;
        String link=switch(d.systemName+"/"+key){
            case "m60a1_turr/gun" -> "maskcannon";
            case "cv9035/wheel1l" -> "w1";
            case "bmd1_p_turret/barrel_cobra","bmd1_turret1/barrel_cobra" -> "puska_bmd1";
            case "sprutb_base/wheel_stand" -> "";
            default -> key;
        };
        if(key.equals(link))return key;
        String actual=names.contains(link)?link:null;
        FieldDynamics.LOG.info("QMP {}:{} animation {} -> {}",d.packID,d.systemName,key,actual==null?"local":actual);
        return actual;
    }
}
