package minecrafttransportsimulator.rendering;

import minecrafttransportsimulator.entities.components.AEntityD_Definable;
import minecrafttransportsimulator.entities.instances.PartGroundDevice;
import java.nio.FloatBuffer;
import java.util.Map;
import java.util.WeakHashMap;

/** Keep pack animation pivots, slot IDs and track spacing. Share the derived
 * vertex buffer across instances. Unrecognised parts retain their own models. */
final class RoadGear {
    private static final Map<RenderableVertices,RenderableVertices> cache=new WeakHashMap<>();
    static final String SKIN="mts:textures/road/gear.png";
    private static RenderableVertices mesh(String name) {
        for (var p:AModelParser.parseModel("/assets/mts/objmodels/road/gear.obj",true))
            if(p.name.equals(name))return p;
        throw new IllegalStateException(name);
    }
    static RenderableVertices fit(AEntityD_Definable<?> entity,RenderableVertices original,boolean roller,boolean road){
        if(!entity.definition.packID.startsWith("qmp_") || original.isTranslucent || original.isLines)return original;
        String id=entity.definition.systemName;
        if(!roller && (!(entity instanceof PartGroundDevice g) || !g.definition.ground.isTread || g.isSpare))return original;
        var hit=cache.get(original);
        if(hit!=null)return hit;
        var buf=original.vertices;
        double x0=1e6,x1=-1e6,y0=1e6,y1=-1e6,z0=1e6,z1=-1e6;
        for(int i=0;i<buf.limit();i+=8){
            float x=buf.get(i+5),y=buf.get(i+6),z=buf.get(i+7);
            x0=Math.min(x,x0);x1=Math.max(x,x1);
            y0=Math.min(y,y0);y1=Math.max(y,y1);z0=Math.min(z,z0);z1=Math.max(z,z1);
        }
        double x=0,y=0,z=0,w=1,h=1,l=1;
        String name;
        if (roller){
            h=l=(z1-z0)*.5;
            if(h<.078 || h>.85 || x1-x0>1.8 || x1-x0<.04 || Math.abs(y1-y0-2*h)>.20)return original;
            x=(x0+x1)*.5;y=(y0+y1)*.5;z=(z0+z1)*.5;w=(x1-x0)*.5;
            name=road?(id.startsWith("t7")||id.startsWith("t6")?"wheel8":id.startsWith("bm")?"wheel6":"wheel10"):"gear";
        }else{
            name=switch(id){
                case "t72track" -> "shoe1";
                case "bmd_tracklink","bmd4_tracklink","cvtracklink" -> "shoe2";
                case "trackpatton","bredly_tracklink" -> "shoe3";
                case "m1a2_tracks","trackleoprad" -> "shoe0";
                default -> null;
            };
            if(name==null)return original;
            var g=(PartGroundDevice)entity;
            l=g.definition.ground.spacing;w=Math.max(x1-x0,g.definition.ground.width*.89);h=1;
        }
        FloatBuffer source=mesh(name).vertices;
        FloatBuffer dest=FloatBuffer.allocate(source.limit());
        for(int j=0;j<source.limit();j+=8){
            double nx=source.get(j)/w,ny=source.get(j+1)/h,nz=source.get(j+2)/l;
            double r=Math.sqrt(nx*nx+ny*ny+nz*nz);
            dest.put((float)(nx/r)).put((float)(ny/r)).put((float)(nz/r));
            dest.put(source.get(j+3)).put(source.get(j+4));
            dest.put((float)(x+w*source.get(j+5))).put((float)(y+h*source.get(j+6))).put((float)(z+l*source.get(j+7)));
        }
        dest.flip();
        var result=new RenderableVertices(original.name,dest,true);
        cache.put(original,result);
        return result;
    }
}
