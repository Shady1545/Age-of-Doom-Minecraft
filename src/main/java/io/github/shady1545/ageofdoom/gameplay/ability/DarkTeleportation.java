package io.github.shady1545.ageofdoom.gameplay.ability;

import static io.github.shady1545.ageofdoom.gameplay.DoomBalance.*;

import io.github.shady1545.ageofdoom.gameplay.CancelReason;
import io.github.shady1545.ageofdoom.gameplay.DoomGameplay;
import io.github.shady1545.ageofdoom.gameplay.DoomIds;
import io.github.shady1545.ageofdoom.gameplay.combat.Targeting;
import io.github.shady1545.ageofdoom.gameplay.core.CoreBridge;
import io.github.shady1545.ageofdoom.gameplay.event.DoomMoments;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** 2. Doom vanishes in black mist and appears at the safe place he looked at. */
public final class DarkTeleportation implements Ability {
    private record Jump(long id, ServerLevel level, Vec3 from, Vec3 to, long arriveAt) {
    }

    private final Map<UUID, Jump> jumps = new HashMap<>();

    @Override
    public String id() {
        return DoomIds.DARK_TELEPORTATION;
    }

    @Override
    public void use(ServerPlayer doom) {
        ServerLevel level = doom.level();
        Vec3 to = this.jumps.containsKey(doom.getUUID()) ? null : this.goal(doom);
        if (to == null) {
            CoreBridge.refund(doom, this.id());
            DoomGameplay.tell(doom, "ageofdoom.message.no_safe_place");
            return;
        }
        Vec3 from = doom.position();
        Jump j = new Jump(UseIds.next(), level, from, to, level.getGameTime() + TELEPORT_VANISH);
        this.jumps.put(doom.getUUID(), j);
        CoreBridge.cooldown(doom, this.id(), TELEPORT_COOLDOWN);
        CoreBridge.animate(doom, this.id(), "teleport_vanish", false);
        CoreBridge.fx(doom, "teleport_out", Targeting.center(doom), null, 1.0f);
        CoreBridge.fx(doom, "teleport_mark", to, null, 1.0f);
        CoreBridge.sfx(level, "teleport_out", from, 1.0f, 1.0f);
        DoomMoments.send(l -> l.teleportStarted(j.id(), doom, from, to, TELEPORT_VANISH));
    }

    private Vec3 goal(ServerPlayer doom) {
        ServerLevel level = doom.level();
        BlockHitResult hit = Targeting.aimedBlock(doom, TELEPORT_RANGE);
        Vec3 point = hit.getLocation();
        if (hit.getType() != HitResult.Type.MISS) {
            // Step out of the wall Doom looks at, so he lands in front of it and not on its far side.
            point = point.add(Vec3.atLowerCornerOf(hit.getDirection().getUnitVec3i()).scale(0.6));
        }
        Vec3 spot = Targeting.safeSpot(level, doom, point, 2, hit.getType() == HitResult.Type.MISS ? 12 : 4);
        if (spot == null || spot.distanceTo(doom.position()) > TELEPORT_RANGE + 6.0) {
            return null;
        }
        Vec3 head = spot.add(0.0, doom.getEyeHeight(), 0.0);
        // No jumping through walls: the place must be visible from the eyes or from the point he looked at.
        return Targeting.clear(level, doom.getEyePosition(), head, doom) || Targeting.clear(level, point, head, doom) ? spot : null;
    }

    @Override
    public void tick(MinecraftServer server) {
        for (Map.Entry<UUID, Jump> e : List.copyOf(this.jumps.entrySet())) {
            ServerPlayer doom = server.getPlayerList().getPlayer(e.getKey());
            Jump j = e.getValue();
            if (doom == null || this.jumps.get(e.getKey()) != j) {
                continue;
            }
            long left = j.arriveAt() - j.level().getGameTime();
            doom.setDeltaMovement(0.0, Math.min(0.0, doom.getDeltaMovement().y), 0.0);
            doom.syncVelocity = true;
            if (left == TELEPORT_VANISH / 2) {
                doom.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, TELEPORT_VANISH / 2 + 3, 0, false, false, false));
            }
            if (left <= 0) {
                this.arrive(doom, j);
            }
        }
    }

    private void arrive(ServerPlayer doom, Jump j) {
        ServerLevel level = j.level();
        Vec3 to = level.noCollision(doom, doom.getDimensions(doom.getPose()).makeBoundingBox(j.to()))
                ? j.to() : Targeting.safeSpot(level, doom, j.to(), 2, 3);
        if (to == null) {
            CoreBridge.refund(doom, this.id());
            this.cancel(doom, CancelReason.FAILED);
            return;
        }
        this.jumps.remove(doom.getUUID());
        doom.stopRiding();
        doom.teleportTo(level, to.x, to.y, to.z, Set.of(), doom.getYRot(), doom.getXRot(), false);
        doom.setDeltaMovement(Vec3.ZERO);
        doom.resetFallDistance();
        CoreBridge.animate(doom, this.id(), "teleport_appear", false);
        CoreBridge.fx(doom, "teleport_in", to.add(0.0, 1.0, 0.0), null, 1.0f);
        CoreBridge.sfx(level, "teleport_in", to, 1.0f, 1.0f);
        DoomMoments.send(l -> l.teleportEnded(j.id(), doom, null));
    }

    @Override
    public void cancel(ServerPlayer doom, CancelReason reason) {
        Jump j = this.jumps.remove(doom.getUUID());
        if (j == null) {
            return;
        }
        CoreBridge.stopAnimation(doom, this.id(), "teleport_vanish");
        DoomMoments.send(l -> l.teleportEnded(j.id(), doom, reason));
    }

    @Override
    public void clear() {
        this.jumps.clear();
    }
}
