package ru.front.field.physics;

/** Непрерывная опорная линия для траков MTS. Значения в блоках и градусах, один расчёт на тик. */
public final class TreadFlex {
    private TreadFlex(){}
    public static double influence(double high,double low,double y){
        double r=ImpactModel.clamp((y-low)/Math.max(.15,high-low),0,1);
        double h=ImpactModel.clamp((r-.055)/.44,0,1);
        return 1-h*h*(3-2*h);
    }
    public static double tilt(double first,double second,double span){
        if(!Double.isFinite(first+second+span)||Math.abs(span)<.035)return 0;
        return ImpactModel.clamp(-Math.toDegrees(Math.atan((second-first)/span)),-38,38);
    }
    /** Ограничение угла соседних звеньев. Впадины уже опорной длины перекрываются натянутой лентой. */
    public static void solve(double[] y,double[] z,double[] contact,double[] displacement,double[] weight,boolean snap){
        int n=y.length;
        if(n<3||z.length!=n||contact.length!=n||displacement.length!=n||weight.length!=n)return;
        for(int i=0;i<n;i++)
            contact[i]=weight[i]<=0||!Double.isFinite(contact[i])?0:ImpactModel.clamp(contact[i],-.205,1.11);
        for(int direction:new int[]{1,-1}){
            int i=direction>0?0:n-1;
            for(int j=0;j<2*n;j++){
                int k=(i+direction+n)%n;
                if(weight[k]>0&&weight[i]>0) {
                    double distance=Math.hypot(z[i]-z[k],y[i]-y[k]);
                    contact[k]=Math.max(contact[k],contact[i]-distance*.73);
                }
                i=k;
            }
        }
        for(int i=0;i<n;i++){
            int a=(i+n-1)%n,b=(i+1)%n;
            double target=weight[i]*(.14*contact[a]+.72*contact[i]+.14*contact[b]);
            if(contact[i]>0)target=Math.max(target,weight[i]*contact[i]);
            double old=displacement[i];
            displacement[i]=snap?target:old+(target-old)*(target>old?.85:.42);
            if(contact[i]>0)displacement[i]=Math.max(displacement[i],weight[i]*contact[i]);
            if(Math.abs(displacement[i])<.001)displacement[i]=0;
        }
    }
}
