package example.skins;
import java.nio.file.*;
public class TestBuild {
    public static void main(String[] args)throws Exception{
        String release=BuildCheck.latest();
        String installed=BuildCheck.local(Path.of("../client/manifest.json"));
        System.out.println("release="+release+" installed="+installed);
        boolean expected=!release.equals(installed);
        BuildCheck.inMenu();
        var busy=BuildCheck.class.getDeclaredField("busy");
        busy.setAccessible(true);
        var flag=(java.util.concurrent.atomic.AtomicBoolean)busy.get(null);
        for(int i=0;i<180 && flag.get();i++)Thread.sleep(100);
        var local=BuildCheck.class.getDeclaredField("installed");
        local.setAccessible(true);
        if(flag.get()||!installed.equals(local.get(null)))throw new AssertionError();
        if(expected!=BuildCheck.inMenu())throw new AssertionError();
        System.out.println("show notice="+expected);
    }
}
