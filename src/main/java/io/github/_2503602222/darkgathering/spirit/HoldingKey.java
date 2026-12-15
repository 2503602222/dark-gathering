package io.github._2503602222.darkgathering.spirit;

import java.util.Objects;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;

/** Uniqueness scope only. This key does not grant control or define an owner record. */
public record HoldingKey(UUID playerId, ResourceLocation graduateType) {
    public HoldingKey {
        Objects.requireNonNull(playerId);
        Objects.requireNonNull(graduateType);
    }
}
