package ru.front.field.physics;

import java.util.*;

/** Решение для одного измерения на сервере. Сам guardChain и его счётчики не меняются. */
public final class TrackBudget {
    public record Candidate(int id,boolean human,boolean convoy,boolean full,double distance,boolean canUpgrade){
        double cost(){return Math.max(0,distance-(full?6.0:0));}
    }
    private int budget,overload,quiet,warm;
    public TrackBudget(int max){budget=Math.max(1,max);}
    public int current(){return budget;}
    public boolean observe(double mean,int max){return observe(mean,max,0);}
    public boolean observe(double mean,int max,int floorTicks){
        max=Math.max(1,max);
        int was=budget;
        budget=Math.min(budget,max);
        // До необратимого переключения всего мира (30 тиков на минимальной скорости)
        // на время убираем только оставшиеся физические цепи в этом измерении.
        if(floorTicks>=23){budget=0;overload=quiet=0;return was!=0;}
        if(budget==0){
            quiet=mean>0&&mean<24?quiet+1:Math.max(0,quiet-3);
            if(quiet>=65){budget=1;quiet=0;}
            return was!=budget;
        }
        // Пять последовательных усреднённых замеров. На единичный пик не реагируем.
        // Like guardChain, give a new world's first ten samples time to settle.
        if(mean>0 && warm<10){warm++;return was!=budget;}
        overload=mean>40?overload+1:0;
        // A single short GC pause should not restart the entire recovery window.
        quiet=mean>0&&mean<22?Math.min(140,quiet+1):Math.max(0,quiet-(mean>32?8:2));
        if(overload>=5&&budget>1){budget--;overload=quiet=0;}
        else if(quiet>=140&&budget<max){budget++;quiet=0;}
        return was!=budget;
    }
    public Set<Integer> select(Collection<Candidate> all){
        List<Candidate> ordered=new ArrayList<>(all.size());
        for(var c:all){
            if(!c.human&&(c.convoy||c.distance>(c.full?60:50)))continue;
            if(!c.full&&!c.canUpgrade&&!c.human)continue;
            ordered.add(c);
        }
        // Стабильный порядок. Посадка в танк выигрывает у близкого пустого танка.
        ordered.sort(Comparator.comparing((Candidate c)->!c.human)
            .thenComparing(c->c.human&&!c.full)
            .thenComparingDouble(Candidate::cost).thenComparingInt(Candidate::id));
        Set<Integer> chosen=new HashSet<>();
        for(var c:ordered){
            if(chosen.size()>=budget)break;
            if(!c.human&&all.size()>=4&&!chosen.isEmpty())break;
            chosen.add(c.id);
        }
        return chosen;
    }
}