package example.skins;

import com.google.gson.JsonParser;
import java.net.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.X509EncodedKeySpec;
import java.time.Instant;
import java.util.HexFormat;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

public final class BuildCheck {
    private static volatile boolean outdated;
    private static long next;
    private static final AtomicBoolean busy=new AtomicBoolean();
    private static String installed;
    private static final ExecutorService worker=Executors.newSingleThreadExecutor(r->{
        Thread t=new Thread(r,"Example release check");t.setDaemon(true);return t;
    });

    public static boolean inMenu(){
        long now=System.nanoTime();
        if((next==0 || now-next>=0) && busy.compareAndSet(false,true)){
            next=now+TimeUnit.SECONDS.toNanos(30);
            worker.execute(()->{
                try{
                    if(installed==null)installed=local(Path.of("../client/manifest.json"));
                    outdated=!installed.equalsIgnoreCase(latest());
                }catch(Exception e){
                    System.getLogger("Example").log(System.Logger.Level.DEBUG,"Release check failed",e);
                }finally{busy.set(false);}
            });
        }
        return outdated;
    }

    static String local(Path path)throws Exception{
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(path)));
    }
    static String latest()throws Exception{
        var c=(HttpURLConnection)new URL("https://31-77-120-180.sslip.io/api/launcher").openConnection();
        c.setConnectTimeout(6000);c.setReadTimeout(7000);
        c.setUseCaches(false);c.setInstanceFollowRedirects(false);
        try{
            if(c.getResponseCode()!=200)throw new java.io.IOException("No catalogue");
            try(var in=c.getInputStream()){
                byte[] data=in.readNBytes(16385);
                if(data.length>16384)throw new java.io.IOException("Invalid catalogue length");
                return verify(new String(data,StandardCharsets.UTF_8));
            }
        }finally{c.disconnect();}
    }
    static String verify(String body)throws Exception{
        var envelope=JsonParser.parseString(body).getAsJsonObject();
        String payload=envelope.get("payload").getAsString();
        String key;
        try(var in=BuildCheck.class.getResourceAsStream("/example-release-key.txt")){
            key=new String(in.readAllBytes(),StandardCharsets.US_ASCII).trim();
        }
        var encoded=HexFormat.of().parseHex("302a300506032b6570032100"+key);
        var verifier=Signature.getInstance("Ed25519");
        verifier.initVerify(KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(encoded)));
        verifier.update(payload.getBytes(StandardCharsets.UTF_8));
        if(!verifier.verify(HexFormat.of().parseHex(envelope.get("signature").getAsString())))
            throw new SignatureException("Invalid catalogue");
        var release=JsonParser.parseString(payload).getAsJsonObject();
        String manifest=release.get("manifest").getAsString();
        if(release.get("expires").getAsLong()<Instant.now().getEpochSecond()
           ||!"files.json".equals(release.get("program").getAsString())||!manifest.matches("[0-9a-fA-F]{64}"))
            throw new SignatureException("Invalid release");
        return manifest;
    }
}
