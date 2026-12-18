package io.github._2503602222.darkgathering.config;

import com.google.gson.*;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.mojang.logging.LogUtils;
import java.io.*;
import java.nio.file.*;
import java.util.function.Function;
import org.slf4j.Logger;

/** Parse and validate in isolation, then publish a single immutable configuration. */
public final class GraduateFile<T> {
    private static final Logger LOG=LogUtils.getLogger();
    private final String key;
    private final T defaults;
    private final Function<JsonObject,T> decode;
    private volatile T active;
    private int version;

    public GraduateFile(String key,T defaults,Function<JsonObject,T> decode) {
        this.key=key;
        this.defaults=defaults;
        this.active=defaults;
        this.decode=decode;
    }
    public T get() { return active; }
    public int version() { return version; }
    public void reset() { active=defaults; version=0; }
    public synchronized boolean reload(Path config,boolean first) {
        Path path=config.resolve("dark_gathering/graduates").resolve(key+".json");
        try {
            if (first && Files.notExists(path)) {
                Files.createDirectories(path.getParent());
                Files.writeString(path,new GsonBuilder().setPrettyPrinting().create().toJson(defaults)+"\n",
                    StandardOpenOption.CREATE_NEW);
            }
            if (Files.size(path)>262144) throw new IOException("Configuration exceeds 256 KiB");
            try (JsonReader reader=new JsonReader(Files.newBufferedReader(path))) {
                reader.setLenient(false);
                JsonElement json=read(reader,0);
                if (!json.isJsonObject() || reader.peek()!=JsonToken.END_DOCUMENT)
                    throw new IOException("Expected a single JSON object");
                T next=decode.apply(json.getAsJsonObject());
                active=next;
                version++;
            }
            LOG.info("Loaded {} revision {}",path,version);
            return true;
        } catch (IOException | RuntimeException error) {
            LOG.error("Invalid graduate configuration {}. Keeping revision {}. {}",path,version,error.toString());
            return false;
        }
    }

    private static JsonElement read(JsonReader r,int depth) throws IOException {
        if (depth>8) throw new IOException("Nesting too deep at "+r.getPath());
        return switch (r.peek()) {
            case BEGIN_OBJECT -> {
                var result=new JsonObject();
                r.beginObject();
                while (r.hasNext()) {
                    String name=r.nextName();
                    if (result.has(name)) throw new IOException("Duplicate "+r.getPath());
                    result.add(name,read(r,depth+1));
                }
                r.endObject();
                yield result;
            }
            case BEGIN_ARRAY -> {
                var result=new JsonArray();
                r.beginArray();
                while (r.hasNext()) result.add(read(r,depth+1));
                r.endArray();
                yield result;
            }
            case NUMBER -> new JsonPrimitive(new java.math.BigDecimal(r.nextString()));
            case STRING -> new JsonPrimitive(r.nextString());
            default -> throw new IOException("Unexpected "+r.peek()+" at "+r.getPath());
        };
    }
}
