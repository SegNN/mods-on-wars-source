package ru.front.field;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;

/** Коллизии конкретных блоков под бортами. Кэш живёт один тик и не загружает чанки. */
public final class TrackSurface {
    private static final AABB[] AIR={};
    private static final AABB[] FULL={new AABB(0,0,0,1,1,1)};
    private final Long2ObjectOpenHashMap<AABB[]> cells=new Long2ObjectOpenHashMap<>(82);
    private final BlockPos.MutableBlockPos index=new BlockPos.MutableBlockPos();
    private final Level level;
    private long tick=Long.MIN_VALUE;
    public TrackSurface(Level l){level=l;}
    private AABB[] shape(int x,int y,int z){
        long key=BlockPos.asLong(x,y,z);
        var cellsHere=cells.get(key);
        if(cellsHere!=null)return cellsHere;
        index.set(x,y,z);
        if(!level.hasChunkAt(index))return AIR;
        var state=level.getBlockState(index);
        var shape=state.isAir()?Shapes.empty():state.getCollisionShape(level,index);
        cellsHere=shape.isEmpty()?AIR:shape==Shapes.block()?FULL:shape.toAabbs().toArray(AABB[]::new);
        cells.put(key,cellsHere);
        return cellsHere;
    }
    /** Пять опор на прямоугольной подошве. Учитываем высоты углов отдельно,
     * чтобы наклон края вне опоры не подбрасывал всю машину. */
    public double support(double x,double y,double z,double wx,double wy,double wz,
                          double lx,double ly,double lz,double rise,double drop){
        double result=height(x,z,y+rise,y-drop);
        for(int i=-1;i<=1;i+=2){
            for(int j=-1;j<=1;j+=2){
                double dy=i*wy+j*ly;
                result=Math.max(result,height(x+i*wx+j*lx,z+i*wz+j*lz,y+dy+rise,y+dy-drop)-dy);
            }
        }
        return result;
    }
    // Клиппинг подошвы о прямоугольник коллизии в плоскости XZ. По линейности
    // минимальная высота внутри пересечения достигается в одной из его вершин.
    // Два рабочих контура переиспользуются между всеми звеньями одной ленты.
    private final double[] poly=new double[36],tmp=new double[36];
    private static void point(double[] v,int n,double x,double y,double z){
        int i=n*3;v[i]=x;v[i+1]=y;v[i+2]=z;
    }
    private static int clip(double[] src,int n,double[] dst,int axis,double plane,double side){
        if(n==0)return 0;
        int count=0,a=(n-1)*3;
        double da=side*(src[a+axis]-plane);
        for(int i=0;i<n;++i){
            int b=i*3;
            double db=side*(src[b+axis]-plane);
            if((da<0)!=(db<0)){
                double t=da/(da-db);
                point(dst,count++,src[a]+t*(src[b]-src[a]),src[a+1]+t*(src[b+1]-src[a+1]),src[a+2]+t*(src[b+2]-src[a+2]));
            }
            if(db>=0)point(dst,count++,src[b],src[b+1],src[b+2]);
            da=db;a=b;
        }
        return count;
    }
    /** Required vertical displacement of the entire, rotated bottom face, in world space.
     * Solves half slabs, steps and multipart shapes even if no vertex lies on a block. */
    public double sole(double x,double y,double z,double wx,double wy,double wz,
                       double lx,double ly,double lz,double rise,double drop){
        long now=level.getGameTime();
        if(tick!=now){cells.clear();tick=now;}
        double ex=Math.abs(wx)+Math.abs(lx),ey=Math.abs(wy)+Math.abs(ly),ez=Math.abs(wz)+Math.abs(lz);
        double lo=y-ey,high=y+ey,answer=Double.NEGATIVE_INFINITY;
        int x0=Mth.floor(x-ex),x1=Mth.floor(x+ex),z0=Mth.floor(z-ez),z1=Mth.floor(z+ez);
        int y0=Mth.floor(lo-drop-.001),y1=Mth.floor(high+rise+.001);
        for(int ix=x0;ix<=x1;ix++)for(int iz=z0;iz<=z1;iz++)for(int iy=y1;iy>=y0;iy--){
            for(AABB b:shape(ix,iy,iz)){
                double top=iy+b.maxY;
                if(top<lo-drop||top>high+rise||top-lo<=answer)continue;
                double left=ix+b.minX,right=ix+b.maxX,back=iz+b.minZ,front=iz+b.maxZ;
                if(x+ex<left||x-ex>right||z+ez<back||z-ez>front)continue;
                double bottom=lo;
                if(x-ex<left||x+ex>right||z-ez<back||z+ez>front){
                    point(poly,0,x-wx-lx,y-wy-ly,z-wz-lz);
                    point(poly,1,x+wx-lx,y+wy-ly,z+wz-lz);
                    point(poly,2,x+wx+lx,y+wy+ly,z+wz+lz);
                    point(poly,3,x-wx+lx,y-wy+ly,z-wz+lz);
                    int n=clip(poly,4,tmp,0,left,1);
                    n=clip(tmp,n,poly,0,right,-1);
                    n=clip(poly,n,tmp,2,back,1);
                    n=clip(tmp,n,poly,2,front,-1);
                    if(n==0)continue;
                    bottom=Double.POSITIVE_INFINITY;
                    for(int i=1;i<3*n;i+=3)bottom=Math.min(bottom,poly[i]);
                }
                double push=top-bottom;
                if(push<=rise+.0001)answer=Math.max(answer,push);
            }
        }
        return answer;
    }
    public double height(double x,double z,double maxY,double minY){
        long now=level.getGameTime();
        if(tick!=now){cells.clear();tick=now;}
        int ix=Mth.floor(x),iz=Mth.floor(z),last=Mth.floor(minY-.001);
        double dx=x-ix,dz=z-iz;
        for(int y=Mth.floor(maxY+.001);y>=last;y--){
            var volumes=shape(ix,y,iz);
            double best=Double.NEGATIVE_INFINITY;
            for(var b:volumes)if(dx>=b.minX&&dx<b.maxX&&dz>=b.minZ&&dz<b.maxZ&&y+b.maxY<=maxY+.0001)
                best=Math.max(best,y+b.maxY);
            if(best>=minY)return best;
        }
        return Double.NEGATIVE_INFINITY;
    }
}