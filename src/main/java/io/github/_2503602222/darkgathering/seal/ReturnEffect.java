package io.github._2503602222.darkgathering.seal;

import net.minecraft.core.particles.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Presentation only. Override emit and opacity to replace the whole sequence. */
public class ReturnEffect {
    public enum Style { HOSTILE, NEUTRAL, FRIENDLY }
    public final Style style;
    public final int ticks;
    private final ParticleOptions particle;
    private final DustParticleOptions tint;
    public ReturnEffect(Style style,int ticks,int rgb,ParticleOptions particle) {
        this.style=style;
        this.ticks=Math.max(1,ticks);
        this.particle=particle;
        tint=new DustParticleOptions(new Vector3f((rgb>>16&255)/255f,(rgb>>8&255)/255f,(rgb&255)/255f),1.3f);
    }
    public float opacity(float t){return 1-t*t*(3-2*t);}
    public void emit(ServerLevel level,Vec3 source,Vec3 dest,float t) {
        if(style==Style.FRIENDLY)return;
        if(style==Style.NEUTRAL){
            level.sendParticles(particle,source.x,source.y,source.z,10,.55,.7,.55,.045);
            level.sendParticles(tint,source.x,source.y,source.z,5,.55,.7,.55,.02);
            return;
        }
        for(int i=0;i<6;i++){
            double k=Math.max(0,Math.min(1,1.45*t-i*.09)),a=k*10+i*2,r=(1-k)*.66;
            Vec3 p=source.lerp(dest,k).add(r*Math.sin(a),.45*Math.sin(k*Math.PI),r*Math.cos(a));
            level.sendParticles(i%3==0?tint:particle,p.x,p.y,p.z,4,.09,.11,.09,.012);
        }
    }
}
