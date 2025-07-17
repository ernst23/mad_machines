package mm.model;

import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.World;

/**
 * Das SimulationModel Interface definiert die Schnittstelle für die Interaktion mit der
 * JBox2D-Physik-Engine. Es kapselt alle direkten JBox2D-Aufrufe und stellt Methoden zur
 * Verfügung, um mit physikalischen Körpern in der Simulation zu arbeiten.
 */
public interface SimulationModel {

    /**
     * Initialisiert die Physik-Welt mit den angegebenen Gravitationseinstellungen.
     *
     * @param gravity die Gravitationskraft als Vec2-Vektor
     */
    void initializeWorld(Vec2 gravity);

    /**
     * Führt einen Simulationsschritt mit den angegebenen Parametern durch.
     *
     * @param timeStep           die Zeitschrittgröße für die Simulation
     * @param velocityIterations Anzahl der Geschwindigkeitsiterationen
     * @param positionIterations Anzahl der Positionsiterationen
     */
    void stepWorld(float timeStep, int velocityIterations, int positionIterations);

    /**
     * Erstellt einen physikalischen Körper an der angegebenen Position und mit den angegebenen Eigenschaften.
     * <p>
     * Diese Low‑Level‑Methode spiegelt direkt die notwendigen Parameter des zugrunde liegenden
     * Physik‑Backends (JBox2D / {@link mm.service.PhysicsFactory}) wider. Eine künstliche
     * Parameterbündelung (z.B. BodySpec/DTO) würde zusätzlichen Boilerplate, Garbage und
     * Quellcode‑Rauschen erzeugen, ohne die Verständlichkeit zu erhöhen – insbesondere, da
     * die Parameter semantisch unabhängig sind (Position, Orientierung, Typ, Identität, Mutierbarkeit).
     * <p>
     * **PMD-Hinweis:** Die Regel *ExcessiveParameterList* wird hier bewusst unterdrückt; siehe obige Begründung.
     *
     * @param x         die x-Koordinate der Position in der Welt (Meter)
     * @param y         die y-Koordinate der Position in der Welt (Meter)
     * @param angle     der Drehwinkel des Körpers in Grad (wird in der Factory in Radiant umgerechnet)
     * @param type      der Typ des zu erstellenden Körpers
     * @param itemId    die eindeutige ID des Körpers (darf {@code null} sein)
     * @param isMutable gibt an, ob der Körper veränderbar ist (Drag/Rotate/Remove)
     * @return der erstellte physikalische Körper
     */
    @SuppressWarnings("PMD.ExcessiveParameterList")
    // Engine-nahe API: x,y,angle,type,id,mutability sind eigenständige Pflichtparameter; Bündelung würde Tests und Aufrufer unnötig brechen.
    Body createBody(float x, float y, double angle, ItemType type, String itemId, boolean isMutable);

    /**
     * Erstellt einen Boden in der Simulation mit den angegebenen Dimensionen.
     *
     * @param x      die x-Koordinate der Position
     * @param y      die y-Koordinate der Position
     * @param width  die Breite des Bodens
     * @param height die Höhe des Bodens
     */
    void createGround(float x, float y, float width, float height);

    /**
     * Bewegt einen Körper zu einer neuen Position und aktualisiert seinen Winkel.
     *
     * @param body  der zu bewegende Körper
     * @param x     die neue x-Koordinate
     * @param y     die neue y-Koordinate
     * @param angle der neue Winkel in Radiant
     */
    void moveBody(Body body, float x, float y, double angle);

    /**
     * Entfernt einen Körper aus der Simulation.
     *
     * @param body der zu entfernende Körper
     */
    void removeBody(Body body);

    /**
     * Gibt die aktuelle Physikwelt zurück.
     *
     * @return die aktuelle Physikwelt
     */
    World getWorld();

    /**
     * Wendet eine Auftriebskraft auf einen Ballonkörper an.
     *
     * @param body der Körper, auf den die Kraft angewendet werden soll
     */
    void applyBalloonForce(Body body);

    /**
     * Prüft, ob an der angegebenen Position genügend Platz für ein neues Objekt ist.
     *
     * @param x           die x-Koordinate der Position
     * @param y           die y-Koordinate der Position
     * @param type        der Typ des zu platzierenden Objekts
     * @param excludeBody ein Körper, der bei der Prüfung ignoriert werden soll (kann null sein)
     * @return true, wenn der Platz frei ist, sonst false
     */
    boolean isSpaceUsedByOtherObject(float x, float y, ItemType type, Body excludeBody);
}
