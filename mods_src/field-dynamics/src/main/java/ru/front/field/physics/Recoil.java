package ru.front.field.physics;

import java.util.Locale;

public final class Recoil {
    public enum Style {
        PISTOL(.85,.76,.56,29), HEAVY_PISTOL(1.13,1.08,.88,21), SMG(.66,.65,.36,31),
        ASSAULT(.84,.80,.52,25), BATTLE(1.01,1.06,.7,21), SUPPORT(.89,1.01,.60,23),
        SHOTGUN(1.05,.90,.93,19), MARKSMAN(1.04,.98,.79,20), BOLT(1.11,1.02,1.02,17),
        HEAVY(1.23,1.08,1.24,15), LAUNCHER(.96,.85,.85,19), UTILITY(.32,.33,.2,32);
        final double pitch,yaw,kick,decay;
        Style(double p,double y,double k,double f){pitch=p;yaw=y;kick=k;decay=f;}
    }
    public record Scale(float pitch,float yaw,float kick,double decay,float roll) {}
    private String previous="";
    private double last=-10,stress;
    public static Style profile(String type,String ammo){return profile(type,ammo,true);}
    public static Style profile(String type,String ammo,boolean manual){
        String a=ammo==null?"":ammo.toLowerCase(Locale.ROOT);
        if(type==null)type="";
        if(a.contains(":"))a=a.substring(a.indexOf(':')+1);
        if(a.equals("water")||a.equals("laser")||a.equals("bannana")||a.equals("can_blanks")||a.equals("nails")||a.equals("elektrikal"))return Style.UTILITY;
        if(a.equals("50bmg")||a.equals("416barrett")||a.equals(".408ct")||a.equals("ht127x108mm"))return Style.HEAVY;
        return switch(type.toLowerCase(Locale.ROOT)){
            case "pistol" -> a.contains("mag")||a.equals("50ae")||a.equals("500")||a.equals("12g")||a.equals("boomstickshot")||a.equals("30_06")?Style.HEAVY_PISTOL:Style.PISTOL;
            case "smg" -> Style.SMG;
            case "mg","lmg" -> Style.SUPPORT;
            case "shotgun" -> Style.SHOTGUN;
            case "dmr" -> Style.MARKSMAN;
            case "sniper" -> manual?Style.BOLT:Style.MARKSMAN;
            case "rpg","launcher" -> Style.LAUNCHER;
            default -> a.startsWith("762")||a.equals("308")||a.equals("30_06")||a.equals("50beowulf")||a.equals("12.7x55")||a.equals("45_70")||a.equals("6.8tvcm")?Style.BATTLE:Style.ASSAULT;
        };
    }
    public Scale shot(double seconds,String id,Style s,boolean crouch,boolean prone,boolean brace,double walk,int arms,double gain){
        double dt=seconds-last;
        stress=dt<0||dt>1.1||!previous.equals(id)?0:(stress+1)*Math.exp(-dt/.42);
        previous=id;last=seconds;
        double climb=1-Math.exp(-stress*.42);
        // Лежачую стойку и оптику дополнительно учитывает сам TaCZ в своих сплайнах.
        double stance=prone?(s==Style.SUPPORT?.7:.90):crouch?.83:1;
        double support=brace?(s==Style.SUPPORT?.62:.78):1;
        double motion=1+.22*ImpactModel.clamp(walk,0,1)+.32*ImpactModel.clamp(arms*.01,0,1);
        double total=stance*support*motion*gain;
        double sign=Math.sin((id.hashCode()&255)*.076+stress*1.72+seconds*2.15);
        return new Scale((float)(s.pitch*total*(1+.36*climb)),(float)(s.yaw*total*(1+.48*climb)),
            (float)(s.kick*total*(1+.14*climb)),s.decay,(float)sign);
    }
}
