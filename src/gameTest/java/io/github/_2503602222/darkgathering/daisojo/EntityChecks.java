package io.github._2503602222.darkgathering.daisojo;

import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.gametest.*;

@GameTestHolder("dark_gathering")
@PrefixGameTestTemplate(false)
public final class EntityChecks {
    @GameTest(template="platform")
    public static void poses(GameTestHelper t) {
        var monk=t.spawn(Daisojo.TYPE.get(),0,1,0);
        t.assertTrue(monk.currentAction().isEmpty() && monk.identity().spiritId().equals(monk.getUUID()),"idle identity");
        monk.chanting(true);
        t.assertTrue(monk.currentAction().orElseThrow().action().getPath().equals("chant"),"chant start");
        monk.hurt(monk.damageSources().magic(),1);
        t.assertTrue(monk.currentAction().orElseThrow().action().getPath().equals("hurt"),"reaction");
        var hand=Daisojo.HAND.get().create(t.getLevel());
        hand.begin(monk,60);
        t.getLevel().addFreshEntity(hand);
        t.assertTrue(hand.frame(0)==0,"hand timing");
        hand.discard();
        monk.discard();
        t.succeed();
    }
}
