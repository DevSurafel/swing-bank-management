package bms.db;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DatabaseTest {

    @Test
    void parsesDotEnvFile(@TempDir Path dir) throws Exception {
        Path env = dir.resolve(".env");
        Files.writeString(env, "# comment\nDB_URL=jdbc:mysql://db:3306/bms\nDB_USER = bank\nDB_PASSWORD=\"s3cr=t\"\n\nBROKEN\n");
        Map<String, String> values = Database.readDotEnv(env);
        assertEquals("jdbc:mysql://db:3306/bms", values.get("DB_URL"));
        assertEquals("bank", values.get("DB_USER"));
        assertEquals("s3cr=t", values.get("DB_PASSWORD"));
        assertFalse(values.containsKey("BROKEN"));
    }

    @Test
    void missingDotEnvGivesEmptyMap(@TempDir Path dir) {
        assertTrue(Database.readDotEnv(dir.resolve("nope.env")).isEmpty());
    }

    @Test
    void systemPropertyWinsOverDotEnvAndFallback() {
        String key = "BMS_TEST_SETTING_" + System.nanoTime();
        assertEquals("fallback", Database.setting(key, "fallback", Map.of()));
        assertEquals("from-file", Database.setting(key, "fallback", Map.of(key, "from-file")));
        System.setProperty(key, "from-prop");
        try {
            assertEquals("from-prop", Database.setting(key, "fallback", Map.of(key, "from-file")));
        } finally {
            System.clearProperty(key);
        }
    }
}
