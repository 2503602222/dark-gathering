package io.github._2503602222.darkgathering.combat;

import java.util.Objects;
import net.minecraft.resources.ResourceLocation;

/** Public phase timing within one deployment. Advance sequence for each new action. */
public record ActionSnapshot(ResourceLocation action, long sequence, int phase,
                             long phaseStartTick, int durationTicks) {
    public ActionSnapshot {
        Objects.requireNonNull(action);
        if (sequence < 0 || phase < 0 || phaseStartTick < 0 || durationTicks <= 0) {
            throw new IllegalArgumentException("Invalid action sequence, phase, start or duration");
        }
    }

    /** Half-open interval; avoids overflowing the absolute end tick. */
    public boolean contains(long gameTick) {
        long elapsed = gameTick - phaseStartTick;
        return elapsed >= 0 && elapsed < durationTicks;
    }
}
