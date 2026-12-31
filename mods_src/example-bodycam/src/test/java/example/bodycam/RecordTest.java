package example.bodycam;
import java.nio.file.*;
public class RecordTest {
    public static void main(String[] args)throws Exception{
        Recorder r=new Recorder(Path.of(args[0]),"Test");
        for(int i=0;i<60;i++){
            byte[] data;
            while((data=r.acquire())==null){Thread.sleep(2);if(r.done)throw new AssertionError(r.error);}
            for(int j=0;j<data.length;j+=4){
                data[j]=(byte)(i*4);data[j+1]=(byte)(j/5120);data[j+2]=(byte)(j/4);
            }
            r.submit(data);
        }
        r.stop();r.await();
        if(r.error!=null || r.frames!=60 || !Files.isRegularFile(r.saved))throw new AssertionError(r.error);
        System.out.println("MP4 OK "+r.saved+" frames="+r.frames+" elapsed="+r.elapsed());
    }
}
