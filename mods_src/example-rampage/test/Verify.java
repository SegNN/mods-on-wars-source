package example.rampage;
import java.util.List;
import java.nio.*;
import java.nio.file.*;
import dev.kosmx.playerAnim.core.data.*;
import io.github.kosmx.emotes.main.emotePlay.EmotePlayer;
public final class Verify {
    static final class TestPlayer extends EmotePlayer<Object> {
        TestPlayer(KeyframeAnimation a){ super(a, note -> {}, 0); }
        public int getTick() {return getCurrentTick();}
    }
    public static void main(String[] args) throws Exception {
        io.github.kosmx.emotes.executor.EmoteInstance.config = new io.github.kosmx.emotes.common.SerializableConfig();
        List<KeyframeAnimation> animations;
        try (var in = Files.newInputStream(Path.of("emotes/rampage1.json"))) {
            animations = new io.github.kosmx.emotes.server.serializer.type.JsonEmoteWrapper().read(in, "rampage1.json");
        }
        var a = animations.get(0);
        int v = AnimationBinary.getCurrentVersion();
        var buffer = ByteBuffer.allocate(AnimationBinary.calculateSize(a,v));
        AnimationBinary.write(a,buffer,v);
        buffer.flip();
        System.out.println("packet bytes=" + buffer.remaining() + " id=" + a.getUuid() + " end=" + a.endTick);
        if (buffer.remaining() > 27000) throw new AssertionError("packet size");
        var copy = AnimationBinary.read(buffer,v);
        if (!Dance.ID.equals(copy.getUuid()) || a.endTick != 300 || a.stopTick != 301 || a.isInfinite()) throw new AssertionError();
        for (String part : List.of("body","head","leftArm","rightArm","leftLeg","rightLeg"))
            if (!copy.getPart(part).isEnabled()) throw new AssertionError(part);
        var p = new TestPlayer(copy);
        if (!Dance.justStarted(p)) throw new AssertionError("start");
        for (int i=0;i<100;i++) p.tick();
        if (!Dance.active(p) || Dance.justStarted(p)) throw new AssertionError("duplicate or stopped");
        p.stop();
        if (Dance.active(p)) throw new AssertionError("cancel");
        p = new TestPlayer(a);
        for (int i=0;i<302;i++) p.tick();
        if (Dance.active(p)) throw new AssertionError("end");
        System.out.println("Emotecraft play/replay/cancel/end and binary roundtrip OK");
    }
}
