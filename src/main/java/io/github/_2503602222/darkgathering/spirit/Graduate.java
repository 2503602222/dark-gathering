package io.github._2503602222.darkgathering.spirit;

import io.github._2503602222.darkgathering.combat.ActionSnapshot;
import java.util.Optional;
import software.bernie.geckolib.animatable.GeoEntity;

/** Minimal shared view; each entity chooses its own navigation, goals and controllers. */
public interface Graduate extends GeoEntity {
    SpiritIdentity identity();

    /** Empty when idle. Never use client animation progress to settle combat. */
    Optional<ActionSnapshot> currentAction();
}
