package com.irondrone.client;

import com.irondrone.entity.GroundVehicle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

public class VehicleEngineSound extends LoopingSound {
    private static final double RANGE = 170.0;
    private final GroundVehicle vehicle;
    private float running;

    private VehicleEngineSound(GroundVehicle vehicle, SoundEvent event) {
        super(event, SoundSource.NEUTRAL);
        this.vehicle = vehicle;
        this.looping = true;
        this.delay = 0;
        this.attenuation = Attenuation.NONE;
        this.volume = 0.001F;
        this.x = vehicle.getX();
        this.y = vehicle.getY();
        this.z = vehicle.getZ();
    }

    static void keepRunning(GroundVehicle vehicle, SoundEvent event) {
        if (crewed(vehicle) && !(vehicle.clientEngineSound instanceof VehicleEngineSound sound && sound.goesOn()) && !muted(SoundSource.NEUTRAL)) {
            VehicleEngineSound soundx = new VehicleEngineSound(vehicle, event);
            vehicle.clientEngineSound = soundx;
            Minecraft.getInstance().getSoundManager().play(soundx);
        }
    }

    private static boolean crewed(GroundVehicle vehicle) {
        return !vehicle.isWreck() && !vehicle.isRemoved() && !vehicle.getPassengers().isEmpty();
    }

    public void tick() {
        if (this.vehicle.isRemoved()) {
            this.stop();
        } else {
            this.running = Mth.approach(this.running, crewed(this.vehicle) ? 1.0F : 0.0F, 0.06F);
            if (this.running <= 0.0F) {
                this.stop();
            } else {
                float pace = (float)Mth.clamp(Math.abs(this.vehicle.speed()) / this.vehicle.body.maxForward(), 0.0, 1.0);
                double d = ClientSounds.listener().distanceTo(this.vehicle.position());
                float near = (float)Math.pow(Mth.clamp(1.0 - d / 170.0, 0.0, 1.0), 1.3);
                this.volume = Math.max(0.001F, this.running * near * (0.5F + 0.5F * pace));
                this.pitch = this.vehicle.engineTone() * (0.82F + 0.36F * pace);
                this.x = this.vehicle.getX();
                this.y = this.vehicle.getY() + 1.0;
                this.z = this.vehicle.getZ();
            }
        }
    }
}
