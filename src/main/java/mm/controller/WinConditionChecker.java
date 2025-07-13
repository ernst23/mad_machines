package mm.controller;

import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.util.Pair;
import mm.ExcludeFromJacocoGeneratedReport;
import mm.config.GameConfig;
import mm.config.PhysicsConfig;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.Level;
import mm.model.LevelProgress;
import mm.model.physics.PhysicsFactory;
import mm.service.NavigationService;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.World;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The {@code WinConditionChecker} class is responsible for checking and handling
 * the win condition status in the context of a game. The class evaluates whether
 * a level has been successfully completed, timed out, or failed, based on the
 * position of specific game objects (`win zone` and `target object`) and other
 * conditions such as timeout status.
 */
public class WinConditionChecker {

    private NavigationService navigationService;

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

        public WinCheckResult(SimulationResult result) {
            this.result = result;
        }

        public SimulationResult getResult() {
            return result;
        }

        public boolean isWin() {
            return result == SimulationResult.WIN;
        }


    }

    public WinCheckResult checkWinStatus(World world, Level currentLevel, boolean isTimeout) {
        // Liste für alle Win-Zonen und ihre Ziel-IDs
        List<Pair<Body, String>> winZones = new ArrayList<>();
        Map<String, Body> targetBodies = new HashMap<>();

        // Finde zunächst alle Win-Zonen und ihre Ziel-IDs
        for (Item item : currentLevel.getItems()) {
            if (item.getType() == ItemType.WIN_ZONE) {
                String targetId = item.getTargetId();
                System.out.println("WinZone gefunden, suche nach targetId: " + targetId);
                winZones.add(new Pair<>(null, targetId));
            }
        }

        if (winZones.isEmpty()) {
            System.out.println("Keine Win-Zonen gefunden!");
            return new WinCheckResult(SimulationResult.FAILED);
        }

        // Finde die entsprechenden Bodies für Win-Zonen und Ziele
        Body body = world.getBodyList();
        while (body != null) {
            ItemType type = PhysicsFactory.getItemType(body);

            if (type == ItemType.WIN_ZONE) {
                // Finde die passende Win-Zone in unserer Liste und setze den Body
                for (int i = 0; i < winZones.size(); i++) {
                    if (winZones.get(i).getKey() == null) {
                        winZones.set(i, new Pair<>(body, winZones.get(i).getValue()));
                        System.out.println("WinZone-Body gefunden!");
                        break;
                    }
                }

            } else {
                // Prüfe, ob dies ein Zielobjekt ist
                Object userData = body.getUserData();
                if (userData instanceof PhysicsFactory.ItemInfo) {
                    PhysicsFactory.ItemInfo info = (PhysicsFactory.ItemInfo) userData;
                    targetBodies.put(info.getId(), body);
                    System.out.println("Ziel-Body gefunden mit ID: " + info.getId());
                }
            }
            body = body.getNext();
        }

        // Prüfe, ob alle Win-Bedingungen erfüllt sind
        boolean allWinConditionsMet = true;
        for (Pair<Body, String> winZone : winZones) {
            Body winZoneBody = winZone.getKey();
            Body targetBody = targetBodies.get(winZone.getValue());

            if (winZoneBody == null || targetBody == null ||
                    !isBodyInWinZone(targetBody, winZoneBody, currentLevel)) {
                allWinConditionsMet = false;
                break;
            }
        }

        System.out.println("Alle Win-Bedingungen erfüllt? " + allWinConditionsMet);

        // Wenn das Level gewonnen wurde, ignoriere den Timeout
        if (allWinConditionsMet) {
            return new WinCheckResult(SimulationResult.WIN);
        }

        // Wenn nicht gewonnen wurde, prüfe ob es ein Timeout war
        if (isTimeout) {
            return new WinCheckResult(SimulationResult.TIMEOUT);
        }

        // Wenn weder gewonnen noch Timeout, dann failed
        return new WinCheckResult(SimulationResult.FAILED);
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
    @ExcludeFromJacocoGeneratedReport
    public void checkAndHandleWinCondition(World world, Level currentLevel, boolean isTimeout) {
        WinCheckResult result = checkWinStatus(world, currentLevel, isTimeout);

        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);

            switch (result.getResult()) {
                case WIN:
                    handleWinCondition(alert, currentLevel);
                    break;
                case TIMEOUT:
                    handleTimeoutCondition(alert);
                    break;
                case FAILED:
                    handleFailedCondition(alert);
                    break;
            }
        });
    }

    /**
     * Handles the win condition for the current level.
     * Displays a congratulatory alert, unlocks the next level, and navigates to the menu
     * upon closing the alert if the navigation service is available.
     *
     * @param alert        the {@code Alert} object to display the congratulatory message
     * @param currentLevel the {@code Level} object representing the active game level
     */
    @ExcludeFromJacocoGeneratedReport
    private void handleWinCondition(Alert alert, Level currentLevel) {
        alert.setTitle("Level geschafft!");
        alert.setHeaderText("Glückwunsch!");
        alert.setContentText("Du hast das Level erfolgreich abgeschlossen!");
        LevelProgress.getInstance().unlockNextLevel(currentLevel.getLevelId());
        alert.setOnHidden(event -> {
            if (navigationService != null) {
                navigationService.showMenu();
            }
        });


        alert.showAndWait();

    }

    /**
     * Handles the timeout condition by displaying an alert message to the user.
     * The alert informs the user that the time has expired in the current game attempt
     * and encourages trying again.
     *
     * @param alert the {@code Alert} object used to show the timeout message
     */
    @ExcludeFromJacocoGeneratedReport
    private void handleTimeoutCondition(Alert alert) {
        alert.setTitle("Zeit abgelaufen");
        alert.setHeaderText("Leider nicht geschafft");
        alert.setContentText("Die Zeit ist abgelaufen. Versuche es noch einmal!");
        alert.showAndWait();
    }

    /**
     * Handles the failure condition by displaying an alert message to the user.
     * The alert informs the user that the attempt to achieve the goal has failed
     * and encourages the user to try again.
     *
     * @param alert the {@code Alert} object used to display the failure message
     */
    @ExcludeFromJacocoGeneratedReport
    private void handleFailedCondition(Alert alert) {
        alert.setTitle("Nicht geschafft");
        alert.setHeaderText("Leider nicht gewonnen");
        alert.setContentText("Versuch es noch einmal!");
        alert.showAndWait();
    }

    /**
     * Sets the navigation service used for handling navigation and view transitions
     * within the application.
     *
     * @param navigationService the {@code NavigationService} instance responsible for
     *                          managing navigation between different application views
     */
    @ExcludeFromJacocoGeneratedReport
    public void setNavigationService(NavigationService navigationService) {
        this.navigationService = navigationService;
    }





}