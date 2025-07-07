package mm.config;

import mm.TestBase;
import mm.model.ItemType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class PhysicsConfigTest extends TestBase {

    /**
     * Tests for the getItemSize method of PhysicsConfig.
     * <p>
     * The method is responsible for returning the width and height
     * of a specific ItemType in a List<Float>, with values calculated
     * based on the dimensions defined in PhysicsConfig.
     */

    @Test
    public void testGetItemSizeForPlank() {
        List<Float> size = PhysicsConfig.getItemSize(ItemType.PLANK);
        assertEquals(60.0f, size.get(0)); // Expected width: PLANK_WIDTH * PIXELS_PER_METER
        assertEquals(8.0f, size.get(1));  // Expected height: PLANK_HEIGHT * PIXELS_PER_METER
    }

    @Test
    public void testGetItemSizeForLog() {
        List<Float> size = PhysicsConfig.getItemSize(ItemType.LOG);
        assertEquals(16.0f, size.get(0)); // Expected width: LOG_RADIUS * 2 * PIXELS_PER_METER
        assertEquals(16.0f, size.get(1)); // Expected height: LOG_RADIUS * 2 * PIXELS_PER_METER
    }

    @Test
    public void testGetItemSizeForSoccerBall() {
        List<Float> size = PhysicsConfig.getItemSize(ItemType.SOCCER_BALL);
        assertEquals(24.0f, size.get(0)); // Expected width: SOCCER_BALL_RADIUS * 2 * PIXELS_PER_METER
        assertEquals(24.0f, size.get(1)); // Expected height: SOCCER_BALL_RADIUS * 2 * PIXELS_PER_METER
    }

    @Test
    public void testGetItemSizeForBowlingBall() {
        List<Float> size = PhysicsConfig.getItemSize(ItemType.BOWLING_BALL);
        assertEquals(32.0f, size.get(0)); // Expected width: BOWLING_BALL_RADIUS * 2 * PIXELS_PER_METER
        assertEquals(32.0f, size.get(1)); // Expected height: BOWLING_BALL_RADIUS * 2 * PIXELS_PER_METER
    }

    @Test
    public void testGetItemSizeForTennisBall() {
        List<Float> size = PhysicsConfig.getItemSize(ItemType.TENNIS_BALL);
        assertEquals(12.0f, size.get(0)); // Expected width: TENNIS_BALL_RADIUS * 2 * PIXELS_PER_METER
        assertEquals(12.0f, size.get(1)); // Expected height: TENNIS_BALL_RADIUS * 2 * PIXELS_PER_METER
    }

    @Test
    public void testGetItemSizeForBox() {
        List<Float> size = PhysicsConfig.getItemSize(ItemType.BOX);
        assertEquals(40.0f, size.get(0)); // Expected width: BOX_SIZE * PIXELS_PER_METER
        assertEquals(40.0f, size.get(1)); // Expected height: BOX_SIZE * PIXELS_PER_METER
    }

    @Test
    public void testGetItemSizeForDomino() {
        List<Float> size = PhysicsConfig.getItemSize(ItemType.DOMINO);
        assertEquals(8.0f, size.get(0));  // Expected width: DOMINO_WIDTH * PIXELS_PER_METER
        assertEquals(32.0f, size.get(1)); // Expected height: DOMINO_HEIGHT * PIXELS_PER_METER
    }

    @Test
    public void testGetItemSizeForBalloon() {
        List<Float> size = PhysicsConfig.getItemSize(ItemType.BALLOON);
        assertEquals(32.0f, size.get(0)); // Expected width: BALLOON_RADIUS * 2 * PIXELS_PER_METER
        assertEquals(32.0f, size.get(1)); // Expected height: BALLOON_RADIUS * 2 * PIXELS_PER_METER
    }

    @Test
    public void testGetItemSizeForBucket() {
        List<Float> size = PhysicsConfig.getItemSize(ItemType.BUCKET);
        assertEquals(48.0f, size.get(0)); // Expected width: BUCKET_WIDTH * PIXELS_PER_METER
        assertEquals(32.0f, size.get(1)); // Expected height: BUCKET_HEIGHT * PIXELS_PER_METER
    }

    @Test
    public void testGetItemSizeForZone() {
        List<Float> sizeWinZone = PhysicsConfig.getItemSize(ItemType.WIN_ZONE);
        assertEquals(80.0f, sizeWinZone.get(0)); // Expected width: ZONE_SIZE * PIXELS_PER_METER
        assertEquals(80.0f, sizeWinZone.get(1)); // Expected height: ZONE_SIZE * PIXELS_PER_METER

        List<Float> sizeNoPlaceZone = PhysicsConfig.getItemSize(ItemType.NO_PLACE_ZONE);
        assertEquals(80.0f, sizeNoPlaceZone.get(0)); // Expected width: ZONE_SIZE * PIXELS_PER_METER
        assertEquals(80.0f, sizeNoPlaceZone.get(1)); // Expected height: ZONE_SIZE * PIXELS_PER_METER
    }
}