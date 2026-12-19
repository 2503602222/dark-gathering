package io.github._2503602222.darkgathering.daisojo;

import com.google.gson.*;
import java.util.*;
import io.github._2503602222.darkgathering.config.GraduateStats;
import io.github._2503602222.darkgathering.config.GraduateFile;

public record Rules(double chantRadius,double verticalRange,List<Stage> execute,List<Pulse> bosses,
                    double repeatSeconds,double repeatPercent,double handRadius,double handDamage,
                    double handIntervalSeconds,Set<String> extraBossIds,GraduateStats attributes) {
    public record Stage(double seconds,double hp) {}
    public record Pulse(double seconds,double percent) {}
    static final Rules DEFAULT=new Rules(16,16,List.of(new Stage(10,10),new Stage(20,50),new Stage(30,300)),
        List.of(new Pulse(40,10),new Pulse(50,20),new Pulse(60,30)),10,10,16,10,3,Set.of(),new GraduateStats(100,0,0,1,0,16));
    static final GraduateFile<Rules> FILE=new GraduateFile<>("daisojo",DEFAULT,Rules::parse);
    static int ticks(double seconds) { return (int)Math.round(seconds*20); }
    int interval() { return ticks(handIntervalSeconds); }
    static final int STRIKE_TICKS=20;
    static final int GRIP_TICK=10;
    int duration() { return Math.min(STRIKE_TICKS,interval()); }
    static int impactAt(int duration) { return (duration*GRIP_TICK+STRIKE_TICKS-1)/STRIKE_TICKS; }
    int impact() { return impactAt(duration()); }
    double threshold(long elapsed) {
        double hp=0;
        for (Stage s:execute) if (elapsed>=ticks(s.seconds)) hp=s.hp;
        return hp;
    }
    double pulse(long elapsed) {
        for (Pulse p:bosses) if (elapsed==ticks(p.seconds)) return p.percent;
        long after=elapsed-ticks(bosses.get(bosses.size()-1).seconds);
        return after>0 && after%ticks(repeatSeconds)==0 ? repeatPercent : 0;
    }

    private static void fields(JsonObject obj,String... names) {
        Set<String> keys=Set.of(names);
        for (String name:names) if (!obj.has(name)) throw new IllegalArgumentException("Missing "+name);
        for (String name:obj.keySet()) if (!keys.contains(name)) throw new IllegalArgumentException("Unexpected "+name);
    }
    static double number(JsonObject o,String key,double min,double max) {
        var e=o.get(key);
        if (!e.isJsonPrimitive() || !e.getAsJsonPrimitive().isNumber())
            throw new IllegalArgumentException(key+" must be a JSON number");
        double v=e.getAsDouble();
        if (!Double.isFinite(v) || v<min || v>max)
            throw new IllegalArgumentException(key+" must be in ["+min+", "+max+"]");
        return v;
    }
    private static double seconds(JsonObject o,String key,double min) {
        double v=number(o,key,min,86400);
        if (Math.abs(v*20-Math.rint(v*20))>1e-7)
            throw new IllegalArgumentException(key+" must be a multiple of 0.05 seconds");
        return v;
    }
    private static JsonArray list(JsonObject o,String k,int min,int max) {
        if (!o.get(k).isJsonArray()) throw new IllegalArgumentException(k+" must be an array");
        var a=o.getAsJsonArray(k);
        if (a.size()<min || a.size()>max) throw new IllegalArgumentException(k+" count must be "+min+".."+max);
        return a;
    }
    static Rules parse(JsonObject o) {
        var stats=DEFAULT.attributes().withOverrides(o);
        var combat=o.deepCopy();
        combat.remove("attributes");
        fields(combat,"chantRadius","verticalRange","execute","bosses","repeatSeconds","repeatPercent",
            "handRadius","handDamage","handIntervalSeconds","extraBossIds");
        var stages=new ArrayList<Stage>();
        var pulses=new ArrayList<Pulse>();
        double last=0, hp=0;
        for (JsonElement e:list(o,"execute",1,64)) {
            JsonObject obj=e.getAsJsonObject();
            fields(obj,"seconds","hp");
            double t=seconds(obj,"seconds",.05), value=number(obj,"hp",.001,1e9);
            if (t<=last || value<hp) throw new IllegalArgumentException("execute: ascending times and nondecreasing hp required");
            stages.add(new Stage(t,value));
            last=t; hp=value;
        }
        last=0;
        for (JsonElement e:list(o,"bosses",1,64)) {
            JsonObject obj=e.getAsJsonObject();
            fields(obj,"seconds","percent");
            double t=seconds(obj,"seconds",.05);
            if (t<=last) throw new IllegalArgumentException("bosses: seconds must increase");
            pulses.add(new Pulse(t,number(obj,"percent",.001,100)));
            last=t;
        }
        var ids=new HashSet<String>();
        for (JsonElement e:list(o,"extraBossIds",0,1024)) {
            if (!e.isJsonPrimitive() || !e.getAsJsonPrimitive().isString()
                || !e.getAsString().matches("[a-z0-9_.-]+:[a-z0-9_./-]+") || !ids.add(e.getAsString()))
                throw new IllegalArgumentException("Invalid or duplicate extraBossIds entry: "+e);
        }
        return new Rules(number(o,"chantRadius",.1,128),number(o,"verticalRange",.1,128),
            List.copyOf(stages),List.copyOf(pulses),seconds(o,"repeatSeconds",.05),number(o,"repeatPercent",.001,100),
            number(o,"handRadius",.1,128),number(o,"handDamage",0,1000000),
            seconds(o,"handIntervalSeconds",.5),Set.copyOf(ids),stats);
    }
}
