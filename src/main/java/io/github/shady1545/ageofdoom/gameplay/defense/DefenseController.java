package io.github.shady1545.ageofdoom.gameplay.defense;

import io.github.shady1545.ageofdoom.gameplay.core.CoreBridge;
import java.util.List;
import mvhc.api.Defense.Verdict;
import net.minecraft.server.level.ServerPlayer;

/** Resolve one Doom defense before Core's general guard. Core handles dodge and ignored hits. */
public final class DefenseController {
    private final List<Defense> order;

    public DefenseController(Defense guard, Defense counter, Defense barrier) {
        this.order = List.of(guard, counter, barrier);
    }

    public void register() {
        mvhc.api.Defense.register("ageofdoom:defense", mvhc.api.Defense.GUARD + 1, this::defend);
    }

    private Verdict defend(mvhc.api.Defense.Hit incoming) {
        ServerPlayer doom = incoming.victim();
        if (!Float.isFinite(incoming.amount()) || incoming.amount() <= 0 || !doom.isAlive() || !CoreBridge.isDoom(doom)) {
            return Verdict.PASS;
        }
        Hit hit = new Hit(incoming.source(), incoming.type(), incoming.amount(), incoming.reflected());
        for (Defense defense : this.order) {
            if (defense.accepts(doom, hit)) {
                float remaining = defense.take(doom, hit);
                if (!Float.isFinite(remaining) || remaining >= hit.amount()) {
                    return Verdict.PASS;
                }
                return remaining <= 0 ? Verdict.ABSORB : Verdict.reduce(remaining);
            }
        }
        return Verdict.PASS;
    }
}
