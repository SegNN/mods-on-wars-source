package dev.fieldlens.weapon.compat;

import com.llamalad7.mixinextras.MixinExtrasBootstrap;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class TaczMixinPlugin implements IMixinConfigPlugin {
    public void onLoad(String pkg) {
        MixinExtrasBootstrap.init();
        LoggerFactory.getLogger("BodycamTaCZ").info("TaCZ API adapter: {}", TaczApiLayout.modern() ? "1.2.0" : "1.1.8");
    }

    public boolean shouldApplyMixin(String target, String name) {
        return !name.endsWith("ShaderLightSourceMixin") && !name.endsWith("ShaderLightUniformMixin")
            ? TaczAdapterPolicy.applies(name, TaczApiLayout.modern())
            : this.getClass().getClassLoader().getResource(target.replace('.', '/') + ".class") != null;
    }

    public String getRefMapperConfig() {
        return null;
    }

    public void acceptTargets(Set<String> mine, Set<String> others) {
    }

    public List<String> getMixins() {
        return null;
    }

    public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {
    }

    public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {
    }
}
