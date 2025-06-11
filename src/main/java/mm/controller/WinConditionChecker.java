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
        if (isTimeout) {
            return new WinCheckResult(SimulationResult.TIMEOUT);
        }

        Body winZoneBody = null;
        Body targetBody = null;
        String targetId = null;

        // Finde die Win-Zone und deren Ziel-ID
        for (Item item : currentLevel.getFixedItems()) {
            if (item.getItemType() == ItemType.WIN_ZONE) {
                targetId = item.getTargetId();
                break;
            }
        }

        if (targetId == null) {
            return new WinCheckResult(SimulationResult.FAILED);
        }

        // Finde die entsprechenden Bodies
        Body body = world.getBodyList();
        while (body != null) {
            ItemType type = PhysicsFactory.getItemType(body);

            if (type == ItemType.WIN_ZONE) {
                winZoneBody = body;
            } else {
                // Prüfen, ob dies das Zielobjekt ist
                Object userData = body.getUserData();
                if (userData instanceof PhysicsFactory.ItemInfo) {
                    PhysicsFactory.ItemInfo info = (PhysicsFactory.ItemInfo) userData;
                    if (targetId.equals(info.getId())) {
                        targetBody = body;
                    }
                }
            }

            body = body.getNext();
        }


        boolean hasWon = winZoneBody != null &&
                targetBody != null &&
                isBodyInWinZone(targetBody, winZoneBody, currentLevel);

        return new WinCheckResult(hasWon ? SimulationResult.WIN : SimulationResult.FAILED);
    }

    private boolean isBodyInWinZone(Body targetBody, Body winZoneBody, Level currentLevel) {
        Vec2 winZonePos = winZoneBody.getPosition();
        Vec2 targetPos = targetBody.getPosition();

        float zoneWidth = PhysicsConfig.ZONE_SIZE;
        float zoneHeight = PhysicsConfig.ZONE_SIZE;
        float tolerance = 0.1f; // Toleranzbereich hinzufügen

        // Größe der Win-Zone aus dem Level holen
        for (Item item : currentLevel.getFixedItems()) {
            if (item.getItemType() == ItemType.WIN_ZONE) {
                zoneWidth = (item.getWidth() != null) ? item.getWidth() : PhysicsConfig.ZONE_SIZE;
                zoneHeight = (item.getHeight() != null) ? item.getHeight() : PhysicsConfig.ZONE_SIZE;
                break;
            }
        }

        return Math.abs(targetPos.x - winZonePos.x) < (zoneWidth / 2 + tolerance) &&
                Math.abs(targetPos.y - winZonePos.y) < (zoneHeight / 2 + tolerance);
    }

}