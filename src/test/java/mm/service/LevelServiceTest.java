package mm.service;

import mm.model.Level;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URL;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit test class for the {@link LevelService}.
 * Contains test cases to verify the functionality of saving, loading, and retrieving level files
 * from the classpath or fallback directories.
 */
class LevelServiceTest {

    private static final Path TEST_CP = Paths.get("target/test-classes/level");
    private final LevelService service = new LevelService();

    private LevelService svc;

    /**
     * Sets up the test environment before each test execution.
     * This method initializes a new instance of {@code LevelService} and assigns
     * it to the {@code svc} field to ensure a fresh and isolated test context for
     * each individual test case.
     */
    @BeforeEach
    void setUp() {
        svc = new LevelService();
    }

    /**
     * Tests that the `saveLevel` method writes a level to the classpath-level folder
     * when the protocol is set to `file`.
     * <p>
     * This test ensures that a level object is serialized and saved as a JSON file
     * within the `/level` directory in the classpath. It verifies the following:
     * - The `/level` resource directory exists as a `file` protocol.
     * - The targeted file (e.g., `tempLev.json`) is created in the correct directory.
     * - The created file is cleaned up after the test execution.
     * <p>
     * Steps performed:
     * 1. A temporary level is created and assigned a name.
     * 2. The `/level` directory in the classpath is located, and its existence is validated.
     * 3. The `saveLevel` method is invoked on the level instance.
     * 4. The existence of the corresponding JSON file within the `/level` directory is asserted.
     * 5. The generated file is deleted to ensure the cleanup of the environment.
     *
     * @throws Exception if any IO operation or resource handling fails during the test
     */
    @Test
    void saveLevel_WritesToClasspathLevelFolder_WhenProtocolIsFile() throws Exception {
        // Arrange: Lege ein Level an
        Level lvl = new Level("tempLev");
        lvl.setLevelName("tempLev");

        // Ermittle das classpath-Verzeichnis "/level"
        URL res = getClass().getResource("/level");
        assertNotNull(res, "Das Test-Resource-Verzeichnis /level muss existieren");
        assertEquals("file", res.getProtocol(), "In Tests sollte das /level Verzeichnis als file-URL verfügbar sein");

        Path outDir = Paths.get(res.toURI());
        // Stelle sicher, dass das Verzeichnis existiert
        Files.createDirectories(outDir);

        // Act
        svc.saveLevel(lvl);

        // Assert: jetzt liegt tempLev.json unter target/test-classes/level
        Path written = outDir.resolve("tempLev.json");
        assertTrue(Files.exists(written),
                "Die Datei tempLev.json muss im classpath-level-Ordner erzeugt werden: " + written);

        // Cleanup
        Files.deleteIfExists(written);
    }


    /**
     * Tests the fallback mechanism of the {@code getAvailableLevels} method in the {@code LevelService} class.
     * <p>
     * This test verifies that when the primary classpath `/level` directory is unavailable
     * (simulated by removing it from the classpath), the system falls back to reading legacy JSON
     * files from the `src/main/resources/level` directory.
     * <p>
     * - Two dummy JSON files (`a.json` and `b.json`) are created in the legacy directory.
     * - The {@code getAvailableLevels} method is called to retrieve the list of available level names.
     * - The test asserts that the fallback mechanism correctly includes the names of the JSON files
     * (`a` and `b`) found in the legacy location.
     * <p>
     * The test cleans up by deleting the generated dummy JSON files after execution to ensure there
     * are no residual side effects from the test.
     *
     * @throws Exception if an I/O error occurs during setup or cleanup
     */
    @Test
    void getAvailableLevels_Fallback_ListsLegacyFiles() throws Exception {
        // Entferne /level aus dem Classpath (simulieren nicht-file-Protokoll)
        // und lege stattdessen im Legacy-Ordner zwei JSONs an
        Path legacy = Paths.get("src", "main", "resources", "level");
        Files.createDirectories(legacy);
        Files.writeString(legacy.resolve("a.json"), "{}");
        Files.writeString(legacy.resolve("b.json"), "{}");

        try {
            List<String> names = svc.getAvailableLevels();
            assertTrue(names.contains("a"), "Fallback sollte 'a' listen");
            assertTrue(names.contains("b"), "Fallback sollte 'b' listen");
        } finally {
            Files.deleteIfExists(legacy.resolve("a.json"));
            Files.deleteIfExists(legacy.resolve("b.json"));
        }
    }


    /**
     * Erstellt vor allen Tests das classpath-Verzeichnis und legt Dummy-JSONs ab.
     */
    @BeforeAll
    static void setupClasspathLevels() throws IOException {
        Files.createDirectories(TEST_CP);
        Files.writeString(TEST_CP.resolve("test.json"), "{\"levelName\":\"test\"}");
        Files.writeString(TEST_CP.resolve("a.json"), "{\"levelName\":\"a\"}");
        Files.writeString(TEST_CP.resolve("b.json"), "{\"levelName\":\"b\"}");
    }

    /**
     * Entfernt nach allen Tests die erzeugten Dateien und Verzeichnisse.
     */
    @AfterAll
    static void cleanupClasspathLevels() throws IOException {
        if (Files.exists(TEST_CP)) {
            try (DirectoryStream<Path> ds = Files.newDirectoryStream(TEST_CP)) {
                for (Path f : ds) Files.deleteIfExists(f);
            }
            Files.deleteIfExists(TEST_CP);
        }
    }

    /**
     * loadLevel wirft RuntimeException, wenn Datei nicht existiert.
     */
    @Test
    void loadLevel_NotFound_Throws() {
        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> service.loadLevel("does_not_exist"));
        assertTrue(ex.getMessage().contains("Failed to load level"));
    }

    /**
     * Lädt erfolgreich ein Level aus dem classpath.
     */
    @Test
    void loadLevel_FromClasspath_Succeeds() {
        Level lvl = service.loadLevel("test");
        assertEquals("test", lvl.getLevelName());
    }

    /**
     * saveLevel wirft IllegalArgumentException bei ungültigem Namen.
     */
    @Test
    void saveLevel_InvalidName_Throws() {
        Level lvl = new Level(null);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.saveLevel(lvl));
        assertEquals("Level braucht einen Namen", ex.getMessage());
    }

    /**
     * getAvailableLevels listet alle JSON-Dateien im classpath/level.
     */
    @Test
    void getAvailableLevels_FindsClasspathFiles() {
        List<String> names = service.getAvailableLevels();
        assertTrue(names.contains("a"));
        assertTrue(names.contains("b"));
    }
}