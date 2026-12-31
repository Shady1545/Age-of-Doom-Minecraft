package io.github.shady1545.ageofdoom.gameplay.defense;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** One damage call against Doom. Two hits in the same tick are two of these, even from the same attacker. */
public record Hit(DamageSource source, String type, float amount, boolean reflected) {
    /** Where it came from, or null if nobody and nothing stands behind it. */
    public Vec3 origin() {
        Entity direct = this.source.getDirectEntity();
        return direct != null ? direct.position() : this.source.getSourcePosition();
    }
}
