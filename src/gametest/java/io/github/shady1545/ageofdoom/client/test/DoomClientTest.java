package io.github.shady1545.ageofdoom.client.test;

import io.github.shady1545.ageofdoom.client.input.DoomKeys;
import io.github.shady1545.ageofdoom.gameplay.DoomBalance;
import io.github.shady1545.ageofdoom.gameplay.DoomGameplay;
import io.github.shady1545.ageofdoom.gameplay.DoomIds;
import io.github.shady1545.ageofdoom.gameplay.core.CoreBridge;
import io.github.shady1545.ageofdoom.gameplay.event.DoomMomentListener;
import io.github.shady1545.ageofdoom.gameplay.event.DoomMoments;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import mvhc.client.core.CoreHooks;
import mvhc.combat.DamageFlow;
import mvhc.item.PackItems;
import mvhc.runtime.Live;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Uses the ten abilities with real keys on a real client and takes a picture of each. */
public final class DoomClientTest implements FabricClientGameTest {
    private ClientGameTestContext c;
    private TestServerContext server;
    private ServerPlayer doom;
    private final AtomicInteger launched = new AtomicInteger();

    @Override
    public void runTest(ClientGameTestContext context) {
        this.c = context;
        DoomMoments.register(new DoomMomentListener() {
            @Override
            public void boltLaunched(ServerPlayer owner, BoltFlight flight) {
                DoomClientTest.this.launched.incrementAndGet();
            }
        });
        this.c.getInput().resizeWindow(960, 540);
        try (TestSingleplayerContext world = this.c.worldBuilder().create()) {
            world.getConnection().waitForChunksDownload();
            this.server = world.getServer();
            this.doom = this.server.computeOnServer(s -> world.getConnection().getServerPlayer());
            this.c.waitTicks(70); // like a player who has settled in, see SuitHealth
            this.server.runOnServer(s -> {
                this.doom.setGameMode(GameType.SURVIVAL);
                this.doom.setItemSlot(EquipmentSlot.HEAD, PackItems.buildStack(DoomIds.PACK, "doom_mask", 1));
                this.doom.setItemSlot(EquipmentSlot.CHEST, PackItems.buildStack(DoomIds.PACK, "doom_chestplate", 1));
                this.doom.setItemSlot(EquipmentSlot.LEGS, PackItems.buildStack(DoomIds.PACK, "doom_leggings", 1));
                this.doom.setItemSlot(EquipmentSlot.FEET, PackItems.buildStack(DoomIds.PACK, "doom_boots", 1));
            });
            this.c.waitTicks(18);
            this.shot("00_suit_up", CameraType.THIRD_PERSON_FRONT);
            this.c.waitTicks(190); // Core's HUD guide
            this.shot("01_front", CameraType.THIRD_PERSON_FRONT);
            this.shot("02_first_person", CameraType.FIRST_PERSON);
            this.check(CoreBridge.isDoom(this.doom), "not Doom");
            this.check(this.doom.getHealth() > 99.0f, "a healthy player must be a healthy Doom, health " + this.doom.getHealth());
            this.bolt();
            this.heldKeys();
            this.teleport();
            this.barrier();
            this.grasp();
            this.blast();
            this.guardAndCounter();
            this.secondList();
        }
    }

    private void bolt() {
        this.reset();
        Mob golem = this.mob(EntityTypes.IRON_GOLEM, 9);
        this.c.getInput().holdKey(power(0));
        this.c.waitTicks(14);
        this.shot("10_bolt_half", CameraType.THIRD_PERSON_FRONT);
        this.c.waitTicks(18);
        this.shot("11_bolt_full", CameraType.THIRD_PERSON_BACK);
        this.shot("12_bolt_full_first_person", CameraType.FIRST_PERSON);
        this.camera(CameraType.THIRD_PERSON_BACK);
        this.c.getInput().releaseKey(power(0));
        this.c.waitTicks(4);
        this.shot("13_bolt_flight", CameraType.FIRST_PERSON);
        this.c.waitTicks(4);
        this.shot("14_bolt_hit", CameraType.FIRST_PERSON);
        this.c.waitTicks(6);
        this.check(this.launched.get() == 1, "one bolt expected, was " + this.launched.get());
        this.check(golem.getHealth() < 70.0f, "full bolt must hurt, golem has " + golem.getHealth());
    }

    /** Switching the power list or opening a screen while holding must drop the orb, not throw it. */
    private void heldKeys() {
        this.reset();
        this.c.getInput().holdKey(power(0));
        this.c.waitTicks(10);
        this.check(DoomGameplay.MYSTIC_BOLT.charging(this.doom.getUUID()), "must charge");
        this.c.getInput().pressKey(CoreHooks.PLAYLIST);
        this.c.waitTicks(8);
        this.c.getInput().releaseKey(power(0));
        this.c.waitTicks(4);
        this.check(this.launched.get() == 1, "switching the list must not throw, launched " + this.launched.get());
        this.check(!DoomGameplay.MYSTIC_BOLT.charging(this.doom.getUUID()), "switching the list must drop the orb");
        this.c.getInput().pressKey(CoreHooks.PLAYLIST);
        this.c.waitTicks(6);
        this.reset();
        this.c.getInput().holdKey(power(0));
        this.c.waitTicks(10);
        this.c.getInput().pressKey(o -> o.keyInventory);
        this.c.waitTicks(6);
        this.c.getInput().releaseKey(power(0));
        this.c.setScreen(() -> null);
        this.c.waitTicks(6);
        this.check(this.launched.get() == 1, "opening a screen must not throw, launched " + this.launched.get());
    }

    private void teleport() {
        this.reset();
        this.look(0.0f, 14.0f);
        Vec3 from = this.doom.position();
        this.camera(CameraType.THIRD_PERSON_BACK);
        this.c.getInput().pressKey(power(1));
        this.c.waitTicks(6);
        this.shot("20_teleport_out", CameraType.THIRD_PERSON_BACK);
        this.c.waitTicks(DoomBalance.TELEPORT_VANISH - 3);
        this.shot("21_teleport_in", CameraType.THIRD_PERSON_BACK);
        this.check(this.doom.position().distanceTo(from) > 4.0, "moved only " + this.doom.position().distanceTo(from));
        this.c.waitTicks(10);
        double apart = this.c.computeOnClient(mc -> mc.player.position().distanceTo(this.doom.position()));
        this.check(apart < 0.5, "client and server disagree by " + apart);
    }

    private void barrier() {
        this.reset();
        Mob golem = this.mob(EntityTypes.IRON_GOLEM, 5);
        this.c.getInput().pressKey(power(2));
        this.c.waitTicks(16);
        this.shot("30_barrier", CameraType.THIRD_PERSON_FRONT);
        this.shot("31_barrier_first_person", CameraType.FIRST_PERSON);
        this.camera(CameraType.THIRD_PERSON_BACK);
        this.server.runOnServer(s -> DamageFlow.hurt(this.doom, this.doom.damageSources().mobAttack(golem), 30.0f, "physical"));
        this.c.waitTicks(3);
        this.shot("32_barrier_hit", CameraType.THIRD_PERSON_BACK);
        this.server.runOnServer(s -> DamageFlow.hurt(this.doom, this.doom.damageSources().mobAttack(golem), 172.0f, "energy"));
        this.c.waitTicks(3);
        this.shot("33_barrier_break", CameraType.THIRD_PERSON_FRONT);
        this.check(!DoomGameplay.MYSTIC_BARRIER.isOpen(this.doom), "barrier must be broken");
    }

    private void grasp() {
        this.reset();
        Mob husk = this.mob(EntityTypes.HUSK, 8);
        this.camera(CameraType.THIRD_PERSON_BACK);
        this.c.getInput().holdKey(power(3));
        this.c.waitTicks(20);
        this.shot("40_grasp", CameraType.FIRST_PERSON);
        this.shot("40_grasp_doom", CameraType.THIRD_PERSON_FRONT);
        this.camera(CameraType.THIRD_PERSON_BACK);
        this.check(DoomGameplay.DOOMS_GRASP.held(this.doom.getUUID()) == husk, "husk must be held");
        this.c.getInput().releaseKey(power(3));
        this.c.waitTicks(5);
        this.shot("41_grasp_throw", CameraType.FIRST_PERSON);
    }

    private void blast() {
        this.reset();
        this.mob(EntityTypes.HUSK, 5);
        this.camera(CameraType.THIRD_PERSON_FRONT);
        this.c.getInput().pressKey(power(4));
        this.c.waitTicks(6);
        this.shot("50_blast_gather", CameraType.THIRD_PERSON_FRONT);
        this.c.waitTicks(5);
        this.shot("51_blast", CameraType.THIRD_PERSON_FRONT);
    }

    private void guardAndCounter() {
        this.reset();
        Mob golem = this.mob(EntityTypes.IRON_GOLEM, 7);
        this.camera(CameraType.THIRD_PERSON_FRONT);
        this.c.getInput().pressKey(DoomKeys.ENERGY_COUNTER);
        this.c.waitTicks(8);
        this.check(this.server.computeOnServer(s -> DoomGameplay.ENERGY_COUNTER.open(this.doom)), "Z must open the counter");
        this.shot("60_counter_wait", CameraType.THIRD_PERSON_FRONT);
        this.shot("60_counter_wait_first_person", CameraType.FIRST_PERSON);
        this.camera(CameraType.THIRD_PERSON_BACK);
        this.server.runOnServer(s -> DamageFlow.hurt(this.doom, this.doom.damageSources().mobAttack(golem), 25.0f, "energy"));
        this.c.waitTicks(3);
        this.shot("61_counter_absorb", CameraType.THIRD_PERSON_BACK);
        this.c.waitTicks(4);
        this.shot("62_counter_return", CameraType.FIRST_PERSON);
        this.c.waitTicks(10);
        this.check(golem.getHealth() < 90.0f, "energy must come back, golem has " + golem.getHealth());

        this.camera(CameraType.THIRD_PERSON_FRONT);
        this.c.getInput().pressKey(DoomKeys.ABSOLUTE_GUARD);
        this.c.waitTicks(4);
        this.check(this.server.computeOnServer(s -> DoomGameplay.ABSOLUTE_GUARD.open(this.doom)), "left Alt must open the guard");
        this.server.runOnServer(s -> DamageFlow.hurt(this.doom, this.doom.damageSources().mobAttack(golem), 80.0f, "physical"));
        this.c.waitTicks(3);
        this.shot("70_guard_stop", CameraType.THIRD_PERSON_FRONT);
        this.shot("71_guard_stop_first_person", CameraType.FIRST_PERSON);
        this.check(this.doom.getHealth() > 99.0f, "guard must stop it, health " + this.doom.getHealth());
    }

    private void secondList() {
        this.c.getInput().pressKey(CoreHooks.PLAYLIST);
        this.c.waitTicks(4);
        this.reset();
        Mob husk = this.mob(EntityTypes.HUSK, 7);
        this.camera(CameraType.THIRD_PERSON_BACK);
        this.c.getInput().pressKey(power(0));
        this.c.waitTicks(5);
        this.shot("78_exile_doom", CameraType.THIRD_PERSON_FRONT);
        this.shot("79_exile_first_person", CameraType.FIRST_PERSON);
        this.camera(CameraType.THIRD_PERSON_FRONT);
        this.c.waitTicks(9);
        this.shot("80_exile", CameraType.FIRST_PERSON);
        this.c.waitTicks(16);
        this.check(husk.distanceTo(this.doom) > 35.0f, "husk is only " + husk.distanceTo(this.doom) + " away");

        this.reset();
        this.mob(EntityTypes.HUSK, 5);
        this.camera(CameraType.THIRD_PERSON_BACK);
        this.c.getInput().pressKey(power(2));
        this.c.waitTicks(40);
        this.shot("90_shroud", CameraType.THIRD_PERSON_BACK);
        this.shot("91_shroud_first_person", CameraType.FIRST_PERSON);
        this.check(this.server.computeOnServer(s -> DoomGameplay.DARK_SHROUD.open(this.doom)), "shroud must be open");
        this.c.waitTicks(150);

        this.reset();
        for (int k = 0; k < 4; ++k) {
            this.mobAt(EntityTypes.HUSK, this.doom.position().add(-4.5 + 3 * k, 0.0, 6.0 + (k % 2) * 2.0));
        }
        this.camera(CameraType.THIRD_PERSON_BACK);
        this.c.getInput().pressKey(power(4));
        this.c.waitTicks(10);
        this.shot("a0_souls_call", CameraType.THIRD_PERSON_FRONT);
        this.camera(CameraType.THIRD_PERSON_BACK);
        this.c.waitTicks(10);
        this.shot("a1_souls_flight", CameraType.FIRST_PERSON);
        this.c.waitTicks(20);
        this.shot("a2_souls_bound", CameraType.FIRST_PERSON);
        this.check(this.server.computeOnServer(s -> DoomGameplay.SOULS_OF_THE_DAMNED.bound(this.doom.getUUID())) == 4, "four souls expected");
    }

    private static KeyMapping power(int slot) {
        return CoreHooks.powers()[slot];
    }

    /** Fresh energy, no cooldowns, no mobs, looking straight ahead. */
    private void reset() {
        this.server.runOnServer(s -> {
            for (Entity e : List.copyOf(this.doom.level().getEntitiesOfClass(Mob.class, this.doom.getBoundingBox().inflate(100.0)))) {
                e.discard();
            }
            this.doom.setHealth(100.0f);
            for (String bar : new String[]{DoomIds.BAR_ENERGY, DoomIds.BAR_BARRIER}) {
                Live.bar(this.doom, Live.session(this.doom), bar, m -> m.set(1000.0));
            }
            Live.session(this.doom).active.moves().forEach(m -> CoreBridge.stopMove(this.doom, m, "test"));
            for (var a : mvhc.runtime.HeroState.live(this.doom).abilities(mvhc.runtime.HeroState.live(this.doom).def())) {
                CoreBridge.cooldown(this.doom, a.get("id").getAsString(), 1);
            }
        });
        this.look(0.0f, 4.0f);
        this.c.waitTicks(3);
    }

    private void look(float yaw, float pitch) {
        this.c.getInput().lookAt(yaw, pitch);
        this.c.waitTicks(2);
    }

    private <T extends Mob> T mob(EntityType<T> type, double ahead) {
        T mob = this.mobAt(type, this.doom.position().add(0.0, 0.0, ahead));
        this.c.waitTicks(3);
        return mob;
    }

    private <T extends Mob> T mobAt(EntityType<T> type, Vec3 at) {
        return this.server.computeOnServer(s -> {
            T mob = type.create(this.doom.level(), EntitySpawnReason.COMMAND);
            mob.snapTo(at.x, at.y, at.z, 180.0f, 0.0f);
            mob.removeFreeWill();
            mob.setPersistenceRequired();
            this.doom.level().addFreshEntity(mob);
            return mob;
        });
    }

    private void camera(CameraType type) {
        this.c.runOnClient(mc -> mc.options.setCameraType(type));
    }

    private void shot(String name, CameraType type) {
        this.camera(type);
        this.c.waitTick();
        this.c.takeScreenshot(name);
    }

    private void check(boolean ok, String message) {
        if (!ok) {
            throw new AssertionError(message);
        }
    }
}
