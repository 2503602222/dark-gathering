package io.github._2503602222.darkgathering.spirit;

import java.util.Objects;
import net.minecraft.resources.ResourceLocation;

/** One slot per kind in a save's shared ledger, independent of carrier. */
public record HoldingKey(ResourceLocation graduateType) {
    public HoldingKey { Objects.requireNonNull(graduateType); }
}
