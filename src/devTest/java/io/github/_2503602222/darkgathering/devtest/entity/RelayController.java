package io.github._2503602222.darkgathering.devtest.entity;

import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;

/** Single writer for all bones. The server's snapshot is the only trigger. */
final class RelayController extends AnimationController<Relay> {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation SIGNAL = RawAnimation.begin().thenPlay("signal");
    private final Relay relay;
    private long seen = -1;

    RelayController(Relay relay) {
        super(relay, "pose", 2, state -> {
            RelayController controller = (RelayController) state.getController();
            if (relay.currentAction().isPresent()) {
                if (controller.seen != relay.sequence()) {
                    controller.seen = relay.sequence();
                    controller.forceAnimationReset();
                }
                return state.setAndContinue(SIGNAL);
            }
            return state.setAndContinue(relay.walking() ? WALK : IDLE);
        });
        this.relay = relay;
    }

    @Override protected double adjustTick(double tick) {
        double local = super.adjustTick(tick);
        // Tracking can start halfway through a signal. Keep transitions on GeckoLib's clock.
        if (getAnimationState() == State.RUNNING && getCurrentRawAnimation() == SIGNAL) {
            var action = relay.currentAction();
            if (action.isPresent()) {
                double elapsed = relay.level().getGameTime() - action.get().phaseStartTick();
                return Math.min(Relay.DURATION - 0.01, Math.max(0, elapsed + tick - Math.floor(tick)));
            }
        }
        return local;
    }
}
