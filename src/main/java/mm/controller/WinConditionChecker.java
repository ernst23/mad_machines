package mm.controller;

import mm.config.PhysicsConfig;
import mm.model.Item;
import mm.model.ItemType;
import mm.model.Level;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.World;

public class WinConditionChecker {

    public static class WinCheckResult {
        private final boolean isWin;

        public WinCheckResult(boolean isWin) {
            this.isWin = isWin;
        }

        public boolean isWin() {
            return isWin;
        }
    }

    public WinCheckResult checkWinStatus(World world, Level currentLevel) {
        Body winZoneBody = null;
        Body targetBody = null;
        String targetId = null;

        // Erst die WIN_ZONE und deren targetId finden
        for (Item item : currentLevel.getFixedItems()) {
            if (item.getItemType() == ItemType.WIN_ZONE) {
                targetId = item.getTargetId();
                break;
            }
        }

        // Finde die entsprechenden Bodies
        Body body = world.getBodyList();
        while (body != null) {
            if (body.getUserData() == ItemType.WIN_ZONE) {
                winZoneBody = body;
            } else if (body.getUserData() == ItemType.SOCCER_BALL) {
                targetBody = body;
            }
            body = body.getNext();
        }

        return new WinCheckResult(winZoneBody != null &&
                targetBody != null &&
                isBodyInWinZone(targetBody, winZoneBody, currentLevel));
    }

    private boolean isBodyInWinZone(Body targetBody, Body winZoneBody, Level currentLevel) {
        Vec2 winZonePos = winZoneBody.getPosition();
        Vec2 targetPos = targetBody.getPosition();

        float zoneWidth = PhysicsConfig.ZONE_SIZE;
        float zoneHeight = PhysicsConfig.ZONE_SIZE;

        // Größe der Win-Zone aus dem Level holen
        for (Item item : currentLevel.getFixedItems()) {
            if (item.getItemType() == ItemType.WIN_ZONE) {
                zoneWidth = (item.getWidth() != null) ? item.getWidth() : PhysicsConfig.ZONE_SIZE;
                zoneHeight = (item.getHeight() != null) ? item.getHeight() : PhysicsConfig.ZONE_SIZE;
                break;
            }
        }

        return Math.abs(targetPos.x - winZonePos.x) < zoneWidth / 2 &&
                Math.abs(targetPos.y - winZonePos.y) < zoneHeight / 2;
    }
}