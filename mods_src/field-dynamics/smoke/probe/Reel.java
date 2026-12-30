package probe;

import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.TickEvent;
import ru.front.field.FieldDynamics;

/** Records only the test client's own rendered framebuffer. No system devices. */
@Mod.EventBusSubscriber(modid=FieldDynamics.ID,value=Dist.CLIENT)
public final class Reel {
    static final String ENCODER=System.getProperty("field.movie","");
    public static final boolean ON=!ENCODER.isBlank();
    static Process ff;
    static OutputStream out;
    static PrintWriter report;
    static ByteBuffer data;
    static boolean closed;
    static int frames;
    static long begin;
    static void start(int w,int h)throws IOException{
        data=ByteBuffer.allocate(w*h*4).order(ByteOrder.LITTLE_ENDIAN);
        var proc=new ProcessBuilder(ENCODER,"-hide_banner","-loglevel","error","-nostats","-n","-f","rawvideo","-pix_fmt","rgba",
            "-video_size",w+"x"+h,"-framerate","30","-i","pipe:0","-c:v","libx264","-threads","3","-preset","ultrafast",
            "-crf","13","-pix_fmt","yuv420p","-an","-movflags","+faststart","play.mp4");
        proc.redirectError(new File("record-errors.log"));
        ff=proc.start();out=ff.getOutputStream();
        report=new PrintWriter(Files.newBufferedWriter(Path.of("timing.csv")));
        report.println("frame;server;client;elapsedMs;duplicated");
        Smoke.LOG.info("BENCH REC recording {}x{}",w,h);
        begin=System.nanoTime();
    }
    public static void done(){
        if(closed||!ON)return;closed=true;
        try{
            if(out!=null)out.close();if(report!=null)report.close();
            if(ff!=null)Smoke.LOG.info("BENCH REC closed {} frames ok={}",frames,ff.waitFor(10,TimeUnit.SECONDS)&&ff.exitValue()==0);
        }catch(Exception e){Smoke.LOG.error("BENCH REC close failed",e);}
    }
    @SubscribeEvent public static void frame(TickEvent.RenderTickEvent e){
        if(!ON||closed||e.phase!=TickEvent.Phase.END||Smoke.server<20)return;
        var mc=Minecraft.getInstance();
        if(mc.level==null||mc.player==null||mc.screen!=null)return;
        int n=Smoke.server;
        if(ivf.forge.vehicle.TrackTowTrial.ON&&ivf.forge.vehicle.TrackTowTrial.finishedNow()
            ||ivf.forge.vehicle.WaveTrial.ON&&n>1126||LoadTrial.ON&&n>1250||n>1380){
            done();return;
        }
        try{
            if(data==null){
                mc.options.chatVisibility().set(ChatVisiblity.HIDDEN);
                var rt=mc.getMainRenderTarget();
                start(rt.width,rt.height);
            }
            long dt=System.nanoTime()-begin;
            int at=(int)(dt*30/1_000_000_000L);
            if(at<frames)return;
            int duplicate=Math.min(12,at-frames);
            if(at-frames>12)begin=System.nanoTime()-(frames+duplicate)*1_000_000_000L/30;
            if(frames>0)for(int k=0;k<duplicate;k++){out.write(data.array());frames++;}
            try(var snap=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
                if(snap.getWidth()*snap.getHeight()*4!=data.capacity()){done();return;}
                data.asIntBuffer().put(snap.getPixelsRGBA());
            }
            out.write(data.array());
            report.println(frames+";"+n+";"+Smoke.age+";"+dt/1000000+";"+duplicate);
            if(frames%20==0)report.flush();
            frames++;
        }catch(Throwable failure){Smoke.LOG.error("BENCH REC FAILED",failure);done();}
    }
}
