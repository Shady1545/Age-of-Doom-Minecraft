package io.github.shady1545.ageofdoom.gameplay.test;

import com.mojang.authlib.GameProfile;
import io.github.shady1545.ageofdoom.gameplay.DoomIds;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import mvhc.combat.DamageFlow;
import mvhc.item.PackItems;
import mvhc.runtime.HeroRuntime;
import mvhc.runtime.HeroState;
import mvhc.runtime.Live;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A stone floor with survival players that are really on the server. Abilities are used through the same server call
 * the network packet of a power key ends in. Positions are relative to the test, y = 1 is on the floor.
 */
final class Stage {
    static final String[] SUIT = {"doom_mask", "doom_chestplate", "doom_leggings", "doom_boots"};
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    /** Core applies hero, attributes and saved values within the first ticks. */
    static final int READY = 20;

    final GameTestHelper helper;
    final ServerLevel level;
    private final List<ServerPlayer> players = new ArrayList<>();
    private final Map<ServerPlayer, Connection> connections = new HashMap<>();

    Stage(GameTestHelper helper) {
        this.helper = helper;
        this.level = helper.getLevel();
        // The test framework only keeps its own small structure ticking. Mobs further out would stand still in time.
        ChunkPos here = ChunkPos.containing(helper.absolutePos(new BlockPos(4, 0, 4)));
        for (int x = -2; x <= 2; ++x) {
            for (int z = -2; z <= 2; ++z) {
                this.level.setChunkForced(here.x() + x, here.z() + z, true);
                this.level.getChunk(here.x() + x, here.z() + z);
            }
        }
        this.floor(-4, 12);
        helper.onEachTick(() -> List.copyOf(this.players).forEach(p -> {
            if (!p.hasDisconnected() && !p.isRemoved()) {
                p.doTick(); // normally driven by the player's connection
            }
        }));
    }

    void floor(int from, int to) {
        for (int x = from; x <= to; ++x) {
            for (int z = from; z <= to; ++z) {
                this.block(x, 0, z, Blocks.STONE);
                for (int y = 1; y <= 7; ++y) {
                    this.block(x, y, z, Blocks.AIR);
                }
            }
        }
    }

    void block(int x, int y, int z, Block block) {
        this.level.setBlockAndUpdate(this.helper.absolutePos(new BlockPos(x, y, z)), block.defaultBlockState());
    }

    /** Wall from floor to y = 6, across the whole stage, at one z. */
    void wall(int z) {
        for (int x = -4; x <= 12; ++x) {
            for (int y = 1; y <= 6; ++y) {
                this.block(x, y, z, Blocks.STONE);
            }
        }
    }

    Vec3 at(double x, double y, double z) {
        return this.helper.absoluteVec(new Vec3(x, y, z));
    }

    ServerPlayer player(double x, double y, double z) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(
                new GameProfile(UUID.randomUUID(), "doom" + (this.level.getRandom().nextInt(900000) + 100000)), false);
        ServerPlayer p = new ServerPlayer(this.level.getServer(), this.level, cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        this.level.getServer().getPlayerList().placeNewPlayer(connection, p, cookie);
        p.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket()); // until then a player cannot be hurt
        p.setGameMode(GameType.SURVIVAL);
        Vec3 pos = this.at(x, y, z);
        p.teleportTo(this.level, pos.x, pos.y, pos.z, Set.of(), 0.0f, 0.0f, true);
        p.tickCount = 200; // not "just joined" for the health rule
        this.players.add(p);
        this.connections.put(p, connection);
        return p;
    }

    ServerPlayer doom(double x, double y, double z) {
        ServerPlayer p = this.player(x, y, z);
        this.wear(p, 4);
        return p;
    }

    void wear(ServerPlayer p, int pieces) {
        for (int k = 0; k < 4; ++k) {
            p.setItemSlot(SLOTS[k], k < pieces ? PackItems.buildStack(DoomIds.PACK, SUIT[k], 1) : net.minecraft.world.item.ItemStack.EMPTY);
        }
    }

    <T extends Mob> T mob(EntityType<T> type, double x, double y, double z) {
        T mob = this.helper.spawn(type, new Vec3(x, y, z));
        mob.setPersistenceRequired();
        return mob;
    }

    /** A mob that stands still but can be hurt, moved and held. */
    <T extends Mob> T dummy(EntityType<T> type, double x, double y, double z) {
        T mob = this.mob(type, x, y, z);
        mob.removeFreeWill();
        return mob;
    }

    static void look(ServerPlayer p, Vec3 at) {
        Vec3 d = at.subtract(p.getEyePosition());
        double flat = Math.sqrt(d.x * d.x + d.z * d.z);
        p.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        p.setXRot((float) Math.toDegrees(-Math.atan2(d.y, flat)));
        p.setYHeadRot(p.getYRot());
        p.setYBodyRot(p.getYRot());
    }

    static void look(ServerPlayer p, Entity at) {
        look(p, at.getBoundingBox().getCenter());
    }

    static void face(Mob mob, Entity at) {
        Vec3 d = at.getBoundingBox().getCenter().subtract(mob.getEyePosition());
        mob.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        mob.setYHeadRot(mob.getYRot());
        mob.setYBodyRot(mob.getYRot());
        mob.setXRot((float) Math.toDegrees(-Math.atan2(d.y, d.horizontalDistance())));
    }

    static boolean key(ServerPlayer p, String ability, boolean down) {
        HeroState state = HeroState.live(p);
        for (int k = 0; k < state.abilities(state.def()).size(); ++k) {
            if (ability.equals(state.abilities(state.def()).get(k).get("id").getAsString())) {
                return HeroRuntime.use(p, 100 + k, down);
            }
        }
        throw new IllegalStateException("no move " + ability);
    }

    static boolean press(ServerPlayer p, String ability) {
        boolean used = key(p, ability, true);
        key(p, ability, false);
        return used;
    }

    static double energy(ServerPlayer p) {
        return Live.session(p).barValue(DoomIds.BAR_ENERGY);
    }

    static double barrier(ServerPlayer p) {
        return Live.session(p).barValue(DoomIds.BAR_BARRIER);
    }

    static long cooldown(ServerPlayer p, String ability) {
        return HeroRuntime.cooldownLeft(p, ability);
    }

    /** A typed hit, as another hero's ability would deal it. */
    boolean hit(LivingEntity victim, LivingEntity attacker, float amount, String type) {
        return DamageFlow.hurt(victim, attacker instanceof ServerPlayer p ? this.level.damageSources().playerAttack(p)
                : this.level.damageSources().mobAttack(attacker), amount, type);
    }

    void check(boolean ok, String message) {
        this.helper.assertTrue(ok, message);
    }

    void check(boolean ok, Supplier<String> message) {
        this.helper.assertTrue(ok, ok ? "" : message.get());
    }

    void near(double expected, double actual, double tolerance, String what) {
        this.check(Math.abs(expected - actual) <= tolerance, () -> what + ": expected " + expected + ", was " + actual);
    }

    void after(int ticks, Runnable step) {
        // The framework keys its schedule by the Runnable, so the same one twice would only run once.
        this.helper.runAfterDelay(ticks, () -> step.run());
    }

    void leave(ServerPlayer p) {
        this.players.remove(p);
        Connection connection = this.connections.remove(p);
        connection.disconnect(new DisconnectionDetails(Component.literal("test over")));
        connection.handleDisconnection(); // same path as a real player leaving, with Fabric's disconnect event
    }

    void done() {
        List.copyOf(this.players).forEach(this::leave);
        this.helper.succeed();
    }
}
