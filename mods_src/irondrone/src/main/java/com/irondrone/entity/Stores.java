package com.irondrone.entity;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class Stores {
    private static final Map<MunitionTypes, Stores.Spec> SPECS = new EnumMap<>(
        Map.of(
            MunitionTypes.ORION,
            new Stores.Spec(2, List.of(MunitionTypes.BANDEROL)),
            MunitionTypes.SU24M,
            new Stores.Spec(2, List.of(MunitionTypes.STORM_SHADOW, MunitionTypes.TAURUS)),
            MunitionTypes.TU95MS,
            new Stores.Spec(Tu95msEntity.MISSILES, List.of(MunitionTypes.KH101))
        )
    );
    public static final int MOST_KINDS = SPECS.values().stream().mapToInt(s -> s.kinds().size()).max().orElse(1);
    public static final int MOST_PYLONS = SPECS.values().stream().mapToInt(Stores.Spec::pylons).max().orElse(1);
    private static final int HOIST_TICKS = 24;
    private static final int HOIST_LOCK = 20;
    private static long clicked;

    private Stores() {
    }

    @Nullable
    public static Stores.Spec of(MunitionTypes kind) {
        return SPECS.get(kind);
    }

    public static List<GuidedMunition> hung(Entity carrier) {
        List<GuidedMunition> out = new ArrayList<>();

        for (Entity e : carrier.getPassengers()) {
            if (e instanceof GuidedMunition m) {
                out.add(m);
            }
        }

        return out;
    }

    public static int count(Entity carrier, MunitionTypes kind) {
        int n = 0;

        for (GuidedMunition m : hung(carrier)) {
            if (MunitionTypes.of(m) == kind) {
                n++;
            }
        }

        return n;
    }

    public static boolean accepts(Stores.Carrier carrier, Entity passenger) {
        Stores.Spec spec = carrier.stores();
        return spec != null && passenger instanceof GuidedMunition m && spec.fits(MunitionTypes.of(m)) && hung((Entity)carrier).size() < spec.pylons();
    }

    @Nullable
    public static GuidedMunition next(Entity carrier) {
        List<GuidedMunition> on = hung(carrier);
        return on.isEmpty() ? null : on.get(on.size() - 1);
    }

    public static double hoist(Entity carrier, Entity store, double drop) {
        int age = store.tickCount;
        if (!carrier.level().isClientSide || age >= 24 || !(carrier.tickCount - age >= 10 && carrier instanceof Stores.Carrier c) || !c.canHang()) {
            return 0.0;
        } else if (age < 20) {
            double u = 1.0 - (age + 1) / 20.0;
            return drop * u * u * u;
        } else {
            long mark = (long)store.getId() << 32 | age;
            if (age == 20 && clicked != mark) {
                clicked = mark;
                carrier.level()
                    .playLocalSound(store.getX(), store.getY(), store.getZ(), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.NEUTRAL, 0.7F, 1.4F, false);
            }

            return 0.05 * Math.sin(Math.PI * (age - 20 + 1) / 4.0);
        }
    }

    public static boolean hang(Stores.Carrier carrier, MunitionTypes kind) {
        Entity e = (Entity)carrier;
        Stores.Spec spec = carrier.stores();
        if (spec != null && spec.fits(kind) && carrier.canHang() && hung(e).size() < spec.pylons()) {
            GuidedMunition m = (GuidedMunition)kind.entity().create(e.level());
            if (m == null) {
                return false;
            } else {
                m.moveTo(e.getX(), e.getY(), e.getZ(), e.getYRot(), 0.0F);
                e.level().addFreshEntity(m);
                if (!m.startRiding(e, true)) {
                    m.discard();
                    return false;
                } else {
                    e.level()
                        .playSound(null, e.getX(), e.getY() + 1.0, e.getZ(), (SoundEvent)SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.NEUTRAL, 1.0F, 1.0F);
                    return true;
                }
            }
        } else {
            return false;
        }
    }

    @Nullable
    public static MunitionTypes takeOff(Stores.Carrier carrier, @Nullable MunitionTypes kind) {
        Entity e = (Entity)carrier;
        if (!carrier.canHang()) {
            return null;
        } else {
            GuidedMunition last = null;

            for (GuidedMunition m : hung(e)) {
                if (kind == null || MunitionTypes.of(m) == kind) {
                    last = m;
                }
            }

            if (last == null) {
                return null;
            } else {
                MunitionTypes was = MunitionTypes.of(last);
                last.stopRiding();
                last.discard();
                e.level()
                    .playSound(null, e.getX(), e.getY() + 1.0, e.getZ(), (SoundEvent)SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.NEUTRAL, 1.0F, 0.75F);
                return was;
            }
        }
    }

    public static List<ItemStack> strip(Entity carrier) {
        Map<MunitionTypes, Integer> counts = new EnumMap<>(MunitionTypes.class);

        for (GuidedMunition m : hung(carrier)) {
            counts.merge(MunitionTypes.of(m), 1, Integer::sum);
            m.stopRiding();
            m.discard();
        }

        List<ItemStack> out = new ArrayList<>();
        counts.forEach((kind, n) -> out.add(new ItemStack(kind.item(), n)));
        return out;
    }

    public static void load(Stores.Carrier carrier, ServerPlayer player, ItemStack stack) {
        Stores.Spec spec = carrier.stores();
        MunitionTypes kind = MunitionTypes.ofItem(stack);
        if (spec != null && spec.fits(kind)) {
            if (!carrier.canHang()) {
                player.displayClientMessage(Component.translatable("message.irondrone.already_launched"), true);
            } else if (!hang(carrier, kind)) {
                player.displayClientMessage(Component.translatable("message.irondrone.carry.full"), true);
            } else {
                stack.consume(1, player);
                player.displayClientMessage(
                    Component.translatable("message.irondrone.carry.hung", new Object[]{hung((Entity)carrier).size(), spec.pylons()}), true
                );
            }
        }
    }

    public static void unload(Stores.Carrier carrier, ServerPlayer player, MunitionTypes kind) {
        Stores.Spec spec = carrier.stores();
        if (spec != null && count((Entity)carrier, kind) != 0) {
            if (!carrier.canHang()) {
                player.displayClientMessage(Component.translatable("message.irondrone.already_launched"), true);
            } else {
                MunitionTypes was = takeOff(carrier, kind);
                if (was != null && !player.getAbilities().instabuild) {
                    player.getInventory().placeItemBackInInventory(new ItemStack(was.item()));
                }

                player.displayClientMessage(
                    Component.translatable("message.irondrone.carry.hung", new Object[]{hung((Entity)carrier).size(), spec.pylons()}), true
                );
            }
        }
    }

    public static void setCount(ServerPlayer player, Stores.Carrier carrier, MunitionTypes kind, int count) {
        Stores.Spec spec = carrier.stores();
        Entity e = (Entity)carrier;
        if (spec != null && spec.fits(kind)) {
            if (!carrier.canHang()) {
                player.displayClientMessage(Component.translatable("message.irondrone.already_launched"), true);
            } else {
                boolean creative = player.getAbilities().instabuild;
                ItemStack item = new ItemStack(kind.item());

                while (count(e, kind) < count) {
                    if (!creative && player.getInventory().countItem(item.getItem()) == 0) {
                        player.displayClientMessage(Component.translatable("message.irondrone.carry.none", new Object[]{item.getHoverName()}), true);
                        return;
                    }

                    if (!hang(carrier, kind)) {
                        break;
                    }

                    if (!creative) {
                        take(player, kind, 1);
                    }
                }

                while (count(e, kind) > Math.max(count, 0) && takeOff(carrier, kind) != null) {
                    if (!creative) {
                        player.getInventory().placeItemBackInInventory(item.copy());
                    }
                }

                player.displayClientMessage(Component.translatable("message.irondrone.carry.hung", new Object[]{hung(e).size(), spec.pylons()}), true);
            }
        }
    }

    public static void take(ServerPlayer player, MunitionTypes kind, int n) {
        for (int slot = 0; slot < player.getInventory().getContainerSize() && n > 0; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(kind.item())) {
                int k = Math.min(n, stack.getCount());
                stack.shrink(k);
                n -= k;
            }
        }
    }

    public interface Carrier {
        @Nullable
        Stores.Spec stores();

        boolean canHang();
    }

    public record Spec(int pylons, List<MunitionTypes> kinds) {
        public boolean fits(@Nullable MunitionTypes kind) {
            return kind != null && this.kinds.contains(kind);
        }

        public int[] clamp(int[] counts) {
            int[] out = new int[this.kinds.size()];
            int free = this.pylons;

            for (int k = 0; k < out.length && k < counts.length; k++) {
                out[k] = Math.max(0, Math.min(counts[k], free));
                free -= out[k];
            }

            return out;
        }

        public List<MunitionTypes> fill(int[] counts) {
            int[] c = this.clamp(counts);
            List<MunitionTypes> out = new ArrayList<>();

            for (int k = 0; k < c.length; k++) {
                for (int i = 0; i < c[k]; i++) {
                    out.add(this.kinds.get(k));
                }
            }

            return out;
        }

        public int[] full() {
            int[] out = new int[this.kinds.size()];
            if (out.length > 0) {
                out[0] = this.pylons;
            }

            return out;
        }
    }
}
