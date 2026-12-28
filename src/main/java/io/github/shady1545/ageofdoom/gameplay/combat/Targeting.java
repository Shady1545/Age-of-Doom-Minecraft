package io.github.shady1545.ageofdoom.gameplay.combat;

import io.github.shady1545.ageofdoom.AgeOfDoom;
import io.github.shady1545.ageofdoom.gameplay.core.CoreBridge;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Who and what Doom's abilities may touch. All of it runs on the server. */
public final class Targeting {
    /** Bosses: they take damage but cannot be held, thrown or exiled. */
    public static final TagKey<EntityType<?>> UNBOUND =
            TagKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(AgeOfDoom.MOD_ID, "unbound"));

    private Targeting() {
    }

    public static boolean canBind(LivingEntity target) {
        return !target.getType().builtInRegistryHolder().is(UNBOUND);
    }

    public static Vec3 center(Entity e) {
        return e.getBoundingBox().getCenter();
    }

    public static boolean clear(Level level, Vec3 from, Vec3 to, Entity context) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, context))
                .getType() == HitResult.Type.MISS;
    }

    /** True if any of head, middle or feet can be reached in a straight line. */
    public static boolean sees(Level level, Vec3 from, LivingEntity target, Entity context) {
        return clear(level, from, center(target), context)
                || clear(level, from, target.getEyePosition(), context)
                || clear(level, from, target.position().add(0.0, 0.15, 0.0), context);
    }

    /** Hostile rules alone also allow cows and villagers. Souls only go for something that could be an enemy. */
    public static boolean isThreat(ServerPlayer doom, LivingEntity target) {
        if (target instanceof Player || target instanceof Enemy || target instanceof Mob mob && mob.getTarget() == doom) {
            return true;
        }
        return !(target instanceof AgeableMob || target instanceof AmbientCreature || target instanceof WaterAnimal);
    }

    /** Hostile targets around a point, nearest first, that the point can see. */
    public static List<LivingEntity> around(ServerPlayer doom, Vec3 center, double radius, String ability) {
        List<LivingEntity> out = new ArrayList<>(doom.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(radius + 1.0),
                e -> CoreBridge.hostile(doom, e, ability)
                        && distanceToBox(center, e.getBoundingBox()) <= radius
                        && sees(doom.level(), center, e, doom)));
        out.sort(Comparator.comparingDouble(e -> center(e).distanceToSqr(center)));
        return out;
    }

    public static double distanceToBox(Vec3 p, AABB box) {
        double dx = Math.max(0.0, Math.max(box.minX - p.x, p.x - box.maxX));
        double dy = Math.max(0.0, Math.max(box.minY - p.y, p.y - box.maxY));
        double dz = Math.max(0.0, Math.max(box.minZ - p.z, p.z - box.maxZ));
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /** The hostile target Doom looks at. Walls block it. A near miss of a few degrees still counts. */
    public static LivingEntity aimed(ServerPlayer doom, double range, String ability) {
        Vec3 eye = doom.getEyePosition();
        Vec3 look = doom.getLookAngle();
        Vec3 end = eye.add(look.scale(range));
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (LivingEntity e : doom.level().getEntitiesOfClass(LivingEntity.class,
                doom.getBoundingBox().expandTowards(look.scale(range)).inflate(2.0),
                e -> CoreBridge.hostile(doom, e, ability))) {
            Vec3 to = center(e).subtract(eye);
            double distance = to.length();
            if (distance > range + e.getBbWidth()) {
                continue;
            }
            Optional<Vec3> hit = e.getBoundingBox().inflate(0.3).clip(eye, end);
            double off = distance < 0.01 ? 0.0 : Math.toDegrees(Math.acos(Math.clamp(to.scale(1.0 / distance).dot(look), -1.0, 1.0)));
            if (hit.isEmpty() && off > 6.0 || !sees(doom.level(), eye, e, doom)) {
                continue;
            }
            double score = distance + (hit.isPresent() ? 0.0 : 8.0 + off);
            if (score < bestScore) {
                bestScore = score;
                best = e;
            }
        }
        return best;
    }

    /** Where Doom looks: the block face in front of him, or the end of the range in open air. */
    public static BlockHitResult aimedBlock(ServerPlayer doom, double range) {
        Vec3 eye = doom.getEyePosition();
        return doom.level().clip(new ClipContext(eye, eye.add(doom.getLookAngle().scale(range)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, doom));
    }

    /**
     * Safe standing place close to a point: loaded, inside the border, solid non-hurting floor, room for the body.
     *
     * @param down how far below the point the floor may be
     */
    public static Vec3 safeSpot(ServerLevel level, LivingEntity body, Vec3 near, int spread, int down) {
        BlockPos base = BlockPos.containing(near);
        Vec3 best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int dy = 2; dy >= -down; --dy) {
            for (int dx = -spread; dx <= spread; ++dx) {
                for (int dz = -spread; dz <= spread; ++dz) {
                    BlockPos pos = base.offset(dx, dy, dz);
                    double distance = Vec3.atBottomCenterOf(pos).distanceToSqr(near);
                    if (distance >= bestDistance || !usable(level, pos)) {
                        continue;
                    }
                    Vec3 floor = DismountHelper.findSafeDismountLocation(body.getType(), level, pos, true);
                    if (floor == null || !level.noCollision(body, body.getDimensions(body.getPose()).makeBoundingBox(floor))) {
                        continue;
                    }
                    if (!level.getFluidState(BlockPos.containing(floor)).isEmpty()) {
                        continue;
                    }
                    best = floor;
                    bestDistance = distance;
                }
            }
        }
        return best;
    }

    private static boolean usable(ServerLevel level, BlockPos pos) {
        return level.isInWorldBounds(pos) && level.getWorldBorder().isWithinBounds(pos)
                && level.hasChunksAt(pos.offset(-1, -1, -1), pos.offset(1, 2, 1));
    }
}
