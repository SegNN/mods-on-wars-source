package example.bodycam;

import java.awt.Color;
import java.awt.Font;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.*;
import org.jcodec.codecs.h264.H264Encoder;
import org.jcodec.common.*;
import org.jcodec.common.io.NIOUtils;
import org.jcodec.common.model.*;
import org.jcodec.containers.mp4.muxer.MP4Muxer;
import org.jcodec.scale.RgbToYuv420j;

/** The game thread only submits frames when the encoder has room. MP4 sample
 * durations preserve real time when the CPU cannot sustain 30 fps. */
final class Recorder {
    static final int WIDTH=1280, HEIGHT=720;
    static final DateTimeFormatter FILE=DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss-SSS");
    static final DateTimeFormatter CLOCK=DateTimeFormatter.ofPattern("yyyy/MM/dd  HH:mm:ss");
    private static final long RESERVE=256L*1024*1024;
    private static final long SEGMENT=5*60*1000;
    private final Path folder;
    private final String name;
    private final ZonedDateTime date=ZonedDateTime.now();
    private final ArrayBlockingQueue<byte[]> free=new ArrayBlockingQueue<>(4);
    private final ArrayBlockingQueue<Frame> ready=new ArrayBlockingQueue<>(4);
    record Frame(long ms,byte[] pixels){}
    final long start=System.nanoTime();
    private long next;
    private volatile long end=-1;
    volatile Throwable error;
    volatile Path saved;
    volatile int frames;
    volatile boolean done;
    private final Thread worker,shutdown;

    Recorder(Path folder,String name)throws IOException{
        this.folder=Files.createDirectories(folder);
        this.name=name;
        checkSpace();
        for(int i=0;i<4;i++)free.add(new byte[WIDTH*HEIGHT*4]);
        worker=new Thread(this::run,"G-0 local MP4 encoder");
        worker.setDaemon(true);
        worker.setPriority(Thread.MIN_PRIORITY);
        shutdown=new Thread(()->{stop();try{await();}catch(InterruptedException ex){Thread.currentThread().interrupt();}},"G-0 finish recording");
        Runtime.getRuntime().addShutdownHook(shutdown);
        worker.start();
    }

    private void checkSpace()throws IOException {
        if(Files.getFileStore(folder).getUsableSpace()<RESERVE)
            throw new IOException("Осталось менее 256 МБ на диске");
    }
    long elapsed(){return (System.nanoTime()-start)/1000000;}
    void stop(){if(end<0)end=elapsed();}
    void await()throws InterruptedException {worker.join(10000);}
    byte[] acquire(){
        long now=System.nanoTime();
        if(done || end>=0 || now<next)return null;
        byte[] frame=free.poll();
        if(frame!=null)next=now+1000000000L/12;
        return frame;
    }
    void submit(byte[] pixels){ready.add(new Frame(elapsed(),pixels));}
    private void run(){
        Segment part=null;
        try{
            Frame previous=null;
            while(true){
                Frame f=ready.poll(70,TimeUnit.MILLISECONDS);
                if(f==null && end<0)continue;
                if(previous!=null){
                    if(part==null)part=new Segment(previous.ms);
                    long until=f==null?end:f.ms;
                    part.encode(previous,Math.max(1,until-previous.ms));
                    free.add(previous.pixels);
                    if(until-part.base>=SEGMENT){
                        Segment completed=part;part=null;completed.finish();
                    }
                    if(++frames%60==0)checkSpace();
                }
                if(f==null)break;
                previous=f;
            }
            if(frames==0)throw new IOException("Нет записанных кадров");
        }catch(Throwable failure){error=failure;}
        finally{
            try{if(part!=null)part.finish();}catch(Throwable ex){if(error==null)error=ex;}
            done=true;
            try{Runtime.getRuntime().removeShutdownHook(shutdown);}catch(IllegalStateException ignored){}
        }
    }

    private final class Segment {
        final long base;
        final Path temp,file;
        final org.jcodec.common.io.SeekableByteChannel out;
        final MP4Muxer mux;
        final MuxerTrack video;
        final H264Encoder encoder=H264Encoder.createH264Encoder();
        final RgbToYuv420j convert=new RgbToYuv420j();
        final Picture rgb=Picture.create(WIDTH,HEIGHT,ColorSpace.RGB);
        final Picture yuv=Picture.create(WIDTH,HEIGHT,ColorSpace.YUV420J);
        final ByteBuffer coded=ByteBuffer.allocate(WIDTH*HEIGHT*4);
        final BufferedImage image=new BufferedImage(WIDTH,HEIGHT,BufferedImage.TYPE_INT_RGB);
        int sequence;
        Segment(long ms)throws IOException{
            base=ms;
            String stem="G0_"+FILE.format(date.plusNanos(ms*1000000));
            Path chosen=folder.resolve(stem+".mp4");
            for(int i=1;Files.exists(chosen);i++)chosen=folder.resolve(stem+"_"+i+".mp4");
            file=chosen;
            temp=Files.createTempFile(folder,stem,".part");
            out=NIOUtils.writableChannel(temp.toFile());
            try {
                mux=MP4Muxer.createMP4MuxerToChannel(out);
                video=mux.addVideoTrack(Codec.H264,VideoCodecMeta.createSimpleVideoCodecMeta(new Size(WIDTH,HEIGHT),ColorSpace.YUV420J));
                encoder.setKeyInterval(45);
                encoder.setMotionSearchRange(0);
            }catch(IOException|RuntimeException ex){out.close();throw ex;}
        }
        void encode(Frame f,long duration)throws IOException {
            byte[] data=f.pixels;
            int[] canvas=((DataBufferInt)image.getRaster().getDataBuffer()).getData();
            for(int i=0,k=0;i<canvas.length;i++,k+=4)
                canvas[i]=((data[k]&255)<<16)|((data[k+1]&255)<<8)|(data[k+2]&255);
            var g=image.createGraphics();
            try{
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g.setFont(new Font(Font.MONOSPACED,Font.BOLD,22));
                String stamp=CLOCK.format(date.plusNanos(f.ms*1000000));
                String label="G-0  /  "+name;
                for(int i=1;i>=0;i--){
                    g.setColor(i==1?Color.BLACK:Color.WHITE);
                    g.drawString(stamp,28+i*2,HEIGHT-25+i*2);
                    g.drawString(label,WIDTH-28-g.getFontMetrics().stringWidth(label)+i*2,HEIGHT-25+i*2);
                }
            }finally{g.dispose();}
            byte[] plane=rgb.getPlaneData(0);
            int k=0;
            for(int pixel:canvas){
                plane[k++]=(byte)((pixel>>16)-128);
                plane[k++]=(byte)((pixel>>8)-128);
                plane[k++]=(byte)(pixel-128);
            }
            convert.transform(rgb,yuv);
            coded.clear();
            var enc=encoder.encodeFrame(yuv,coded);
            video.addFrame(Packet.createPacket(NIOUtils.clone(enc.getData()),f.ms-base,1000,duration,sequence++,
                enc.isKeyFrame()?Packet.FrameType.KEY:Packet.FrameType.INTER,null));
        }
        void finish()throws IOException{
            try{if(sequence>0)mux.finish();}finally{out.close();}
            if(sequence>0){Files.move(temp,file);saved=file;}
            else Files.deleteIfExists(temp);
        }
    }
}
