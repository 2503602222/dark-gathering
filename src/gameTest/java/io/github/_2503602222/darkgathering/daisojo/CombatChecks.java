package io.github._2503602222.darkgathering.daisojo;

import java.util.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.gametest.*;
import net.minecraftforge.common.util.FakePlayerFactory;

@GameTestHolder("dark_gathering")
@PrefixGameTestTemplate(false)
public final class CombatChecks {
    private static Rules rules(double r,double hands,Set<String> bosses) {
        var d=Rules.DEFAULT;
        return new Rules(r,2,d.execute(),d.bosses(),10,10,r,hands,3,bosses,d.attributes());
    }
    private static <T extends Mob> T mob(GameTestHelper t,EntityType<T> type,double hp) {
        var m=t.spawn(type,0,1,0);
        m.setNoAi(true);
        m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(hp);
        m.setHealth((float)hp);
        return m;
    }
    @GameTest(template="platform")
    public static void thresholds(GameTestHelper t) {
        var level=t.getLevel();
        var monk=mob(t,Daisojo.TYPE.get(),100);
        var m=mob(t,EntityType.COW,301);
        var c=monk.combat;
        var r=rules(2,0,Set.of());
        c.update(level,0,r);
        t.assertTrue(monk.currentAction().isPresent(),"no chant");
        c.update(level,199,r);
        m.setHealth(11);
        c.update(level,200,r);
        t.assertTrue(m.isAlive(),"premature execution");
        m.setHealth(10);
        c.update(level,201,r);
        t.assertTrue(!m.isAlive() && monk.currentAction().isEmpty(),"continuous threshold or reset");
        m.discard();
        var a=mob(t,EntityType.COW,50);
        var b=mob(t,EntityType.SHEEP,300);
        var big=mob(t,EntityType.PIG,301);
        c.update(level,300,r);
        c.update(level,699,r);
        t.assertTrue(a.isAlive(),"early second stage");
        c.update(level,700,r);
        t.assertTrue(!a.isAlive() && b.isAlive(),"second stage");
        c.update(level,900,r);
        t.assertTrue(!b.isAlive() && big.isAlive(),"third stage");
        var late=mob(t,EntityType.COW,299);
        c.update(level,1330,r);
        t.assertTrue(!late.isAlive() && big.isAlive(),"late target must share global progress");
        for (var e:List.of(a,b,big,late,monk)) e.discard();
        t.succeed();
    }
    @GameTest(template="platform")
    public static void bossTimeline(GameTestHelper t) {
        var level=t.getLevel();
        var monk=mob(t,Daisojo.TYPE.get(),100);
        var m=mob(t,EntityType.COW,100);
        var r=rules(2,0,Set.of("minecraft:cow"));
        var next=rules(2,0,Set.of());
        var wither=EntityType.WITHER.create(level);
        t.assertTrue(Targets.boss(wither,next),"missing vanilla boss tag");
        var c=monk.combat;
        c.update(level,0,r);
        for (int i=1;i<=1405;i++) {
            c.update(level,i,next);
            int hp=i<800?100:i<1000?90:i<1200?70:i<1400?40:30;
            t.assertTrue(Math.abs(m.getHealth()-hp)<.01,"boss hp at "+i+" got "+m.getHealth());
        }
        m.discard();
        c.update(level,1406,next);
        t.assertTrue(c.progress()==0 && monk.currentAction().isEmpty(),"stale timer");
        var fresh=mob(t,EntityType.COW,10);
        c.update(level,1500,next);
        c.update(level,1700,next);
        t.assertTrue(!fresh.isAlive(),"new rules were not adopted");
        fresh.discard(); monk.discard();
        t.succeed();
    }
    @GameTest(template="platform")
    public static void multiTarget(GameTestHelper t) {
        var level=t.getLevel();
        var monk=mob(t,Daisojo.TYPE.get(),100);
        var r=rules(2,10,Set.of());
        var targets=new ArrayList<Mob>();
        for (int i=0;i<64;i++) targets.add(mob(t,EntityType.COW,30));
        var other=mob(t,Daisojo.TYPE.get(),100);
        var outside=mob(t,EntityType.PIG,25);
        outside.setPos(monk.getX()+1.5,monk.getY(),monk.getZ()+1.5);
        var leaving=mob(t,EntityType.SHEEP,30);
        var c=monk.combat;
        long start=System.nanoTime();
        c.update(level,0,r);
        t.assertTrue(c.visualCount()==32,"visual cap");
        leaving.setPos(monk.getX()+3,monk.getY(),monk.getZ());
        for(int i=1;i<10;i++) c.update(level,i,r);
        t.assertTrue(targets.get(0).getHealth()==30,"early hit");
        c.update(level,10,r);
        c.update(level,11,r);
        for(var e:targets) t.assertTrue(e.getHealth()==20,"missed or duplicate grasp");
        t.assertTrue(monk.getHealth()==100 && other.getHealth()==90,"faction/self filter");
        t.assertTrue(outside.getHealth()==25 && leaving.getHealth()==30,"range or movement");
        for(int i=12;i<=59;i++) {
            c.update(level,i,r);
            if (i>=20) t.assertTrue(c.visualCount()==0,"hand lingered between volleys");
        }
        for(int i=60;i<=89;i++) c.update(level,i,r);
        for(var e:targets) t.assertTrue(e.getHealth()==10,"second wave");
        System.out.println("DG metrics 64 cows plus graduate, 90 updates, 32 visual cap: "+(System.nanoTime()-start)/1000000.0+" ms");
        c.reset();
        t.assertTrue(c.visualCount()==0,"visual leak");
        targets.forEach(Entity::discard);
        for(var e:List.of(other,monk,outside,leaving)) e.discard();
        t.succeed();
    }
    @GameTest(template="platform")
    public static void players(GameTestHelper t) {
        var p=FakePlayerFactory.getMinecraft(t.getLevel());
        var monk=mob(t,Daisojo.TYPE.get(),100);
        boolean old=p.getAbilities().invulnerable;
        try {
            p.getAbilities().invulnerable=false;
            t.assertTrue(Targets.valid(monk,p),"player or summoner exempt");
            t.assertTrue(Recital.CHANT_TARGETS.allows(p) && !Recital.HAND_TARGETS.allows(p),"skill player mask");
            monk.hurt(t.getLevel().damageSources().playerAttack(p),1);
            t.assertTrue(!Recital.HAND_TARGETS.allows(p),"retaliation bypass");
            p.getAbilities().invulnerable=true;
            t.assertTrue(!Targets.valid(monk,p),"invulnerable player targeted");
        } finally { p.getAbilities().invulnerable=old; monk.discard(); }
        t.succeed();
    }
}
