package io.github._2503602222.darkgathering;

import static org.junit.jupiter.api.Assertions.*;

import io.github._2503602222.darkgathering.combat.ActionSnapshot;
import io.github._2503602222.darkgathering.seal.SealReference;
import io.github._2503602222.darkgathering.spirit.HoldingKey;
import java.util.HashSet;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class FoundationTest {
    private static final ResourceLocation TYPE = new ResourceLocation("test", "one");
    private final UUID player = UUID.randomUUID();
    private final SealReference ref = new SealReference(UUID.randomUUID(), UUID.randomUUID(),
            UUID.randomUUID(), UUID.randomUUID(), 7);

    @Test void slotIsScopedByPlayerAndType() {
        var occupied = new HashSet<HoldingKey>();
        assertTrue(occupied.add(new HoldingKey(player, TYPE)));
        assertFalse(occupied.add(new HoldingKey(player, TYPE)));
        assertTrue(occupied.add(new HoldingKey(UUID.randomUUID(), TYPE)));
        assertTrue(occupied.add(new HoldingKey(player, new ResourceLocation("test", "two"))));
    }

    @Test void copiedTagsRepresentTheSameCredential() {
        assertEquals(ref, SealReference.read(ref.toTag().copy()).orElseThrow());
    }

    @Test void futureFormatsAreLeftUntouched() {
        var input = ref.toTag();
        input.putInt("format", 2);
        var before = input.copy();
        assertTrue(SealReference.read(input).isEmpty());
        assertEquals(before, input);
    }

    @Test void incompleteOrCorruptCredentialsFailClosed() {
        for (String field : ref.toTag().getAllKeys()) {
            var tag = ref.toTag();
            tag.remove(field);
            assertTrue(SealReference.read(tag).isEmpty(), field);
        }
        var malformed = ref.toTag();
        malformed.putIntArray("spirit", new int[]{1});
        assertTrue(SealReference.read(malformed).isEmpty());
        var epoch = ref.toTag();
        epoch.putLong("epoch", -1L);
        assertTrue(SealReference.read(epoch).isEmpty());
    }

    @Test void phaseRejectsNegativeStartAndHandlesLongBoundaries() {
        assertThrows(IllegalArgumentException.class, () -> new ActionSnapshot(TYPE, 0, 0, -1, 1));
        var last = new ActionSnapshot(TYPE, 0, 0, Long.MAX_VALUE - 1, 2);
        assertTrue(last.contains(Long.MAX_VALUE));
        assertFalse(last.contains(Long.MIN_VALUE));
        assertTrue(new ActionSnapshot(TYPE, 0, 0, 0, 1).contains(0));
    }

    @Test void phaseEndBelongsToTheNextPhase() {
        var phase = new ActionSnapshot(TYPE, 1, 0, 100, 3);
        assertFalse(phase.contains(99));
        assertTrue(phase.contains(100));
        assertTrue(phase.contains(102));
        assertFalse(phase.contains(103));
        assertThrows(IllegalArgumentException.class, () -> new ActionSnapshot(TYPE, 1, 0, 0, 0));
    }
}
