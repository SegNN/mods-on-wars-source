package com.irondrone.test;

import com.irondrone.entity.CommandPostEntity;
import com.irondrone.entity.FireRules;
import com.irondrone.entity.GepardEntity;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.MunitionTypes;
import com.irondrone.mission.AirDefenceKills;
import com.irondrone.registry.ModEntities;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("irondrone")
@PrefixGameTestTemplate(false)
public class FireRulesTests {
    private static GepardEntity gepard(GameTestHelper helper, FireRules rules) {
        GepardEntity gepard = (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(helper.getLevel());
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(48, 1, 48)));
        gepard.moveTo(site.x, site.y, site.z, 0.0F, 0.0F);
        gepard.setRules(rules);
        helper.getLevel().addFreshEntity(gepard);
        return gepard;
    }

    private static GuidedMunition geran(GameTestHelper helper, Vec3 start, Vec3 to) {
        GuidedMunition drone = (GuidedMunition)((EntityType)ModEntities.GERAN2.get()).create(helper.getLevel());
        drone.moveTo(start.x, start.y, start.z, -45.0F, 0.0F);
        helper.getLevel().addFreshEntity(drone);
        drone.launch(List.of(), to, 20.0, UUID.randomUUID());
        return drone;
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 200,
        batch = "fireRulesLeave",
        skyAccess = true
    )
    public static void crewLeavesAKindItIsToldToLeave(GameTestHelper helper) {
        GepardEntity gepard = gepard(helper, FireRules.DEFAULT.toggled(MunitionTypes.GERAN2));
        GuidedMunition drone = geran(
            helper, Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 1, 4))), Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2000, 1, 2000)))
        );
        helper.runAtTickTime(
            45L,
            () -> {
                helper.assertTrue(
                    drone.isFlying(),
                    "the Geran-2 came down: "
                        + drone.getState()
                        + ", the Gepard fired "
                        + (640 - gepard.ammo())
                        + " rounds, it at "
                        + drone.position().subtract(gepard.position())
                );
                helper.assertTrue(gepard.ammo() == 640, "the Gepard fired at a Geran-2 it was told to leave: " + (640 - gepard.ammo()) + " rounds");
                drone.discard();
                helper.succeed();
            }
        );
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 20,
        batch = "fireRulesHold"
    )
    public static void thriftyCrewHoldsFireTillTheDroneIsNear(GameTestHelper helper) {
        GepardEntity gepard = gepard(helper, FireRules.DEFAULT.withEconomy(FireRules.Economy.STRICT));
        double reach = 800.0;
        helper.assertTrue(gepard.holdFire(reach * 0.7), "strictly sparing rounds, it would fire at a drone 70% of its reach out");
        helper.assertFalse(gepard.holdFire(reach * 0.4), "strictly sparing rounds, it would hold fire at a drone near it");
        gepard.setRules(FireRules.DEFAULT.withEconomy(FireRules.Economy.MEDIUM));
        helper.assertTrue(gepard.holdFire(reach * 0.9), "sparing rounds, it would fire at a drone at the edge of its reach");
        helper.assertFalse(gepard.holdFire(reach * 0.7), "sparing rounds a little, it would hold fire at a drone 70% of its reach out");
        gepard.setRules(FireRules.DEFAULT);
        helper.assertFalse(gepard.holdFire(reach * 0.95), "not sparing rounds, it would hold fire at a drone in its reach");
        gepard.discard();
        helper.succeed();
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 300,
        batch = "fireRulesBursts",
        skyAccess = true
    )
    public static void thriftyCrewFiresShortBursts(GameTestHelper helper) {
        GepardEntity gepard = gepard(helper, FireRules.DEFAULT.withEconomy(FireRules.Economy.STRICT));
        GuidedMunition drone = geran(
            helper, Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 1, 4))), Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2000, 1, 2000)))
        );
        long[] first = new long[]{-1L};
        int[] atFirst = new int[]{0};
        helper.onEachTick(() -> {
            if (first[0] < 0L && gepard.ammo() < 640) {
                first[0] = helper.getTick();
                atFirst[0] = gepard.ammo() + 1;
            }

            if (first[0] >= 0L && helper.getTick() == first[0] + 30L) {
                int fired = atFirst[0] - gepard.ammo();
                helper.assertTrue(fired >= 1 && fired <= 12, "fired " + fired + " rounds in a second and a half sparing rounds, not a short burst");
                drone.discard();
                helper.succeed();
            }
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 40,
        batch = "fireRulesPost"
    )
    public static void commandPostHandsItsRulesToItsVehicles(GameTestHelper helper) {
        CommandPostEntity post = (CommandPostEntity)((EntityType)ModEntities.KAMAZ_KP.get()).create(helper.getLevel());
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(20, 1, 20)));
        post.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(post);
        GepardEntity first = gepard(helper, FireRules.DEFAULT);
        FireRules rules = new FireRules(1 << MunitionTypes.ORION.ordinal(), FireRules.Economy.MEDIUM);
        post.setRules(rules);
        helper.assertTrue(first.rules().equals(rules), "the Gepard did not take the post's rules: " + first.rules());
        GepardEntity[] later = new GepardEntity[]{null};
        helper.runAtTickTime(2L, () -> later[0] = gepard(helper, FireRules.DEFAULT));
        helper.runAtTickTime(20L, () -> {
            helper.assertTrue(later[0].rules().equals(rules), "the Gepard put down later did not take the post's rules: " + later[0].rules());
            helper.succeed();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 20,
        batch = "fireRulesReport"
    )
    public static void reportTalliesTheDayFromEightOClock(GameTestHelper helper) {
        AirDefenceKills kills = AirDefenceKills.get(helper.getLevel().getServer());
        UUID side = UUID.randomUUID();
        List<UUID> of = List.of(side);
        long morning = 171000L;
        kills.record(side, MunitionTypes.GERAN5, morning);
        kills.record(side, MunitionTypes.GERAN5, morning + 20000L);
        int jets = MunitionTypes.GERAN5.ordinal();
        AirDefenceKills.Report today = kills.report(of, morning + 20000L);
        helper.assertTrue(today.today()[jets] == 2 && today.total()[jets] == 2, "two that day: " + Arrays.toString(today.today()));
        AirDefenceKills.Report next = kills.report(of, morning + 24000L);
        helper.assertTrue(
            next.today()[jets] == 0 && next.before()[jets] == 2 && next.total()[jets] == 2,
            "the day after, they are the day before's: " + Arrays.toString(next.before())
        );
        AirDefenceKills.Report later = kills.report(of, morning + 48000L);
        helper.assertTrue(later.before()[jets] == 0 && later.total()[jets] == 2, "two days on, only in all of them");
        helper.succeed();
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 60,
        batch = "fireRulesKill",
        skyAccess = true
    )
    public static void killGoesOnTheReport(GameTestHelper helper) {
        AirDefenceKills kills = AirDefenceKills.get(helper.getLevel().getServer());
        List<UUID> nobody = Collections.singletonList(null);
        int geran = MunitionTypes.GERAN2.ordinal();
        int before = kills.report(nobody, helper.getLevel().getDayTime()).total()[geran];
        GepardEntity gepard = gepard(helper, FireRules.DEFAULT);
        GuidedMunition drone = geran(
            helper, Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 1, 4))), Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(90, 1, 90)))
        );
        helper.runAtTickTime(20L, () -> {
            helper.assertTrue(drone.isFlying(), "the drone is not up");
            drone.intercept(gepard);
            drone.intercept(gepard);
            int after = kills.report(nobody, helper.getLevel().getDayTime()).total()[geran];
            helper.assertTrue(after == before + 1, "the report counts " + (after - before) + " Geran-2s brought down, not one");
            drone.discard();
            gepard.discard();
            helper.succeed();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 10,
        batch = "fireRulesTypes"
    )
    public static void aTypeIsAllItsModels(GameTestHelper helper) {
        FireRules strikeOff = FireRules.DEFAULT.toggled(FireRules.Category.STRIKE);
        helper.assertTrue(
            !strikeOff.engages(MunitionTypes.GERAN2) && !strikeOff.engages(MunitionTypes.GERAN4) && strikeOff.engages(MunitionTypes.GERAN5),
            "letting the strike drones go let go of the wrong ones"
        );
        helper.assertFalse(strikeOff.engages(FireRules.Category.STRIKE), "the strike drones are still taken on");
        FireRules back = strikeOff.toggled(FireRules.Category.STRIKE);
        helper.assertTrue(back.equals(FireRules.DEFAULT), "taken on again, it is not as it was: " + back);
        FireRules oneOff = FireRules.DEFAULT.toggled(MunitionTypes.ORION).toggled(FireRules.Category.RECON);
        helper.assertTrue(oneOff.engages(MunitionTypes.ORION) && oneOff.engages(MunitionTypes.MQ9), "a type half taken on is not all taken on by its button");
        helper.succeed();
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 10,
        batch = "fireRulesTable"
    )
    public static void onlyTheStrelasGoAfterCruiseMissiles(GameTestHelper helper) {
        FireRules rules = FireRules.DEFAULT;

        for (byte gun : new byte[]{1, 2, 3}) {
            rules = rules.toggled(gun, FireRules.Category.CRUISE);
        }

        helper.assertTrue(rules.engages((byte)0, MunitionTypes.BANDEROL), "the Strela leaves cruise missiles");
        helper.assertFalse(rules.engages((byte)1, MunitionTypes.BANDEROL), "the Gepard still goes after cruise missiles");
        helper.assertFalse(rules.engages((byte)3, MunitionTypes.BANDEROL), "the Derivatsiya still goes after them");
        helper.assertTrue(rules.engages((byte)1, MunitionTypes.GERAN2), "the Gepard leaves the strike drones too");
        helper.assertTrue(FireRules.unpack(rules.pack()).equals(rules), "the rules did not come back as they went");
        FireRules old = FireRules.unpack(65599L);
        helper.assertTrue(
            old.engages((byte)3, MunitionTypes.MQ9) && old.economy() == FireRules.Economy.MEDIUM,
            "rules saved before the table did not come back for every kind of vehicle: " + old
        );
        helper.succeed();
    }
}
