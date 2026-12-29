package dev.fieldlens.weapon;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import dev.fieldlens.RendererReload;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public final class WeaponProfiles {
    private static final Map<ResourceLocation, WeaponHandlingProfile> cache = new LinkedHashMap<ResourceLocation, WeaponHandlingProfile>() {
        @Override
        protected boolean removeEldestEntry(Entry<ResourceLocation, WeaponHandlingProfile> e) {
            return this.size() > 32;
        }
    };
    private static int reload = -1;

    public static WeaponHandlingProfile current() {
        LocalPlayer p = Minecraft.getInstance().player;
        return p == null ? WeaponHandlingProfile.RIFLE : forStack(p.getMainHandItem());
    }

    public static WeaponHandlingProfile forStack(ItemStack stack) {
        if (stack.getItem() instanceof IGun gun) {
            if (reload != RendererReload.completed) {
                cache.clear();
                reload = RendererReload.completed;
            }

            ResourceLocation id = gun.getGunId(stack);
            return cache.computeIfAbsent(
                id, key -> TimelessAPI.getClientGunIndex(key).map(index -> WeaponHandlingProfile.fromType(index.getType())).orElse(WeaponHandlingProfile.RIFLE)
            );
        } else {
            return WeaponHandlingProfile.RIFLE;
        }
    }
}
