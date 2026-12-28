package io.github.shady1545.ageofdoom.gameplay.test;

import io.github.shady1545.ageofdoom.gameplay.DoomBalance;
import io.github.shady1545.ageofdoom.gameplay.DoomGameplay;
import io.github.shady1545.ageofdoom.gameplay.DoomIds;
import io.github.shady1545.ageofdoom.gameplay.combat.Targeting;
import java.util.List;
import mvhc.core.combat.Combat;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** J1: which defense takes a hit, what it costs and what gets through. */
public final class DefenseTests {
    @GameTest(padding = 24, maxTicks = 120)
    public void barrierStopsPhysicalAndEnergyButNotFire(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer doom = s.doom(4, 1, 2);
        IronGolem golem = s.dummy(EntityTypes.IRON_GOLEM, 4, 1, 6);
        s.after(Stage.READY, () -> {
            doom.setHealth(100.0f);
            Stage.look(doom, golem);
            s.check(Stage.key(doom, DoomIds.MYSTIC_BARRIER, true), "barrier must open");
            s.check(!s.hit(doom, golem, 30.0f, "physical"), "a stopped hit must report no damage");
            s.near(170, Stage.barrier(doom), 0.1, "barrier after 30");
            s.hit(doom, golem, 20.0f, "energy");
            s.near(150, Stage.barrier(doom), 0.1, "two hits in one tick both count, barrier");
            s.near(100, doom.getHealth(), 0.01, "health behind the barrier");
            s.near(0, doom.getDeltaMovement().horizontalDistance(), 0.01, "a stopped hit must not push");
            s.hit(doom, golem, 20.0f, "fire");
            s.check(doom.getHealth() < 100.0f, "fire is neither physical nor energy");
            s.near(150, Stage.barrier(doom), 0.1, "fire must not use up the barrier");
        });
        s.after(Stage.READY + 1, s::done);
    }

    @GameTest(padding = 24, maxTicks = 160)
    public void barrierBreaksAndLetsTheRestThrough(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer doom = s.doom(4, 1, 2);
        IronGolem golem = s.dummy(EntityTypes.IRON_GOLEM, 4, 1, 6);
        s.after(Stage.READY, () -> {
            doom.setHealth(100.0f);
            Stage.look(doom, golem);
            Stage.key(doom, DoomIds.MYSTIC_BARRIER, true);
            s.hit(doom, golem, 190.0f, "physical");
            s.near(100, doom.getHealth(), 0.01, "health after 190 of 200");
            Stage.key(doom, DoomIds.MYSTIC_BARRIER, true); // off
        });
        s.after(Stage.READY + 45, () -> {
            s.check(Stage.barrier(doom) < 11, () -> "switching it off must not refill it, was " + Stage.barrier(doom));
            s.check(Stage.key(doom, DoomIds.MYSTIC_BARRIER, true), "barrier must open again");
            s.hit(doom, golem, 60.0f, "magic");
            s.check(!DoomGameplay.MYSTIC_BARRIER.isOpen(doom), "it must be broken");
            float lost = 100.0f - doom.getHealth();
            s.check(lost > 5.0f && lost < 50.0f, () -> "about 50 before armor must get through, lost " + lost);
            s.check(Stage.cooldown(doom, DoomIds.MYSTIC_BARRIER) > 250, "breaking has the long cooldown");
        });
        s.after(Stage.READY + 47, s::done);
    }

    @GameTest(padding = 24, maxTicks = 120)
    public void guardStopsTheFirstFrontalHitOnly(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer doom = s.doom(4, 1, 4);
        IronGolem front = s.dummy(EntityTypes.IRON_GOLEM, 4, 1, 8);
        IronGolem back = s.dummy(EntityTypes.IRON_GOLEM, 4, 1, 0);
        s.after(Stage.READY, () -> {
            doom.setHealth(100.0f);
            Stage.look(doom, front);
            s.check(Stage.press(doom, DoomIds.ABSOLUTE_GUARD), "guard must start");
            s.hit(doom, back, 10.0f, "physical");
            float afterBack = doom.getHealth();
            s.check(afterBack < 100.0f, "a hit from behind must land");
            s.check(DoomGameplay.ABSOLUTE_GUARD.open(doom), "a hit from behind must not use up the guard");
            s.hit(doom, front, 500.0f, "explosion");
            s.near(afterBack, doom.getHealth(), 0.01, "any strength and type from the front, health");
            s.check(!DoomGameplay.ABSOLUTE_GUARD.open(doom), "one hit uses up the guard");
            s.check(Stage.cooldown(doom, DoomIds.ABSOLUTE_GUARD) <= DoomBalance.GUARD_SUCCESS_COOLDOWN, "success has the short cooldown");
        });
        s.after(Stage.READY + 24, () -> {
            float before = doom.getHealth();
            s.hit(doom, front, 20.0f, "physical");
            s.check(doom.getHealth() < before, "the next hit must land");
            s.done();
        });
    }

    @GameTest(padding = 24, maxTicks = 120)
    public void guardWindowIsShort(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer doom = s.doom(4, 1, 4);
        IronGolem golem = s.dummy(EntityTypes.IRON_GOLEM, 4, 1, 8);
        s.after(Stage.READY, () -> {
            doom.setHealth(100.0f);
            Stage.look(doom, golem);
            Stage.press(doom, DoomIds.ABSOLUTE_GUARD);
        });
        s.after(Stage.READY + DoomBalance.GUARD_WINDOW + 2, () -> {
            s.hit(doom, golem, 20.0f, "physical");
            s.check(doom.getHealth() < 100.0f, "too late must hurt");
            s.check(Stage.cooldown(doom, DoomIds.ABSOLUTE_GUARD) > 60, "a miss has the long cooldown");
            s.done();
        });
    }

    /** Guard before Counter before Barrier, and each hit is paid by one of them. */
    @GameTest(padding = 24, maxTicks = 120)
    public void defensesAnswerInOrderAndPayOnce(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer doom = s.doom(4, 1, 4);
        IronGolem golem = s.dummy(EntityTypes.IRON_GOLEM, 4, 1, 8);
        s.after(Stage.READY, () -> {
            doom.setHealth(100.0f);
            Stage.look(doom, golem);
            Combat.input(doom, Combat.GUARD_DOWN, 0.0f, 0.0f); // Core's own guard is up as well
            Stage.key(doom, DoomIds.MYSTIC_BARRIER, true);
            Stage.press(doom, DoomIds.ENERGY_COUNTER);
            Stage.press(doom, DoomIds.ABSOLUTE_GUARD);

            s.hit(doom, golem, 12.0f, "energy");
            s.check(!DoomGameplay.ABSOLUTE_GUARD.open(doom), "1st energy hit belongs to the guard");
            s.near(200, Stage.barrier(doom), 0.01, "barrier after the guard's hit");

            s.hit(doom, golem, 12.0f, "energy");
            s.near(200, Stage.barrier(doom), 0.01, "2nd energy hit belongs to the counter, barrier");

            s.hit(doom, golem, 12.0f, "physical");
            s.near(188, Stage.barrier(doom), 0.01, "physical hit belongs to the barrier");

            s.near(100, doom.getHealth(), 0.01, "health");
            s.near(100, Combat.state(doom).stamina, 0.01, "Core's guard must not pay for any of them, stamina");
            Combat.input(doom, Combat.GUARD_UP, 0.0f, 0.0f);
        });
        s.after(Stage.READY + 15, () -> {
            s.near(88, golem.getHealth(), 0.6, "only the counter's hit goes back, golem health");
            s.done();
        });
    }

    @GameTest(padding = 24, maxTicks = 120)
    public void coresGuardStillWorksForDoom(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer doom = s.doom(4, 1, 4);
        IronGolem golem = s.dummy(EntityTypes.IRON_GOLEM, 4, 1, 8);
        s.after(Stage.READY, () -> {
            doom.setHealth(100.0f);
            Stage.look(doom, golem);
            Combat.input(doom, Combat.GUARD_DOWN, 0.0f, 0.0f);
        });
        s.after(Stage.READY + 15, () -> {
            s.hit(doom, golem, 10.0f, "physical");
            s.near(100, doom.getHealth(), 0.01, "health behind Core's guard");
            s.check(Combat.state(doom).stamina < 100.0f, "without our defenses Core's guard pays as usual");
            Combat.input(doom, Combat.GUARD_UP, 0.0f, 0.0f);
            s.done();
        });
    }

    /** A weaker hit right after a stronger one does nothing in vanilla. It must not cost the barrier anything. */
    @GameTest(padding = 24, maxTicks = 120)
    public void harmlessHitsAreNotPaidFor(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer doom = s.doom(4, 1, 4);
        IronGolem golem = s.dummy(EntityTypes.IRON_GOLEM, 4, 1, 8);
        s.after(Stage.READY, () -> {
            doom.setHealth(100.0f);
            s.hit(doom, golem, 20.0f, "physical");
            Stage.key(doom, DoomIds.MYSTIC_BARRIER, true);
            s.hit(doom, golem, 5.0f, "physical");
            s.near(200, Stage.barrier(doom), 0.01, "barrier");
            s.done();
        });
    }

    @GameTest(padding = 24, maxTicks = 120)
    public void counterReturnsEnergyToItsAttackerOnce(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer doom = s.doom(4, 1, 2);
        IronGolem attacker = s.dummy(EntityTypes.IRON_GOLEM, 4, 1, 9);
        IronGolem bystander = s.dummy(EntityTypes.IRON_GOLEM, 7, 1, 4);
        s.after(Stage.READY, () -> {
            doom.setHealth(100.0f);
            Stage.look(doom, bystander);
            Stage.press(doom, DoomIds.ENERGY_COUNTER);
            s.hit(doom, attacker, 15.0f, "energy");
            s.hit(doom, attacker, 10.0f, "electric");
            s.near(100, doom.getHealth(), 0.01, "energy is absorbed, health");
            s.hit(doom, attacker, 10.0f, "physical");
            s.check(doom.getHealth() < 100.0f, "fists are not energy");
        });
        s.after(Stage.READY + 20, () -> {
            float lost = 100.0f - attacker.getHealth();
            // Core scales a hit by the body zone its attacker looked at. The scaled amount is what comes back.
            s.check(List.of(0.75f, 0.8f, 1.0f, 1.6f).stream().anyMatch(zone -> Math.abs(lost - 25.0f * zone) < 0.6f),
                    () -> "15 + 10 must come back together, attacker lost " + lost);
            s.near(100, bystander.getHealth(), 0.01, "bystander health");
            s.done();
        });
    }

    @GameTest(padding = 24, maxTicks = 160)
    public void twoCountersDoNotPlayPingPong(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer a = s.doom(4, 1, 1);
        ServerPlayer b = s.doom(4, 1, 8);
        s.after(Stage.READY, () -> {
            a.setHealth(100.0f);
            b.setHealth(100.0f);
            Stage.press(a, DoomIds.ENERGY_COUNTER);
            Stage.press(b, DoomIds.ENERGY_COUNTER);
            s.hit(a, b, 40.0f, "magic");
        });
        s.after(Stage.READY + 40, () -> {
            s.near(100, a.getHealth(), 0.01, "first Doom, health");
            s.near(100, b.getHealth(), 0.01, "second Doom absorbs the returned energy, health");
            s.done();
        });
    }

    @GameTest(padding = 24, maxTicks = 120)
    public void energyWithoutAnAttackerIsOnlyAbsorbed(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer doom = s.doom(4, 1, 2);
        IronGolem golem = s.dummy(EntityTypes.IRON_GOLEM, 4, 1, 6);
        s.after(Stage.READY, () -> {
            doom.setHealth(100.0f);
            Stage.press(doom, DoomIds.ENERGY_COUNTER);
            doom.hurtServer(s.level, s.level.damageSources().lightningBolt(), 20.0f);
            s.near(100, doom.getHealth(), 0.01, "lightning is electric energy, health");
        });
        s.after(Stage.READY + 20, () -> {
            s.near(100, golem.getHealth(), 0.01, "nobody else is hit, golem health");
            s.done();
        });
    }

    /** Real arrows, not simulated damage: first into the raised hand, then into the barrier. */
    @GameTest(padding = 24, maxTicks = 160)
    public void arrowsBounceOffGuardAndBarrier(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer doom = s.doom(4, 1, 2);
        Vec3 from = s.at(4, 2.3, 9);
        Runnable shoot = () -> {
            Arrow arrow = new Arrow(s.level, from.x, from.y, from.z, new ItemStack(Items.ARROW), null);
            arrow.setDeltaMovement(Targeting.center(doom).add(0.0, 0.2, 0.0).subtract(from).normalize().scale(2.0));
            s.level.addFreshEntity(arrow);
        };
        s.after(Stage.READY, () -> {
            doom.setHealth(100.0f);
            Stage.look(doom, from);
            Stage.press(doom, DoomIds.ABSOLUTE_GUARD);
            shoot.run();
        });
        s.after(Stage.READY + 9, () -> {
            s.check(!DoomGameplay.ABSOLUTE_GUARD.open(doom), "the arrow must use up the guard");
            s.near(100, doom.getHealth(), 0.01, "health after the guarded arrow");
            Stage.key(doom, DoomIds.MYSTIC_BARRIER, true);
            shoot.run();
        });
        s.after(Stage.READY + 20, () -> {
            s.check(Stage.barrier(doom) < 200.0, "the arrow must cost the barrier something");
            s.near(100, doom.getHealth(), 0.01, "health behind the barrier");
            s.done();
        });
    }

    /** Damage from another hero's ability, which Core's own graph events do not report. */
    @GameTest(padding = 24, maxTicks = 160)
    public void counterReturnsAnotherDoomsBolt(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer attacker = s.doom(4, 1, 0);
        ServerPlayer target = s.doom(4, 1, 9);
        s.after(Stage.READY, () -> {
            attacker.setHealth(100.0f);
            target.setHealth(100.0f);
            Stage.look(attacker, target);
            Stage.key(attacker, DoomIds.MYSTIC_BOLT, true);
        });
        s.after(Stage.READY + 32, () -> {
            Stage.press(target, DoomIds.ENERGY_COUNTER);
            Stage.look(attacker, target);
            Stage.key(attacker, DoomIds.MYSTIC_BOLT, false);
        });
        s.after(Stage.READY + 60, () -> {
            s.near(100, target.getHealth(), 0.01, "the bolt is absorbed, health of the target");
            s.check(attacker.getHealth() < 100.0f, "the bolt's energy must hit the one who threw it");
            s.done();
        });
    }
}
