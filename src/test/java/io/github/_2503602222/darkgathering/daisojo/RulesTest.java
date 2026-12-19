package io.github._2503602222.darkgathering.daisojo;

import com.google.gson.*;
import io.github._2503602222.darkgathering.config.GraduateFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;

class RulesTest {
    @Test void exactWindows() {
        var r=Rules.DEFAULT;
        for(int t=0;t<=2000;t++){
            assertEquals(t<200?0:t<400?10:t<600?50:300,r.threshold(t));
            assertEquals(t==800?10:t==1000?20:t==1200?30:t>1200 && t%200==0?10:0,r.pulse(t));
        }
        assertEquals(60,r.interval());
        assertEquals(10,r.impact());
        assertEquals(20,r.duration());
    }

    @Test void transaction(@TempDir Path dir) throws Exception {
        var file=new GraduateFile<>("daisojo",Rules.DEFAULT,Rules::parse);
        assertTrue(file.reload(dir,true));
        var path=dir.resolve("dark_gathering/graduates/daisojo.json");
        var valid=Files.readString(path).replace("\"handDamage\": 10.0","\"handDamage\": 37.0");
        Files.writeString(path,valid);
        assertTrue(file.reload(dir,false));
        var before=file.get();
        assertEquals(37,before.handDamage());
        for(String bad:new String[]{"[]","{","{}","null",valid+"{}",valid.replaceFirst("\\{","{\"handDamage\":9,"),
            valid.replace("\"chantRadius\": 16.0","\"chantRadius\": -2"),
            valid.replace("\"percent\": 10.0","\"percent\": 101"),
            valid.replace("\"seconds\": 20.0","\"seconds\": 10.0"),
            valid.replace("\"handDamage\": 37.0","\"handDamage\": \"37\""),
            valid.replace("\"repeatSeconds\": 10.0","\"repeatSeconds\": 0")}){
            Files.writeString(path,bad);
            assertFalse(file.reload(dir,false));
            assertSame(before,file.get());
            assertEquals(2,file.version());
        }
        Files.delete(path);
        assertFalse(file.reload(dir,false));
        assertSame(before,file.get());
    }
}
