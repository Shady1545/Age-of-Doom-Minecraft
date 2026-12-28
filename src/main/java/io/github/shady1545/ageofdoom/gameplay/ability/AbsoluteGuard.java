package io.github.shady1545.ageofdoom.gameplay.ability;

import static io.github.shady1545.ageofdoom.gameplay.DoomBalance.*;

import io.github.shady1545.ageofdoom.gameplay.CancelReason;
import io.github.shady1545.ageofdoom.gameplay.DoomIds;
import io.github.shady1545.ageofdoom.gameplay.core.CoreBridge;
import io.github.shady1545.ageofdoom.gameplay.defense.Defense;
import io.github.shady1545.ageofdoom.gameplay.defense.Hit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** 9. A short window in which one hand stops the first hit from the front completely, whatever it is made of. */
public final class AbsoluteGuard implements Ability, Defense {
    private final Map<UUID, Long> windows = new HashMap<>();

    @Override
    public String id() {
        return DoomIds.ABSOLUTE_GUARD;
    }

    @Override
    public void use(ServerPlayer doom) {
        this.windows.put(doom.getUUID(), doom.level().getGameTime() + GUARD_WINDOW);
        CoreBridge.cooldown(doom, this.id(), GUARD_MISS_COOLDOWN);
        CoreBridge.animate(doom, this.id(), "guard_raise", false);
        CoreBridge.fx(doom, "guard_ready", CoreBridge.mainHand(doom), null, 1.0f);
        CoreBridge.sfx(doom.level(), "guard_ready", doom.position(), 0.5f, 1.0f);
    }

    public boolean open(ServerPlayer doom) {
        Long until = this.windows.get(doom.getUUID());
        return until != null && doom.level().getGameTime() <= until;
    }

    @Override
    public boolean accepts(ServerPlayer doom, Hit hit) {
        if (!this.open(doom)) {
            return false;
        }
        Vec3 origin = hit.origin();
        if (origin == null) {
            return false; // fire, falling, hunger: nothing a hand could stop
        }
        Vec3 to = origin.subtract(doom.position()).multiply(1.0, 0.0, 1.0);
        Vec3 front = Vec3.directionFromRotation(0.0f, doom.getYRot());
        return to.lengthSqr() < 1.0E-4 || to.normalize().dot(front) >= Math.cos(Math.toRadians(GUARD_ARC));
    }

    @Override
    public float take(ServerPlayer doom, Hit hit) {
        this.windows.remove(doom.getUUID());
        CoreBridge.cooldown(doom, this.id(), GUARD_SUCCESS_COOLDOWN);
        Vec3 palm = CoreBridge.mainHand(doom);
        CoreBridge.animate(doom, this.id(), "guard_stop", false);
        CoreBridge.fx(doom, "guard_stop", palm, null, 1.0f);
        CoreBridge.sfx(doom.level(), "guard_stop", palm, 1.2f, 1.0f);
        CoreBridge.hitstop(doom, 5, 0.6f);
        return 0.0f;
    }

    @Override
    public void tick(MinecraftServer server) {
        for (Map.Entry<UUID, Long> e : List.copyOf(this.windows.entrySet())) {
            ServerPlayer doom = server.getPlayerList().getPlayer(e.getKey());
            if (doom != null && doom.level().getGameTime() > e.getValue()) {
                this.windows.remove(e.getKey());
                CoreBridge.animate(doom, this.id(), "guard_miss", false);
            }
        }
    }

    @Override
    public void cancel(ServerPlayer doom, CancelReason reason) {
        if (this.windows.remove(doom.getUUID()) != null) {
            CoreBridge.stopAnimation(doom, this.id(), "guard_raise");
        }
    }

    @Override
    public void clear() {
        this.windows.clear();
    }
}
