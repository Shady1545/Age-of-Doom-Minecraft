package io.github.shady1545.ageofdoom.gameplay.combat;

import io.github.shady1545.ageofdoom.AgeOfDoom;
import io.github.shady1545.ageofdoom.gameplay.core.CoreBridge;
import mvhc.api.HeroApi;
import mvhc.api.HitKind;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;

/** One place for the damage Doom deals, so kills are always his and Core sees the right damage type. */
public final class DoomDamage {
    /** Like a player attack, but tagged as no knockback: held targets must not be pushed out of the hold. */
    public static final ResourceKey<DamageType> SOUL =
            ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath(AgeOfDoom.MOD_ID, "soul"));

    private DoomDamage() {
    }

    /** Report the real delivery method even though Core builds a player attack source. */
    public static boolean spell(ServerPlayer doom, LivingEntity target, float amount, HitKind kind) {
        return CoreBridge.withoutHitZones(target, () -> HeroApi.hurt(doom, target, "magic", amount, kind));
    }

    /** Grasp throw and impact. Body zones are ignored. */
    public static boolean plain(ServerPlayer doom, LivingEntity target, float amount, String type) {
        return CoreBridge.withoutHitZones(target, () -> HeroApi.hurt(doom, target, type, amount, HitKind.OTHER));
    }

    public static boolean soul(ServerPlayer doom, LivingEntity target, float amount) {
        DamageSource source = ((ServerLevel) doom.level()).damageSources().source(SOUL, doom);
        return CoreBridge.withoutHitZones(target, () -> CoreBridge.hurt(target, source, amount, "magic"));
    }

    /** Energy sent back by Energy Counter. While it lands, no other counter may send it back again. */
    public static boolean reflected(ServerPlayer doom, LivingEntity target, float amount) {
        return CoreBridge.withoutHitZones(target, () -> mvhc.api.Defense.reflect(doom, target, amount, "energy"));
    }
}
