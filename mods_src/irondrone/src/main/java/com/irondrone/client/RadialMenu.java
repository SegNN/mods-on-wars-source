package com.irondrone.client;

import com.irondrone.entity.AirDefence;
import com.irondrone.entity.ArmyTruckEntity;
import com.irondrone.entity.Artillery;
import com.irondrone.entity.CannonAirDefence;
import com.irondrone.entity.CommandPostEntity;
import com.irondrone.entity.ContainerEntity;
import com.irondrone.entity.DroneOperatorEntity;
import com.irondrone.entity.FireRules;
import com.irondrone.entity.GroundVehicle;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.HimarsEntity;
import com.irondrone.entity.HowitzerEntity;
import com.irondrone.entity.JammerEntity;
import com.irondrone.entity.LaunchRampEntity;
import com.irondrone.entity.MunitionTypes;
import com.irondrone.entity.P1SunEntity;
import com.irondrone.entity.Packable;
import com.irondrone.entity.RadarTruckEntity;
import com.irondrone.entity.SamVehicle;
import com.irondrone.entity.SirenEntity;
import com.irondrone.entity.SkynexEntity;
import com.irondrone.entity.Stores;
import com.irondrone.entity.Strela10Entity;
import com.irondrone.entity.Su24mEntity;
import com.irondrone.entity.Su25Entity;
import com.irondrone.entity.TechnicalEntity;
import com.irondrone.entity.WheeledVehicle;
import com.irondrone.item.AmmoCrateItem;
import com.irondrone.item.CamoNetItem;
import com.irondrone.item.Carried;
import com.irondrone.item.ControlTabletItem;
import com.irondrone.item.MarkingKitItem;
import com.irondrone.item.WrenchItem;
import com.irondrone.network.OperatorPayload;
import com.irondrone.network.StrelaCommandPayload;
import com.irondrone.registry.ModItems;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.platform.InputConstants.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

public final class RadialMenu extends Screen {
    private static final float R0 = 56.0F;
    private static final float R1 = 162.0F;
    private static final float MID = 109.0F;
    private static final float HUB = 48.0F;
    private static final float PH = 30.0F;
    private static final float GAP = 5.0F;
    private static final float CORNER = 9.0F;
    private static final float START = (float) (-Math.PI / 2);
    private static final int SHEET = -15987700;
    private static final int GLASS = -1945367540;
    private static final int TOP = -1291319288;
    private static final float UNIT = 0.8F;
    private static final float HOLD_S = 0.8F;
    private static final double REACH = 6.0;
    private static final double UNIT_REACH = 8.0;
    private static final double FAR = 13.0;
    private static final double JET_BESIDE = 8.0;
    private static final Strela10Entity.Mode[] MODES = new Strela10Entity.Mode[]{Strela10Entity.Mode.HOSTILE, Strela10Entity.Mode.ALL, Strela10Entity.Mode.OFF};
    private static final Runnable NOTHING = () -> {};
    private static final String[] MOBS = new String[]{"########", "########", "#..##..#", "#..##..#", "###..###", "##....##", "##....##", "##.##.##"};
    private static int menus;
    private static int askedAt = -1;
    private static boolean offered;
    @Nullable
    private final GroundVehicle vehicle;
    @Nullable
    private final DroneOperatorEntity man;
    @Nullable
    private final Entity thing;
    private final boolean seated;
    private final boolean pinned;
    private final int id;
    private final long openedAt;
    private List<RadialMenu.Item> items;
    private float[] open;
    private int sel;
    private int sub;
    private int holdOn;
    private long holdSince;
    private float hold;
    private float mx;
    private float my;
    private float u;
    private float w;
    private float h;
    private double lastX;
    private double lastY;
    private int sentTargets;
    private long sentAt;
    private final Set<Object> seen;
    private final Map<String, float[]> spots;

    private RadialMenu(@Nullable GroundVehicle vehicle, @Nullable DroneOperatorEntity man, @Nullable Entity thing, boolean seated, boolean pinned) {
        super(Component.empty());
        this.id = ++menus;
        this.openedAt = Util.getMillis();
        this.items = List.of();
        this.open = new float[0];
        this.sel = -1;
        this.sub = -1;
        this.holdOn = -1;
        this.u = 1.0F;
        this.lastX = Double.NaN;
        this.seen = new HashSet<>();
        this.spots = new HashMap<>();
        this.vehicle = vehicle;
        this.man = man;
        this.thing = thing;
        this.seated = seated;
        this.pinned = pinned || !Boarding.readable();
    }

    private static RadialMenu of(Entity e, boolean seated) {
        return e instanceof GroundVehicle v ? new RadialMenu(v, null, null, seated, false) : new RadialMenu(null, null, e, seated, false);
    }

    static boolean offered(Minecraft mc) {
        Player me = mc.player;
        if (me == null) {
            return false;
        } else {
            if (me.tickCount != askedAt) {
                askedAt = me.tickCount;
                offered = of(mc) != null;
            }

            return offered;
        }
    }

    static boolean open(Minecraft mc) {
        RadialMenu menu = of(mc);
        if (menu != null) {
            mc.setScreen(menu);
        }

        return menu != null;
    }

    static void openFor(DroneOperatorEntity man) {
        Minecraft.getInstance().setScreen(new RadialMenu(null, man, null, false, true));
    }

    @Nullable
    private static RadialMenu of(Minecraft mc) {
        Player me = mc.player;
        if (me != null && !me.isSpectator()) {
            if (me.isPassenger()) {
                Entity in = me.getVehicle();
                return !(in instanceof GroundVehicle v && !v.isWreck()) && !(in instanceof Su24mEntity jet && !jet.isWreck()) ? null : of(in, true);
            } else {
                Vec3 eye = me.getEyePosition();
                Vec3 look = me.getViewVector(1.0F);
                Vec3 end = eye.add(look.scale(6.0));
                Entity seen = null;
                double best = Double.MAX_VALUE;

                for (Entity e : me.level().getEntitiesOfClass(Entity.class, me.getBoundingBox().inflate(46.0), RadialMenu::worked)) {
                    double at = hit(e.getBoundingBox(), eye, end);
                    if (e.isMultipartEntity() && e.getParts() != null) {
                        for (PartEntity<?> part : e.getParts()) {
                            at = Math.min(at, hit(part.getBoundingBox(), eye, end));
                        }
                    }

                    if (at < best) {
                        best = at;
                        seen = e;
                    }
                }

                Vec3 far = eye.add(look.scale(8.0));
                DroneOperatorEntity man = null;

                for (DroneOperatorEntity m : me.level().getEntitiesOfClass(DroneOperatorEntity.class, me.getBoundingBox().inflate(8.0))) {
                    if (m.isAlive() && SquadClient.commands(m.owner()) && !(me.distanceToSqr(m) > 64.0)) {
                        double atx = hit(m.getBoundingBox().inflate(0.2), eye, far);
                        if (atx < best) {
                            best = atx;
                            man = m;
                        }
                    }
                }

                if (man != null) {
                    return new RadialMenu(null, man, null, false, false);
                } else {
                    if (seen instanceof GuidedMunition && seen.isPassenger()) {
                        seen = seen.getVehicle();
                    }

                    if (seen == null) {
                        seen = Boarding.near(me);
                    }

                    if (seen == null) {
                        seen = Boarding.nearJet(me);
                    }

                    RadialMenu menu = seen != null && worked(seen) ? of(seen, false) : null;
                    return menu != null && !menu.build().isEmpty() ? menu : null;
                }
            }
        } else {
            return null;
        }
    }

    private static boolean worked(Entity e) {
        return e instanceof GroundVehicle v
            ? !v.isWreck()
            : (
                e instanceof Su24mEntity jet
                    ? !jet.isWreck() && !jet.doomed()
                    : (
                        e instanceof JammerEntity jammer
                            ? !jammer.isWreck()
                            : (
                                e instanceof ContainerEntity container
                                    ? !container.cookingOff()
                                    : (e instanceof GuidedMunition drone ? drone.isIdle() : e instanceof SirenEntity || e instanceof LaunchRampEntity)
                            )
                    )
            );
    }

    private static double hit(AABB box, Vec3 from, Vec3 to) {
        return box.contains(from) ? 0.0 : box.clip(from, to).map(p -> p.distanceToSqr(from)).orElse(Double.MAX_VALUE);
    }

    private boolean valid() {
        Player me = Minecraft.getInstance().player;
        if (me == null) {
            return false;
        } else if (this.man != null) {
            return this.man.isAlive() && !this.man.isRemoved() && me.distanceToSqr(this.man) <= 64.0;
        } else if (this.thing != null) {
            return this.seated
                ? !this.thing.isRemoved() && me.getVehicle() == this.thing && !(this.thing instanceof Su24mEntity jetx && jetx.isWreck())
                : !this.thing.isRemoved()
                    && worked(this.thing)
                    && !me.isPassenger()
                    && (me.distanceToSqr(this.thing) <= 169.0 || this.thing instanceof Su24mEntity jet && jet.beside(me, 8.0));
        } else if (this.vehicle != null && !this.vehicle.isRemoved() && !this.vehicle.isWreck()) {
            return this.seated ? me.getVehicle() == this.vehicle : !me.isPassenger() && MarkingKitItem.inReach(me, this.vehicle);
        } else {
            return false;
        }
    }

    private static Component tr(String key, Object... args) {
        return Component.translatable("radial.irondrone." + key, args);
    }

    private static Component lower(Component text) {
        return Component.literal(text.getString().toLowerCase(Locale.ROOT));
    }

    private static Component modeName(Strela10Entity.Mode mode) {
        return tr("mode." + mode.name().toLowerCase(Locale.ROOT));
    }

    private static void send(int entity, byte action, int arg) {
        PacketDistributor.sendToServer(new StrelaCommandPayload(entity, action, (byte)arg), new CustomPacketPayload[0]);
    }

    private List<RadialMenu.Item> build() {
        List<RadialMenu.Item> out = new ArrayList<>();
        Player me = Minecraft.getInstance().player;
        if (me == null) {
            return out;
        } else {
            if (this.man != null) {
                this.unit(out, this.man);
            } else if (this.vehicle != null && this.seated) {
                this.inside(out, me, this.vehicle);
            } else if (this.vehicle != null) {
                this.beside(out, me, this.vehicle);
            } else if (this.thing instanceof Su24mEntity jet) {
                if (this.seated) {
                    this.flying(out, me, jet);
                } else {
                    this.parked(out, me, jet);
                }
            } else if (this.thing != null) {
                this.thing(out, me, this.thing);
            }

            return out;
        }
    }

    private static List<RadialMenu.Seat> seats(GroundVehicle v, Player me) {
        if (v instanceof ArmyTruckEntity truck) {
            List<RadialMenu.Seat> out = new ArrayList<>();
            int mine = truck.roleOf(truck.seatOf(me));

            for (int role : new int[]{0, 1, 2}) {
                if (truck.hasSeats(role)) {
                    out.add(
                        new RadialMenu.Seat(
                            tr(role == 0 ? "seat.operator" : (role == 1 ? "seat.driver" : "seat.passenger")), truck.freeSeat(role) >= 0, mine == role, role + 1
                        )
                    );
                }
            }

            return out;
        } else {
            RadialMenu.Seat wheel = new RadialMenu.Seat(tr("seat.driver"), v.driver() == null, v.driver() == me, 2);
            if (v instanceof TechnicalEntity t) {
                return List.of(new RadialMenu.Seat(tr("seat.gunner"), t.gunFree(), t.operator() == me, 1), wheel);
            } else if (v instanceof CannonAirDefence gun) {
                return List.of(new RadialMenu.Seat(tr("seat.gunner"), gun.operator() == null, gun.operator() == me, 1), wheel);
            } else if (v instanceof Strela10Entity s) {
                return List.of(new RadialMenu.Seat(tr("seat.operator"), s.operator() == null, s.operator() == me, 1), wheel);
            } else {
                return v instanceof HowitzerEntity gun
                    ? List.of(new RadialMenu.Seat(tr("seat.commander"), gun.commander() == null, gun.commander() == me, 1), wheel)
                    : List.of();
            }
        }
    }

    private void beside(List<RadialMenu.Item> out, Player me, GroundVehicle v) {
        int vid = v.getId();
        List<RadialMenu.Seat> seats = seats(v, me);
        if (v instanceof WheeledVehicle wheeled && wheeled.overturned()) {
            RadialMenu.Item up = new RadialMenu.Item("undo", tr("upright"));
            up.value = tr("upright.value");
            up.run = () -> send(vid, (byte)15, 0);
            out.add(up);
        } else if (!seats.isEmpty()) {
            RadialMenu.Item sit = new RadialMenu.Item("enter", tr("sit"));
            sit.marks = false;
            sit.run = () -> send(vid, (byte)1, 0);
            int free = 0;

            for (RadialMenu.Seat seat : seats) {
                free += seat.free ? 1 : 0;
                sit.choices.add(new RadialMenu.Choice(seat.name, false, seat.free, () -> send(vid, (byte)1, seat.arg)));
            }

            sit.dim = free == 0;
            sit.value = free == 0 ? tr("sit.full") : tr("sit.free", v instanceof ArmyTruckEntity truck ? truck.freeSeats() : free);
            out.add(sit);
        }

        if (v instanceof AirDefence d && !(v instanceof TechnicalEntity pickup && pickup.soldier() == null)) {
            out.add(this.bot(d));
        }

        this.load(out, me, v);
        if (v instanceof Packable) {
            out.add(pack(me, v));
        }

        if (v.takesNet()) {
            out.add(net(me, v, v.netted()));
        }

        if (v.takesMarkings()) {
            out.add(marks(me, v));
        }
    }

    private static RadialMenu.Item pack(Player me, Entity e) {
        RadialMenu.Item pack = new RadialMenu.Item("cube", tr("pack"));
        pack.hold = true;
        pack.dim = !Carried.has(me, WrenchItem.class);
        pack.value = pack.dim ? tr("pack.none") : tr("hold");
        pack.run = () -> send(e.getId(), (byte)2, 0);
        return pack;
    }

    private static RadialMenu.Item take(Entity e) {
        RadialMenu.Item take = new RadialMenu.Item("cube", tr("take"));
        take.hold = true;
        take.value = tr("hold");
        take.run = () -> send(e.getId(), (byte)2, 0);
        return take;
    }

    private static RadialMenu.Item net(Player me, Entity e, boolean on) {
        RadialMenu.Item net = new RadialMenu.Item("net", tr("net"));
        net.on = on;
        net.keep = true;
        net.dim = !on && !Carried.has(me, CamoNetItem.class);
        net.value = on ? tr("net.on") : (net.dim ? tr("net.none") : tr("net.off"));
        net.run = () -> send(e.getId(), (byte)14, 0);
        return net;
    }

    private static RadialMenu.Item marks(Player me, Entity e) {
        RadialMenu.Item marks = new RadialMenu.Item("flag", tr("marks"));
        marks.dim = !MarkingKitItem.equipped(me);
        marks.value = marks.dim ? tr("marks.none") : tr("marks.editor");
        marks.run = () -> ClientHooks.openMarkings(e);
        return marks;
    }

    private static Component named(net.minecraft.world.item.Item item) {
        return new ItemStack(item).getHoverName();
    }

    private static String pictured(net.minecraft.world.item.Item item) {
        return BuiltInRegistries.ITEM.getKey(item).getPath();
    }

    private void load(List<RadialMenu.Item> out, Player me, GroundVehicle v) {
        int vid = v.getId();
        RadialMenu.Item load = new RadialMenu.Item("ammo", tr("load"));
        load.marks = false;
        load.pics = true;
        if (v instanceof HimarsEntity launcher) {
            boolean carried = false;

            for (HimarsEntity.Ammo ammo : HimarsEntity.Ammo.values()) {
                if (launcher.loads(ammo)) {
                    boolean has = Carried.has(me, launcher.podItem(ammo));
                    carried |= has;
                    load.choices
                        .add(
                            new RadialMenu.Choice(
                                named(launcher.podItem(ammo)), false, has, () -> send(vid, (byte)13, ammo.ordinal()), pictured(launcher.podItem(ammo)), false
                            )
                        );
                }
            }

            Component why = launcher.loading()
                ? tr("deploy.moving")
                : (
                    launcher.rockets() > 0
                        ? tr("load.full", launcher.rockets())
                        : (launcher.stance() != HimarsEntity.Stance.STOWED ? tr("load.stow") : (!carried ? tr("none") : null))
                );
            load.dim = why != null;
            load.value = why != null ? why : tr("load.empty");
            single(load);
        } else if (v instanceof HowitzerEntity gun) {
            boolean full = gun.rounds() >= gun.capacity();
            load.keep = true;
            load.dim = full || !Carried.has(me, gun.gun.shell());
            load.value = load.dim && !full ? tr("none") : tr("load.count", gun.rounds(), gun.capacity());
            load.run = () -> send(vid, (byte)13, 0);
        } else {
            if (!(v instanceof AirDefence)) {
                return;
            }

            boolean creative = me.getAbilities().instabuild;
            int crates = Carried.count(me, AmmoCrateItem.class);
            boolean crate = crates > 0 || creative;
            Runnable one = () -> send(vid, (byte)13, 0);
            load.keep = true;
            load.choices.add(new RadialMenu.Choice(tr("load.crate"), false, crate, one, "ammo_crate", false));
            load.choices.add(new RadialMenu.Choice(tr("load.all"), false, crate, () -> send(vid, (byte)13, 2), "ammo_crates", false));
            boolean missiles = false;
            if (v instanceof Strela10Entity sam) {
                missiles = Carried.has(me, sam.missile());
                load.choices.add(new RadialMenu.Choice(named(sam.missile()), false, missiles, () -> send(vid, (byte)13, 1), pictured(sam.missile()), false));
            }

            load.dim = !crate && !missiles;
            load.value = load.dim ? tr("none") : tr("load.crates", creative ? "∞" : Integer.toString(crates));
            load.run = crate ? one : () -> send(vid, (byte)13, 1);
        }

        out.add(load);
    }

    private static void single(RadialMenu.Item item) {
        if (item.choices.size() == 1) {
            item.run = item.choices.get(0).run;
            item.choices.clear();
        }
    }

    private void parked(List<RadialMenu.Item> out, Player me, Su24mEntity jet) {
        int id = jet.getId();
        boolean cabin = jet.cabin() != null && !jet.flying();
        boolean in = cabin && jet.inCabin(me);
        if (cabin && !in) {
            RadialMenu.Item enter = new RadialMenu.Item("enter", tr("enter"));
            enter.value = tr("enter.value");
            enter.run = () -> send(id, (byte)11, 0);
            out.add(enter);
        } else {
            String seat = Boarding.jetSeat(jet);
            RadialMenu.Item sit = new RadialMenu.Item("enter", tr("sit"));
            boolean away = in && !jet.bySeat(me);
            sit.dim = seat == null || away;
            sit.value = seat == null ? tr("sit.full") : (away ? tr("sit.away") : lower(tr("seat." + seat)));
            sit.run = () -> send(id, (byte)1, 0);
            out.add(sit);
        }

        if (in) {
            RadialMenu.Item leave = new RadialMenu.Item("exit", tr("leave"));
            leave.run = () -> send(id, (byte)12, 0);
            out.add(leave);
        } else if (!jet.flying()) {
            this.stores(out, me, jet);
            out.add(pack(me, jet));
            if (jet.takesMarkings()) {
                out.add(marks(me, jet));
            }
        }
    }

    private void flying(List<RadialMenu.Item> out, Player me, Su24mEntity jet) {
        RadialMenu.Item exit = new RadialMenu.Item("exit", tr(jet.flying() ? "jump" : "exit"));
        exit.hold = jet.flying() && !jet.doomed();
        exit.value = (Component)(exit.hold ? tr("hold") : Component.empty());
        exit.run = () -> send(jet.getId(), (byte)6, 0);
        out.add(exit);
        if (jet.pilot() == me && !jet.doomed() && !(jet instanceof Su25Entity)) {
            RadialMenu.Item map = new RadialMenu.Item("map", tr("targets_map"));
            map.value = tr("load.count", jet.missiles(), jet.stores() == null ? jet.missiles() : jet.stores().pylons());
            map.run = () -> Minecraft.getInstance().setScreen(new JetStrikeScreen(jet));
            out.add(map);
        }
    }

    private static int hung(Entity e) {
        return e instanceof Su25Entity jet ? 8 - jet.count(Su25Entity.Store.NONE) : Stores.hung(e).size();
    }

    private static int pylons(Entity e) {
        return e instanceof Su25Entity jet ? jet.pylons() : (e instanceof Stores.Carrier c && c.stores() != null ? c.stores().pylons() : 0);
    }

    private void stores(List<RadialMenu.Item> out, Player me, Entity e) {
        int on = hung(e);
        int most = pylons(e);
        if (most != 0) {
            RadialMenu.Item hang = new RadialMenu.Item("plus", tr("hang"));
            hang.keep = true;
            hang.marks = false;
            boolean carried = false;
            if (e instanceof Su25Entity jet) {
                hang.pics = true;

                for (Su25Entity.Store store : Su25Entity.Store.ALL) {
                    if (jet.hangs(store)) {
                        boolean has = Carried.has(me, store.item());
                        carried |= has;
                        hang.choices
                            .add(
                                new RadialMenu.Choice(
                                    named(store.item()), false, has, () -> send(e.getId(), (byte)20, store.ordinal()), pictured(store.item()), false
                                )
                            );
                    }
                }
            } else if (e instanceof Stores.Carrier carrier) {
                hang.pics = true;

                for (MunitionTypes kind : carrier.stores().kinds()) {
                    boolean has = Carried.has(me, kind.item());
                    carried |= has;
                    hang.choices.add(new RadialMenu.Choice(named(kind.item()), false, has, () -> send(e.getId(), (byte)20, kind.ordinal()), kind, false));
                }
            }

            hang.dim = on >= most || !carried;
            hang.value = on >= most ? tr("hang.full") : (!carried ? tr("none") : tr("load.count", on, most));
            single(hang);
            out.add(hang);
            RadialMenu.Item off = new RadialMenu.Item("minus", tr("unhang"));
            off.keep = true;
            off.dim = on == 0;
            off.value = on == 0 ? tr("load.empty") : tr("load.count", on, most);
            off.marks = false;
            off.pics = true;
            if (e instanceof Su25Entity jet) {
                for (Su25Entity.Store storex : Su25Entity.Store.ALL) {
                    if (storex != Su25Entity.Store.NONE) {
                        this.takeOff(off, e, storex, storex.item(), pictured(storex.item()), storex.ordinal(), jet.count(storex));
                    }
                }
            } else if (e instanceof Stores.Carrier carrier) {
                for (MunitionTypes kind : carrier.stores().kinds()) {
                    this.takeOff(off, e, kind, kind.item(), kind, kind.ordinal(), Stores.count(e, kind));
                }
            }

            List<RadialMenu.Choice> left = off.choices.stream().filter(RadialMenu.Choice::can).toList();
            off.run = left.size() == 1 ? left.get(0).run : null;
            out.add(off);
        }
    }

    private void takeOff(RadialMenu.Item off, Entity e, Object kind, net.minecraft.world.item.Item item, Object pic, int arg, int count) {
        if (count > 0) {
            this.seen.add(kind);
        }

        if (this.seen.contains(kind)) {
            off.choices.add(new RadialMenu.Choice(named(item).copy().append(" ×" + count), false, count > 0, () -> send(e.getId(), (byte)21, arg), pic, false));
        }
    }

    private void thing(List<RadialMenu.Item> out, Player me, Entity e) {
        int id = e.getId();
        if (!(e instanceof SirenEntity) && !(e instanceof JammerEntity)) {
            if (e instanceof ContainerEntity container) {
                RadialMenu.Item store = new RadialMenu.Item("ammo", tr("store"));
                store.value = tr("store.value");
                store.run = () -> send(id, (byte)17, 0);
                out.add(store);
                out.add(pack(me, e));
                if (container.takesNet()) {
                    out.add(net(me, e, container.netted()));
                }
            } else if (e instanceof LaunchRampEntity ramp) {
                GuidedMunition drone = ramp.getFirstPassenger() instanceof GuidedMunition m ? m : null;
                out.add(link(me, drone, id));
                RadialMenu.Item load = new RadialMenu.Item("ramps", tr("load"));
                load.marks = false;
                load.pics = true;

                for (MunitionTypes type : MunitionTypes.values()) {
                    if (ramp.kind().takes(type) && Carried.has(me, type.item())) {
                        load.choices.add(new RadialMenu.Choice(named(type.item()), false, true, () -> send(id, (byte)13, type.ordinal()), type, false));
                    }
                }

                load.dim = drone != null || load.choices.isEmpty();
                load.value = drone != null ? tr("load.busy") : (load.dim ? tr("none") : tr("load.empty"));
                single(load);
                out.add(load);
                out.add(take(e));
            } else if (e instanceof GuidedMunition drone) {
                out.add(link(me, drone, id));
                if (drone instanceof P1SunEntity) {
                    RadialMenu.Item bind = new RadialMenu.Item("drone", tr("bind"));
                    ItemStack controller = Carried.find(me, (net.minecraft.world.item.Item)ModItems.FPV_CONTROLLER.get());
                    bind.on = ControlTabletItem.linkedTo(controller, drone);
                    bind.dim = controller.isEmpty();
                    bind.value = tr(bind.dim ? "none" : (bind.on ? "link.on" : "link.off"));
                    bind.run = () -> send(id, (byte)19, 0);
                    out.add(bind);
                }

                this.stores(out, me, drone);
                if (drone.isIdle() && !drone.isPassenger()) {
                    out.add(take(drone));
                }
            }
        } else {
            boolean on = e instanceof SirenEntity siren ? siren.on() : ((JammerEntity)e).on();
            RadialMenu.Item power = new RadialMenu.Item(e instanceof SirenEntity ? "bell" : "radar", tr(on ? "turn_off" : "turn_on"));
            power.on = on;
            power.keep = true;
            power.value = tr(on ? "on" : "off");
            power.run = () -> send(id, (byte)16, 0);
            out.add(power);
            out.add(take(e));
        }
    }

    private static RadialMenu.Item link(Player me, @Nullable GuidedMunition drone, int id) {
        RadialMenu.Item link = new RadialMenu.Item("link", tr("link"));
        ItemStack laptop = Carried.find(me, (net.minecraft.world.item.Item)ModItems.CONTROL_TABLET.get());
        link.on = drone != null && ControlTabletItem.linkedTo(laptop, drone);
        link.dim = drone == null || laptop.isEmpty();
        link.keep = true;
        link.value = tr(drone == null ? "link.no_drone" : (laptop.isEmpty() ? "none" : (link.on ? "link.on" : "link.off")));
        link.run = () -> send(id, (byte)18, 0);
        return link;
    }

    private RadialMenu.Item bot(AirDefence d) {
        RadialMenu.Item bot = new RadialMenu.Item("bot", tr("bot"));
        Strela10Entity.Mode now = d.mode();
        bot.keep = true;
        bot.value = lower(modeName(now));

        for (Strela10Entity.Mode mode : MODES) {
            bot.choices
                .add(
                    new RadialMenu.Choice(
                        modeName(mode),
                        mode == now,
                        true,
                        () -> {
                            send(d.entity().getId(), (byte)0, mode.ordinal());
                            Player me = Minecraft.getInstance().player;
                            if (me != null) {
                                me.displayClientMessage(
                                    Component.translatable(
                                        mode == Strela10Entity.Mode.OFF
                                            ? "message.irondrone.bot.off"
                                            : (mode == Strela10Entity.Mode.ALL ? "message.irondrone.bot.all" : "message.irondrone.bot.on")
                                    ),
                                    true
                                );
                            }
                        }
                    )
                );
        }

        return bot;
    }

    private void inside(List<RadialMenu.Item> out, Player me, GroundVehicle v) {
        Minecraft mc = Minecraft.getInstance();
        int vid = v.getId();
        List<RadialMenu.Seat> seats = seats(v, me);
        if (!(v instanceof SamVehicle sam ? !sam.wheelFirst() : (v instanceof ArmyTruckEntity truck ? truck.seatCount() <= 1 : seats.isEmpty()))) {
            RadialMenu.Item seat = new RadialMenu.Item("swap", tr("seat"));
            seat.run = () -> send(vid, (byte)8, 0);

            for (RadialMenu.Seat s : seats) {
                seat.choices.add(new RadialMenu.Choice(s.name, s.mine, s.mine || s.free, s.mine ? NOTHING : () -> send(vid, (byte)8, s.arg)));
                if (s.mine) {
                    seat.value = lower(s.name);
                }
            }

            out.add(seat);
        }

        if (v instanceof CommandPostEntity post && post.atConsole(me)) {
            RadialMenu.Item console = new RadialMenu.Item("tower", tr("console"));
            console.run = () -> mc.setScreen(new AirDefenceConsoleScreen(post));
            out.add(console);
        }

        this.deploy(out, me, v);
        if (v instanceof SamVehicle sam && sam.hasConsole() && sam.atConsole(me)) {
            RadialMenu.Item radar = new RadialMenu.Item("radar", tr("radar"));
            radar.value = tr("radar.console");
            radar.run = () -> mc.setScreen(new BukConsoleScreen(sam));
            out.add(radar);
        } else if (v instanceof RadarTruckEntity truck && truck.isRadar()) {
            RadialMenu.Item radar = new RadialMenu.Item("radar", tr("radar"));
            radar.run = () -> mc.setScreen(new RadarScreen(truck));
            out.add(radar);
        }

        if (v instanceof Artillery) {
            RadialMenu.Item panel = new RadialMenu.Item("tune", tr("fire_panel"));
            panel.run = () -> FirePanelScreen.open(v);
            out.add(panel);
        }

        if (ThermalSight.atSight()) {
            RadialMenu.Item thermal = new RadialMenu.Item("camera", tr("thermal"));
            thermal.on = ThermalSight.wanted();
            thermal.keep = true;
            thermal.value = tr(thermal.on ? "on" : "off");
            thermal.run = ThermalSight::flip;
            out.add(thermal);
        }

        if (v instanceof CannonAirDefence gun && gun.operator() == me) {
            RadialMenu.Item lead = new RadialMenu.Item("cross", tr("lead"));
            lead.on = LeadMark.shown;
            lead.keep = true;
            lead.value = tr(lead.on ? "on" : "off");
            lead.run = () -> {
                LeadMark.shown = !LeadMark.shown;
                Notices.show(Component.translatable(LeadMark.shown ? "message.irondrone.lead.on" : "message.irondrone.lead.off"));
            };
            out.add(lead);
        }

        RadialMenu.Item exit = new RadialMenu.Item("exit", tr("exit"));
        exit.run = () -> send(vid, (byte)6, 0);
        out.add(exit);
        if (v instanceof AirDefence d && !(v instanceof TechnicalEntity pickup && pickup.soldier() == null)) {
            out.add(this.bot(d));
        }
    }

    private void deploy(List<RadialMenu.Item> out, Player me, GroundVehicle v) {
        boolean moving = false;
        boolean up;
        Runnable run;
        if (v instanceof SkynexEntity gun) {
            if (gun.operator() != me || !gun.needsDeploying()) {
                return;
            }

            SkynexEntity.Stance stance = gun.stance();
            up = stance != SkynexEntity.Stance.STOWED && stance != SkynexEntity.Stance.STOWING;
            moving = stance != SkynexEntity.Stance.STOWED && stance != SkynexEntity.Stance.DEPLOYED;
            run = () -> SkynexPc.jacks(gun);
        } else if (v instanceof RadarTruckEntity radar) {
            RadarTruckEntity.Stance stance = radar.stance();
            up = stance == RadarTruckEntity.Stance.UP || stance == RadarTruckEntity.Stance.RAISING;
            moving = stance != RadarTruckEntity.Stance.STOWED && stance != RadarTruckEntity.Stance.UP;
            run = () -> RadarClient.toggle(radar);
        } else {
            if (!(v instanceof SamVehicle sam) || !sam.hasConsole() || !sam.atConsole(me)) {
                return;
            }

            up = !sam.stowing() && (sam.called() || sam.stage() == SamVehicle.Stage.UP || sam.stage() == SamVehicle.Stage.RAISING);
            run = () -> send(v.getId(), (byte)4, up ? 0 : 1);
        }

        RadialMenu.Item item = new RadialMenu.Item(up ? "stow" : "alt", tr(up ? "fold" : "deploy"));
        item.on = up;
        item.dim = moving;
        item.keep = true;
        item.value = tr(moving ? "deploy.moving" : (up ? "deploy.up" : "deploy.down"));
        item.run = run;
        out.add(item);
    }

    private int targets(DroneOperatorEntity m) {
        return Util.getMillis() - this.sentAt < 600L ? this.sentTargets : m.targets();
    }

    private void order(DroneOperatorEntity m, int mode, int targets) {
        if (mode >= 0) {
            this.sentTargets = targets;
            this.sentAt = Util.getMillis();
        }

        PacketDistributor.sendToServer(new OperatorPayload(m.getId(), (byte)mode, (byte)targets), new CustomPacketPayload[0]);
    }

    private void unit(List<RadialMenu.Item> out, DroneOperatorEntity m) {
        Strela10Entity.Mode now = m.mode();
        RadialMenu.Item fire = new RadialMenu.Item("bot", tr("unit_fire"));
        fire.keep = true;
        fire.value = lower(modeName(now));

        for (Strela10Entity.Mode mode : MODES) {
            fire.choices.add(new RadialMenu.Choice(modeName(mode), mode == now, true, () -> this.order(m, mode.ordinal(), this.targets(m))));
        }

        out.add(fire);
        RadialMenu.Item take = new RadialMenu.Item("cube", tr("take"));
        take.hold = true;
        take.value = tr("hold");
        take.run = () -> this.order(m, -1, 0);
        out.add(take);
        int targets = this.targets(m);
        int chosen = 0;
        RadialMenu.Item kinds = new RadialMenu.Item("end", tr("targets"));
        kinds.keep = true;
        kinds.pics = true;

        for (FireRules.Category kind : m.kinds()) {
            int bit = 1 << kind.ordinal();
            chosen += (targets & bit) != 0 ? 1 : 0;
            kinds.choices
                .add(
                    new RadialMenu.Choice(
                        Component.translatable("screen.irondrone.console.category_short." + kind.name().toLowerCase(Locale.ROOT)),
                        (targets & bit) != 0,
                        true,
                        () -> this.order(m, m.mode().ordinal(), this.targets(m) ^ bit),
                        picture(kind),
                        false
                    )
                );
        }

        if (m.mobsOffered()) {
            chosen += (targets & 128) != 0 ? 1 : 0;
            kinds.choices
                .add(
                    new RadialMenu.Choice(
                        Component.translatable("screen.irondrone.operator.mobs_short"),
                        (targets & 128) != 0,
                        true,
                        () -> this.order(m, m.mode().ordinal(), this.targets(m) ^ 128),
                        MOBS,
                        false
                    )
                );
        }

        if (!kinds.choices.isEmpty()) {
            kinds.value = Component.translatable("screen.irondrone.operator.count", new Object[]{chosen, kinds.choices.size()});
            boolean every = chosen == kinds.choices.size();
            kinds.choices
                .add(
                    new RadialMenu.Choice(
                        Component.translatable(every ? "screen.irondrone.operator.none" : "screen.irondrone.operator.all"),
                        false,
                        true,
                        () -> this.order(m, m.mode().ordinal(), every ? 0 : m.everyKind()),
                        null,
                        true
                    )
                );
            out.add(kinds);
        }
    }

    private static MunitionTypes picture(FireRules.Category kind) {
        return kind == FireRules.Category.CRUISE ? MunitionTypes.KH101 : kind.types[0];
    }

    private String title() {
        return (this.man != null
                ? this.man.getDisplayName()
                : (this.thing != null ? this.thing.getDisplayName() : (this.vehicle != null ? this.vehicle.getDisplayName() : Component.empty())))
            .getString();
    }

    private String state() {
        List<String> parts = new ArrayList<>();
        Player me = Minecraft.getInstance().player;
        if (this.man != null) {
            parts.add(tr("state.unit." + this.man.mode().name().toLowerCase(Locale.ROOT)).getString());
        } else if (this.vehicle != null && me != null) {
            if (this.seated) {
                for (RadialMenu.Seat seat : seats(this.vehicle, me)) {
                    if (seat.mine) {
                        parts.add(seat.name.getString().toLowerCase(Locale.ROOT));
                    }
                }
            }

            if (this.vehicle instanceof AirDefence d) {
                parts.add(tr("state.ammo", d.ammo(), d.maxAmmo()).getString());
                parts.add(tr("state.bot", lower(modeName(d.mode()))).getString());
            }

            if (this.vehicle.netted()) {
                parts.add(tr("state.net").getString());
            }
        } else if (this.thing instanceof LaunchRampEntity) {
            Entity drone = this.thing.getFirstPassenger();
            parts.add(drone == null ? tr("load.empty").getString() : drone.getDisplayName().getString());
        } else if (this.thing instanceof ContainerEntity container && container.netted()) {
            parts.add(tr("state.net").getString());
        } else if (this.thing != null && pylons(this.thing) > 0) {
            parts.add(tr("state.hung", hung(this.thing), pylons(this.thing)).getString());
        }

        return String.join("  ·  ", parts);
    }

    protected void init() {
        GLFW.glfwSetInputMode(this.minecraft.getWindow().getWindow(), 208897, 212995);
        this.lastX = Double.NaN;
        this.fit();
        this.items = this.build();
    }

    public void removed() {
        Boarding.spend();
        GLFW.glfwSetInputMode(this.minecraft.getWindow().getWindow(), 208897, 212993);
        super.removed();
    }

    public boolean isPauseScreen() {
        return false;
    }

    static boolean held() {
        com.mojang.blaze3d.platform.InputConstants.Key key = Boarding.KEY.getKey();
        long window = Minecraft.getInstance().getWindow().getWindow();
        return key.getType() == Type.MOUSE
            ? GLFW.glfwGetMouseButton(window, key.getValue()) == 1
            : key.getType() == Type.KEYSYM && key.getValue() >= 0 && InputConstants.isKeyDown(window, key.getValue());
    }

    public void tick() {
        if (!this.valid()) {
            this.onClose();
        } else if (!this.pinned && !held()) {
            this.act(true);
        } else {
            this.items = this.build();
            if (this.items.isEmpty()) {
                this.onClose();
            } else {
                Options options = this.minecraft.options;
                long window = this.minecraft.getWindow().getWindow();

                for (KeyMapping key : new KeyMapping[]{options.keyUp, options.keyDown, options.keyLeft, options.keyRight, options.keySprint}) {
                    com.mojang.blaze3d.platform.InputConstants.Key bound = key.getKey();
                    if (bound.getType() == Type.KEYSYM && bound.getValue() >= 0) {
                        key.setDown(InputConstants.isKeyDown(window, bound.getValue()));
                    }
                }
            }
        }
    }

    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (Boarding.KEY.matches(keyCode, scanCode)) {
            if (!this.pinned) {
                this.act(true);
            }

            return true;
        } else {
            return super.keyReleased(keyCode, scanCode, modifiers);
        }
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (Boarding.KEY.matchesMouse(button)) {
            return true;
        } else {
            if (button == 0) {
                this.act(false);
            } else if (button == 1) {
                this.onClose();
            }

            return true;
        }
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (!this.pinned && Boarding.KEY.matchesMouse(button)) {
            this.act(true);
        }

        return true;
    }

    private void act(boolean letGo) {
        this.track();
        RadialMenu.Item item = this.sel >= 0 && this.sel < this.items.size() ? this.items.get(this.sel) : null;
        Runnable run = null;
        if (item != null && !item.dim) {
            if (!item.choices.isEmpty() && this.sub >= 0 && this.sub < item.choices.size()) {
                run = item.choices.get(this.sub).can ? item.choices.get(this.sub).run : null;
            } else if (item.hold) {
                run = this.hold >= 1.0F ? item.run : null;
            } else {
                run = item.run;
            }
        }

        boolean stay = !letGo && (run == null || item.keep) && (!this.pinned || item != null);
        if (run != null && run != NOTHING) {
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }

        if (!stay) {
            this.onClose();
        }

        if (run != null) {
            run.run();
        }
    }

    static int dots(Window window) {
        float tall = window.getHeight();
        float wide = window.getWidth();
        int fits = (int)(Math.min(tall / 440.0F, wide / 560.0F) / 0.8F + 0.001F);
        return Mth.clamp(Math.min(fits, Math.round(tall / 450.0F)), 1, 6);
    }

    static float scale(Window window) {
        return dots(window) * 0.8F;
    }

    static void prompt(GuiGraphics g, String key, String text, float y, boolean can) {
        prompt(g, key, text, y, can, true);
    }

    static void prompt(GuiGraphics g, String key, String text, float y, boolean can, boolean lastStrong) {
        Window window = Minecraft.getInstance().getWindow();
        float gui = (float)window.getGuiScale();
        float u = scale(window);
        float keep = TabletSkin.px;
        int keepDots = TabletSkin.dots;
        TabletSkin.px = 1.0F / u;
        TabletSkin.dots = dots(window);
        g.pose().pushPose();
        g.pose().scale(u / gui, u / gui, 1.0F);
        float d = TabletSkin.dots / u;
        float tall = 15.0F * d;
        float box = Math.max(tall, TabletSkin.measure(key, 13.0F, true) + 8.0F * d);
        int cut = text.lastIndexOf(32);
        String lead = !lastStrong ? text : (cut < 0 ? "" : text.substring(0, cut + 1));
        String last = !lastStrong ? "" : (cut < 0 ? text : text.substring(cut + 1));
        float leadW = lead.isEmpty() ? 0.0F : TabletSkin.measure(lead, 13.0F, false) + (last.isEmpty() ? 0.0F : d);
        float wide = box + 6.0F * d + leadW + TabletSkin.measure(last, 13.0F, true);
        float x = Math.round((window.getWidth() / u - wide) / 2.0F * u) / u;
        float top = Math.round((y * gui / u - tall / 2.0F) * u) / u;
        float cy = top + tall / 2.0F;
        int ink = can ? -328966 : 1895496442;
        int shade = can ? -939524096 : 1409286144;
        frame(g, x + d, top + d, box, tall, 3.5F * d, d, shade);
        TabletSkin.round(g, x + d / 2.0F, top + d / 2.0F, box - d, tall - d, 3.0F * d, can ? 1493172224 : 637534208);
        frame(g, x, top, box, tall, 3.5F * d, d, ink);
        TabletSkin.center(g, key, x + box / 2.0F + d / 2.0F, cy, 13.0F, ink, box);
        float tx = x + box + 6.0F * d;
        TabletSkin.text(g, lead, tx + d, cy + d, 13.0F, shade, 0.0F, 900.0F, false);
        TabletSkin.text(g, lead, tx, cy, 13.0F, ink, 0.0F, 900.0F, false);
        TabletSkin.text(g, last, tx + leadW + d, cy + d, 13.0F, shade, 0.0F, 900.0F, true);
        TabletSkin.text(g, last, tx + leadW, cy, 13.0F, ink, 0.0F, 900.0F, true);
        g.pose().popPose();
        TabletSkin.px = keep;
        TabletSkin.dots = keepDots;
    }

    static void frame(GuiGraphics g, float x, float y, float w, float h, float r, float width, int color) {
        int turn = 5;
        int n = 4 * (turn + 1);
        int clear = color & 16777215;
        float f = TabletSkin.px / 2.0F;
        float in = Math.max(0.01F, r - width);
        float[] ox = new float[n];
        float[] oy = new float[n];
        float[] ix = new float[n];
        float[] iy = new float[n];
        float[] nx = new float[n];
        float[] ny = new float[n];
        int c = 0;

        for (int p = 0; c < 4; c++) {
            float cx = c != 0 && c != 3 ? x + r : x + w - r;
            float cy = c < 2 ? y + h - r : y + r;

            for (int k = 0; k <= turn; p++) {
                float a = (c + (float)k / turn) * (float) (Math.PI / 2);
                nx[p] = Mth.cos(a);
                ny[p] = Mth.sin(a);
                ox[p] = cx + nx[p] * r;
                oy[p] = cy + ny[p] * r;
                ix[p] = cx + nx[p] * in;
                iy[p] = cy + ny[p] * in;
                k++;
            }
        }

        for (int p = 0; p < n; p++) {
            int q = (p + 1) % n;
            float fxp = nx[p] * f;
            float fyp = ny[p] * f;
            float fxq = nx[q] * f;
            float fyq = ny[q] * f;
            Geom.quad(g, ix[p] - fxp, iy[p] - fyp, ix[q] - fxq, iy[q] - fyq, ix[q] + fxq, iy[q] + fyq, ix[p] + fxp, iy[p] + fyp, clear, clear, color, color);
            Geom.quad(g, ix[p] + fxp, iy[p] + fyp, ix[q] + fxq, iy[q] + fyq, ox[q] - fxq, oy[q] - fyq, ox[p] - fxp, oy[p] - fyp, color, color, color, color);
            Geom.quad(g, ox[p] - fxp, oy[p] - fyp, ox[q] - fxq, oy[q] - fyq, ox[q] + fxq, oy[q] + fyq, ox[p] + fxp, oy[p] + fyp, color, color, clear, clear);
        }
    }

    private void fit() {
        Window window = this.minecraft.getWindow();
        this.u = scale(window);
        this.w = window.getWidth() / this.u;
        this.h = window.getHeight() / this.u;
    }

    private void track() {
        double x = this.minecraft.mouseHandler.xpos();
        double y = this.minecraft.mouseHandler.ypos();
        if (!Double.isNaN(this.lastX)) {
            this.mx = this.mx + (float)((x - this.lastX) / this.u);
            this.my = this.my + (float)((y - this.lastY) / this.u);
            float far = Mth.sqrt(this.mx * this.mx + this.my * this.my);
            float most = 422.0F;
            if (far > most) {
                this.mx *= most / far;
                this.my *= most / far;
            }

            this.mx = Mth.clamp(this.mx, 8.0F - this.w / 2.0F, this.w / 2.0F - 8.0F);
            this.my = Mth.clamp(this.my, 8.0F - this.h / 2.0F, this.h / 2.0F - 8.0F);
        }

        this.lastX = x;
        this.lastY = y;
        this.pick();
        long now = Util.getMillis();
        if (this.sel != this.holdOn) {
            this.holdOn = this.sel;
            this.holdSince = now;
        }

        RadialMenu.Item item = this.sel >= 0 && this.sel < this.items.size() ? this.items.get(this.sel) : null;
        this.hold = item != null && item.hold && !item.dim ? Mth.clamp((float)(now - this.holdSince) / 800.0F, 0.0F, 1.0F) : 0.0F;
    }

    private float angle(int i) {
        return (float) (-Math.PI / 2) + i * (float) (Math.PI * 2) / this.items.size();
    }

    private float[] spot(int i, float step, float room) {
        int n = this.items.size();
        int near = Math.min(i, (n - i) % n);
        RadialMenu.Item one = this.items.get(near);
        RadialMenu.Item two = this.items.get((n - near) % n);
        String key = n
            + ":"
            + near
            + ":"
            + TabletSkin.dots
            + ":"
            + one.name.getString()
            + "\n"
            + one.value.getString()
            + "\n"
            + two.name.getString()
            + "\n"
            + two.value.getString();
        float[] at = this.spots.get(key);
        if (at == null) {
            if (this.spots.size() > 64) {
                this.spots.clear();
            }

            at = place(one, two, this.angle(near), step / 2.0F, room);
            this.spots.put(key, at);
        }

        return i == near ? at : new float[]{-at[0], at[1]};
    }

    private static float[] place(RadialMenu.Item one, RadialMenu.Item two, float a, float half, float room) {
        boolean valued = !one.value.getString().isEmpty() || !two.value.getString().isEmpty();
        float rise = valued ? 17.0F : 9.0F;
        float name = Math.max(TabletSkin.measure(one.name.getString(), 13.0F, true), TabletSkin.measure(two.name.getString(), 13.0F, true));
        float value = Math.max(TabletSkin.measure(one.value.getString(), 11.5F, false), TabletSkin.measure(two.value.getString(), 11.5F, false));
        float[][] rows = valued
            ? new float[][]{{13.0F, -13.0F, 13.0F}, {Math.min(room, name) / 2.0F, 21.0F, 31.0F}, {Math.min(room, value) / 2.0F, 37.0F, 47.0F}}
            : new float[][]{{13.0F, -13.0F, 13.0F}, {Math.min(room, name) / 2.0F, 21.0F, 31.0F}};
        float c = Mth.cos(a);
        float s = Mth.sin(a);
        float c0 = Mth.cos(a - half);
        float s0 = Mth.sin(a - half);
        float c1 = Mth.cos(a + half);
        float s1 = Mth.sin(a + half);
        boolean sides = half < 1.5807964F;
        int across = one == two ? 0 : 60;
        float best = -Float.MAX_VALUE;
        float[] out = new float[]{c * 109.0F, s * 109.0F - rise};

        for (float rho = 70.0F; rho <= 148.0F; rho++) {
            for (int k = 0; k <= across; k++) {
                float tau = (k % 2 == 0 ? 1 : -1) * ((k + 1) / 2);
                float x = c * rho - s * tau;
                float top = s * rho + c * tau - rise;
                float clear = Float.MAX_VALUE;

                for (float[] r : rows) {
                    float nx = Mth.clamp(0.0F, x - r[0], x + r[0]);
                    float ny = Mth.clamp(0.0F, top + r[1], top + r[2]);
                    clear = Math.min(clear, Mth.sqrt(nx * nx + ny * ny) - 56.0F);

                    for (int q = 0; q < 4; q++) {
                        float qx = x + (q % 2 == 0 ? -r[0] : r[0]);
                        float qy = top + (q < 2 ? r[1] : r[2]);
                        clear = Math.min(clear, 162.0F - Mth.sqrt(qx * qx + qy * qy));
                        if (sides) {
                            clear = Math.min(clear, Math.min(c0 * qy - s0 * qx, qx * s1 - qy * c1) - 3.0F);
                        }
                    }
                }

                float score = Math.min(clear, 6.0F) + 4.0F * Math.min(clear - 2.0F, 0.0F) - 0.3F * Mth.sqrt((rho - 109.0F) * (rho - 109.0F) + tau * tau);
                if (score > best + 0.001F) {
                    best = score;
                    out[0] = x;
                    out[1] = top;
                }
            }
        }

        return out;
    }

    private RadialMenu.Fan fan(int i) {
        RadialMenu.Item item = this.items.get(i);
        int m = item.choices.size();
        float a = this.angle(i);
        float wide = 0.0F;

        for (RadialMenu.Choice c : item.choices) {
            wide = Math.max(wide, TabletSkin.measure(c.name.getString(), 13.0F, true));
        }

        wide = Mth.ceil(wide) + (item.pics ? (item.marks ? 87 : 67) : (item.marks ? 44 : 28));
        float co = Mth.cos(a);
        float si = Mth.sin(a);
        float out = 174.0F;
        float[] xs = new float[m];
        float[] ys = new float[m];
        if (Math.abs(co) >= 0.5F) {
            int side = co > 0.0F ? 1 : -1;
            float pitch = 36.0F;
            float y0 = si * 176.0F - (m - 1) / 2.0F * pitch;
            float x = 0.0F;
            y0 = Math.max(23.0F - this.h / 2.0F, Math.min(y0, this.h / 2.0F - 8.0F - 15.0F - (m - 1) * pitch));

            for (int j = 0; j < m; j++) {
                float near = Math.max(0.0F, Math.abs(y0 + j * pitch) - 15.0F);
                x = Math.max(x, Mth.sqrt(Math.max(0.0F, out * out - near * near)));
            }

            for (int j = 0; j < m; j++) {
                xs[j] = side * (x + wide / 2.0F);
                ys[j] = y0 + j * pitch;
            }

            return new RadialMenu.Fan(a, wide, true, side, pitch, y0, y0 + (m - 1) * pitch, xs, ys);
        } else {
            int side = si > 0.0F ? 1 : -1;
            float pitch = wide + 6.0F;
            float x0 = co * 176.0F - (m - 1) / 2.0F * pitch;
            float y = 0.0F;

            for (int j = 0; j < m; j++) {
                float near = Math.max(0.0F, Math.abs(x0 + j * pitch) - wide / 2.0F);
                y = Math.max(y, Mth.sqrt(Math.max(0.0F, out * out - near * near)));
            }

            for (int j = 0; j < m; j++) {
                xs[j] = x0 + j * pitch;
                ys[j] = side * (y + 15.0F);
            }

            return new RadialMenu.Fan(a, wide, false, side, pitch, x0, x0 + (m - 1) * pitch, xs, ys);
        }
    }

    private void pick() {
        int n = this.items.size();
        if (n == 0) {
            this.sel = this.sub = -1;
        } else {
            float far = Mth.sqrt(this.mx * this.mx + this.my * this.my);
            if (this.sel >= 0 && this.sel < n && !this.items.get(this.sel).choices.isEmpty() && !this.items.get(this.sel).dim && far > 167.0F) {
                RadialMenu.Fan f = this.fan(this.sel);
                float along = f.col ? this.my : this.mx;
                float across = (f.col ? this.mx : this.my) * f.side;
                if (across > 30.0F && along >= f.lo - f.pitch / 2.0F - 10.0F && along <= f.hi + f.pitch / 2.0F + 10.0F) {
                    this.sub = Mth.clamp(Math.round((along - f.lo) / f.pitch), 0, this.items.get(this.sel).choices.size() - 1);
                    return;
                }
            }

            this.sub = -1;
            if (far < 48.0F) {
                this.sel = -1;
            } else {
                float turn = Mth.positiveModulo((float)Mth.atan2(this.my, this.mx) - (float) (-Math.PI / 2), (float) (Math.PI * 2));
                this.sel = Math.round(turn / ((float) (Math.PI * 2) / n)) % n;
            }
        }
    }

    private float ease(String what, int i, int j, float target, float rate) {
        return Anim.toward(new RadialMenu.Key(this.id, what, i, j), target, rate);
    }

    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.fit();
        this.track();
        float keep = TabletSkin.px;
        float gui = (float)this.minecraft.getWindow().getGuiScale();
        int keepDots = TabletSkin.dots;
        TabletSkin.px = 1.0F / this.u;
        TabletSkin.dots = dots(this.minecraft.getWindow());
        float in = Anim.out((float)(Util.getMillis() - this.openedAt) / 150.0F);
        float grow = 0.92F + 0.08F * in;
        g.pose().pushPose();
        g.pose().scale(this.u / gui, this.u / gui, 1.0F);
        g.pose().translate(this.w / 2.0F, this.h / 2.0F, 0.0F);
        g.flush();
        g.setColor(1.0F, 1.0F, 1.0F, in);
        int dim = 1107296256;
        int deep = 1711276032;
        int none = 0;
        Geom.quad(
            g, -this.w / 2.0F, -this.h / 2.0F, this.w / 2.0F, -this.h / 2.0F, this.w / 2.0F, this.h / 2.0F, -this.w / 2.0F, this.h / 2.0F, dim, dim, dim, dim
        );
        Geom.quad(
            g,
            -this.w / 2.0F,
            -this.h / 2.0F,
            this.w / 2.0F,
            -this.h / 2.0F,
            this.w / 2.0F,
            -this.h / 2.0F + 170.0F,
            -this.w / 2.0F,
            -this.h / 2.0F + 170.0F,
            deep,
            deep,
            none,
            none
        );
        Geom.quad(
            g,
            -this.w / 2.0F,
            this.h / 2.0F - 130.0F,
            this.w / 2.0F,
            this.h / 2.0F - 130.0F,
            this.w / 2.0F,
            this.h / 2.0F,
            -this.w / 2.0F,
            this.h / 2.0F,
            none,
            none,
            deep,
            deep
        );
        g.pose().pushPose();
        g.pose().scale(grow, grow, 1.0F);
        this.ring(g);
        this.hub(g);
        this.choices(g);
        g.pose().popPose();
        this.header(g);
        this.hints(g);
        this.pointer(g);
        g.flush();
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        g.pose().popPose();
        TabletSkin.px = keep;
        TabletSkin.dots = keepDots;
    }

    private void ring(GuiGraphics g) {
        int n = this.items.size();
        if (this.open.length != n) {
            this.open = new float[n];
        }

        float step = (float) (Math.PI * 2) / n;
        float room = Mth.clamp(218.0F * Mth.sin(Math.min(step, (float) Math.PI) / 2.0F) - 16.0F, 40.0F, 96.0F);
        TabletSkin.glow(g, -178.0F, -172.0F, 356.0F, 356.0F, 178.0F, 36.0F, 939524096);

        for (int i = 0; i < n; i++) {
            RadialMenu.Item item = this.items.get(i);
            float a = this.angle(i);
            float a0 = a - step / 2.0F;
            float a1 = a + step / 2.0F;
            boolean on = this.sel == i;
            float lit = this.ease("lit", i, 0, on && this.sub < 0 && !item.dim ? 1.0F : 0.0F, 22.0F);
            float near = this.ease("near", i, 0, on ? 1.0F : 0.0F, 22.0F);
            float r0 = 56.0F + near;
            float r1 = 162.0F + 4.0F * near;
            sector(g, r0 + 0.5F, r1 - 0.5F, a0, a1, 6.0F, 8.5F, 0.0F, Anim.mix(-1945367540, -328966, lit));
            sector(g, r0 + 0.5F, r1 - 0.5F, a0, a1, 6.0F, 8.5F, 1.0F, Anim.mix(-12961222, item.dim ? -10592674 : -328966, near));
            String value = item.value.getString();
            float[] spot = this.spot(i, step, room);
            float x = spot[0] + Mth.cos(a) * 2.0F * near;
            float top = spot[1] + Mth.sin(a) * 2.0F * near;
            int ink = item.dim ? -9671572 : Anim.mix(-328966, -16185079, lit);
            TabletSkin.icon(g, item.icon, x, top, 27.0F, ink);
            TabletSkin.center(g, item.name.getString(), x, top + 26.0F, 13.0F, ink, room);
            TabletSkin.text(g, value, x, top + 42.0F, 11.5F, item.dim ? -10855846 : Anim.mix(-5526613, -11908534, lit), 0.5F, room, false);
            if (item.on) {
                TabletSkin.glow(g, x + 17.0F - 9.0F, top - 11.0F - 9.0F, 18.0F, 18.0F, 9.0F, 12.0F, TabletSkin.alpha(-1929379841, 1.0F - lit));
                TabletSkin.disc(g, x + 17.0F, top - 11.0F, 3.0F, Anim.mix(-328966, -16185079, lit));
            }

            boolean choosing = on && !item.choices.isEmpty() && !item.dim;
            float k = this.open[i] = this.ease("open", i, 0, choosing ? 1.0F : 0.0F, 20.0F);
            if (!item.choices.isEmpty() && !item.dim && k < 0.98F) {
                arc(g, 170.0F, a - 0.085F, a + 0.085F, 2.5F, TabletSkin.alpha(Anim.mix(-9671572, -328966, near), 1.0F - k));
            }

            if (item.hold && on && this.hold > 0.0F) {
                arc(g, 173.0F, a0 + 0.06F, a0 + 0.06F + (step - 0.12F) * this.hold, 3.0F, -328966);
            }
        }
    }

    private void hub(GuiGraphics g) {
        RadialMenu.Item item = this.sel >= 0 && this.sel < this.items.size() ? this.items.get(this.sel) : null;
        float home = this.ease("hub", 0, 0, this.sel < 0 ? 1.0F : 0.0F, 18.0F);
        TabletSkin.disc(g, 0.0F, 0.0F, 47.5F, -1945367540);
        TabletSkin.ring(g, 0.0F, 0.0F, 47.5F, 1.0F, Anim.mix(-12961222, -9803158, home));
        if (item != null && item.hold && !item.dim) {
            TabletSkin.center(g, tr(this.hold < 1.0F ? "keep" : (this.pinned ? "press" : "release")).getString(), 0.0F, 0.0F, 13.0F, -328966, 80.0F);
            arc(g, 41.0F, (float) (-Math.PI / 2), (float) (-Math.PI / 2) + (float) (Math.PI * 2) * this.hold, 2.5F, -328966);
        } else {
            TabletSkin.icon(g, "close", 0.0F, -9.0F, 20.0F, TabletSkin.alpha(-5526613, 0.45F + 0.55F * home));
            TabletSkin.text(g, tr("cancel").getString(), 0.0F, 14.0F, 11.5F, Anim.mix(-9671572, -2171170, home), 0.5F, 80.0F, false);
        }
    }

    private void choices(GuiGraphics g) {
        for (int i = 0; i < this.items.size(); i++) {
            RadialMenu.Item item = this.items.get(i);
            float k = this.open[i];
            if (!item.choices.isEmpty() && !(k < 0.02F)) {
                RadialMenu.Fan f = this.fan(i);
                float fromX = Mth.cos(f.a) * 162.0F;
                float fromY = Mth.sin(f.a) * 162.0F;
                float t = k * k * (3.0F - 2.0F * k);

                for (int j = 0; j < item.choices.size(); j++) {
                    RadialMenu.Choice c = item.choices.get(j);
                    float lit = this.ease("pill" + i, j, 0, this.sel == i && this.sub == j && c.can ? 1.0F : 0.0F, 24.0F);
                    float x = Mth.lerp(t, fromX, f.x[j]);
                    float y = Mth.lerp(t, fromY, f.y[j]);
                    float x0 = x - f.w / 2.0F;
                    TabletSkin.shadow(g, x0, y - 15.0F, f.w, 30.0F, 15.0F, 0.6F * k);
                    TabletSkin.card(
                        g,
                        x0,
                        y - 15.0F,
                        f.w,
                        30.0F,
                        15.0F,
                        TabletSkin.alpha(Anim.mix(-15987700, -328966, lit), k),
                        TabletSkin.alpha(Anim.mix(-12829636, -328966, lit), k)
                    );
                    if (c.plain) {
                        TabletSkin.text(g, c.name.getString(), x, y, 13.0F, TabletSkin.alpha(Anim.mix(-5526613, -16185079, lit), k), 0.5F, f.w - 20.0F, false);
                    } else {
                        float mark = item.pics ? x0 + f.w - 17.0F : x0 + 18.0F;
                        if (item.marks) {
                            if (c.on) {
                                TabletSkin.icon(g, "check", mark, y, 15.0F, TabletSkin.alpha(Anim.mix(-328966, -16185079, lit), k));
                            } else {
                                TabletSkin.ring(g, mark, y, 4.0F, 1.4F, TabletSkin.alpha(Anim.mix(-9671572, -11184811, lit), k));
                            }
                        }

                        if (item.pics) {
                            TabletSkin.round(g, x0 + 4.0F, y - 11.0F, 40.0F, 22.0F, 7.5F, TabletSkin.alpha(Anim.mix(-15000805, -13224394, lit), k));
                            if (c.pic instanceof MunitionTypes type) {
                                TabletSkin.thumbnail(g, type, x0 + 24.0F, y, 36.0F, TabletSkin.alpha(-328966, k));
                            } else if (c.pic instanceof String name) {
                                TabletSkin.munition(g, name, x0 + 24.0F, y, 36.0F, TabletSkin.alpha(-328966, k));
                            } else if (c.pic instanceof String[] rows) {
                                figure(g, rows, x0 + 24.0F, y, TabletSkin.alpha(c.on ? -328966 : -5526613, k));
                            }
                        }

                        int ink = !c.can ? -9671572 : Anim.mix(!c.on && item.marks ? -2171170 : -328966, -16185079, lit);
                        TabletSkin.strong(g, c.name.getString(), x0 + (item.pics ? 53 : (item.marks ? 31 : 14)), y, 13.0F, TabletSkin.alpha(ink, k), f.w);
                    }
                }
            }
        }
    }

    private static void figure(GuiGraphics g, String[] rows, float cx, float cy, int color) {
        float d = Math.max(1, TabletSkin.dots) * TabletSkin.px;
        float x0 = cx - rows[0].length() * d / 2.0F;
        float y0 = cy - rows.length * d / 2.0F;

        for (int r = 0; r < rows.length; r++) {
            for (int c = 0; c < rows[r].length(); c++) {
                if (rows[r].charAt(c) == '#') {
                    float x = x0 + c * d;
                    float y = y0 + r * d;
                    Geom.quad(g, x, y, x + d, y, x + d, y + d, x, y + d, color, color, color, color);
                }
            }
        }
    }

    private void header(GuiGraphics g) {
        String name = this.title();
        String state = this.state();
        float w1 = TabletSkin.measure(name, 14.5F, true);
        float w2 = state.isEmpty() ? 0.0F : TabletSkin.measure(state, 12.5F, false) + 12.0F;
        float wide = Mth.ceil(w1 + w2) + 34;
        float top = Math.max(10.0F - this.h / 2.0F, -258.0F);
        TabletSkin.card(g, -wide / 2.0F, top, wide, 34.0F, 17.0F, -1291319288, 620756991);
        TabletSkin.strong(g, name, -wide / 2.0F + 17.0F, top + 17.0F, 14.5F, -328966, 600.0F);
        TabletSkin.label(g, state, -wide / 2.0F + 17.0F + w1 + 12.0F, top + 17.0F, 12.5F, -5526613, 900.0F);
    }

    private void hints(GuiGraphics g) {
        String key = Boarding.keyName(Boarding.KEY).getString();
        String[] parts = this.pinned
            ? new String[]{tr("hint.pick").getString(), tr("hint.close").getString()}
            : new String[]{tr("hint.release").getString(), tr("hint.click").getString(), tr("hint.cancel").getString()};
        float cap = this.pinned ? 0.0F : Math.max(21.0F, TabletSkin.measure(key, 12.0F, true) + 12.0F);
        float total = (this.pinned ? 0.0F : cap + 7.0F) + (parts.length - 1) * 26;

        for (String part : parts) {
            total += TabletSkin.measure(part, 12.5F, false);
        }

        float x = -total / 2.0F;
        float y = Math.min(284.5F, this.h / 2.0F - 20.0F);
        if (!this.pinned) {
            TabletSkin.card(g, x, y - 10.5F, cap, 21.0F, 6.0F, -435681272, -10855846);
            TabletSkin.center(g, key, x + cap / 2.0F, y, 12.0F, -328966, cap);
            x += cap + 7.0F;
        }

        for (int i = 0; i < parts.length; i++) {
            TabletSkin.label(g, parts[i], x, y + 1.0F, 12.5F, -1090519040, 900.0F);
            TabletSkin.label(g, parts[i], x, y, 12.5F, TabletSkin.alpha(-2171170, 0.9F), 900.0F);
            x += TabletSkin.measure(parts[i], 12.5F, false) + 26.0F;
            if (i < parts.length - 1) {
                TabletSkin.disc(g, x - 13.0F, y, 1.3F, TabletSkin.alpha(-5526613, 0.6F));
            }
        }
    }

    private void pointer(GuiGraphics g) {
        float far = Mth.sqrt(this.mx * this.mx + this.my * this.my);
        if (far > 62.0F) {
            float kx = this.mx / far;
            float ky = this.my / far;
            TabletSkin.line(g, kx * 51.0F, ky * 51.0F, this.mx - kx * 9.0F, this.my - ky * 9.0F, 1.0F, 822083583);
        }

        TabletSkin.disc(g, this.mx, this.my, 8.0F, 788529151);
        TabletSkin.disc(g, this.mx, this.my, 4.5F, -1728053248);
        TabletSkin.disc(g, this.mx, this.my, 3.5F, -328966);
    }

    private static void sector(GuiGraphics g, float r0, float r1, float a0, float a1, float gap, float corner, float stroke, int color) {
        if (color >>> 24 != 0 && !(r1 <= r0)) {
            float cr = Mth.clamp(corner, 0.5F, (r1 - r0) / 2.0F - 0.25F);
            float e = gap / 2.0F + cr;
            float o = (float)Math.asin(Math.min(1.0F, e / (r1 - cr)));
            float i = (float)Math.asin(Math.min(1.0F, e / (r0 + cr)));
            float a0o = a0 + o;
            float a1o = a1 - o;
            float a0i = a0 + i;
            float a1i = a1 - i;
            if (!(a1i <= a0i)) {
                int turn = 4;
                int along = Math.max(2, Mth.ceil((a1 - a0) / 0.07F));
                int n = 2 * (turn + 1) + along + 1;
                int p = 0;
                float[] ox = new float[n];
                float[] oy = new float[n];
                float[] onx = new float[n];
                float[] ony = new float[n];
                float[] ix = new float[n];
                float[] iy = new float[n];
                float[] inx = new float[n];
                float[] iny = new float[n];

                for (int k = 0; k <= turn; p++) {
                    float t = (float)k / turn;
                    float ao = Mth.lerp(t, a0 - (float) (Math.PI / 2), a0o);
                    float ai = Mth.lerp(t, a0 - (float) (Math.PI / 2), a0i - (float) Math.PI);
                    onx[p] = Mth.cos(ao);
                    ony[p] = Mth.sin(ao);
                    ox[p] = Mth.cos(a0o) * (r1 - cr) + onx[p] * cr;
                    oy[p] = Mth.sin(a0o) * (r1 - cr) + ony[p] * cr;
                    inx[p] = Mth.cos(ai);
                    iny[p] = Mth.sin(ai);
                    ix[p] = Mth.cos(a0i) * (r0 + cr) + inx[p] * cr;
                    iy[p] = Mth.sin(a0i) * (r0 + cr) + iny[p] * cr;
                    k++;
                }

                for (int k = 0; k <= along; p++) {
                    float t = (float)k / along;
                    float ao = Mth.lerp(t, a0o, a1o);
                    float ai = Mth.lerp(t, a0i, a1i);
                    onx[p] = Mth.cos(ao);
                    ony[p] = Mth.sin(ao);
                    ox[p] = onx[p] * r1;
                    oy[p] = ony[p] * r1;
                    inx[p] = -Mth.cos(ai);
                    iny[p] = -Mth.sin(ai);
                    ix[p] = -inx[p] * r0;
                    iy[p] = -iny[p] * r0;
                    k++;
                }

                for (int k = 0; k <= turn; p++) {
                    float t = (float)k / turn;
                    float ao = Mth.lerp(t, a1o, a1 + (float) (Math.PI / 2));
                    float ai = Mth.lerp(t, a1i + (float) Math.PI, a1 + (float) (Math.PI / 2));
                    onx[p] = Mth.cos(ao);
                    ony[p] = Mth.sin(ao);
                    ox[p] = Mth.cos(a1o) * (r1 - cr) + onx[p] * cr;
                    oy[p] = Mth.sin(a1o) * (r1 - cr) + ony[p] * cr;
                    inx[p] = Mth.cos(ai);
                    iny[p] = Mth.sin(ai);
                    ix[p] = Mth.cos(a1i) * (r0 + cr) + inx[p] * cr;
                    iy[p] = Mth.sin(a1i) * (r0 + cr) + iny[p] * cr;
                    k++;
                }

                if (stroke > 0.0F) {
                    for (int k = 0; k + 1 < n; k++) {
                        TabletSkin.line(g, ox[k], oy[k], ox[k + 1], oy[k + 1], stroke, color);
                        TabletSkin.line(g, ix[k], iy[k], ix[k + 1], iy[k + 1], stroke, color);
                    }

                    TabletSkin.line(g, ix[0], iy[0], ox[0], oy[0], stroke, color);
                    TabletSkin.line(g, ix[n - 1], iy[n - 1], ox[n - 1], oy[n - 1], stroke, color);
                } else {
                    float f = TabletSkin.px / 2.0F;
                    int clear = color & 16777215;

                    for (int k = 0; k + 1 < n; k++) {
                        int q = k + 1;
                        float oxk = ox[k] - onx[k] * f;
                        float oyk = oy[k] - ony[k] * f;
                        float oxq = ox[q] - onx[q] * f;
                        float oyq = oy[q] - ony[q] * f;
                        float ixk = ix[k] - inx[k] * f;
                        float iyk = iy[k] - iny[k] * f;
                        float ixq = ix[q] - inx[q] * f;
                        float iyq = iy[q] - iny[q] * f;
                        Geom.quad(g, ixk, iyk, ixq, iyq, oxq, oyq, oxk, oyk, color, color, color, color);
                        Geom.quad(
                            g, oxk, oyk, oxq, oyq, ox[q] + onx[q] * f, oy[q] + ony[q] * f, ox[k] + onx[k] * f, oy[k] + ony[k] * f, color, color, clear, clear
                        );
                        Geom.quad(
                            g, ixk, iyk, ixq, iyq, ix[q] + inx[q] * f, iy[q] + iny[q] * f, ix[k] + inx[k] * f, iy[k] + iny[k] * f, color, color, clear, clear
                        );
                    }

                    for (int k = 0; k < n; k += n - 1) {
                        Geom.quad(
                            g,
                            ix[k] - inx[k] * f,
                            iy[k] - iny[k] * f,
                            ox[k] - onx[k] * f,
                            oy[k] - ony[k] * f,
                            ox[k] + onx[k] * f,
                            oy[k] + ony[k] * f,
                            ix[k] + inx[k] * f,
                            iy[k] + iny[k] * f,
                            color,
                            color,
                            clear,
                            clear
                        );
                    }
                }
            }
        }
    }

    static void arc(GuiGraphics g, float r, float a0, float a1, float width, int color) {
        if (!(a1 <= a0) && color >>> 24 != 0) {
            float f = TabletSkin.px / 2.0F;
            float in = r - width / 2.0F;
            float out = r + width / 2.0F;
            int n = Math.max(1, Mth.ceil((a1 - a0) * r / 5.0F));
            int clear = color & 16777215;

            for (int k = 0; k < n; k++) {
                float b0 = Mth.lerp((float)k / n, a0, a1);
                float b1 = Mth.lerp((float)(k + 1) / n, a0, a1);
                float c0 = Mth.cos(b0);
                float s0 = Mth.sin(b0);
                float c1 = Mth.cos(b1);
                float s1 = Mth.sin(b1);
                Geom.quad(
                    g,
                    c0 * (in - f),
                    s0 * (in - f),
                    c1 * (in - f),
                    s1 * (in - f),
                    c1 * (in + f),
                    s1 * (in + f),
                    c0 * (in + f),
                    s0 * (in + f),
                    clear,
                    clear,
                    color,
                    color
                );
                Geom.quad(
                    g,
                    c0 * (in + f),
                    s0 * (in + f),
                    c1 * (in + f),
                    s1 * (in + f),
                    c1 * (out - f),
                    s1 * (out - f),
                    c0 * (out - f),
                    s0 * (out - f),
                    color,
                    color,
                    color,
                    color
                );
                Geom.quad(
                    g,
                    c0 * (out - f),
                    s0 * (out - f),
                    c1 * (out - f),
                    s1 * (out - f),
                    c1 * (out + f),
                    s1 * (out + f),
                    c0 * (out + f),
                    s0 * (out + f),
                    color,
                    color,
                    clear,
                    clear
                );
            }

            if (color >>> 24 == 255) {
                TabletSkin.disc(g, Mth.cos(a0) * r, Mth.sin(a0) * r, width / 2.0F, color);
                TabletSkin.disc(g, Mth.cos(a1) * r, Mth.sin(a1) * r, width / 2.0F, color);
            }
        }
    }

    private record Choice(Component name, boolean on, boolean can, Runnable run, @Nullable Object pic, boolean plain) {
        Choice(Component name, boolean on, boolean can, Runnable run) {
            this(name, on, can, run, null, false);
        }
    }

    private record Fan(float a, float w, boolean col, int side, float pitch, float lo, float hi, float[] x, float[] y) {
    }

    private static final class Item {
        final String icon;
        final Component name;
        final List<RadialMenu.Choice> choices = new ArrayList<>();
        Component value = Component.empty();
        boolean on;
        boolean dim;
        boolean hold;
        boolean keep;
        boolean marks = true;
        boolean pics;
        @Nullable
        Runnable run;

        Item(String icon, Component name) {
            this.icon = icon;
            this.name = name;
        }
    }

    private record Key(int menu, String what, int i, int j) {
    }

    private record Seat(Component name, boolean free, boolean mine, int arg) {
    }
}
