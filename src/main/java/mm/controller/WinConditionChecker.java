package mm.controller;

import javafx.application.Platform;
import javafx.util.Pair;
import mm.config.GameConfig;
import mm.config.PhysicsConfig;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.Level;
import mm.service.PhysicsFactory;
import mm.view.GameAlertView;
import mm.view.NavigationService;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.World;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The {@code WinConditionChecker} class is responsible for validating and managing win conditions
 * in a game simulation. It determines whether a level has been won, timed out, or failed
 * based on the current game state and predefined win zones. Additionally, it handles post-check
 * actions like showing appropriate dialogs for each result.
 */
public class WinConditionChecker {

    private final GameAlertView alertView;

    /**
     * Represents the possible results of a simulation in a game or system.
     * <p>
     * This enum is utilized to denote the outcome of a simulation process,
     * such as whether it was successful, terminated due to timeout, or failed
     * due to unmet conditions or errors.
     */
    public enum SimulationResult {
        WIN,
        TIMEOUT,
        FAILED
    }

    /**
     * Default constructor for the {@code WinConditionChecker} class.
     * <p>
     * The {@code WinConditionChecker} is responsible for verifying and handling
     * win conditions in a game simulation, including scenarios where the level is won,
     * times out, or fails. This class provides methods to evaluate the conditions
     * based on the game's physics state, current level configuration, and external factors
     * such as timeouts.
     */
    public WinConditionChecker() {
        this.alertView = new GameAlertView();
    }

    /**
     * Checks the win status for the current level in the game simulation.
     * This method supports multiple win zones, where each win zone requires its specific target object
     * to be within its boundaries for the level to be considered complete.
     * <p>
     * Key features:
     * - Supports any number of win zones in a single level
     * - Each win zone must have exactly one assigned target object (via targetId)
     * - Win zones can have different dimensions
     * - The level is only won when ALL win zones contain their respective target objects
     * <p>
     * The checking process follows these steps:
     * 1. Collects all win zones and their target IDs from the level
     * 2. Identifies the corresponding physics bodies for both win zones and target objects
     * 3. Verifies that each target object is within its designated win zone
     * 4. Only returns WIN if all win conditions are met simultaneously
     */
    public static class WinCheckResult {
        private final SimulationResult result;

        /**
         * Constructs a new instance of WinCheckResult with the specified simulation result.
         *
         * @param result the simulation result representing the outcome of the game level
         *               evaluation. It determines if the level was won, timed out, or failed.
         */
        public WinCheckResult(SimulationResult result) {
            this.result = result;
        }

        public SimulationResult getResult() {
            return result;
        }

        /**
         * Determines if the result of the simulation represents a win condition.
         *
         * @return true if the simulation result is WIN, false otherwise
         */
        public boolean isWin() {
            return result == SimulationResult.WIN;
        }


    }

    /**
     * Checks the win status of the current level in the game simulation.
     * <p>
     * PMD-reduced version: the original implementation mixed discovery, mapping
     * and evaluation in a single ~40‑Zeilen Block mit vielen Abzweigungen.
     * Diese Fassung delegiert in kleine Helfer:
     * <ul>
     *   <li>{@link #collectWinZones(Level)} – extrahiert alle WIN_ZONE‑Targets aus dem Level.</li>
     *   <li>{@link #indexBodies(World, java.util.List)} – läuft einmal durch die World, hängt die
     *       gefundenen WIN_ZONE‑Bodies an die Liste an & baut ein Map&lt;targetId, Body&gt;.</li>
     *   <li>{@link #allWinConditionsMet(List, Map, Level)} – prüft jede Zone/Target-Kombination.</li>
     * </ul>
     * Dadurch sinken NCSS & Cyclomatic Complexity deutlich, ohne das Verhalten zu ändern.
     *
     * @param world        the physics {@link World}.
     * @param currentLevel the logical {@link Level} definition (enthält WIN_ZONE Items & targetIds).
     * @param isTimeout    true, wenn die Simulation per Timeout endete.
     * @return {@link WinCheckResult} mit WIN, TIMEOUT oder FAILED.
     */
    public WinCheckResult checkWinStatus(World world, Level currentLevel, boolean isTimeout) {
        // 1) Alle WIN_ZONE-Targets aus dem Level einsammeln.
        List<Pair<Body, String>> winZones = collectWinZones(currentLevel);
        if (winZones.isEmpty()) {
            System.out.println("Keine Win-Zonen gefunden!");
            return new WinCheckResult(SimulationResult.FAILED);
        }

        // 2) World scannen: WIN_ZONE-Bodies zuordnen, Targets indexieren.
        Map<String, Body> targetBodies = indexBodies(world, winZones);

        // 3) Bedingungen prüfen.
        boolean allMet = allWinConditionsMet(winZones, targetBodies, currentLevel);
        System.out.println("Alle Win-Bedingungen erfüllt? " + allMet);

        // 4) Ergebnis priorisieren: WIN schlägt TIMEOUT.
        if (allMet) {
            return new WinCheckResult(SimulationResult.WIN);
        }
        if (isTimeout) {
            return new WinCheckResult(SimulationResult.TIMEOUT);
        }
        return new WinCheckResult(SimulationResult.FAILED);
    }

    /**
     * Sammelt alle WIN_ZONE Items aus dem Level und trägt deren targetId ein.
     * Der Body wird zunächst mit {@code null} belegt und später durch {@link #indexBodies}
     * ersetzt, sobald der passende Physics-Body gefunden wurde.
     */
    private static List<Pair<Body, String>> collectWinZones(Level currentLevel) {
        List<Pair<Body, String>> winZones = new ArrayList<>();
        if (currentLevel == null) {
            return winZones;
        }
        for (Item item : currentLevel.getItems()) {
            if (item.getType() == ItemType.WIN_ZONE) {
                String targetId = item.getTargetId();
                System.out.println("WinZone gefunden, suche nach targetId: " + targetId);
                winZones.add(new Pair<>(null, targetId));
            }
        }
        return winZones;
    }

    /**
     * Läuft einmal über alle Bodies in der World:
     * <ul>
     *   <li>Jeden WIN_ZONE Body setzt es in der ersten Listeposition mit noch {@code null} Body.</li>
     *   <li>Alle Bodies mit {@link PhysicsFactory.ItemInfo} im UserData werden nach ID in {@code targetBodies} gemappt.</li>
     * </ul>
     * Rückgabe: Map targetId → Body.
     */
    private static Map<String, Body> indexBodies(World world, List<Pair<Body, String>> winZones) {
        Map<String, Body> targetBodies = new HashMap<>();
        if (world == null) {
            return targetBodies;
        }

        Body body = world.getBodyList();
        while (body != null) {
            ItemType type = PhysicsFactory.getItemType(body);

            if (type == ItemType.WIN_ZONE) {
                // erste noch nicht gesetzte Zone in der Liste befüllen (Verhalten wie vorher)
                for (int i = 0; i < winZones.size(); i++) {
                    if (winZones.get(i).getKey() == null) {
                        winZones.set(i, new Pair<>(body, winZones.get(i).getValue()));
                        System.out.println("WinZone-Body gefunden!");
                        break;
                    }
                }
            } else {
                // mögliche Zielobjekte nach ID indexieren
                Object ud = body.getUserData();
                if (ud instanceof PhysicsFactory.ItemInfo) {
                    PhysicsFactory.ItemInfo info = (PhysicsFactory.ItemInfo) ud;
                    targetBodies.put(info.getId(), body);
                    System.out.println("Ziel-Body gefunden mit ID: " + info.getId());
                }
            }

            body = body.getNext();
        }
        return targetBodies;
    }

    /**
     * Prüft jede gespeicherte WinZone/TargetId-Kombination.
     * Gibt {@code true} nur zurück, wenn jede Zone existiert und ihr Target-Body
     * in der Zone liegt.
     */
    private boolean allWinConditionsMet(List<Pair<Body, String>> winZones,
                                        Map<String, Body> targetBodies,
                                        Level currentLevel) {

        for (Pair<Body, String> zone : winZones) {
            Body zoneBody = zone.getKey();
            String targetId = zone.getValue();
            Body targetBody = targetBodies.get(targetId);

            if (zoneBody == null || targetBody == null) {
                return false;
            }
            if (!isBodyInWinZone(targetBody, zoneBody, currentLevel)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Determines if a target body is within a win zone in the current level.
     * The method checks the position of the target body relative to the win zone, considering
     * the dimensions of the win zone and a collision tolerance. The win zone's size can be
     * adjusted dynamically based on the level's configuration.
     *
     * @param targetBody   the target body whose position is being evaluated
     * @param winZoneBody  the body representing the win zone area
     * @param currentLevel the current level containing the win zone configuration
     * @return true if the target body is within the win zone, false otherwise
     */
    boolean isBodyInWinZone(Body targetBody, Body winZoneBody, Level currentLevel) {
        Vec2 winZonePos = winZoneBody.getPosition();
        Vec2 targetPos = targetBody.getPosition();

        float zoneWidth = PhysicsConfig.ZONE_SIZE * 2; // Verdoppelt, um die gesamte Breite darzustellen
        float zoneHeight = PhysicsConfig.ZONE_SIZE * 2; // Verdoppelt, um die gesamte Höhe darzustellen
        float tolerance = GameConfig.COLLISION_TOLERANCE;

        // Größe der Win-Zone aus dem Level holen
        for (Item item : currentLevel.getItems()) {
            if (item.getType() == ItemType.WIN_ZONE) {
                zoneWidth = (item.getWidth() != null) ? item.getWidth() : PhysicsConfig.ZONE_SIZE * 2;
                zoneHeight = (item.getHeight() != null) ? item.getHeight() : PhysicsConfig.ZONE_SIZE * 2;
                break;
            }
        }

        boolean isInZone = Math.abs(targetPos.x - winZonePos.x) < (zoneWidth / 2 + tolerance) &&
                Math.abs(targetPos.y - winZonePos.y) < (zoneHeight / 2 + tolerance);

        System.out.println("isInZone: " + isInZone +
                " | targetPos: " + targetPos +
                " | winZonePos: " + winZonePos +
                " | zoneWidth: " + zoneWidth +
                " | zoneHeight: " + zoneHeight);

        return isInZone;
    }

    /**
     * Checks and handles the win condition for the current level in the game simulation.
     * This method evaluates the status of the game, determines whether the player has
     * won, the simulation timed out, or the attempt failed, and then performs the
     * appropriate actions based on the result.
     *
     * @param world        the {@code World} object containing the physics simulation state,
     *                     including all entities and their current status in the game.
     * @param currentLevel the {@code Level} object representing the active game level,
     *                     including items and configurations defining the win conditions.
     * @param isTimeout    a boolean flag indicating whether the simulation ended as a result
     *                     of a timeout scenario.
     */
    public void checkAndHandleWinCondition(World world, Level currentLevel, boolean isTimeout) {
        WinCheckResult result = checkWinStatus(world, currentLevel, isTimeout);

        Platform.runLater(() -> {
            switch (result.getResult()) {
                case WIN:
                    alertView.showWinDialog(currentLevel);
                    break;
                case TIMEOUT:
                    alertView.showTimeoutDialog();
                    break;
                case FAILED:
                    alertView.showFailureDialog();
                    break;
            }
        });
    }

    /**
     * Sets the navigation service used for handling navigation and view transitions
     * within the application.
     *
     * @param navigationService the {@code NavigationService} instance responsible for
     *                          managing navigation between different application views
     */
    public void setNavigationService(NavigationService navigationService) {
        this.alertView.setNavigationService(navigationService);
    }


}