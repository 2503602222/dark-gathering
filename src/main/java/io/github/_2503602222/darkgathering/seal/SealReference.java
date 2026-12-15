package io.github._2503602222.darkgathering.seal;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/** Untrusted container payload. Never an entity snapshot or proof of authority. */
public record SealReference(UUID worldId, UUID spiritId, UUID containerId,
                            UUID credentialId, long epoch) {
    private static final int FORMAT = 1;

    public SealReference {
        Objects.requireNonNull(worldId);
        Objects.requireNonNull(spiritId);
        Objects.requireNonNull(containerId);
        Objects.requireNonNull(credentialId);
        if (epoch < 0) {
            throw new IllegalArgumentException("Negative credential epoch");
        }
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("format", FORMAT);
        tag.putUUID("world", worldId);
        tag.putUUID("spirit", spiritId);
        tag.putUUID("container", containerId);
        tag.putUUID("credential", credentialId);
        tag.putLong("epoch", epoch);
        return tag;
    }

    /** Unreadable data must be retained for inspection, never auto-replaced. */
    public static Optional<SealReference> read(CompoundTag tag) {
        if (!tag.contains("format", Tag.TAG_INT) || tag.getInt("format") != FORMAT
                || !tag.hasUUID("world") || !tag.hasUUID("spirit")
                || !tag.hasUUID("container") || !tag.hasUUID("credential")
                || !tag.contains("epoch", Tag.TAG_LONG) || tag.getLong("epoch") < 0) {
            return Optional.empty();
        }
        return Optional.of(new SealReference(tag.getUUID("world"), tag.getUUID("spirit"),
                tag.getUUID("container"), tag.getUUID("credential"), tag.getLong("epoch")));
    }
}
