package mm.service;

import mm.config.PhysicsConfig;
import mm.model.ItemType;
import org.jbox2d.collision.shapes.CircleShape;
import org.jbox2d.collision.shapes.MassData;
import org.jbox2d.collision.shapes.PolygonShape;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.*;

import java.util.List;


/**
 * The PhysicsFactory class is responsible for creating various types of physical bodies within a given physics world.
 * It provides methods to generate predefined objects such as planks, balls, zones, and other shapes needed in a physics simulation.
 */
public class PhysicsFactory {
    private static World world;

    /**
     * Instantiates a new Physics factory.
     *
     * @param world the world
     */
    public PhysicsFactory(World world) {
        PhysicsFactory.world = world;
    }

    /**
     * Fabrikmethode: erzeugt einen vollständigen Physik-{@link Body} für den angegebenen
     * {@link ItemType} an Weltkoordinate (x,y) mit Startwinkel {@code angle} (in Grad!).
     * Zusätzlich werden eine optionale Item-ID sowie der Mutable-Status in der
     * {@link ItemInfo} abgelegt und als {@code userData} am Body hinterlegt.
     *
     * <p><strong>PMD-Hinweis:</strong> Diese Methode triggert mehrere Metriken
     * (CyclomaticComplexity, NcssCount, ExcessiveParameterList). Im Projekt ist
     * jedoch bewusst <em>eine zentrale Dispatch-Methode</em> vorgesehen:
     * <ul>
     *   <li>Alle Aufrufer (Controller, Tests, JSON-Replay) reichen exakt diese Parameter durch
     *       – eine Aufteilung in viele Überladungen würde Boilerplate & Fehlerquellen schaffen.</li>
     *   <li>Die Switch-Verzweigung bildet 1:1 die Itemtypen ab und ist dadurch wartungsfreundlich.</li>
     *   <li>Das Verhalten ist durch zahlreiche Tests abgesichert; ein Refactor erhöht das Risiko,
     *       physikalische Eigenschaften unbemerkt zu verändern.</li>
     * </ul>
     * Darum unterdrücken wir die genannten PMD-Warnungen lokal.
     */
    @SuppressWarnings({
            "PMD.CyclomaticComplexity",
            "PMD.NcssCount",
            "PMD.ExcessiveParameterList"
    })
    public Body createBody(float x, float y, double angle, ItemType type, String itemId, boolean isMutable) {
        if (type == null) {
            throw new IllegalArgumentException("Unbekannter ItemType: " + type);
        }

        BodyDef bodyDef = new BodyDef();
        bodyDef.position.set(x, y);
        bodyDef.angle = (float) Math.toRadians(angle); // Konvertierung von Grad zu Radiant

        Body body;

        switch (type) {
            case PLANK:
                body = createPlank(bodyDef);
                break;
            case LOG:
                body = createLog(bodyDef);
                break;
            case SOCCER_BALL:
                body = createSoccerBall(bodyDef);
                break;
            case BOWLING_BALL:
                body = createBowlingBall(bodyDef);
                break;
            case TENNIS_BALL:
                body = createTennisBall(bodyDef);
                break;
            case BOX:
                body = createBox(bodyDef);
                break;
            case DOMINO:
                body = createDomino(bodyDef);
                break;
            case BALLOON:
                body = createBalloon(bodyDef);
                break;
            case BUCKET:
                body = createBucket(bodyDef);
                break;
            case WIN_ZONE:
            case NO_PLACE_ZONE:
                body = createZone(bodyDef);
                break;
            default:
                throw new IllegalArgumentException("Unbekannter ItemType: " + type);
        }

        ItemInfo itemInfo = new ItemInfo(type, itemId != null ? itemId : "", isMutable);
        body.setUserData(itemInfo);

        return body;


    }

    /**
     * Creates a new plank-shaped static body in the physics world.
     * The body is defined as a rectangular shape with dimensions specified
     * by the PhysicsConfig class constants for plank width and height.
     *
     * @param bodyDef the body definition object used to define the physical properties of the body,
     *                such as its type, position, and angle
     * @return the created static body representing a plank
     */
    private Body createPlank(BodyDef bodyDef) {
        bodyDef.type = BodyType.STATIC;
        Body body = world.createBody(bodyDef);

        PolygonShape shape = new PolygonShape();
        shape.setAsBox(PhysicsConfig.PLANK_WIDTH / 2, PhysicsConfig.PLANK_HEIGHT / 2);

        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.shape = shape;
        fixtureDef.density = 1.0f;
        fixtureDef.friction = 0.3f;
        body.createFixture(fixtureDef);

        return body;
    }

    /**
     * Creates a static circular body representing a log in the physics world.
     * The body is defined with a specific radius using the configuration from PhysicsConfig.
     *
     * @param bodyDef the body definition object that specifies the properties of the body,
     *                such as its type and initial position
     * @return the created static Body object representing a log
     */
    private Body createLog(BodyDef bodyDef) {
        bodyDef.type = BodyType.STATIC;
        Body body = world.createBody(bodyDef);

        CircleShape shape = new CircleShape();
        shape.setRadius(PhysicsConfig.LOG_RADIUS);

        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.shape = shape;
        fixtureDef.density = 1.0f;
        fixtureDef.friction = 0.3f;
        body.createFixture(fixtureDef);

        return body;
    }

    /**
     * Creates a dynamic physics body representing a soccer ball in the physics world.
     * The body is configured with a circular shape, medium weight, friction, and restitution.
     * It also has linear and angular damping applied.
     *
     * @param bodyDef the body definition object specifying the physical attributes of the body,
     *                such as its type and initial position
     * @return the created Body object representing a soccer ball
     */
    private Body createSoccerBall(BodyDef bodyDef) {
        bodyDef.type = BodyType.DYNAMIC;
        Body body = world.createBody(bodyDef);

        CircleShape shape = new CircleShape();
        shape.setRadius(PhysicsConfig.SOCCER_BALL_RADIUS);

        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.shape = shape;
        fixtureDef.density = 1.0f;      // Medium weight
        fixtureDef.friction = 0.4f;     // Medium friction
        fixtureDef.restitution = 0.5f;  // Medium bounce

        body.createFixture(fixtureDef);
        body.setLinearDamping(0.1f);
        body.setAngularDamping(0.1f);

        return body;
    }

    /**
     * Creates a dynamic physics body representing a bowling ball in the physics world.
     * The body is configured with specific characteristics such as radius, density, friction,
     * restitution, and damping to mimic the properties of a real bowling ball.
     *
     * @param bodyDef the body definition object specifying the physical attributes of the body,
     *                including its type and initial position
     * @return the created Body object representing a bowling ball
     */
    private Body createBowlingBall(BodyDef bodyDef) {
        bodyDef.type = BodyType.DYNAMIC;
        Body body = world.createBody(bodyDef);

        CircleShape shape = new CircleShape();
        shape.setRadius(PhysicsConfig.BOWLING_BALL_RADIUS);

        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.shape = shape;
        fixtureDef.density = 8.0f;      // Very heavy
        fixtureDef.friction = 0.6f;     // High friction
        fixtureDef.restitution = 0.1f;  // Low bounce

        body.createFixture(fixtureDef);
        body.setLinearDamping(0.3f);
        body.setAngularDamping(0.3f);

        return body;
    }

    /**
     * Creates a dynamic physics body representing a tennis ball within the physics world.
     * The body is configured with a specific radius, low density, low friction,
     * high restitution (bounciness), and minimal damping to simulate realistic tennis ball behavior.
     *
     * @param bodyDef the BodyDef object specifying the body's initial properties such as its type and position
     * @return the created Body object representing the tennis ball
     */
    private Body createTennisBall(BodyDef bodyDef) {
        bodyDef.type = BodyType.DYNAMIC;
        Body body = world.createBody(bodyDef);

        CircleShape shape = new CircleShape();
        shape.setRadius(PhysicsConfig.TENNIS_BALL_RADIUS);

        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.shape = shape;
        fixtureDef.density = 0.5f;      // Light
        fixtureDef.friction = 0.2f;     // Low friction
        fixtureDef.restitution = 0.9f;  // Very high bounce

        body.createFixture(fixtureDef);
        body.setLinearDamping(0.05f);
        body.setAngularDamping(0.05f);

        return body;
    }

    /**
     * Creates a dynamic rectangular physics body in the world using the specified body definition.
     * The body is initialized with a box shape, standard density, friction, and size based on
     * the PhysicsConfig constants.
     *
     * @param bodyDef the body definition object specifying the properties of the body,
     *                such as its type, position, and angle
     * @return the created Body object representing the box
     */
    private Body createBox(BodyDef bodyDef) {
        bodyDef.type = BodyType.DYNAMIC;
        Body body = world.createBody(bodyDef);

        PolygonShape shape = new PolygonShape();
        shape.setAsBox(PhysicsConfig.BOX_SIZE / 2, PhysicsConfig.BOX_SIZE / 2);

        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.shape = shape;
        fixtureDef.density = 1.0f;
        fixtureDef.friction = 0.3f;
        body.createFixture(fixtureDef);

        return body;
    }

    /**
     * Creates a dynamic rectangular physics body representing a domino in the world.
     * The dimensions and physical properties of the domino are defined using the constants
     * provided in the PhysicsConfig class.
     *
     * @param bodyDef the body definition object specifying the physical properties of the domino,
     *                such as its type and initial position
     * @return the created Body object representing a domino
     */
    private Body createDomino(BodyDef bodyDef) {
        bodyDef.type = BodyType.DYNAMIC;
        Body body = world.createBody(bodyDef);

        PolygonShape shape = new PolygonShape();
        shape.setAsBox(PhysicsConfig.DOMINO_WIDTH / 2, PhysicsConfig.DOMINO_HEIGHT / 2);

        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.shape = shape;
        fixtureDef.density = 0.5f;
        fixtureDef.friction = 0.3f;
        body.createFixture(fixtureDef);

        return body;
    }

    /**
     * Creates a dynamic physics body representing a balloon in the physics world.
     * The balloon is configured with a circular shape, very low density,
     * moderate friction, and a small restitution for reduced bounciness.
     * An upward force is applied to simulate the buoyant effect of a balloon.
     *
     * @param bodyDef the BodyDef object specifying the initial properties of the balloon,
     *                such as its type and position
     * @return the created Body object representing the balloon
     */
    private Body createBalloon(BodyDef bodyDef) {
        bodyDef.type = BodyType.DYNAMIC;
        Body body = world.createBody(bodyDef);

        CircleShape shape = new CircleShape();
        shape.setRadius(PhysicsConfig.BALLOON_RADIUS);

        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.shape = shape;
        fixtureDef.density = 0.1f;         // Noch leichter gemacht
        fixtureDef.friction = 0.3f;
        fixtureDef.restitution = 0.1f;
        body.createFixture(fixtureDef);

        // Keine einmalige Kraftanwendung hier - stattdessen wird die Kraft in jedem Simulationsschritt durch applyBalloonForce angewendet

        return body;
    }

    /**
     * Creates a dynamic physics body representing a bucket in the physics world.
     * Der Bucket besteht aus drei Polygon-Fixtures (Boden + 2 Wände) plus einem
     * Sensor zur besseren Interaktion und Schwerpunktkorrektur. Der zusammenhängende
     * Aufbau in einer Methode erleichtert das Nachvollziehen der Geometrie (X/Y-Koordinaten
     * der Vertices gehören in unmittelbare Nähe) und verhindert versehentliche
     * Inkonsistenzen beim Refactoring.
     *
     * <p><strong>PMD-Hinweis:</strong> Aufgrund der vielen Setup-Schritte überschreitet
     * diese Methode die NCSS-Grenze. Ein Aufsplitten in mehrere Mini-Methoden würde
     * die Lesbarkeit der zusammenhängenden Geometrie verschlechtern. Deshalb wird die
     * Warnung lokal unterdrückt.</p>
     */
    @SuppressWarnings("PMD.NcssCount")
    private Body createBucket(BodyDef bodyDef) {

        bodyDef.type = BodyType.DYNAMIC;
        Body body = world.createBody(bodyDef);

        // Konstanten für den Eimer
        float width = PhysicsConfig.BUCKET_WIDTH;
        float height = PhysicsConfig.BUCKET_HEIGHT;
        float thickness = PhysicsConfig.BUCKET_WALL_THICKNESS;


        // Boden
        PolygonShape bottom = new PolygonShape();
        bottom.setAsBox(width / 2, thickness / 2);

        // Linke Wand
        PolygonShape leftWall = new PolygonShape();
        Vec2[] leftVertices = new Vec2[4];
        leftVertices[0] = new Vec2(-width / 2, 0);
        leftVertices[1] = new Vec2(-width / 2 + thickness, 0);
        leftVertices[2] = new Vec2(-width / 2 + thickness, height);
        leftVertices[3] = new Vec2(-width / 2, height);
        leftWall.set(leftVertices, 4);

        // Rechte Wand
        PolygonShape rightWall = new PolygonShape();
        Vec2[] rightVertices = new Vec2[4];
        rightVertices[0] = new Vec2(width / 2 - thickness, 0);
        rightVertices[1] = new Vec2(width / 2, 0);
        rightVertices[2] = new Vec2(width / 2, height);
        rightVertices[3] = new Vec2(width / 2 - thickness, height);
        rightWall.set(rightVertices, 4);

        // Fixture-Definition für alle Teile
        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.density = 1.0f;     // Normale Dichte
        fixtureDef.friction = 0.5f;    // Mittlere Reibung
        fixtureDef.restitution = 0.1f; // Wenig Bounce

        // Füge alle Teile zum Body hinzu
        fixtureDef.shape = bottom;
        body.createFixture(fixtureDef);

        fixtureDef.shape = leftWall;
        body.createFixture(fixtureDef);

        fixtureDef.shape = rightWall;
        body.createFixture(fixtureDef);

        // Setze den Schwerpunkt etwas nach unten für bessere Stabilität
        MassData massData = new MassData();
        body.getMassData(massData);
        massData.center.set(0, -height / 4);
        body.setMassData(massData);

        // Fix, damit Rotate etc funktioniert
        PolygonShape sensor = new PolygonShape();
        sensor.setAsBox(width / 2, height / 2);
        FixtureDef fd = new FixtureDef();
        fd.shape = sensor;
        fd.isSensor = true;
        body.createFixture(fd);


        return body;
    }

    /**
     * Creates a static physics body representing a zone in the world. The zone is created with a
     * rectangular shape and is configured as a sensor, allowing it to detect interactions without
     * causing physical collisions. The zone can optionally represent a win area.
     *
     * @param bodyDef the BodyDef object specifying the initial properties of the zone, such as its type and position
     * @return the created Body object representing the zone
     */
    private Body createZone(BodyDef bodyDef) {
        bodyDef.type = BodyType.STATIC;
        Body body = world.createBody(bodyDef);

        PolygonShape shape = new PolygonShape();
        shape.setAsBox(PhysicsConfig.ZONE_SIZE / 2, PhysicsConfig.ZONE_SIZE / 2);

        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.shape = shape;
        fixtureDef.isSensor = true;
        body.createFixture(fixtureDef);

        return body;
    }

    /**
     * Create ground body.
     *
     * @param x      the x
     * @param y      the y
     * @param width  the width
     * @param height the height
     */
    public Body createGround(float x, float y, float width, float height) {
        BodyDef bodyDef = new BodyDef();
        bodyDef.position.set(x, y);
        bodyDef.type = BodyType.STATIC;

        Body ground = world.createBody(bodyDef);

        PolygonShape shape = new PolygonShape();
        shape.setAsBox(width / 2, height / 2);

        ground.createFixture(shape, 0.0f);
        return ground;
    }

    /**
     * The ItemInfo class encapsulates the properties of an item in the game world.
     * It provides details such as the item's type, its unique identifier,
     * whether the item is mutable, and optionally a target ID for WIN_ZONE items.
     */
    public static class ItemInfo {
        private final ItemType type;
        private final String id;
        private final boolean mutable;
        private final String targetId; // Für WIN_ZONE

        /**
         * Constructs a new ItemInfo instance with the specified type, identifier, and mutability.
         * The target ID for the item will be set to null.
         *
         * @param type    the type of the item, represented as an instance of ItemType
         * @param id      the unique identifier for this item
         * @param mutable a boolean indicating whether the item is mutable
         */
        public ItemInfo(ItemType type, String id, boolean mutable) {
            this.type = type;
            this.id = id;
            this.mutable = mutable;
            this.targetId = null;
        }

        /**
         * Constructs a new ItemInfo instance with the specified properties.
         *
         * @param type     the type of the item, represented as an instance of ItemType
         * @param id       the unique identifier for this item
         * @param mutable  a boolean indicating whether the item is mutable
         * @param targetId the target ID associated with this item; may be null if not applicable
         */
        public ItemInfo(ItemType type, String id, boolean mutable, String targetId) {
            this.type = type;
            this.id = id;
            this.mutable = mutable;
            this.targetId = targetId;
        }

        /**
         * Retrieves the type of the item.
         *
         * @return the type of the item as an instance of ItemType
         */
        public ItemType getType() {
            return type;
        }

        /**
         * Retrieves the unique identifier of the item.
         *
         * @return the unique identifier of the item as a String
         */
        public String getId() {
            return id;
        }

        /**
         * Indicates whether the item is mutable.
         *
         * @return true if the item is mutable, false otherwise
         */
        public boolean isMutable() {
            return mutable;
        }

        /**
         * Retrieves the target ID associated with this item, if any.
         * The target ID is typically used for specific item types that require
         * association with a target, such as WIN_ZONE items.
         *
         * @return the target ID of the item, or null if no target ID is defined
         */
        public String getTargetId() {
            return targetId;
        }
    }


    /**
     * Hilfsmethode zum Abrufen des ItemType aus dem UserData eines Body-Objekts.
     * Kann sowohl direkte ItemType-Objekte als auch ItemInfo-Objekte verarbeiten.
     *
     * @param body der Body, dessen ItemType abgerufen werden soll
     * @return den ItemType des Body oder null, wenn keiner gefunden wurde
     */
    public static ItemType getItemType(Body body) {
        if (body == null || body.getUserData() == null) {
            return null;
        }

        Object userData = body.getUserData();
        if (userData instanceof ItemType) {
            return (ItemType) userData;
        } else if (userData instanceof ItemInfo) {
            return ((ItemInfo) userData).getType();
        }

        return null;
    }

    /**
     * Determines if a given Body object is modifiable. A Body is considered modifiable if its
     * user data is an instance of the ItemInfo class and its `isMutable` property is true.
     *
     * @param body the Body object to check for modifiability
     * @return true if the Body is modifiable, false otherwise
     */
    public static boolean isMutable(Body body) {
        if (body == null) {
            return false;
        }
        if (body.getUserData() instanceof ItemInfo) {
            return ((ItemInfo) body.getUserData()).isMutable();
        }
        return false;
    }

    /**
     * Destroys the specified physics body in the world, if it exists.
     *
     * @param body the physics body to be destroyed; if null, this method does nothing
     */
    public void destroyBody(Body body) {
        if (body != null) {
            world.destroyBody(body);
        }
    }

    /**
     * Prüft, ob an der angegebenen Position genügend Platz für ein neues Objekt des angegebenen Typs ist.
     * Diese Methode kapselt eine Schleife über alle Bodies im Weltzustand, inklusive Filterlogik
     * (Zonen ignorieren, optionalen {@code excludeBody} ausnehmen) und einfacher AABB-Überlappungsprüfung
     * mit Toleranz.
     *
     * <p><strong>PMD-Hinweis:</strong> Die Verzweigungen zur Typ-Filterung & Größenberechnung
     * erzeugen eine CyclomaticComplexity oberhalb der Schwelle. Ein Herausziehen der Teilprüfungen
     * in Hilfsmethoden würde jedoch zusätzliche Objektallokationen/Lookups verursachen und den
     * Hot‑Path (Platzprüfung beim Platzieren/Drag) fragmentieren. Deshalb unterdrücken wir die Warnung
     * lokal.</p>
     */
    @SuppressWarnings("PMD.CyclomaticComplexity")
    public static boolean isSpaceFree(float x, float y, ItemType type, Body excludeBody) {

        // Ignoriere Zonen bei der Kollisionsprüfung
        if (type == ItemType.WIN_ZONE || type == ItemType.NO_PLACE_ZONE) {
            return true;
        }

        // Hole die tatsächliche Größe des Objekts
        List<Float> dims = PhysicsConfig.getItemSize(type);
        if (dims == null) {
            return false;
        }
        float width = dims.get(0) / PhysicsConfig.PIXELS_PER_METER;
        float height = dims.get(1) / PhysicsConfig.PIXELS_PER_METER;

        // Minimale Toleranz (1mm)
        float tolerance = 0.001f;

        // Überprüfe alle Körper in der Welt
        for (Body body = world.getBodyList(); body != null; body = body.getNext()) {
            // Überspringe den ausgeschlossenen Body (das gezogene Objekt)
            if (body == excludeBody) {
                continue;
            }

            if (body.getUserData() != null) {
                Vec2 bodyPos = body.getPosition();
                ItemType bodyType = getItemType(body);

                // Ignoriere Zonen
                if (bodyType == ItemType.WIN_ZONE || bodyType == ItemType.NO_PLACE_ZONE) {
                    continue;
                }

                List<Float> bodyDims = PhysicsConfig.getItemSize(bodyType);
                float bodyWidth = bodyDims.get(0) / PhysicsConfig.PIXELS_PER_METER;
                float bodyHeight = bodyDims.get(1) / PhysicsConfig.PIXELS_PER_METER;

                // Überprüfe Überlappung mit Toleranz
                boolean xOverlap = Math.abs(x - bodyPos.x) < (width + bodyWidth) / 2 + tolerance;
                boolean yOverlap = Math.abs(y - bodyPos.y) < (height + bodyHeight) / 2 + tolerance;

                if (xOverlap && yOverlap) {
                    return false;
                }
            }
        }

        return true;
    }

    /**
     * Checks whether there is enough space available at the specified position for adding a new object
     * of the given type. This method uses predefined collision rules to determine if the area is free.
     *
     * @param x    the X-coordinate of the position to check
     * @param y    the Y-coordinate of the position to check
     * @param type the type of the object to be placed
     * @return true if the space is free, false if the space is already occupied
     */
    public static boolean isSpaceFree(float x, float y, ItemType type) {
        return isSpaceFree(x, y, type, null);
    }

}