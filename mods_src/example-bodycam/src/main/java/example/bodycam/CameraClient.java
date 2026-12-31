package example.bodycam;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.pipeline.TextureTarget;
import java.nio.*;
import java.nio.file.*;
import net.minecraft.client.*;
import net.minecraft.network.chat.Component;
import net.minecraft.Util;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.system.MemoryUtil;

@Mod.EventBusSubscriber(modid="bodycam",value=Dist.CLIENT)
public final class CameraClient {
    static final Minecraft MC=Minecraft.getInstance();
    static final KeyMapping TOGGLE=new KeyMapping("key.bodycam.toggle",InputConstants.Type.KEYSYM,299,"key.categories.bodycam");
    static final KeyMapping STOP=new KeyMapping("key.bodycam.stop",InputConstants.Type.KEYSYM,300,"key.categories.bodycam");
    static final KeyMapping FOLDER=new KeyMapping("key.bodycam.folder",InputConstants.UNKNOWN.getValue(),"key.categories.bodycam");
    static Recorder recorder;
    static CameraType previous;
    static boolean cameraPass;
    static TextureTarget target,worldTarget;
    static ByteBuffer pixels;
    static Path folder(){return MC.gameDirectory.toPath().resolve("bodycam");}
    static void message(String text){if(MC.player!=null)MC.player.displayClientMessage(Component.literal(text),false);}
    static void start(){
        if(!BodyCam.equipped(MC.player)){message("Надень камеру G-0 на грудь");return;}
        try{
            recorder=new Recorder(folder(),MC.player.getGameProfile().getName());
            previous=MC.options.getCameraType();hasDisplay=false;
            message("● G-0 — запись включена");
        }catch(Exception e){message("G-0 — "+e.getMessage());}
    }
    static void stop(){
        if(recorder!=null)recorder.stop();
        previous=null;
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        if(recorder!=null){
            if(MC.player==null || !BodyCam.equipped(MC.player))stop();
            if(recorder.done){
                if(recorder.error!=null)message("Ошибка записи G-0 — "+recorder.error.getMessage());
                else message("G-0 — сохранено "+recorder.saved.getFileName());
                recorder=null;
            }
        }
        while(TOGGLE.consumeClick())if(MC.player!=null && MC.screen==null){if(recorder==null)start();else stop();}
        while(STOP.consumeClick())stop();
        while(FOLDER.consumeClick())try{Files.createDirectories(folder());Util.getPlatform().openFile(folder().toFile());}catch(Exception ex){message(ex.getMessage());}
    }
    @SubscribeEvent public static void view(ViewportEvent.ComputeCameraAngles e){
        if(!cameraPass || MC.player==null)return;
        var pos=e.getCamera().getPosition();
        float body=net.minecraft.util.Mth.rotLerp((float)e.getPartialTick(),MC.player.yBodyRotO,MC.player.yBodyRot);
        double angle=Math.toRadians(body);
        e.setYaw(body);e.setPitch(5);e.setRoll(0);
        e.getCamera().setPosition(pos.add(-Math.sin(angle)*.14,-MC.player.getEyeHeight()*.25,Math.cos(angle)*.14));
    }
    static byte[] pending;
    static CameraType shown;
    static boolean hasDisplay;
    @SubscribeEvent public static void render(TickEvent.RenderTickEvent event){
        Recorder r=recorder;
        if(event.phase==TickEvent.Phase.START){
            if(r==null || previous==null || MC.level==null || MC.screen!=null)return;
            if(hasDisplay && worldTarget!=null && worldTarget.width==MC.getMainRenderTarget().width && worldTarget.height==MC.getMainRenderTarget().height && (pending=r.acquire())!=null){
                shown=MC.options.getCameraType();
                cameraPass=true;MC.options.setCameraType(CameraType.FIRST_PERSON);
            }
            return;
        }
        if(MC.level==null)return;
        var source=MC.getMainRenderTarget();
        int read=GL33C.glGetInteger(GL33C.GL_READ_FRAMEBUFFER_BINDING);
        int draw=GL33C.glGetInteger(GL33C.GL_DRAW_FRAMEBUFFER_BINDING);
        int pack=GL33C.glGetInteger(GL33C.GL_PIXEL_PACK_BUFFER_BINDING);
        int row=GL33C.glGetInteger(GL33C.GL_PACK_ROW_LENGTH);
        try{
            if(cameraPass && pending!=null && r!=null){
                if(target==null){
                    target=new TextureTarget(Recorder.WIDTH,Recorder.HEIGHT,false,Minecraft.ON_OSX);
                    pixels=MemoryUtil.memAlloc(Recorder.WIDTH*Recorder.HEIGHT*4);
                }
                GL33C.glBindFramebuffer(GL33C.GL_READ_FRAMEBUFFER,source.frameBufferId);
                GL33C.glBindFramebuffer(GL33C.GL_DRAW_FRAMEBUFFER,target.frameBufferId);
                GL33C.glBlitFramebuffer(0,0,source.width,source.height,0,0,Recorder.WIDTH,Recorder.HEIGHT,GL33C.GL_COLOR_BUFFER_BIT,GL33C.GL_LINEAR);
                GL33C.glBindFramebuffer(GL33C.GL_READ_FRAMEBUFFER,target.frameBufferId);
                GL33C.glBindBuffer(GL33C.GL_PIXEL_PACK_BUFFER,0);GL33C.glPixelStorei(GL33C.GL_PACK_ROW_LENGTH,0);
                pixels.clear();GL33C.glReadPixels(0,0,Recorder.WIDTH,Recorder.HEIGHT,GL33C.GL_RGBA,GL33C.GL_UNSIGNED_BYTE,pixels);
                int stride=Recorder.WIDTH*4;
                for(int y=0;y<Recorder.HEIGHT;y++)pixels.get((Recorder.HEIGHT-1-y)*stride,pending,y*stride,stride);
                r.submit(pending);
                GL33C.glBindFramebuffer(GL33C.GL_READ_FRAMEBUFFER,worldTarget.frameBufferId);
                GL33C.glBindFramebuffer(GL33C.GL_DRAW_FRAMEBUFFER,source.frameBufferId);
                GL33C.glBlitFramebuffer(0,0,source.width,source.height,0,0,source.width,source.height,GL33C.GL_COLOR_BUFFER_BIT,GL33C.GL_NEAREST);
                source.blitToScreen(MC.getWindow().getWidth(),MC.getWindow().getHeight());
            }else if(r!=null && previous!=null){
                if(worldTarget==null || worldTarget.width!=source.width || worldTarget.height!=source.height){
                    if(worldTarget!=null)worldTarget.destroyBuffers();
                    worldTarget=new TextureTarget(source.width,source.height,false,Minecraft.ON_OSX);
                }
                GL33C.glBindFramebuffer(GL33C.GL_READ_FRAMEBUFFER,source.frameBufferId);
                GL33C.glBindFramebuffer(GL33C.GL_DRAW_FRAMEBUFFER,worldTarget.frameBufferId);
                hasDisplay=true;
                GL33C.glBlitFramebuffer(0,0,source.width,source.height,0,0,source.width,source.height,GL33C.GL_COLOR_BUFFER_BIT,GL33C.GL_NEAREST);
            }
        }catch(Exception ex){if(r!=null)r.error=ex;stop();}
        finally{
            if(shown!=null){MC.options.setCameraType(shown);shown=null;}
            cameraPass=false;pending=null;
            GL33C.glPixelStorei(GL33C.GL_PACK_ROW_LENGTH,row);
            GL33C.glBindBuffer(GL33C.GL_PIXEL_PACK_BUFFER,pack);
            GL33C.glBindFramebuffer(GL33C.GL_READ_FRAMEBUFFER,read);GL33C.glBindFramebuffer(GL33C.GL_DRAW_FRAMEBUFFER,draw);
        }
    }
    @SubscribeEvent public static void hud(RenderGuiEvent.Post event){
        if(recorder!=null && previous!=null)
            event.getGuiGraphics().drawString(MC.font,"● G-0  REC  "+String.format("%02d:%02d",recorder.elapsed()/60000,recorder.elapsed()/1000%60),14,14,0xffff6548,true);
    }
    @Mod.EventBusSubscriber(modid="bodycam",bus=Bus.MOD,value=Dist.CLIENT)
    public static final class Keys{
        @SubscribeEvent public static void keys(RegisterKeyMappingsEvent e){e.register(TOGGLE);e.register(STOP);e.register(FOLDER);}
    }
}
