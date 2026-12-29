package net.marblednull.marbledsfirstaid.event;

import net.marblednull.marbledsfirstaid.MarbledsFirstAid;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, MarbledsFirstAid.MODID);

    public static final RegistryObject<SoundEvent> STOPPED_USING_ITEM = registerSoundEvents("stopped_using_item");
    public static final RegistryObject<SoundEvent> MEDKIT = registerSoundEvents("medkit");
    public static final RegistryObject<SoundEvent> MEDICAL_BAG = registerSoundEvents("medical_bag");
    public static final RegistryObject<SoundEvent> SYRINGE = registerSoundEvents("syringe");
    public static final RegistryObject<SoundEvent> BANDAGES = registerSoundEvents("bandages");
    public static final RegistryObject<SoundEvent> BANDAID = registerSoundEvents("bandaid");
    public static final RegistryObject<SoundEvent> EYE_DROPS = registerSoundEvents("eye_drops");
    public static final RegistryObject<SoundEvent> PILLS = registerSoundEvents("pills");

    private static RegistryObject<SoundEvent> registerSoundEvents(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MarbledsFirstAid.MODID, name)));
    }

    public static void stoppedUsingItem(Level level, Player player) {
        level.playSound(player, player, ModSounds.STOPPED_USING_ITEM.get(), SoundSource.PLAYERS, 1.0F, 1.0F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
        level.gameEvent(GameEvent.ITEM_INTERACT_START, player.position(), GameEvent.Context.of(player));
    }

    public static void playMedkitUseSound(Level level, Player player) {
        level.playSound(player, player, ModSounds.MEDKIT.get(), SoundSource.PLAYERS, 0.5F, 1.0F);
        level.gameEvent(GameEvent.ITEM_INTERACT_START, player.position(), GameEvent.Context.of(player));
    }


    public static void stopMedkitUseSound(Player player) {
        if (player instanceof ServerPlayer sp) {
            sp.connection.send(new ClientboundStopSoundPacket(
                    ModSounds.MEDKIT.get().getLocation(),
                    SoundSource.PLAYERS
            ));
        }
    }

    public static void playMedicalBagUseSound(Level level, Player player) {
        level.playSound(player, player, ModSounds.MEDICAL_BAG.get(), SoundSource.PLAYERS, 5.0F, 1.0F);
        level.gameEvent(GameEvent.ITEM_INTERACT_START, player.position(), GameEvent.Context.of(player));
    }

    public static void stopMedicalBagUseSound(Player player) {
        if (player instanceof ServerPlayer sp) {
            sp.connection.send(new ClientboundStopSoundPacket(
                    ModSounds.MEDICAL_BAG.get().getLocation(),
                    SoundSource.PLAYERS
            ));
        }
    }

    public static void playSyringeUseSound(Level level, Player player) {
        level.playSound(player, player, ModSounds.SYRINGE.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        level.gameEvent(GameEvent.ITEM_INTERACT_START, player.position(), GameEvent.Context.of(player));
    }

    public static void stopSyringeUseSound(Player player) {
        if (player instanceof ServerPlayer sp) {
            sp.connection.send(new ClientboundStopSoundPacket(
                    ModSounds.SYRINGE.get().getLocation(),
                    SoundSource.PLAYERS
            ));
        }
    }

    public static void playBandagesUseSound(Level level, Player player) {
        level.playSound(player, player, ModSounds.BANDAGES.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        level.gameEvent(GameEvent.ITEM_INTERACT_START, player.position(), GameEvent.Context.of(player));
    }

    public static void stopBandageUseSound(Player player) {
        if (player instanceof ServerPlayer sp) {
            sp.connection.send(new ClientboundStopSoundPacket(
                    ModSounds.BANDAGES.get().getLocation(),
                    SoundSource.PLAYERS
            ));
        }
    }

    public static void playBandaidUseSound(Level level, Player player) {
        level.playSound(player, player, ModSounds.BANDAID.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        level.gameEvent(GameEvent.ITEM_INTERACT_START, player.position(), GameEvent.Context.of(player));
    }


    public static void stopBandaidUseSound(Player player) {
        if (player instanceof ServerPlayer sp) {
            sp.connection.send(new ClientboundStopSoundPacket(
                    ModSounds.BANDAID.get().getLocation(),
                    SoundSource.PLAYERS
            ));
        }
    }

    public static void playEyeDropsUseSound(Level level, Player player) {
        level.playSound(player, player, ModSounds.EYE_DROPS.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        level.gameEvent(GameEvent.ITEM_INTERACT_START, player.position(), GameEvent.Context.of(player));
    }

    public static void stopEyeDropsUseSound(Player player) {
        if (player instanceof ServerPlayer sp) {
            sp.connection.send(new ClientboundStopSoundPacket(
                    ModSounds.EYE_DROPS.get().getLocation(),
                    SoundSource.PLAYERS
            ));
        }
    }

    public static void playPillsUseSound(Level level, Player player) {
        level.playSound(player, player, ModSounds.PILLS.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        level.gameEvent(GameEvent.ITEM_INTERACT_START, player.position(), GameEvent.Context.of(player));
    }

    public static void stopPillsUseSound(Player player) {
        if (player instanceof ServerPlayer sp) {
            sp.connection.send(new ClientboundStopSoundPacket(
                    ModSounds.PILLS.get().getLocation(),
                    SoundSource.PLAYERS
            ));
        }
    }

    public static void register(IEventBus eventBus) {
        SOUND_EVENTS.register(eventBus);
    }
}
