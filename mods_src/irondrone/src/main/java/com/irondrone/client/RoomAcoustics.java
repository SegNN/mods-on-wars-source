package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundSourceEvent;
import net.neoforged.neoforge.client.event.sound.PlayStreamingSourceEvent;
import net.neoforged.neoforge.client.event.sound.SoundEngineLoadEvent;
import com.irondrone.IronDrone;
import com.irondrone.mixin.ChannelAccessor;
import com.irondrone.sound.Acoustics;
import com.mojang.blaze3d.audio.Channel;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.EXTEfx;

public final class RoomAcoustics {
    private static final int EVERY = 4;
    private static final double OCCLUSION_REACH = 64.0;
    private static final float BLAST_THROUGH = 0.7F;
    private static final float BLAST_THROUGH_HF = 0.18F;
    private static final float FOLLOW = 0.2F;
    private static volatile boolean ready;
    private static boolean unsupported;
    private static volatile int reverbSlot;
    private static volatile int filter;
    private static int reverb;
    private static int ticks;
    private static float cover;
    private static float size = 40.0F;
    private static float hard = 1.0F;
    private static Acoustics.Room measured = Acoustics.Room.OPEN;
    private static boolean underwater;
    private static final Map<SoundInstance, RoomAcoustics.Heard> heard = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<SoundInstance, RoomAcoustics.Live> lasting = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile int liveFilter;
    private static final double[] OVER = new double[]{3.0, 6.0, 12.0, 24.0};
    private static final int OUT_REACH = 24;
    private static final int OUT_MOST = 4;
    private static final float DOORWAY = 0.35F;
    private static final float WALKED = 0.04F;
    private static List<Acoustics.Opening> openings = List.of();
    private static BlockPos openingsAt;
    private static int openingsAge = Integer.MIN_VALUE;

    private RoomAcoustics() {
    }

    public static void register(IEventBus modBus) {
        if (!ModList.get().isLoaded("sound_physics_remastered")) {
            modBus.addListener((SoundEngineLoadEvent event) -> {
                ready = false;
                unsupported = false;
            });
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (PlaySoundEvent event) -> asked(event.getSound()));
            NeoForge.EVENT_BUS.addListener((PlaySoundSourceEvent event) -> started(event.getSound(), event.getChannel()));
            NeoForge.EVENT_BUS.addListener((PlayStreamingSourceEvent event) -> started(event.getSound(), event.getChannel()));
        }
    }

    public static float openAir() {
        return 1.0F - 0.7F * enclosed();
    }

    private static float enclosed() {
        float t = Mth.clamp((cover - 0.55F) / 0.4F, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.player != null) {
            if (!ready && !unsupported) {
                setUp();
            }

            Camera camera = mc.gameRenderer.getMainCamera();
            if (ticks++ % 4 == 0) {
                measured = Acoustics.measure(mc.level, camera.getPosition());
            }

            underwater = camera.getFluidInCamera() == FogType.WATER;
            cover = Acoustics.ease(cover, measured.cover(), 0.2F);
            size = Acoustics.ease(size, measured.size(), 0.2F);
            hard = Acoustics.ease(hard, measured.hard(), 0.2F);
            if (ready && ticks % 2 == 0) {
                try {
                    tune();
                } catch (Throwable var4) {
                    giveUp(var4);
                }
            }

            if (ready && ticks % 4 == 1) {
                try {
                    relisten(mc, camera.getPosition());
                } catch (Throwable var3) {
                    giveUp(var3);
                }
            }
        }
    }

    private static void relisten(Minecraft mc, Vec3 ear) {
        if (!lasting.isEmpty()) {
            Map<Vec3, RoomAcoustics.Heard> measured = new HashMap<>();
            int f = liveFilter;
            synchronized (lasting) {
                Iterator<Entry<SoundInstance, RoomAcoustics.Live>> it = lasting.entrySet().iterator();

                while (it.hasNext()) {
                    Entry<SoundInstance, RoomAcoustics.Live> e = it.next();
                    SoundInstance sound = e.getKey();
                    if (sound != null && mc.getSoundManager().isActive(sound)) {
                        RoomAcoustics.Heard h = measured.computeIfAbsent(new Vec3(sound.getX(), sound.getY(), sound.getZ()), at -> way(sound, mc.level, ear));
                        RoomAcoustics.Live live = e.getValue();
                        if (!AL10.alIsSource(live.source)) {
                            it.remove();
                        } else {
                            live.gain = live.gain + (h.gain() - live.gain) * 0.5F;
                            live.gainHf = live.gainHf + (h.gainHf() - live.gainHf) * 0.5F;
                            live.send = live.send + (h.send() - live.send) * 0.5F;
                            live.sendHf = live.sendHf + (h.sendHf() - live.sendHf) * 0.5F;
                            EXTEfx.alFilterf(f, 1, live.gain);
                            EXTEfx.alFilterf(f, 2, live.gainHf);
                            AL10.alSourcei(live.source, 131077, f);
                            EXTEfx.alFilterf(f, 1, live.send);
                            EXTEfx.alFilterf(f, 2, live.sendHf);
                            AL11.alSource3i(live.source, 131078, reverbSlot, 0, f);
                        }
                    } else {
                        it.remove();
                    }
                }
            }

            AL10.alGetError();
        }
    }

    private static void setUp() {
        try {
            long context = ALC10.alcGetCurrentContext();
            long device = context == 0L ? 0L : ALC10.alcGetContextsDevice(context);
            if (device == 0L) {
                return;
            }

            if (!ALC10.alcIsExtensionPresent(device, "ALC_EXT_EFX") || ALC10.alcGetInteger(device, 131075) < 1) {
                unsupported = true;
                IronDrone.LOGGER.info("The sound device has no effects: sounds without the room's reverb");
                return;
            }

            reverb = EXTEfx.alGenEffects();
            EXTEfx.alEffecti(reverb, 32769, 1);
            reverbSlot = EXTEfx.alGenAuxiliaryEffectSlots();
            filter = EXTEfx.alGenFilters();
            EXTEfx.alFilteri(filter, 32769, 1);
            liveFilter = EXTEfx.alGenFilters();
            EXTEfx.alFilteri(liveFilter, 32769, 1);
            int error = AL10.alGetError();
            if (error != 0) {
                throw new IllegalStateException("OpenAL error " + error);
            }

            ready = true;
            tune();
        } catch (Throwable var5) {
            giveUp(var5);
        }
    }

    private static void giveUp(Throwable e) {
        ready = false;
        unsupported = true;
        IronDrone.LOGGER.warn("Sound effects for the room failed, sounds go on without them", e);
    }

    private static void tune() {
        float wet = underwater ? 0.0F : enclosed();
        float room = Mth.clamp(size, 1.5F, 30.0F);
        EXTEfx.alEffectf(reverb, 1, Mth.clamp(room / 16.0F, 0.1F, 1.0F));
        EXTEfx.alEffectf(reverb, 2, 0.9F);
        EXTEfx.alEffectf(reverb, 3, Mth.clamp(0.3F * wet, 0.0F, 1.0F));
        EXTEfx.alEffectf(reverb, 4, 0.45F + 0.5F * hard);
        EXTEfx.alEffectf(reverb, 5, Mth.clamp(0.25F + 0.1F * room * (0.4F + hard), 0.2F, 6.0F));
        EXTEfx.alEffectf(reverb, 6, Mth.clamp(0.3F + 0.65F * hard, 0.1F, 2.0F));
        EXTEfx.alEffectf(reverb, 7, Mth.clamp(0.05F + 0.6F * wet * hard, 0.0F, 3.16F));
        EXTEfx.alEffectf(reverb, 8, Mth.clamp(room / 343.0F, 0.002F, 0.3F));
        EXTEfx.alEffectf(reverb, 9, Mth.clamp(0.5F + 0.6F * wet, 0.0F, 10.0F));
        EXTEfx.alEffectf(reverb, 10, Mth.clamp(room * 1.5F / 343.0F, 0.0F, 0.1F));
        EXTEfx.alEffectf(reverb, 11, 0.994F);
        EXTEfx.alEffecti(reverb, 13, 1);
        EXTEfx.alAuxiliaryEffectSloti(reverbSlot, 1, reverb);
        EXTEfx.alAuxiliaryEffectSlotf(reverbSlot, 2, wet > 0.0F ? 1.0F : 0.0F);
    }

    private static void asked(SoundInstance sound) {
        Minecraft mc = Minecraft.getInstance();
        if (ready
            && sound != null
            && mc.level != null
            && !sound.isRelative()
            && sound.getSource() != SoundSource.MUSIC
            && sound.getSource() != SoundSource.MASTER) {
            heard.put(sound, way(sound, mc.level, mc.gameRenderer.getMainCamera().getPosition()));
        }
    }

    private static RoomAcoustics.Heard way(SoundInstance sound, BlockGetter level, Vec3 ear) {
        Vec3 at = new Vec3(sound.getX(), sound.getY(), sound.getZ());
        boolean far = ear.distanceToSqr(at) > 4096.0;
        if (ear.distanceToSqr(at) > 4096.0) {
            at = ear.add(at.subtract(ear).normalize().scale(64.0));
        }

        float walls = Acoustics.occlusion(level, ear, at);
        boolean lasts = sound instanceof RoomAcoustics.Lasting;
        if (lasts && walls > 0.4F) {
            walls = Math.min(walls, over(level, ear, at, far));
            walls = Math.min(walls, outside(level, ear, new Vec3(sound.getX(), sound.getY(), sound.getZ()), walls));
        }

        float gainHf = (float)Math.exp((lasts ? -1.4 : -0.9) * walls);
        float gain = lasts ? Math.max(0.15F, (float)Math.exp(-0.55 * walls)) : Math.max(0.3F, 1.0F - 0.12F * walls);
        float send = Mth.clamp(1.0F - 0.1F * walls, 0.4F, 1.0F);
        float sendHf = Math.max(gainHf, 0.35F);
        boolean blast = ClientSounds.isBlast(sound);
        if (blast) {
            gain = Math.max(gain, 0.7F);
            gainHf = Math.max(gainHf, 0.18F);
        }

        if (underwater) {
            gainHf *= 0.08F;
            gain *= 0.8F;
            send = 0.0F;
        }

        float deaf = Concussion.deafness();
        if (blast) {
            deaf *= 0.35F;
        }

        if (deaf > 0.0F) {
            gainHf *= 1.0F - 0.95F * deaf;
            gain *= 1.0F - 0.6F * deaf;
            send *= 1.0F - deaf;
            sendHf *= 1.0F - 0.9F * deaf;
        }

        return new RoomAcoustics.Heard(gain, gainHf, send, sendHf);
    }

    private static float over(BlockGetter level, Vec3 ear, Vec3 at, boolean far) {
        float best = Float.MAX_VALUE;
        float up = 0.0F;
        double was = 0.0;

        for (double h : OVER) {
            up += Acoustics.occlusion(level, ear.add(0.0, was, 0.0), ear.add(0.0, h + 0.75, 0.0));
            was = h;
            float bend = (float)(0.35 + 0.02 * h);
            if (up + bend >= best) {
                break;
            }

            Vec3 top = ear.add(0.0, h, 0.0);
            best = Math.min(best, up + bend + Acoustics.occlusion(level, top, far ? at.add(0.0, h, 0.0) : at));
        }

        return best;
    }

    private static float outside(BlockGetter level, Vec3 ear, Vec3 source, float best) {
        if (!(level instanceof LevelReader reader)) {
            return best;
        } else {
            BlockPos e = BlockPos.containing(ear);
            if (!e.equals(openingsAt) || ticks - openingsAge >= 4) {
                openings = Acoustics.openings(reader, ear, 24, 4);
                openingsAt = e;
                openingsAge = ticks;
            }

            for (Acoustics.Opening o : openings) {
                float cost = 0.35F + 0.04F * o.walked();
                if (cost >= best) {
                    break;
                }

                Vec3 from = o.at();
                boolean far = from.distanceToSqr(source) > 4096.0;
                Vec3 to = far ? from.add(source.subtract(from).normalize().scale(64.0)) : source;
                float rest = Acoustics.occlusion(level, from, to);
                if (rest > 0.4F) {
                    rest = Math.min(rest, over(level, from, to, far));
                }

                best = Math.min(best, cost + rest);
            }

            return best;
        }
    }

    private static void started(SoundInstance sound, Channel channel) {
        RoomAcoustics.Heard h = heard.remove(sound);
        if (ready && h != null) {
            try {
                int source = ((ChannelAccessor)channel).irondrone$source();
                int f = filter;
                EXTEfx.alFilterf(f, 1, h.gain());
                EXTEfx.alFilterf(f, 2, h.gainHf());
                AL10.alSourcei(source, 131077, f);
                EXTEfx.alFilterf(f, 1, h.send());
                EXTEfx.alFilterf(f, 2, h.sendHf());
                AL11.alSource3i(source, 131078, reverbSlot, 0, f);
                AL10.alSourcef(source, 131079, 1.0F);
                if (sound instanceof RoomAcoustics.Lasting) {
                    lasting.put(sound, new RoomAcoustics.Live(source, h));
                }
            } catch (Throwable var5) {
                IronDrone.LOGGER.debug("Room effects not put on a sound", var5);
            }
        }
    }

    private record Heard(float gain, float gainHf, float send, float sendHf) {
    }

    public interface Lasting {
    }

    private static final class Live {
        final int source;
        float gain;
        float gainHf;
        float send;
        float sendHf;

        Live(int source, RoomAcoustics.Heard h) {
            this.source = source;
            this.gain = h.gain();
            this.gainHf = h.gainHf();
            this.send = h.send();
            this.sendHf = h.sendHf();
        }
    }
}
