package ru.front.field.physics;

import java.util.Arrays;

/** Индексы сохраняют порядок частей тела player-voxel-damage. Все интервалы в игровых тиках. */
public final class Trauma {
    public static final int HEAD=0, TORSO=1, RIGHT_ARM=2, LEFT_ARM=3, RIGHT_LEG=4, LEFT_LEG=5;
    public static final int PARTS=6, PAIN_TIME=1200;
    public enum Cause { ROUND, FALL, RAM, BLAST, COLLISION }
    public enum Care {
        BANDAGE(60,40), SPLINT(160,80), PAINKILLER(32,28);
        private final int self,other;
        Care(int self,int other){this.self=self;this.other=other;}
        public int ticks(boolean alone){return alone?self:other;}
    }
    public final int[] injury = new int[PARTS];       // 0..100
    public final int[] bleed = new int[PARTS];        // сотые доли единицы здоровья в секунду
    public int broken, splinted, pain, concussion, bloodDebt;
    public static int bound(int x,int max){return Math.max(0,Math.min(x,max));}
    public void sanitize() {
        broken &= 63;
        splinted &= broken;
        pain=bound(pain,PAIN_TIME);
        concussion=bound(concussion,420);
        bloodDebt=bound(bloodDebt,99);
        for(int i=0;i<PARTS;i++){injury[i]=bound(injury[i],100);bleed[i]=bound(bleed[i],130);}
    }
    public boolean active() {
        if (pain>0 || concussion>0 || broken!=0) return true;
        for(int i=0;i<PARTS;i++) if(injury[i]>0||bleed[i]>0) return true;
        return false;
    }
    public void hit(int part, double strength, Cause cause, boolean bone) {
        if(part<0 || part>=PARTS || !Double.isFinite(strength) || strength<.5)return;
        double points=Math.min(35,strength);
        boolean open=cause==Cause.ROUND || cause==Cause.BLAST;
        int n=(int)Math.round(points*(open ? 7.0:6.1)*(bone ? 1.25:1.0));
        int score=injury[part]=bound(injury[part]+n,100);
        if(open || (points>=9 && cause!=Cause.FALL))
            bleed[part]=bound(bleed[part]+(int)Math.round(points*(open ? (part<=TORSO?5:3.7) : 1.9)),130);
        if(part==HEAD && score>18)concussion=Math.max(concussion,bound(35+n*3,420));
        if(part>=RIGHT_ARM && score>=(bone?40:65)){
            broken |= 1<<part;
            if(n>=24)splinted &= ~(1<<part);
        }
    }
    public void fall(double actualDamage) {
        if(actualDamage<1)return;
        hit(LEFT_LEG,actualDamage*.82,Cause.FALL,true);
        hit(RIGHT_LEG,actualDamage*.69,Cause.FALL,true);
        if(actualDamage>11)hit(TORSO,actualDamage*.38,Cause.FALL,false);
    }
    public void ram(double applied, double mass, double speed, boolean left, boolean prone) {
        if (!Double.isFinite(applied+mass+speed) || applied<=0 || mass<=0 || speed<.5)return;
        double heavy=ImpactModel.clamp(Math.pow(mass/2500,.27),.55,2.05);
        double severity=Math.min(applied*1.35,applied*.52+speed*heavy*.62);
        int leg=left?LEFT_LEG:RIGHT_LEG;
        hit(leg,severity*(prone?.56:1),Cause.RAM,true);
        hit(TORSO,severity*(prone?1:.56),Cause.RAM,false);
        if (prone||speed*heavy>=6.5||applied>=11)hit(HEAD,severity*(prone?.95:.63),Cause.RAM,true);
        if (speed*heavy>11 || mass>=10000)hit(leg==RIGHT_LEG?LEFT_LEG:RIGHT_LEG,severity*.71,Cause.RAM,true);
    }
    public int totalBleeding(){int n=0;for(int a:bleed)n+=a;return n;}
    public boolean mustCrawl(){
        int legs=(broken&~splinted)&48;
        return legs==48 || ((legs&16)!=0&&injury[RIGHT_LEG]>=72) || ((legs&32)!=0&&injury[LEFT_LEG]>=72);
    }
    public boolean limp(){return !mustCrawl() && pain==0 && ((broken&48)!=0 || Math.max(injury[4],injury[5])>=23);}
    public int armStress(){return Math.max(injury[2],injury[3]);}
    public double movement(){
        if(mustCrawl())return Math.max(.19,.36-armStress()*.0015);
        if(limp())return (broken&~splinted&48)!=0 ? .43:.66;
        return 1;
    }
    public int mostUrgent(Care type){
        if(type==Care.PAINKILLER)return pain<=100 && ((broken&48)!=0||Math.max(injury[4],injury[5])>=23||mustCrawl()||armStress()>15||concussion>0)?TORSO:-1;
        int selected=-1,highest=0;
        for(int i=0;i<PARTS;i++){
            int score=type==Care.BANDAGE ? bleed[i] :
                ((broken&~splinted&(1<<i))!=0 ? injury[i]+(i>=4 ? 110:1):0);
            if(score>highest){selected=i;highest=score;}
        }
        return selected;
    }
    public boolean treat(Care type){
        int p=mostUrgent(type);
        if(p<0)return false;
        switch(type){
            case SPLINT -> splinted |= 1<<p;
            case BANDAGE -> {bleed[p]=0;if(totalBleeding()==0)bloodDebt=0;}
            case PAINKILLER -> pain=PAIN_TIME;
        }
        return true;
    }
    public void stabilize(){
        Arrays.fill(bleed,0);bloodDebt=0;splinted=broken;concussion=Math.min(50,concussion);
    }
    public boolean timers(int ticks){
        if(ticks<=0)return false;
        int oldPain=pain,oldHead=concussion;
        pain=Math.max(0,pain-ticks);concussion=Math.max(0,concussion-ticks);
        return (pain!=oldPain&&pain%20==0)||(concussion!=oldHead&&concussion==0);
    }
    public int second(boolean moving,boolean protectedState,long seconds){
        timers(20);
        return wounds(moving,protectedState,seconds);
    }
    /** Раз в секунду. Возвращает только новый урон от кровопотери, исходный удар не повторяется. */
    public int wounds(boolean moving,boolean protectedState,long seconds){
        if(protectedState)return 0;
        bloodDebt+=bound((int)Math.round(totalBleeding()*(moving?1.18:1)),170);
        int lost=bloodDebt/100;bloodDebt%=100;
        for(int p=0;p<PARTS;p++){
            if(bleed[p]>0){
                if(bleed[p]<10 && seconds%4==0)bleed[p]--;
                continue;
            }
            boolean bone=(broken&(1<<p))!=0, fixed=(splinted&(1<<p))!=0;
            if(bone&&!fixed)continue;
            if(injury[p]>0 && seconds%(bone?3:2)==0)injury[p]--;
            if(fixed && injury[p]<=18){broken&=~(1<<p);splinted&=~(1<<p);}
        }
        return lost;
    }
}
