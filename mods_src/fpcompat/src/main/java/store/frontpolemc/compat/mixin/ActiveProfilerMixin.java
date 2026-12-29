package store.frontpolemc.compat.mixin;

import it.unimi.dsi.fastutil.longs.LongList;
import java.util.List;
import net.minecraft.util.profiling.ActiveProfiler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ActiveProfiler.class)
public abstract class ActiveProfilerMixin {
    private static final Logger FPCOMPAT$LOG = LoggerFactory.getLogger("fpcompat");
    private static boolean fpcompat$warned;

    @Shadow
    @Final
    private List<String> paths;
    @Shadow
    @Final
    private LongList startTimes;

    @Inject(method = "pop", at = @At("HEAD"), cancellable = true)
    private void fpcompat$popWithoutCrash(CallbackInfo ci) {
        int pathCount = this.paths.size();
        int timeCount = this.startTimes.size();
        if (pathCount != timeCount || pathCount <= 0) {
            if (pathCount != 0 || timeCount != 0) {
                int minSize = Math.min(pathCount, timeCount);
                while (this.paths.size() > minSize) {
                    this.paths.remove(this.paths.size() - 1);
                }
                while (this.startTimes.size() > minSize) {
                    this.startTimes.removeLong(this.startTimes.size() - 1);
                }
                if (!fpcompat$warned) {
                    fpcompat$warned = true;
                    FPCOMPAT$LOG.warn("[fpcompat] профайлер: имён замеров {}, времён {} — выровнено, игра продолжается (сбой замеров MTS)", pathCount, timeCount);
                }
                if (minSize == 0) {
                    ci.cancel();
                }
            }
        }
    }
}
