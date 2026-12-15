package io.github._2503602222.darkgathering.seal;

import io.github._2503602222.darkgathering.spirit.HoldingKey;
import io.github._2503602222.darkgathering.spirit.SpiritIdentity;
import java.util.Optional;

/** Read-only server queries. A later write must recheck both conditions atomically. */
public interface SealLedger {
    /** Includes reserved and recovering slots, even when no item or entity is loaded. */
    Optional<SpiritIdentity> occupant(HoldingKey slot);

    /** True only for a current, redeemable credential. Player permission is separate. */
    boolean isCurrent(SealReference reference);
}
