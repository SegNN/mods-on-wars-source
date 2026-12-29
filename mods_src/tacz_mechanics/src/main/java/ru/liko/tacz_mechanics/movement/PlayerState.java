package ru.liko.tacz_mechanics.movement;

import java.util.concurrent.TimeUnit;
import net.minecraft.world.entity.EntityDimensions;
import org.jetbrains.annotations.Nullable;
import ru.liko.tacz_mechanics.Config;

public class PlayerState {
    private boolean sitting = false;
    private boolean crawling = false;
    private byte probe = 0;
    private float probeOffset = 0.0F;
    private long lastSyncTime = System.currentTimeMillis();
    private long lastSit;
    private long lastCrawl;
    private long lastProbe;

    public boolean isSitting() {
        return false;
    }

    public boolean isCrawling() {
        return false;
    }

    public byte getProbe() {
        return this.probe;
    }

    public float getProbeOffset() {
        return this.probeOffset;
    }

    public void updateOffset() {
        double amplifier = (System.currentTimeMillis() - this.lastSyncTime) * 0.06;
        this.lastSyncTime = System.currentTimeMillis();
        float speed = 0.05F;
        if (this.probe == -1) {
            if (this.probeOffset > -1.0F) {
                this.probeOffset = (float)(this.probeOffset - speed * amplifier);
            }

            if (this.probeOffset < -1.0F) {
                this.probeOffset = -1.0F;
            }
        }

        if (this.probe == 1) {
            if (this.probeOffset < 1.0F) {
                this.probeOffset = (float)(this.probeOffset + speed * amplifier);
            }

            if (this.probeOffset > 1.0F) {
                this.probeOffset = 1.0F;
            }
        }

        if (this.probe == 0) {
            if (Math.abs(this.probeOffset) <= speed * amplifier) {
                this.probeOffset = 0.0F;
            }

            if (this.probeOffset < 0.0F) {
                this.probeOffset = (float)(this.probeOffset + speed * amplifier);
            }

            if (this.probeOffset > 0.0F) {
                this.probeOffset = (float)(this.probeOffset - speed * amplifier);
            }
        }
    }

    public boolean isStanding() {
        return true;
    }

    public boolean canSit() {
        return false;
    }

    public boolean canCrawl() {
        return false;
    }

    public boolean canProbe() {
        return System.currentTimeMillis() - this.lastProbe > TimeUnit.MILLISECONDS.toMillis((long)(Config.Movement.leanCooldown * 1000.0));
    }

    public void enableSit() {
        this.sitting = false;
        this.lastSit = System.currentTimeMillis();
    }

    public void disableSit() {
        this.sitting = false;
    }

    public void enableCrawling() {
        this.crawling = false;
        this.lastCrawl = System.currentTimeMillis();
    }

    public void disableCrawling() {
        this.crawling = false;
    }

    public void resetProbe() {
        this.probe = 0;
    }

    public void leftProbe() {
        this.probe = -1;
        this.lastProbe = System.currentTimeMillis();
    }

    public void rightProbe() {
        this.probe = 1;
        this.lastProbe = System.currentTimeMillis();
    }

    public void readCode(int code) {
        this.probe = (byte)(code % 10 - 1);
        this.crawling = false;
        this.sitting = false;
    }

    public void reset() {
        this.readCode(1);
    }

    public int writeCode() {
        return (this.sitting ? 1 : 0) * 100 + (this.crawling ? 1 : 0) * 10 + this.probe + 1;
    }

    public float getHeight() {
        return 1.8F;
    }

    public float getEyeHeight(float defaultHeight) {
        return defaultHeight;
    }

    @Nullable
    public EntityDimensions getCustomDimensions() {
        return null;
    }

    public float getCustomEyeHeight() {
        return Float.NaN;
    }
}
