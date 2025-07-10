package mm.controller;

import javafx.scene.Node;
import javafx.scene.control.ListCell;
import javafx.scene.input.DragEvent;
import javafx.scene.input.TransferMode;
import mm.model.ItemType;
import mm.model.SimulationModel;
import mm.view.renderer.TransparentOverlay;
import org.jbox2d.dynamics.Body;

/**
 * Manager-Klasse, die Drag&Drop-Operationen in der Anwendung abstrahiert.
 * Verwaltet sowohl das Drag&Drop aus dem Inventar als auch das Verschieben
 * von Objekten innerhalb der Simulation.
 */
public class DragDropManager {

    private final DragAndDropController dragAndDropController;
    private final SimulationModel simulationModel;
    private final SimulationController simulationController;
    private boolean deletionMode = false;

    public DragDropManager(SimulationModel simulationModel, SimulationController simulationController) {
        this.dragAndDropController = new DragAndDropController();
        this.simulationModel = simulationModel;
        this.simulationController = simulationController;
    }

    /**
     * Initialisiert die Drag&Drop-Funktionalität für ein Overlay und das zugehörige physikalische Objekt.
     *
     * @param overlay Das UI-Overlay, das verschoben werden kann
     * @param body    Das physikalische Objekt, das mit dem Overlay verknüpft ist
     */
    public void makeDraggable(TransparentOverlay overlay, Body body) {
        dragAndDropController.makeDraggable(overlay, body);
    }

    /**
     * Richtet die Drag-Erkennung für eine ListCell mit ItemTypes ein.
     *
     * @param cell Die ListCell, für die Drag-Erkennung aktiviert werden soll
     */
    public void setupDragDetection(ListCell<ItemType> cell) {
        dragAndDropController.setupDragDetection(cell);
    }

    /**
     * Behandelt das Dragover-Event für die Simulation.
     *
     * @param event Das DragEvent, das behandelt werden soll
     */
    public void handleDragOver(DragEvent event) {
        event.acceptTransferModes(TransferMode.MOVE);
        event.consume();
    }

    /**
     * Allgemeine Methode zum Verarbeiten von Drop-Ereignissen in der Simulation.
     * Delegiert an die spezifischen Handler basierend auf der Quelle des Drag-Events.
     *
     * @param event Das DragEvent, das verarbeitet werden soll
     * @return true, wenn das Drop-Event erfolgreich verarbeitet wurde
     */
    public boolean handleDragDropped(DragEvent event) {
        if (simulationController.isSimulating()) return false;

        Node source = (Node) event.getGestureSource();
        if (source instanceof TransparentOverlay) {
            return handleOverlayDrop((TransparentOverlay) source, event);
        } else if (event.getDragboard().hasString()) {
            return handleInventoryDrop(event);
        }

        return false;
    }

    /**
     * Behandelt das Ablegen eines TransparentOverlay.
     *
     * @param overlay Das Overlay, das abgelegt wird
     * @param event   Das zugehörige DragEvent
     * @return true, wenn das Ablegen erfolgreich war
     */
    private boolean handleOverlayDrop(TransparentOverlay overlay, DragEvent event) {
        // Die spezifische Implementierung muss vom jeweiligen Controller bereitgestellt werden
        return simulationController.handleObjectDrop(overlay, event);
    }

    /**
     * Behandelt das Ablegen eines Inventar-Items.
     *
     * @param event Das DragEvent mit den Daten des abgelegten Items
     * @return true, wenn das Ablegen erfolgreich war
     */
    private boolean handleInventoryDrop(DragEvent event) {
        // Die spezifische Implementierung muss vom jeweiligen Controller bereitgestellt werden
        return simulationController.handleInventoryDrop(event);
    }

    /**
     * Gibt zurück, ob der Löschmodus aktiv ist.
     *
     * @return true, wenn der Löschmodus aktiv ist, sonst false
     */
    public boolean isDeletionMode() {
        return deletionMode;
    }

    /**
     * Setzt den Löschmodus.
     *
     * @param deletionMode true, um den Löschmodus zu aktivieren, false um ihn zu deaktivieren
     */
    public void setDeletionMode(boolean deletionMode) {
        this.deletionMode = deletionMode;
    }
}
