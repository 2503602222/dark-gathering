package io.github._2503602222.darkgathering;

import io.github._2503602222.darkgathering.devtest.DarkGatheringDev;
import io.github._2503602222.darkgathering.devtest.entity.Relay;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(DarkGathering.ID)
@PrefixGameTestTemplate(false)
public final class RelayChecks {
    @GameTest(template = "platform", timeoutTicks = 100)
    public static void signalLifecycle(GameTestHelper test) {
        var type = DarkGatheringDev.RELAY.get();
        Relay relay = test.spawn(type, 0, 1, 0);
        Relay other = type.create(test.getLevel());
        test.assertTrue(other != null && relay.getAnimatableInstanceCache() != other.getAnimatableInstanceCache(),
                "Instances must not share their animation cache");
        test.assertTrue(relay.identity().spiritId().equals(relay.getUUID()), "Wrong test identity");
        relay.signal();
        long first = relay.sequence();
        relay.signal();
        test.assertTrue(!relay.interrupt(first), "Stale cancellation was accepted");
        var active = relay.currentAction().orElseThrow();
        test.assertTrue(active.sequence() > first, "Restart did not advance sequence");
        CompoundTag saved = relay.saveWithoutId(new CompoundTag());
        other.load(saved);
        test.assertTrue(other.currentAction().equals(relay.currentAction()), "Reload lost active signal");
        test.assertTrue(relay.interrupt(active.sequence()) && relay.currentAction().isEmpty(), "Cancel failed");
        relay.signal();
        test.runAfterDelay(Relay.DURATION + 3, () -> {
            test.assertTrue(relay.currentAction().isEmpty(), "One-shot did not expire");
            other.load(saved);
            test.assertTrue(other.currentAction().isEmpty(), "Stale signal replayed on load");
            test.succeed();
        });
    }
}
