package example.skins;
import com.flpv.client.FLPVClientData;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

public class Textures {
    public record Skin(ResourceLocation location,String model){}
    private static final ExecutorService pool=Executors.newFixedThreadPool(3,r->{
        Thread t=new Thread(r,"Example skins");t.setDaemon(true);return t;
    });
    private static final Map<String,Textures> cache=new LinkedHashMap<>(128,.75f,true);
    private long next;
    private Skin skin;
    private String tag;
    private int missingResponses;
    public interface Selection { String exampleSelectedGender(); }
    private static final Map<String,Skin> uniforms=new HashMap<>();
    private static final Map<UUID,Boolean> passports=new LinkedHashMap<>();
    private static java.lang.ref.WeakReference<Object> connection=new java.lang.ref.WeakReference<>(null);

    public static boolean onServer(){
        var mc=Minecraft.m_91087_();
        if(mc.m_91403_()==null) return false;
        var server=mc.m_91089_();
        if(server==null || !"31.77.120.180:25567".equals(server.f_105363_)) return false;
        if(connection.get()!=mc.m_91403_()){
            passports.clear();
            connection=new java.lang.ref.WeakReference<>(mc.m_91403_());
        }
        return true;
    }
    public static void remember(UUID id,String gender){
        if(id==null || !onServer() || !("ЖЕНСКИЙ".equals(gender)||"МУЖСКОЙ".equals(gender)))return;
        passports.put(id,"ЖЕНСКИЙ".equals(gender));
        if(passports.size()>256)passports.remove(passports.keySet().iterator().next());
    }
    public static Skin outfit(AbstractClientPlayer player,boolean female){
        String name=Outfits.select(FLPVClientData.getUniform(player.m_20148_()),female);
        return uniforms.computeIfAbsent(name,n->new Skin(ResourceLocation.fromNamespaceAndPath("flpv","textures/entity/"+n+".png"),
            FLPVClientData.slimUniform(n)?"slim":"default"));
    }
    public static Skin get(AbstractClientPlayer player){
        if(!onServer())return null;
        Skin profile=custom(player);
        if(profile!=null)return profile;
        var mc=Minecraft.m_91087_();
        if(player==mc.f_91074_ && mc.f_91080_ instanceof Selection screen){
            String gender=screen.exampleSelectedGender();
            if("ЖЕНСКИЙ".equals(gender)||"МУЖСКОЙ".equals(gender))return outfit(player,"ЖЕНСКИЙ".equals(gender));
        }
        // Keep the mod's synchronized uniforms, hair and head layers outside the preview.
        var id=player.m_20148_();
        Boolean female=passports.get(id);
        if(female==null)return null;
        String uniform=FLPVClientData.getUniform(id);
        return uniform==null || uniform.isEmpty()?outfit(player,female):null;
    }
    public static Skin custom(AbstractClientPlayer player){
        Minecraft mc=Minecraft.m_91087_();

        String name=player.m_36316_().getName();
        if(name==null)return null;
        var entry=cache.get(name);
        if(entry==null){
            if(!name.matches("[a-zA-Z0-9_]{3,20}"))return null;
            if(cache.size()>=128){
                var old=cache.remove(cache.keySet().iterator().next());
                if(old.skin!=null)mc.m_91097_().m_118513_(old.skin.location());
            }
            entry=new Textures();cache.put(name,entry);
        }
        if(System.currentTimeMillis()>=entry.next){
            entry.next=Long.MAX_VALUE;
            var target=entry;
            pool.execute(()->target.load(mc,name));
        }
        return entry.skin;
    }
    private void load(Minecraft mc,String name){
        try {
            var c=(HttpURLConnection)new URL("https://31-77-120-180.sslip.io/api/skins/"+name).openConnection();
            c.setConnectTimeout(7000);c.setReadTimeout(7000);c.setInstanceFollowRedirects(false);
            if(tag!=null)c.setRequestProperty("If-None-Match",tag);
            try{
                int code=c.getResponseCode();
                if(code==404){
                    mc.execute(()->{
                        if(cache.get(name)!=this)return;
                        if(++missingResponses<3)return;
                        if(skin!=null)mc.m_91097_().m_118513_(skin.location());
                        skin=null;tag=null;
                    });
                    return;
                }
                if(code==304){
                    mc.execute(()->missingResponses=0);
                    return;
                }
                if(code!=200)throw new java.io.IOException("Skin HTTP "+code);
                mc.execute(()->missingResponses=0);
                byte[] raw;
                try(var in=c.getInputStream()){raw=in.readNBytes(16385);}
                if(raw.length!=16384)return;
                String model="slim".equals(c.getHeaderField("X-Skin-Model"))?"slim":"default";
                String etag=c.getHeaderField("ETag");
                mc.execute(()->{
                    if(cache.get(name)!=this)return;
                    NativeImage img=new NativeImage(64,64,false);
                    var colors=java.nio.ByteBuffer.wrap(raw).order(java.nio.ByteOrder.LITTLE_ENDIAN);
                    for(int i=0;i<4096;i++)img.m_84988_(i%64,i/64,colors.getInt());
                    var id=ResourceLocation.fromNamespaceAndPath("exampleskins","players/"+name.toLowerCase(Locale.ROOT));
                    mc.m_91097_().m_118495_(id,new DynamicTexture(img));
                    skin=new Skin(id,model);tag=etag;
                });
            }finally{c.disconnect();}
        }catch(java.io.IOException ex){
            System.getLogger("ExampleSkins").log(System.Logger.Level.WARNING,"Skin download failed for "+name+": "+ex.toString());
        }finally{mc.execute(()->next=System.currentTimeMillis()+10000);}
    }
}
