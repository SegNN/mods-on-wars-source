package ru.front.field.voxel;

/**
 * Локальные координаты в долях блока. Маски и объёмы адаптированы из player-voxel-damage.
 * Точка TaCZ уже компенсирована для сетевого движения игрока. Повторный поиск сущности не нужен.
 */
public final class BodyTrace {
    public record Hit(int part, boolean bone, int entrance) {}
    private BodyTrace() {}
    public static Hit resolve(double x,double y,double z,double dx,double dy,double dz,int fallback,boolean headOnly) {
        double len=Math.sqrt(dx*dx+dy*dy+dz*dz);
        if(!Double.isFinite(x+y+z+len) || len<1e-6)return new Hit(headOnly?0:fallback,false,-1);
        dx/=len;dy/=len;dz/=len;
        VoxelBodyPart[] parts=VoxelBodyPart.values();
        double nearest=Double.POSITIVE_INFINITY;
        VoxelBodyPart first=null;
        double exit=0;
        for(VoxelBodyPart p:parts){
            if(headOnly && p.ordinal()!=0)continue;
            double near=-.16,far=2.2;
            for(int axis=0;axis<3;axis++){
                double o=axis==0?x:axis==1?y:z, d=axis==0?dx:axis==1?dy:dz;
                double lo=axis==0?p.hitMinX():axis==1?p.hitMinY():p.hitMinZ();
                double hi=axis==0?p.hitMaxX():axis==1?p.hitMaxY():p.hitMaxZ();
                if(Math.abs(d)<1e-8){if(o<lo||o>hi){far=-1;break;}}
                else{
                    double a=(lo-o)/d,b=(hi-o)/d;
                    near=Math.max(near,Math.min(a,b));far=Math.min(far,Math.max(a,b));
                }
            }
            if(far>=near && near<nearest){nearest=near;first=p;exit=far;}
        }
        if(first==null)return new Hit(headOnly?0:fallback,false,-1);
        boolean bone=false;int entrance=-1;
        // Шаг меньше четверти ячейки. Промах по кости оставляет только травму мягких тканей.
        for(double t=nearest+1e-6;t<=exit+1e-6;t+=.014){
            int i=first.index((int)first.clampVoxelX(x+dx*t),(int)first.clampVoxelY(y+dy*t),(int)first.clampVoxelZ(z+dz*t));
            if(entrance<0)entrance=i;
            if(first.hasSkeletonVoxel(i)){bone=true;break;}
        }
        return new Hit(first.ordinal(),bone,entrance);
    }
}
