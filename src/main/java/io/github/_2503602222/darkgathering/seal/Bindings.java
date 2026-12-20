package io.github._2503602222.darkgathering.seal;

import io.github._2503602222.darkgathering.spirit.*;
import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Server thread only. A body is a temporary projection, never a second persistent identity.
 * The saved form of every deployed doll is sealed. The projection itself is not saved. */
public final class Bindings extends SavedData implements SealLedger {
    public enum Form { CAGE, HAND, GROUND }
    public static final class Entry {
        public final HoldingKey key;
        private SealReference ref;
        private Form form;
        private UUID anchor;
        private UUID body;
        private UUID dropped;
        public UUID dropped(){return dropped;}
        public void dropped(UUID id){dropped=id;}
        private Entry(HoldingKey key,SealReference ref,Form form,UUID anchor) {
            this.key=key; this.ref=ref; this.form=form; this.anchor=anchor;
        }
        public SealReference ref(){return ref;}
        public Form form(){return form;}
        public UUID body(){return body;}
        public boolean matches(Form expected,UUID doll){
            return form==expected && Objects.equals(anchor,doll);
        }
        public boolean begin(UUID id) {
            if(body!=null || form==Form.CAGE) return false;
            body=Objects.requireNonNull(id);
            return true;
        }
        public void end(UUID id) { if(id.equals(body)) body=null; }
    }
    private ListTag archive=new ListTag();
    private UUID world=UUID.randomUUID();
    private final Map<HoldingKey,Entry> slots=new HashMap<>();
    private final Map<UUID,Entry> spirits=new HashMap<>();
    public static Bindings of(ServerLevel l) {
        return l.getServer().overworld().getDataStorage().computeIfAbsent(Bindings::load,Bindings::new,"dark_gathering_bonds");
    }
    public Entry find(SealReference ref) {
        if(ref==null) return null;
        Entry e=spirits.get(ref.spiritId());
        return e!=null && e.ref.equals(ref)?e:null;
    }
    public Entry get(HoldingKey k){return slots.get(k);}
    @Override public Optional<SpiritIdentity> occupant(HoldingKey key) {
        return Optional.ofNullable(get(key)).map(e->new SpiritIdentity(e.ref.spiritId(),key.graduateType()));
    }
    @Override public boolean isCurrent(SealReference r) {
        Entry e=find(r);
        return e!=null && e.body==null;
    }
    private Entry insert(Entry e){
        if(!world.equals(e.ref.worldId()) || slots.containsKey(e.key) || spirits.containsKey(e.ref.spiritId())
            || (e.form==Form.GROUND)!=(e.anchor!=null)) throw new IllegalArgumentException("Inconsistent seal ledger");
        slots.put(e.key,e); spirits.put(e.ref.spiritId(),e);
        return e;
    }
    public Entry issue(HoldingKey k){
        if(slots.containsKey(k)) return null;
        setDirty();
        return insert(new Entry(k,new SealReference(world,UUID.randomUUID(),UUID.randomUUID(),UUID.randomUUID(),0),Form.CAGE,null));
    }
    public void renewHeld(Entry e,UUID projection){
        if(e!=get(e.key) || e.form!=Form.HAND || !projection.equals(e.body)) throw new IllegalStateException("Invalid projection");
        rotate(e);
    }
    private void rotate(Entry e){
        e.dropped=null;
        var r=e.ref;
        e.ref=new SealReference(world,r.spiritId(),r.containerId(),UUID.randomUUID(),r.epoch()+1);
        setDirty();
    }
    public void move(Entry e,Form next,UUID anchor){
        if(e!=get(e.key) || e.body!=null || (next==Form.GROUND)!=(anchor!=null)) throw new IllegalStateException("Invalid seal move");
        rotate(e);
        e.form=next; e.anchor=anchor;
    }
    @Override public CompoundTag save(CompoundTag out){
        out.putUUID("World",world);
        ListTag list=new ListTag();
        for(Entry e:slots.values()){
            var t=e.ref.toTag();

            t.putString("Kind",e.key.graduateType().toString());
            t.putString("Form",e.form.name());
            if(e.anchor!=null)t.putUUID("Anchor",e.anchor);
            list.add(t);
        }
        out.putInt("Version",2);
        out.put("Slots",list);
        out.put("ArchivedSlots",archive.copy());
        return out;
    }
    public static Bindings load(CompoundTag in){
        Bindings b=new Bindings();
        b.world=in.getUUID("World");
        b.archive=in.getList("ArchivedSlots",Tag.TAG_COMPOUND).copy();
        // Sort before selecting so old HashMap order never decides the surviving identity.
        var rows=new ArrayList<CompoundTag>();
        for(Tag tag:in.getList("Slots",Tag.TAG_COMPOUND))rows.add((CompoundTag)tag);
        rows.sort(Comparator.<CompoundTag>comparingLong(t->t.getLong("epoch")).reversed()
            .thenComparing(t->t.getUUID("spirit").toString()));
        for(var t:rows){
            var key=new HoldingKey(new ResourceLocation(t.getString("Kind")));
            var r=SealReference.read(t).orElseThrow();
            if(b.slots.containsKey(key) || b.spirits.containsKey(r.spiritId())){
                b.archive.add(t.copy());
                com.mojang.logging.LogUtils.getLogger().warn("Duplicate legacy {} archived: {}",key,r.spiritId());
                b.setDirty();
                continue;
            }
            b.insert(new Entry(key,r,Form.valueOf(t.getString("Form")),t.hasUUID("Anchor")?t.getUUID("Anchor"):null));
        }
        if(in.getInt("Version")<2)b.setDirty();
        return b;
    }
}
