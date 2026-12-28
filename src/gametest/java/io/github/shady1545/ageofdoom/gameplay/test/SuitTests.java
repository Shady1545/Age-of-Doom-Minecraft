package io.github.shady1545.ageofdoom.gameplay.test;

import io.github.shady1545.ageofdoom.gameplay.CancelReason;
import io.github.shady1545.ageofdoom.gameplay.DoomGameplay;
import io.github.shady1545.ageofdoom.gameplay.DoomIds;
import io.github.shady1545.ageofdoom.gameplay.core.CoreBridge;
import mvhc.pack.Packs;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Husk;

public final class SuitTests {
    @GameTest(padding = 24, maxTicks = 60)
    public void packHasNoProblems(GameTestHelper helper) {
        helper.assertTrue(Packs.hero(DoomIds.HERO) != null, "hero file is not loaded");
        helper.assertTrue(Packs.issues().stream().noneMatch(i -> i.pack().equals(DoomIds.PACK)), "pack issues: " + Packs.issues());
        helper.succeed();
    }

    @GameTest(padding = 24, maxTicks = 200)
    public void fourPiecesMakeDoomAndKeepTheShareOfHealth(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer p = s.player(4, 1, 4);
        p.getFoodData().setFoodLevel(10); // no natural healing during the test
        p.setHealth(10.0f);
        s.wear(p, 3);
        s.after(Stage.READY, () -> {
            s.check(!CoreBridge.isDoom(p), "three pieces must not be enough");
            s.wear(p, 4);
        });
        s.after(Stage.READY * 2 + 4, () -> {
            s.check(CoreBridge.isDoom(p), "four pieces must be enough");
            s.near(100, p.getMaxHealth(), 0.1, "max health");
            s.check(p.getHealth() >= 50.0f && p.getHealth() <= 51.0f, () -> "half of 20 must become about half of 100, was " + p.getHealth());
            s.near(24, p.getAttributeValue(Attributes.ARMOR), 0.01, "armor");
            s.near(16, p.getAttributeValue(Attributes.ARMOR_TOUGHNESS), 0.01, "toughness");
            s.near(0.8, p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0.01, "knockback resistance");
            p.setHealth(30.0f);
        });
        s.after(Stage.READY * 2 + 10, () -> s.wear(p, 3));
        s.after(Stage.READY * 3 + 14, () -> {
            s.check(!CoreBridge.isDoom(p), "taking off one piece must end the hero");
            s.near(20, p.getMaxHealth(), 0.1, "max health without the suit");
            s.check(p.getHealth() <= 6.5f, () -> "30 of 100 must not become a full 20, was " + p.getHealth());
            s.wear(p, 4);
        });
        s.after(Stage.READY * 5, () -> {
            s.check(p.getHealth() <= 31.0f, () -> "changing the suit must not heal, was " + p.getHealth());
            s.done();
        });
    }

    @GameTest(padding = 24, maxTicks = 200)
    public void energyAndCooldownSurviveASuitChange(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer doom = s.doom(4, 1, 4);
        s.after(Stage.READY, () -> {
            s.near(250, Stage.energy(doom), 0.1, "full energy");
            s.check(Stage.press(doom, DoomIds.MYSTIC_BLAST), "blast must start");
            s.near(200, Stage.energy(doom), 0.1, "energy after blast");
        });
        s.after(Stage.READY + 20, () -> s.wear(doom, 3));
        s.after(Stage.READY + 30, () -> s.wear(doom, 4));
        s.after(Stage.READY + 40, () -> {
            s.check(Stage.energy(doom) < 230, () -> "energy was refilled by changing the suit: " + Stage.energy(doom));
            s.check(Stage.cooldown(doom, DoomIds.MYSTIC_BLAST) > 150, "cooldown was reset by changing the suit");
            s.done();
        });
    }

    /** Everything open at once, then every reason that closes it. Nothing may be launched or thrown by closing. */
    @GameTest(padding = 24, maxTicks = 200)
    public void losingTheSuitClosesEverything(GameTestHelper helper) {
        this.closes(helper, (s, doom) -> s.wear(doom, 3), true);
    }

    @GameTest(padding = 24, maxTicks = 200)
    public void deathClosesEverything(GameTestHelper helper) {
        this.closes(helper, (s, doom) -> doom.die(s.level.damageSources().genericKill()), false);
    }

    @GameTest(padding = 24, maxTicks = 200)
    public void leavingClosesEverything(GameTestHelper helper) {
        this.closes(helper, Stage::leave, false);
    }

    @GameTest(padding = 24, maxTicks = 200)
    public void explicitCancelClosesEverythingTwice(GameTestHelper helper) {
        this.closes(helper, (s, doom) -> {
            DoomGameplay.cancelAll(doom, CancelReason.DIMENSION);
            DoomGameplay.cancelAll(doom, CancelReason.DIMENSION);
        }, false);
    }

    private interface Closer {
        void close(Stage s, ServerPlayer doom);
    }

    private void closes(GameTestHelper helper, Closer closer, boolean checkHusk) {
        Stage s = new Stage(helper);
        ServerPlayer doom = s.doom(4, 1, 2);
        Husk husk = s.dummy(EntityTypes.HUSK, 4, 1, 7);
        s.after(Stage.READY, () -> {
            Stage.look(doom, husk);
            Stage.key(doom, DoomIds.MYSTIC_BARRIER, true);
            Stage.press(doom, DoomIds.DARK_SHROUD);
            Stage.press(doom, DoomIds.ENERGY_COUNTER);
            Stage.key(doom, DoomIds.DOOMS_GRASP, true);
            Stage.key(doom, DoomIds.MYSTIC_BOLT, true);
            s.check(DoomGameplay.MYSTIC_BOLT.charging(doom.getUUID()), "bolt must charge");
            s.check(DoomGameplay.DOOMS_GRASP.held(doom.getUUID()) == husk, "husk must be held");
            s.check(DoomGameplay.MYSTIC_BARRIER.isOpen(doom) && DoomGameplay.DARK_SHROUD.open(doom) && DoomGameplay.ENERGY_COUNTER.open(doom), "all must be open");
        });
        float[] health = new float[1];
        s.after(Stage.READY + 6, () -> {
            health[0] = husk.getHealth();
            closer.close(s, doom);
        });
        s.after(Stage.READY + 9, () -> {
            s.check(!DoomGameplay.MYSTIC_BOLT.charging(doom.getUUID()), "charge left open");
            s.check(DoomGameplay.MYSTIC_BOLT.flying(s.level).stream().noneMatch(f -> f.owner().equals(doom.getUUID())), "closing must not launch a bolt");
            s.check(DoomGameplay.DOOMS_GRASP.held(doom.getUUID()) == null, "grip left open");
            s.check(!DoomGameplay.MYSTIC_BARRIER.isOpen(doom), "barrier left open");
            s.check(!DoomGameplay.DARK_SHROUD.open(doom), "shroud left open");
            s.check(!DoomGameplay.ENERGY_COUNTER.open(doom), "counter left open");
        });
        s.after(Stage.READY + 30, () -> {
            s.near(health[0], husk.getHealth(), 0.01, "closing must not hurt anyone, husk health");
            s.done();
        });
    }
}
