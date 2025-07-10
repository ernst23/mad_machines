package mm.model.physics;

import mm.model.ItemType;
import mm.service.PhysicsFactory;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.BodyDef;
import org.jbox2d.dynamics.World;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.*;

class PhysicsFactoryTest {

    /**
     * Verifies that isMutable returns true when the body has mutable ItemInfo as UserData.
     */
    @Test
    void testIsMutableReturnsTrueForMutableBody() {
        Body mockBody = mock(Body.class);
        when(mockBody.getUserData()).thenReturn(new PhysicsFactory.ItemInfo(ItemType.BOX, "box1", true));

        boolean isMutable = PhysicsFactory.isMutable(mockBody);

        assertEquals(true, isMutable);
    }

    /**
     * Verifies that isMutable returns false when the body has immutable ItemInfo as UserData.
     */
    @Test
    void testIsMutableReturnsFalseForImmutableBody() {
        Body mockBody = mock(Body.class);
        when(mockBody.getUserData()).thenReturn(new PhysicsFactory.ItemInfo(ItemType.BOX, "box1", false));

        boolean isMutable = PhysicsFactory.isMutable(mockBody);

        assertEquals(false, isMutable);
    }


    /**
     * Verifies that isMutable returns false when the given body is null.
     */
    @Test
    void testIsMutableReturnsFalseForNullBody() {
        boolean isMutable = PhysicsFactory.isMutable(null);

        assertEquals(false, isMutable);
    }

    /**
     * Verifies isSpaceFree returns true when there are no overlapping bodies.
     */
    @Test
    void testSpaceIsFreeWhenNoOverlappingBodies() {
        World mockWorld = mock(World.class);
        when(mockWorld.getBodyList()).thenReturn(null);

        PhysicsFactory factory = new PhysicsFactory(mockWorld);
        boolean spaceFree = PhysicsFactory.isSpaceFree(0, 0, ItemType.TENNIS_BALL);

        assertEquals(true, spaceFree);
    }

    /**
     * Verifies isSpaceFree returns false when bodies overlap with the given coordinates.
     */
    @Test
    void testSpaceIsNotFreeWhenOverlappingBodies() {
        World mockWorld = mock(World.class);
        Body mockBody = mock(Body.class);

        Vec2 bodyPosition = new Vec2(0, 0);
        when(mockBody.getPosition()).thenReturn(bodyPosition);
        when(mockBody.getUserData()).thenReturn(new PhysicsFactory.ItemInfo(ItemType.BOX, "box1", false));
        when(mockWorld.getBodyList()).thenReturn(mockBody);

        PhysicsFactory factory = new PhysicsFactory(mockWorld);
        boolean spaceFree = PhysicsFactory.isSpaceFree(0, 0, ItemType.TENNIS_BALL);

        assertEquals(false, spaceFree);
    }

    /**
     * Verifies isSpaceFree ignores the excludeBody parameter while checking for space.
     */
    @Test
    void testIgnoreSpecificBodyInIsSpaceFree() {
        World mockWorld = mock(World.class);
        Body mockBody = mock(Body.class);

        Vec2 bodyPosition = new Vec2(0, 0);
        when(mockBody.getPosition()).thenReturn(bodyPosition);
        when(mockBody.getUserData()).thenReturn(new PhysicsFactory.ItemInfo(ItemType.BOX, "box1", false));
        when(mockWorld.getBodyList()).thenReturn(mockBody);

        PhysicsFactory factory = new PhysicsFactory(mockWorld);
        boolean spaceFree = PhysicsFactory.isSpaceFree(0, 0, ItemType.TENNIS_BALL, mockBody);

        assertEquals(true, spaceFree);
    }

    /**
     * Verifies isSpaceFree always returns true for WIN_ZONE and NO_PLACE_ZONE types.
     */
    @Test
    void testSpaceIsFreeForWinZoneAndNoPlaceZone() {
        World mockWorld = mock(World.class);
        PhysicsFactory factory = new PhysicsFactory(mockWorld);

        boolean winZoneFree = PhysicsFactory.isSpaceFree(0, 0, ItemType.WIN_ZONE);
        boolean noPlaceZoneFree = PhysicsFactory.isSpaceFree(0, 0, ItemType.NO_PLACE_ZONE);

        assertEquals(true, winZoneFree);
        assertEquals(true, noPlaceZoneFree);
    }

    /**
     * Tests the creation of a 'Plank' type body using the PhysicsFactory.
     * <p>
     * Validates that the created body is not null and matches the mocked body
     * provided by the World object. Ensures that the method calls
     * `createBody` on the mocked World and sets the user data
     * of the body using `setUserData`.
     * <p>
     * Uses a mock World object to simulate the behavior of the
     * Body creation process and verifies interaction with
     * the dependencies to ensure that the creation logic is implemented correctly.
     */

    @Test
    void testCreatePlankBody() {
        World mockWorld = mock(World.class);
        PhysicsFactory factory = new PhysicsFactory(mockWorld);

        Body mockBody = mock(Body.class);
        when(mockWorld.createBody(any(BodyDef.class))).thenReturn(mockBody);

        Body body = factory.createBody(5f, 10f, 0, ItemType.PLANK, null, false);

        assertNotNull(body);
        assertEquals(mockBody, body);

        verify(mockWorld).createBody(any(BodyDef.class));
        verify(mockBody).setUserData(any(PhysicsFactory.ItemInfo.class));
    }

    /**
     * Tests the creation of a 'Soccer Ball' type body using the PhysicsFactory.
     * <p>
     * Ensures that the created body is not null and matches the mocked body provided by the World object.
     * Validates that the `createBody` method is called on the mocked World and that the `setUserData`
     * method is invoked on the mocked Body object with the appropriate parameters.
     * <p>
     * Uses a mock World instance to simulate the body creation process and verifies interactions
     * with the dependencies to confirm that the creation logic for a soccer ball is implemented correctly.
     */
    @Test
    void testCreateSoccerBallBody() {
        World mockWorld = mock(World.class);
        PhysicsFactory factory = new PhysicsFactory(mockWorld);

        Body mockBody = mock(Body.class);
        when(mockWorld.createBody(any(BodyDef.class))).thenReturn(mockBody);

        Body body = factory.createBody(2.5f, 3.5f, 90, ItemType.SOCCER_BALL, "soccer1", true);

        assertNotNull(body);
        assertEquals(mockBody, body);

        verify(mockWorld).createBody(any(BodyDef.class));
        verify(mockBody).setUserData(any(PhysicsFactory.ItemInfo.class));
    }

    /**
     * Tests the creation of a 'Balloon' type body using the PhysicsFactory.
     * <p>
     * Verifies that the created body is not null and matches the mocked body
     * returned by the World object. Ensures that the `createBody` method is
     * invoked on the mocked World and that the `setUserData` method is called
     * on the mocked Body object with the required parameters. Additionally,
     * checks that a force is applied to the center of the body.
     * <p>
     * Utilizes a mock World instance to simulate the behavior of the body
     * creation process and validates interactions with the underlying
     * dependencies to confirm the correct implementation of the creation logic
     * for a balloon body.
     */
    @Test
    void testCreateBalloonBody() {
        World mockWorld = mock(World.class);
        PhysicsFactory factory = new PhysicsFactory(mockWorld);

        Body mockBody = mock(Body.class);
        when(mockWorld.createBody(any(BodyDef.class))).thenReturn(mockBody);
        when(mockWorld.getGravity()).thenReturn(new Vec2(0, -9.8f));

        Body body = factory.createBody(0.0f, 1.0f, 45, ItemType.BALLOON, "balloon1", false);

        assertNotNull(body);
        assertEquals(mockBody, body);

        verify(mockWorld).createBody(any(BodyDef.class));
        verify(mockBody).setUserData(any(PhysicsFactory.ItemInfo.class));
        verify(mockBody).applyForceToCenter(any(Vec2.class));
    }

    /**
     * Tests the creation of a 'Zone' type body using the PhysicsFactory.
     * <p>
     * Ensures that the created body is not null and matches the mocked body returned by the World object.
     * Verifies that the `createBody` method is invoked on the mocked World instance and that the
     * `setUserData` method is called on the mocked Body with the appropriate parameters.
     * <p>
     * Utilizes a mock World instance to simulate the body creation process and checks interactions
     * with dependencies to confirm the creation logic for a zone body is correctly implemented.
     */
    @Test
    void testCreateZoneBody() {
        World mockWorld = mock(World.class);
        PhysicsFactory factory = new PhysicsFactory(mockWorld);

        Body mockBody = mock(Body.class);
        when(mockWorld.createBody(any(BodyDef.class))).thenReturn(mockBody);

        Body body = factory.createBody(4.0f, 5.0f, 0, ItemType.WIN_ZONE, "zone1", false);

        assertNotNull(body);
        assertEquals(mockBody, body);

        verify(mockWorld).createBody(any(BodyDef.class));
        verify(mockBody).setUserData(any(PhysicsFactory.ItemInfo.class));
    }

    /**
     * Tests the creation of a 'Box' type body using the PhysicsFactory.
     * <p>
     * Ensures that the created body is not null and matches the mocked body provided by the World object.
     * Validates that the `createBody` method is called on the mocked World instance.
     * Confirms that the `setUserData` method is invoked on the mocked Body object with the appropriate parameters.
     * <p>
     * Utilizes a mock World instance to simulate the body creation process and verifies interactions
     * with the dependencies to confirm that the creation logic for a box body is correctly implemented.
     */
    @Test
    void testCreateBoxBody() {
        World mockWorld = mock(World.class);
        PhysicsFactory factory = new PhysicsFactory(mockWorld);

        Body mockBody = mock(Body.class);
        when(mockWorld.createBody(any(BodyDef.class))).thenReturn(mockBody);

        Body body = factory.createBody(-2.0f, 2.0f, 0, ItemType.BOX, "box1", true);

        assertNotNull(body);
        assertEquals(mockBody, body);

        verify(mockWorld).createBody(any(BodyDef.class));
        verify(mockBody).setUserData(any(PhysicsFactory.ItemInfo.class));
    }

    /**
     * Tests the creation of a 'Bucket' type body using the PhysicsFactory.
     * <p>
     * Validates that the `createBody` method of the mocked World is called.
     * Ensures that all dependencies are properly interacted with for creating a bucket body.
     */
    @Test
    void testCreateBucketBody() {
        World mockWorld = mock(World.class);
        PhysicsFactory factory = new PhysicsFactory(mockWorld);

        Body mockBody = mock(Body.class);
        when(mockWorld.createBody(any(BodyDef.class))).thenReturn(mockBody);

        Body body = factory.createBody(2.0f, -3.0f, 30, ItemType.BUCKET, "bucket1", false);

        assertNotNull(body);
        assertEquals(mockBody, body);

        verify(mockWorld).createBody(any(BodyDef.class));
        verify(mockBody).setUserData(any(PhysicsFactory.ItemInfo.class));
    }

    /**
     * Tests the creation of a 'Domino' type body using the PhysicsFactory.
     * <p>
     * Verifies that the `createBody` method is called on the mocked World instance.
     * Ensures proper interaction with dependencies.
     */
    @Test
    void testCreateDominoBody() {
        World mockWorld = mock(World.class);
        PhysicsFactory factory = new PhysicsFactory(mockWorld);

        Body mockBody = mock(Body.class);
        when(mockWorld.createBody(any(BodyDef.class))).thenReturn(mockBody);

        Body body = factory.createBody(0.0f, 0.0f, 15, ItemType.DOMINO, "domino1", true);

        assertNotNull(body);
        assertEquals(mockBody, body);

        verify(mockWorld).createBody(any(BodyDef.class));
        verify(mockBody).setUserData(any(PhysicsFactory.ItemInfo.class));
    }

    /**
     * Tests the creation of a 'Log' type body using the PhysicsFactory.
     * <p>
     * Ensures that the created body is not null and matches the mocked body provided by the World object.
     * Validates that the `createBody` method is invoked on the mocked World and that the `setUserData`
     * method is called on the mocked Body object with the right parameters.
     */
    @Test
    void testCreateLogBody() {
        World mockWorld = mock(World.class);
        PhysicsFactory factory = new PhysicsFactory(mockWorld);

        Body mockBody = mock(Body.class);
        when(mockWorld.createBody(any(BodyDef.class))).thenReturn(mockBody);

        Body body = factory.createBody(3.0f, 6.0f, 0, ItemType.LOG, "log1", true);

        assertNotNull(body);
        assertEquals(mockBody, body);

        verify(mockWorld).createBody(any(BodyDef.class));
        verify(mockBody).setUserData(any(PhysicsFactory.ItemInfo.class));
    }

    /**
     * Tests the creation of a 'Tennis Ball' type body using the PhysicsFactory.
     * <p>
     * Ensures that the created body is not null and matches the mocked body using the World object.
     * Validates that the `createBody` method is invoked on the mocked World and that
     * the `setUserData` method is called on the mocked Body object with the correct parameters.
     */
    @Test
    void testCreateTennisBallBody() {
        World mockWorld = mock(World.class);
        PhysicsFactory factory = new PhysicsFactory(mockWorld);

        Body mockBody = mock(Body.class);
        when(mockWorld.createBody(any(BodyDef.class))).thenReturn(mockBody);

        Body body = factory.createBody(1.5f, 1.5f, 30, ItemType.TENNIS_BALL, null, false);

        assertNotNull(body);
        assertEquals(mockBody, body);

        verify(mockWorld).createBody(any(BodyDef.class));
        verify(mockBody).setUserData(any(PhysicsFactory.ItemInfo.class));
    }

    /**
     * Tests the creation of a 'Bowling Ball' type body using the PhysicsFactory.
     * <p>
     * Ensures that the created body is not null and matches the mocked body returned by the World object.
     * Validates that `createBody` is invoked on the mocked World and that `setUserData`
     * is called to ensure proper parameter usage.
     */
    @Test
    void testCreateBowlingBallBody() {
        World mockWorld = mock(World.class);
        PhysicsFactory factory = new PhysicsFactory(mockWorld);

        Body mockBody = mock(Body.class);
        when(mockWorld.createBody(any(BodyDef.class))).thenReturn(mockBody);

        Body body = factory.createBody(0.0f, -1.0f, 15, ItemType.BOWLING_BALL, "bowling1", true);

        assertNotNull(body);
        assertEquals(mockBody, body);

        verify(mockWorld).createBody(any(BodyDef.class));
        verify(mockBody).setUserData(any(PhysicsFactory.ItemInfo.class));
    }

    /**
     * Tests the creation of a 'No Place Zone' type body using the PhysicsFactory.
     * <p>
     * Ensures that the created body is not null and matches the mocked body.
     * Validates the invocation of `createBody` and `setUserData` methods on mocked objects.
     */
    @Test
    void testCreateNoPlaceZoneBody() {
        World mockWorld = mock(World.class);
        PhysicsFactory factory = new PhysicsFactory(mockWorld);

        Body mockBody = mock(Body.class);
        when(mockWorld.createBody(any(BodyDef.class))).thenReturn(mockBody);

        Body body = factory.createBody(1.0f, 2.0f, 45, ItemType.NO_PLACE_ZONE, null, false);

        assertNotNull(body);
        assertEquals(mockBody, body);

        verify(mockWorld).createBody(any(BodyDef.class));
        verify(mockBody).setUserData(any(PhysicsFactory.ItemInfo.class));
    }

    /**
     * Tests the creation of a ground body using the PhysicsFactory.
     * <p>
     * Validates that the created ground body behaves as expected.
     * Checks that the `createBody` method of the mocked World is called appropriately.
     */
    @Test
    void testGroundBodyCreation() {
        World mockWorld = mock(World.class);
        PhysicsFactory factory = new PhysicsFactory(mockWorld);

        Body mockGround = mock(Body.class);
        when(mockWorld.createBody(any(BodyDef.class))).thenReturn(mockGround);

        Body body = factory.createGround(0f, -10f, 100f, 1f);

        assertNotNull(body);
        assertEquals(mockGround, body);

        verify(mockWorld).createBody(any(BodyDef.class));
    }

    /**
     * Verifies that getItemType returns the correct ItemType when the body has valid ItemInfo as UserData.
     */
    @Test
    void testGetItemTypeWithValidItemInfo() {
        Body mockBody = mock(Body.class);
        when(mockBody.getUserData()).thenReturn(new PhysicsFactory.ItemInfo(ItemType.BOX, "box1", false));

        ItemType itemType = PhysicsFactory.getItemType(mockBody);

        assertEquals(ItemType.BOX, itemType);
    }

    /**
     * Verifies that getItemType returns null when the given body is null.
     */
    @Test
    void testGetItemTypeWithNullBody() {
        ItemType itemType = PhysicsFactory.getItemType(null);

        assertEquals(null, itemType);
    }

    /**
     * Verifies that getItemType returns null when the body has null UserData.
     */
    @Test
    void testGetItemTypeWithNullUserData() {
        Body mockBody = mock(Body.class);
        when(mockBody.getUserData()).thenReturn(null);

        ItemType itemType = PhysicsFactory.getItemType(mockBody);

        assertEquals(null, itemType);
    }

    /**
     * Verifies that getItemType returns null when the body has unsupported UserData types.
     */
    @Test
    void testGetItemTypeWithUnsupportedUserData() {
        Body mockBody = mock(Body.class);
        when(mockBody.getUserData()).thenReturn("unsupported");

        ItemType itemType = PhysicsFactory.getItemType(mockBody);

        assertEquals(null, itemType);
    }

    /**
     * Verifies that createBody sets the user data of the body correctly.
     */
    @Test
    void testCreateBodySetsUserDataCorrectly() {
        World mockWorld = mock(World.class);
        Body mockBody = mock(Body.class);
        when(mockWorld.createBody(any(BodyDef.class))).thenReturn(mockBody);

        PhysicsFactory factory = new PhysicsFactory(mockWorld);
        Body body = factory.createBody(1.0f, 2.0f, 45.0, ItemType.PLANK, "testPlank", true);

        assertNotNull(body);
        verify(mockBody).setUserData(argThat(userData ->
                userData instanceof PhysicsFactory.ItemInfo &&
                        ((PhysicsFactory.ItemInfo) userData).getType() == ItemType.PLANK &&
                        "testPlank".equals(((PhysicsFactory.ItemInfo) userData).getId()) &&
                        ((PhysicsFactory.ItemInfo) userData).isMutable()
        ));
    }

    /**
     * Verifies that the destroyBody method successfully destroys a valid body.
     */
    @Test
    void testDestroyBodyDestroysValidBody() {
        World mockWorld = mock(World.class);
        PhysicsFactory factory = new PhysicsFactory(mockWorld);

        Body mockBody = mock(Body.class);
        factory.destroyBody(mockBody);

        verify(mockWorld).destroyBody(mockBody);
    }

    /**
     * Verifies that the destroyBody method does nothing if the body is null.
     */
    @Test
    void testDestroyBodyDoesNothingIfBodyIsNull() {
        World mockWorld = mock(World.class);
        PhysicsFactory factory = new PhysicsFactory(mockWorld);

        factory.destroyBody(null);

        verify(mockWorld, never()).destroyBody(any());
    }
}