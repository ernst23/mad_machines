package mm.model;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.ObjectMapper;
import mm.TestBase;
import mm.service.LevelDeserializer;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class LevelDeserializerTest extends TestBase {

    @Test
    void deserialize_withValidJson_populatesLevelCorrectly() throws IOException {
        // Arrange
        String json = "{\n" +
                "    \"levelId\": 1,\n" +
                "    \"levelName\": \"Test Level\",\n" +
                "    \"levelDescription\": \"This is a test description\",\n" +
                "    \"allowedItems\": [\n" +
                "        { \"type\": \"LOG\", \"amount\": 5 },\n" +
                "        { \"type\": \"PLANK\", \"amount\": 8 }\n" +
                "    ],\n" +
                "    \"items\": [\n" +
                "        { \"type\": \"BUCKET\", \"x\": 1.5, \"y\": 3.5, \"angle\": 45.0, \"id\": \"item1\" },\n" +
                "        { \"type\": \"WIN_ZONE\", \"targetId\": \"target1\", \"x\": 4.0, \"y\": 2.0 }\n" +
                "    ]\n" +
                "}";

        ObjectMapper mapper = new ObjectMapper();
        JsonParser parser = mapper.createParser(json);
        LevelDeserializer deserializer = new LevelDeserializer();

        // Act
        Level result = deserializer.deserialize(parser, null);

        // Assert
        assertNotNull(result);
        assertEquals(1, result.getLevelId());
        assertEquals("Test Level", result.getLevelName());
        assertEquals("This is a test description", result.getLevelDescription());
        assertEquals(2, result.getAllowedItems().size());
        assertEquals(2, result.getItems().size());
    }

    @Test
    void deserialize_withMissingOptionalFields_handlesGracefully() throws IOException {
        // Arrange
        String json = "{\n" +
                "    \"levelId\": 2,\n" +
                "    \"levelName\": \"Minimal Level\"\n" +
                "}";

        ObjectMapper mapper = new ObjectMapper();
        JsonParser parser = mapper.createParser(json);
        LevelDeserializer deserializer = new LevelDeserializer();

        // Act
        Level result = deserializer.deserialize(parser, null);

        // Assert
        assertNotNull(result);
        assertEquals(2, result.getLevelId());
        assertEquals("Minimal Level", result.getLevelName());
        assertNull(result.getLevelDescription());
        assertTrue(result.getAllowedItems().isEmpty());
        assertTrue(result.getItems().isEmpty());
    }

    @Test
    void deserialize_withEmptyAllowedItems_setsEmptyList() throws IOException {
        // Arrange
        String json = "{\n" +
                "    \"levelId\": 3,\n" +
                "    \"levelName\": \"Empty Allowed Items\",\n" +
                "    \"allowedItems\": []\n" +
                "}";

        ObjectMapper mapper = new ObjectMapper();
        JsonParser parser = mapper.createParser(json);
        LevelDeserializer deserializer = new LevelDeserializer();

        // Act
        Level result = deserializer.deserialize(parser, null);

        // Assert
        assertNotNull(result);
        assertEquals(3, result.getLevelId());
        assertEquals("Empty Allowed Items", result.getLevelName());
        assertTrue(result.getAllowedItems().isEmpty());
    }

    @Test
    void deserialize_withInvalidItemType_throwsException() throws IOException {
        // Arrange
        String json = "{\n" +
                "    \"levelId\": 4,\n" +
                "    \"levelName\": \"Invalid Item Type\",\n" +
                "    \"items\": [\n" +
                "        { \"type\": \"INVALID_TYPE\" }\n" +
                "    ]\n" +
                "}";

        ObjectMapper mapper = new ObjectMapper();
        JsonParser parser = mapper.createParser(json);
        LevelDeserializer deserializer = new LevelDeserializer();

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> deserializer.deserialize(parser, null));
    }

    @Test
    void deserialize_withMissingItemType_skipsItem() throws IOException {
        // Arrange
        String json = "{\n" +
                "    \"levelId\": 5,\n" +
                "    \"levelName\": \"Missing Item Type\",\n" +
                "    \"items\": [\n" +
                "        { \"x\": 1.0, \"y\": 2.0 }\n" +
                "    ]\n" +
                "}";

        ObjectMapper mapper = new ObjectMapper();
        JsonParser parser = mapper.createParser(json);
        LevelDeserializer deserializer = new LevelDeserializer();

        // Act
        Level result = deserializer.deserialize(parser, null);

        // Assert
        assertNotNull(result);
        assertEquals(5, result.getLevelId());
        assertEquals("Missing Item Type", result.getLevelName());
        assertTrue(result.getItems().isEmpty());
    }
}