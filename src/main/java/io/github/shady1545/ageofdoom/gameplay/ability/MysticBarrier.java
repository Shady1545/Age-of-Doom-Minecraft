package io.github.shady1545.ageofdoom.gameplay.ability;

import static io.github.shady1545.ageofdoom.gameplay.DoomBalance.*;

import io.github.shady1545.ageofdoom.gameplay.CancelReason;
import io.github.shady1545.ageofdoom.gameplay.DoomIds;
import io.github.shady1545.ageofdoom.gameplay.combat.Targeting;
import io.github.shady1545.ageofdoom.gameplay.core.CoreBridge;
import io.github.shady1545.ageofdoom.gameplay.defense.Defense;
import io.github.shady1545.ageofdoom.gameplay.defense.Hit;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * 3. A barrier around Doom against physical and energy attacks. Its strength is the {@code barrier} bar of the hero,
 * so it shows on the HUD, refills slowly and is not renewed by switching it off and on or by changing the suit.
 * The cage model comes from the {@code barrier} form in the hero file, which is shown while the move is on.
 */
public final class MysticBarrier implements Ability, Defense {
    /** Length of the raising clip. The holding clip follows it. */
    private static final int RAISE = 12;

    private final Map<UUID, Long> open = new HashMap<>();

    @Override
    public String id() {
        return DoomIds.MYSTIC_BARRIER;
    }

    @Override
    public void start(ServerPlayer doom) {
        this.open.put(doom.getUUID(), doom.level().getGameTime());
        CoreBridge.animate(doom, this.id(), "barrier_raise", false);
        CoreBridge.fx(doom, "barrier_open", Targeting.center(doom), null, 1.0f);
        CoreBridge.sfx(doom.level(), "barrier_open", doom.position(), 1.0f, 1.0f);
    }

    @Override
    public void finish(ServerPlayer doom) {
        if (this.open.remove(doom.getUUID()) != null) {
            CoreBridge.cooldown(doom, this.id(), BARRIER_COOLDOWN);
            this.lower(doom);
        }
    }

    private void lower(ServerPlayer doom) {
        CoreBridge.stopAnimation(doom, this.id(), "barrier_raise");
        CoreBridge.stopAnimation(doom, this.id(), "barrier_hold");
        CoreBridge.fx(doom, "barrier_close", Targeting.center(doom), null, 1.0f);
        CoreBridge.sfx(doom.level(), "barrier_close", doom.position(), 0.7f, 1.0f);
    }

    @Override
    public void tick(MinecraftServer server) {
        for (Map.Entry<UUID, Long> e : this.open.entrySet()) {
            ServerPlayer doom = server.getPlayerList().getPlayer(e.getKey());
            if (doom != null && doom.level().getGameTime() == e.getValue() + RAISE) {
                CoreBridge.follow(doom, this.id(), "barrier_hold", true);
            }
        }
    }

    public boolean isOpen(ServerPlayer doom) {
        return this.open.containsKey(doom.getUUID());
    }

    @Override
    public boolean accepts(ServerPlayer doom, Hit hit) {
        return this.isOpen(doom) && (CoreBridge.isPhysical(hit.type()) || CoreBridge.isEnergy(hit.type()))
                && CoreBridge.bar(doom, DoomIds.BAR_BARRIER) > 0.0;
    }

    @Override
    public float take(ServerPlayer doom, Hit hit) {
        double strength = CoreBridge.bar(doom, DoomIds.BAR_BARRIER);
        double taken = Math.min(strength, hit.amount());
        if (!CoreBridge.spend(doom, DoomIds.BAR_BARRIER, taken)) {
            return hit.amount();
        }
        Vec3 center = Targeting.center(doom);
        Vec3 origin = hit.origin();
        Vec3 way = origin == null ? new Vec3(0.0, 1.0, 0.0) : origin.add(0.0, 1.0, 0.0).subtract(center);
        way = way.lengthSqr() < 1.0E-4 ? doom.getLookAngle() : way.normalize();
        CoreBridge.fx(doom, "barrier_hit", center.add(way.scale(1.35)), center.add(way.scale(2.5)), 1.0f);
        CoreBridge.sfx(doom.level(), "barrier_hit", center, 0.9f, 1.0f);
        if (strength - taken < 1.0) {
            this.shatter(doom);
        }
        return (float) (hit.amount() - taken);
    }

    private void shatter(ServerPlayer doom) {
        this.open.remove(doom.getUUID());
        CoreBridge.cooldown(doom, this.id(), BARRIER_BREAK_COOLDOWN);
        CoreBridge.follow(doom, this.id(), "barrier_break", false);
        CoreBridge.fx(doom, "barrier_break", Targeting.center(doom), null, 1.0f);
        CoreBridge.sfx(doom.level(), "barrier_break", doom.position(), 1.2f, 1.0f);
        CoreBridge.stopMove(doom, this.id(), "broken");
    }

    @Override
    public void cancel(ServerPlayer doom, CancelReason reason) {
        if (this.open.remove(doom.getUUID()) != null) {
            CoreBridge.cooldown(doom, this.id(), BARRIER_COOLDOWN);
            if (reason != CancelReason.DISCONNECT) {
                this.lower(doom);
            }
        }
    }

    @Override
    public void clear() {
        this.open.clear();
    }
}
