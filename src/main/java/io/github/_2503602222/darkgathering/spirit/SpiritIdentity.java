package io.github._2503602222.darkgathering.spirit;

import java.util.Objects;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;

/** Survives entity replacement. The type key identifies a graduate, not a skin or pose. */
public record SpiritIdentity(UUID spiritId, ResourceLocation graduateType) {
    public SpiritIdentity {
        Objects.requireNonNull(spiritId);
        Objects.requireNonNull(graduateType);
    }
}
