package io.github.shady1545.ageofdoom.gameplay.test;

import io.github.shady1545.ageofdoom.gameplay.DoomBalance;
import io.github.shady1545.ageofdoom.gameplay.DoomGameplay;
import io.github.shady1545.ageofdoom.gameplay.DoomIds;
import java.util.ArrayList;
import java.util.List;
import mvhc.status.Status;
import mvhc.status.Statuses;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Holding, moving and blinding others. */
public final class ControlTests {
    @GameTest(padding = 24, maxTicks = 160)
    public void graspLiftsAndThrows(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer doom = s.doom(4, 1, 0);
        IronGolem golem = s.dummy(EntityTypes.IRON_GOLEM, 4, 1, 8);
        double ground = golem.getY();
        s.after(Stage.READY, () -> {
            Stage.look(doom, golem);
            Stage.key(doom, DoomIds.DOOMS_GRASP, true);
            s.check(DoomGameplay.DOOMS_GRASP.held(doom.getUUID()) == golem, "golem must be held");
            doom.setXRot(60.0f); // even while Doom looks at the floor
        });
        s.after(Stage.READY + 30, () -> {
            s.check(golem.getY() - ground > 1.2, () -> "lifted only " + (golem.getY() - ground));
            s.near(100, golem.getHealth(), 0.01, "holding does not hurt, health");
            doom.setXRot(0.0f);
        });
        double[] z = new double[1];
        s.after(Stage.READY + 32, () -> {
            z[0] = golem.getZ();
            Stage.key(doom, DoomIds.DOOMS_GRASP, false);
            s.near(100 - DoomBalance.GRASP_THROW_DAMAGE, golem.getHealth(), 0.5, "throw damage, health");
        });
        s.after(Stage.READY + 40, () -> {
            s.check(golem.getZ() - z[0] > 3.0, () -> "thrown only " + (golem.getZ() - z[0]));
            s.check(DoomGameplay.DOOMS_GRASP.held(doom.getUUID()) == null, "nothing must be held");
            s.done();
        });
    }

    @GameTest(padding = 24, maxTicks = 160)
    public void graspDropsGentlyWhenInterrupted(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer doom = s.doom(4, 1, 0);
        IronGolem golem = s.dummy(EntityTypes.IRON_GOLEM, 4, 1, 6);
        s.after(Stage.READY, () -> {
            Stage.look(doom, golem);
            Stage.key(doom, DoomIds.DOOMS_GRASP, true);
        });
        double[] z = new double[1];
        s.after(Stage.READY + 25, () -> {
            z[0] = golem.getZ();
            Statuses.force(doom, Status.STUN, 1.0, 1, null);
        });
        s.after(Stage.READY + 60, () -> {
            s.check(DoomGameplay.DOOMS_GRASP.held(doom.getUUID()) == null, "a stun must open the grip");
            s.near(0, golem.getZ() - z[0], 0.8, "a stun must not throw, distance");
            s.near(100, golem.getHealth(), 0.01, "no throw and no fall damage, health");
            s.done();
        });
    }

    @GameTest(padding = 24, maxTicks = 100)
    public void graspIgnoresBossesAndWalls(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer doom = s.doom(4, 1, 0);
        WitherBoss wither = s.dummy(EntityTypes.WITHER, 4, 1, 8);
        wither.setNoAi(true);
        s.after(Stage.READY, () -> {
            Stage.look(doom, wither);
            Stage.key(doom, DoomIds.DOOMS_GRASP, true);
            s.check(DoomGameplay.DOOMS_GRASP.held(doom.getUUID()) == null, "a boss cannot be held");
            s.near(250, Stage.energy(doom), 0.1, "energy must be given back");
            Stage.key(doom, DoomIds.DOOMS_GRASP, false);
            wither.discard();
        });
        s.after(Stage.READY + 2, () -> {
            Husk husk = s.dummy(EntityTypes.HUSK, 4, 1, 8);
            s.wall(5);
            Stage.look(doom, husk);
            Stage.key(doom, DoomIds.DOOMS_GRASP, true);
            s.check(DoomGameplay.DOOMS_GRASP.held(doom.getUUID()) == null, "no grip through walls");
            s.done();
        });
    }

    @GameTest(padding = 80, maxTicks = 200)
    public void exileSendsFarAwayToSafeGround(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer doom = s.doom(4, 1, 0);
        IronGolem golem = s.dummy(EntityTypes.IRON_GOLEM, 4, 1, 8);
        // The test world's ground is far below, so this is the only place the portal can lead to.
        for (int x = 0; x <= 8; ++x) {
            for (int z = 45; z <= 55; ++z) {
                s.block(x, 0, z, Blocks.STONE);
            }
        }
        ChunkPos middle = ChunkPos.containing(doom.blockPosition());
        for (int x = -5; x <= 5; ++x) {
            for (int z = -5; z <= 5; ++z) {
                s.level.setChunkForced(middle.x() + x, middle.z() + z, true);
                s.level.getChunk(middle.x() + x, middle.z() + z);
            }
        }
        s.after(60, () -> {
            Stage.look(doom, golem);
            s.check(Stage.press(doom, DoomIds.DIMENSIONAL_EXILE), "exile must start");
            s.check(golem.isAlive(), "golem is gone");
            s.near(190, Stage.energy(doom), 0.1, "energy");
        });
        s.after(60 + DoomBalance.EXILE_WINDUP / 2, () -> s.check(golem.distanceTo(doom) < 12.0f, "not before the portal is ready"));
        s.after(60 + DoomBalance.EXILE_WINDUP + 4, () -> {
            double flat = golem.position().subtract(doom.position()).horizontalDistance();
            s.check(flat >= DoomBalance.EXILE_MIN_DISTANCE - 1.0 && flat <= DoomBalance.EXILE_MAX_DISTANCE + 1.0, () -> "sent " + flat + " blocks away");
            s.check(golem.isAlive() && golem.level() == s.level && s.level.noCollision(golem), "golem must stand free in the same world");
            s.near(100, golem.getHealth(), 0.01, "exile does not hurt, health");
            s.done();
        });
    }

    @GameTest(padding = 24, maxTicks = 100)
    public void exileRefusesBossesForFree(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer doom = s.doom(4, 1, 0);
        WitherBoss wither = s.dummy(EntityTypes.WITHER, 4, 1, 8);
        wither.setNoAi(true);
        s.after(Stage.READY, () -> {
            Stage.look(doom, wither);
            Stage.press(doom, DoomIds.DIMENSIONAL_EXILE);
            s.near(250, Stage.energy(doom), 0.1, "energy must be given back");
            s.check(Stage.cooldown(doom, DoomIds.DIMENSIONAL_EXILE) == 0, "no cooldown");
            wither.discard();
            s.done();
        });
    }

    @GameTest(padding = 24, maxTicks = 140)
    public void shroudBlindsEnemiesButNotDoom(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer doom = s.doom(4, 1, 4);
        ServerPlayer enemy = s.player(7, 1, 4);
        Husk husk = s.mob(EntityTypes.HUSK, 4, 1, 10);
        s.after(Stage.READY, () -> {
            husk.setTarget(doom);
            s.check(husk.getSensing().hasLineOfSight(doom), "the husk must see Doom first");
            Stage.press(doom, DoomIds.DARK_SHROUD);
        });
        s.after(Stage.READY + 14, () -> {
            s.check(enemy.hasEffect(MobEffects.BLINDNESS), "enemy player must be blinded");
            s.check(!doom.hasEffect(MobEffects.BLINDNESS), "Doom must see");
            s.check(husk.distanceTo(doom) < DoomBalance.SHROUD_SIGHT || husk.getTarget() == null, "the husk must lose Doom in the mist");
        });
        s.after(Stage.READY + 60, () -> {
            husk.setPos(s.at(4, 1, 11));
            husk.getSensing().tick();
            s.check(!husk.getSensing().hasLineOfSight(doom), "no sight through the mist");
            s.done();
        });
    }

    /** When one of two overlapping mists ends, the other must go on. */
    @GameTest(padding = 24, maxTicks = 300)
    public void overlappingShroudsAreIndependent(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer first = s.doom(3, 1, 4);
        ServerPlayer second = s.doom(6, 1, 4);
        Husk husk = s.dummy(EntityTypes.HUSK, 4, 1, 9);
        s.after(Stage.READY, () -> Stage.press(first, DoomIds.DARK_SHROUD));
        s.after(Stage.READY + 60, () -> Stage.press(second, DoomIds.DARK_SHROUD));
        s.after(Stage.READY + DoomBalance.SHROUD_DURATION + 10, () -> {
            s.check(!DoomGameplay.DARK_SHROUD.open(first) && DoomGameplay.DARK_SHROUD.open(second), "only the second mist is left");
            husk.getSensing().tick();
            s.check(!husk.getSensing().hasLineOfSight(second), "the second mist must still hide");
        });
        s.after(Stage.READY + 60 + DoomBalance.SHROUD_DURATION + 10, () -> {
            husk.getSensing().tick();
            s.check(husk.getSensing().hasLineOfSight(second), "sight comes back after both ended");
            s.done();
        });
    }

    @GameTest(padding = 30, maxTicks = 260)
    public void soulsSeizeAndHurtWithoutPushing(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer doom = s.doom(4, 1, 4);
        List<IronGolem> golems = new ArrayList<>();
        for (int k = 0; k < 8; ++k) {
            double angle = Math.PI * 2.0 * k / 8.0;
            golems.add(s.dummy(EntityTypes.IRON_GOLEM, 4 + Math.cos(angle) * 6.5, 1, 4 + Math.sin(angle) * 6.5));
        }
        List<Vec3> places = new ArrayList<>();
        s.after(Stage.READY, () -> {
            golems.forEach(g -> places.add(g.position()));
            s.check(Stage.press(doom, DoomIds.SOULS_OF_THE_DAMNED), "souls must start");
        });
        s.after(Stage.READY + DoomBalance.SOULS_WINDUP + 2, () ->
                s.check(DoomGameplay.SOULS_OF_THE_DAMNED.bound(doom.getUUID()) == DoomBalance.SOULS_MAX_TARGETS, "one soul for each of six targets"));
        s.after(Stage.READY + DoomBalance.SOULS_WINDUP + 40, () -> golems.stream().filter(g -> g.getHealth() < 100.0f)
                .forEach(g -> s.check(Statuses.has(g, Status.STUN), "seized targets must be held")));
        s.after(Stage.READY + DoomBalance.SOULS_WINDUP + DoomBalance.SOULS_BIND + 40, () -> {
            float each = DoomBalance.SOULS_DAMAGE * (DoomBalance.SOULS_BIND / DoomBalance.SOULS_DAMAGE_EVERY - 1);
            List<IronGolem> hurt = golems.stream().filter(g -> g.getHealth() < 100.0f).toList();
            s.check(hurt.size() == DoomBalance.SOULS_MAX_TARGETS, () -> "hurt " + hurt.size());
            for (LivingEntity g : hurt) {
                s.near(each, 100.0f - g.getHealth(), 0.5, "total damage " + hurt.stream().map(LivingEntity::getHealth).toList());
                s.near(0, g.position().distanceTo(places.get(golems.indexOf(g))), 0.7, "souls must not push, distance");
            }
            s.check(DoomGameplay.SOULS_OF_THE_DAMNED.bound(doom.getUUID()) == 0, "all souls must be gone");
            s.done();
        });
    }

    @GameTest(padding = 24, maxTicks = 100)
    public void soulsWithoutEnemiesCostNothing(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer doom = s.doom(4, 1, 4);
        s.after(Stage.READY, () -> {
            s.dummy(EntityTypes.COW, 6, 1, 6); // cattle is not an enemy
            Stage.press(doom, DoomIds.SOULS_OF_THE_DAMNED);
            s.near(250, Stage.energy(doom), 0.1, "energy must be given back");
            s.done();
        });
    }
}
