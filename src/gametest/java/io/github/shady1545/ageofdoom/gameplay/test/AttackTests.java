package io.github.shady1545.ageofdoom.gameplay.test;

import io.github.shady1545.ageofdoom.gameplay.DoomBalance;
import io.github.shady1545.ageofdoom.gameplay.DoomGameplay;
import io.github.shady1545.ageofdoom.gameplay.DoomIds;
import io.github.shady1545.ageofdoom.gameplay.event.DoomMomentListener;
import io.github.shady1545.ageofdoom.gameplay.event.DoomMoments;
import java.util.ArrayList;
import java.util.List;
import mvhc.status.Status;
import mvhc.status.Statuses;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;

public final class AttackTests {
    /** Counts what a listener is told about one player. */
    private static final class Watch implements DoomMomentListener {
        final ServerPlayer who;
        final List<String> seen = new ArrayList<>();

        Watch(ServerPlayer who) {
            this.who = who;
            DoomMoments.register(this);
        }

        @Override
        public void boltChargeStarted(long id, ServerPlayer owner, int full) {
            if (owner == this.who) {
                this.seen.add("charge");
            }
        }

        @Override
        public void boltLaunched(ServerPlayer owner, BoltFlight f) {
            if (owner == this.who) {
                this.seen.add("launch");
            }
        }

        @Override
        public void boltEnded(BoltFlight f, BoltEnd end, Vec3 at) {
            if (f.owner().equals(this.who.getUUID())) {
                this.seen.add(end.name());
            }
        }
    }

    @GameTest(padding = 24, maxTicks = 160)
    public void boltGrowsWithTheHoldAndFliesOnce(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer doom = s.doom(4, 1, 0);
        IronGolem golem = s.dummy(EntityTypes.IRON_GOLEM, 4, 1, 9);
        Watch watch = new Watch(doom);
        s.after(Stage.READY, () -> {
            Stage.look(doom, golem);
            s.check(Stage.key(doom, DoomIds.MYSTIC_BOLT, true), "bolt must start");
        });
        s.after(Stage.READY + 1, () -> Stage.key(doom, DoomIds.MYSTIC_BOLT, false));
        float[] first = new float[1];
        s.after(Stage.READY + 20, () -> {
            first[0] = 100.0f - golem.getHealth();
            s.near(DoomBalance.BOLT_DAMAGE_MIN, first[0], 3.0, "damage of a quick bolt");
            s.check(watch.seen.equals(List.of("charge", "launch", "TARGET")), () -> "one start, one launch, one end, was " + watch.seen);
            Stage.look(doom, golem);
            s.check(Stage.key(doom, DoomIds.MYSTIC_BOLT, true), "second bolt must start after the cooldown");
        });
        s.after(Stage.READY + 60, () -> {
            s.near(100.0f - first[0], golem.getHealth(), 0.01, "holding alone must not hurt, golem health");
            Stage.look(doom, golem);
            Stage.key(doom, DoomIds.MYSTIC_BOLT, false);
            Stage.key(doom, DoomIds.MYSTIC_BOLT, false);
        });
        s.after(Stage.READY + 80, () -> {
            s.near(DoomBalance.BOLT_DAMAGE_MAX, 100.0f - first[0] - golem.getHealth(), 0.5, "damage of a full bolt");
            s.check(watch.seen.size() == 6, () -> "letting go twice must launch once, was " + watch.seen);
            DoomMoments.unregister(watch);
            s.done();
        });
    }

    @GameTest(padding = 24, maxTicks = 100)
    public void boltStopsAtWallsAndSparesFriends(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer doom = s.doom(4, 1, 0);
        ServerPlayer friend = s.player(4, 1, 3);
        Husk husk = s.dummy(EntityTypes.HUSK, 4, 1, 9);
        Watch watch = new Watch(doom);
        PlayerTeam team = s.level.getScoreboard().addPlayerTeam(doom.getScoreboardName());
        s.level.getScoreboard().addPlayerToTeam(doom.getScoreboardName(), team);
        s.level.getScoreboard().addPlayerToTeam(friend.getScoreboardName(), team);
        Runnable shoot = () -> {
            Stage.look(doom, husk);
            s.check(Stage.key(doom, DoomIds.MYSTIC_BOLT, true), () -> "bolt must start, energy " + Stage.energy(doom) + ", cooldown "
                    + Stage.cooldown(doom, DoomIds.MYSTIC_BOLT));
            Stage.key(doom, DoomIds.MYSTIC_BOLT, false);
        };
        s.after(Stage.READY, shoot);
        s.after(Stage.READY + 20, () -> {
            s.near(20, friend.getHealth(), 0.01, "friend in the way, health");
            s.check(husk.getHealth() < 20.0f, () -> "the bolt must pass the friend and hit the husk, was " + watch.seen);
            DoomMoments.unregister(watch);
            husk.setHealth(20.0f);
            s.wall(6);
        });
        s.after(Stage.READY + 21, shoot);
        s.after(Stage.READY + 45, () -> {
            s.near(20, husk.getHealth(), 0.01, "husk behind the wall, health");
            s.done();
        });
    }

    @GameTest(padding = 24, maxTicks = 100)
    public void stunDropsTheChargeWithoutLaunching(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer doom = s.doom(4, 1, 0);
        Watch watch = new Watch(doom);
        s.after(Stage.READY, () -> Stage.key(doom, DoomIds.MYSTIC_BOLT, true));
        s.after(Stage.READY + 10, () -> Statuses.force(doom, Status.STUN, 1.0, 1, null));
        s.after(Stage.READY + 12, () -> Stage.key(doom, DoomIds.MYSTIC_BOLT, false));
        s.after(Stage.READY + 16, () -> {
            s.check(watch.seen.equals(List.of("charge")), () -> "a stun must not launch the bolt, was " + watch.seen);
            DoomMoments.unregister(watch);
            s.done();
        });
    }

    @GameTest(padding = 24, maxTicks = 100)
    public void blastReachesAllSidesOnTheGroundAndInTheAir(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer doom = s.doom(4, 4, 4); // three blocks above the floor
        List<LivingEntity> around = List.of(s.dummy(EntityTypes.IRON_GOLEM, 4, 1, 9), s.dummy(EntityTypes.IRON_GOLEM, 4, 1, -1),
                s.dummy(EntityTypes.IRON_GOLEM, 9, 1, 4), s.dummy(EntityTypes.IRON_GOLEM, -1, 1, 4));
        s.after(Stage.READY, () -> {
            Stage.look(doom, s.at(4, 5, 20));
            Vec3 hover = s.at(4, 4, 4);
            helper.onEachTick(() -> doom.setPos(hover));
            s.check(Stage.press(doom, DoomIds.MYSTIC_BLAST), "blast must start");
        });
        s.after(Stage.READY + DoomBalance.BLAST_WINDUP - 2, () -> around.forEach(e -> s.near(100, e.getHealth(), 0.01, "no damage before the burst, health")));
        s.after(Stage.READY + DoomBalance.BLAST_WINDUP + 3, () -> {
            float front = 100.0f - around.get(0).getHealth();
            s.check(front >= DoomBalance.BLAST_DAMAGE_EDGE, () -> "front golem took " + front);
            around.forEach(e -> s.near(front, 100.0f - e.getHealth(), 0.6, "same damage on every side whatever Doom looks at"));
            s.done();
        });
    }

    @GameTest(padding = 24, maxTicks = 100)
    public void blastDoesNotPassWalls(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer doom = s.doom(4, 1, 2);
        s.wall(4);
        Husk hidden = s.dummy(EntityTypes.HUSK, 4, 1, 6);
        Husk open = s.dummy(EntityTypes.HUSK, 7, 1, 2);
        s.after(Stage.READY, () -> Stage.press(doom, DoomIds.MYSTIC_BLAST));
        s.after(Stage.READY + 14, () -> {
            s.near(20, hidden.getHealth(), 0.01, "husk behind the wall, health");
            s.check(!open.isAlive() || open.getHealth() < 20.0f, "husk in the open must be hit");
            s.done();
        });
    }

    @GameTest(padding = 24, maxTicks = 100)
    public void teleportLandsWhereDoomLooks(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer doom = s.doom(0, 1, 0);
        Vec3 goal = s.at(9.5, 1, 9.5);
        s.after(Stage.READY, () -> {
            Stage.look(doom, goal);
            s.check(Stage.press(doom, DoomIds.DARK_TELEPORTATION), "teleport must start");
        });
        s.after(Stage.READY + DoomBalance.TELEPORT_VANISH + 3, () -> {
            s.check(doom.position().distanceTo(goal) < 1.6, () -> "landed " + doom.position().distanceTo(goal) + " blocks off");
            s.check(s.level.noCollision(doom), "stuck in a block");
            s.near(220, Stage.energy(doom), 1.0, "energy");
            s.done();
        });
    }

    @GameTest(padding = 24, maxTicks = 100)
    public void teleportWithoutASafePlaceCostsNothing(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer doom = s.doom(4, 1, 4);
        Vec3 start = doom.position();
        s.after(Stage.READY, () -> {
            Stage.look(doom, doom.getEyePosition().add(0.1, 30.0, 0.0));
            Stage.press(doom, DoomIds.DARK_TELEPORTATION);
        });
        s.after(Stage.READY + 14, () -> {
            s.near(0, doom.position().distanceTo(start), 0.6, "distance moved");
            s.near(250, Stage.energy(doom), 0.1, "energy must be given back");
            s.check(Stage.cooldown(doom, DoomIds.DARK_TELEPORTATION) == 0, "a failed jump must not start the cooldown");
            s.done();
        });
    }

    @GameTest(padding = 24, maxTicks = 100)
    public void stunStopsATeleport(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer doom = s.doom(0, 1, 0);
        Vec3 start = doom.position();
        s.after(Stage.READY, () -> {
            Stage.look(doom, s.at(9.5, 1, 9.5));
            Stage.press(doom, DoomIds.DARK_TELEPORTATION);
        });
        s.after(Stage.READY + 4, () -> Statuses.force(doom, Status.STUN, 1.0, 1, null));
        s.after(Stage.READY + 16, () -> {
            s.near(0, doom.position().distanceTo(start), 0.6, "distance moved");
            s.done();
        });
    }

    @GameTest(padding = 24, maxTicks = 100)
    public void teleportStaysOnThisSideOfAWall(GameTestHelper helper) {
        Stage s = new Stage(helper);
        ServerPlayer doom = s.doom(4, 1, 0);
        s.wall(6);
        s.after(Stage.READY, () -> {
            Stage.look(doom, s.at(4.5, 2.5, 9));
            Stage.press(doom, DoomIds.DARK_TELEPORTATION);
        });
        s.after(Stage.READY + 14, () -> {
            double z = doom.getZ() - s.at(0, 0, 0).z;
            s.check(z > 3.0 && z < 6.0, () -> "z after the jump was " + z + ", the wall is at 6");
            s.done();
        });
    }
}
