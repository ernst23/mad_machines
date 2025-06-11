package mm.controller;

import mm.config.PhysicsConfig;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.Level;
import mm.model.physics.PhysicsFactory;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.World;

public class WinConditionChecker {

    public enum SimulationResult {
        WIN,
        TIMEOUT,
        FAILED
    }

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

        Body winZoneBody = null;
        Body targetBody = null;
        String targetId = null;

        // Finde die Win-Zone und deren Ziel-ID
        for (Item item : currentLevel.getFixedItems()) {
            if (item.getItemType() == ItemType.WIN_ZONE) {
                targetId = item.getTargetId();
                System.out.println("WinZone gefunden, suche nach targetId: " + targetId);
                break;
            }
        }

        if (targetId == null) {
            System.out.println("Keine targetId gefunden!");
            return new WinCheckResult(SimulationResult.FAILED);
        }

        // Finde die entsprechenden Bodies
        Body body = world.getBodyList();
        while (body != null) {
            ItemType type = PhysicsFactory.getItemType(body);

            if (type == ItemType.WIN_ZONE) {
                winZoneBody = body;
                System.out.println("WinZone-Body gefunden!");
            } else {
                // Prüfen, ob dies das Zielobjekt ist
                Object userData = body.getUserData();
                if (userData instanceof PhysicsFactory.ItemInfo) {
                    PhysicsFactory.ItemInfo info = (PhysicsFactory.ItemInfo) userData;
                    if (targetId.equals(info.getId())) {
                        targetBody = body;
                        System.out.println("Ziel-Body gefunden mit ID: " + info.getId());
                    }
                }
            }

            body = body.getNext();
        }

        boolean hasWon = winZoneBody != null &&
                targetBody != null &&
                isBodyInWinZone(targetBody, winZoneBody, currentLevel);

        System.out.println("Gewonnen? " + hasWon +
                " | WinZoneBody: " + (winZoneBody != null) +
                " | TargetBody: " + (targetBody != null));

        // Wenn das Level gewonnen wurde, ignoriere den Timeout
        if (hasWon) {
            return new WinCheckResult(SimulationResult.WIN);
        }

        // Wenn nicht gewonnen wurde, prüfe ob es ein Timeout war
        if (isTimeout) {
            return new WinCheckResult(SimulationResult.TIMEOUT);
        }

        // Wenn weder gewonnen noch Timeout, dann failed
        return new WinCheckResult(SimulationResult.FAILED);

    }


    private boolean isBodyInWinZone(Body targetBody, Body winZoneBody, Level currentLevel) {
        Vec2 winZonePos = winZoneBody.getPosition();
        Vec2 targetPos = targetBody.getPosition();

        float zoneWidth = PhysicsConfig.ZONE_SIZE * 2; // Verdoppelt, um die gesamte Breite darzustellen
        float zoneHeight = PhysicsConfig.ZONE_SIZE * 2; // Verdoppelt, um die gesamte Höhe darzustellen
        float tolerance = 0.5f; // Erhöht für mehr Toleranz

        // Größe der Win-Zone aus dem Level holen
        for (Item item : currentLevel.getFixedItems()) {
            if (item.getItemType() == ItemType.WIN_ZONE) {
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

}