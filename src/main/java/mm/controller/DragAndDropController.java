package mm.controller;

import javafx.scene.Node;
import javafx.scene.control.ListCell;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.DragEvent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import mm.model.ItemType;
import mm.service.PhysicsFactory;
import mm.view.DragViewHelper;
import mm.view.renderer.TransparentOverlay;
import org.jbox2d.dynamics.Body;

/**
 * The DragAndDropController class manages drag-and-drop interactions within a simulation environment.
 * It allows configuring draggable components, handles drop events, and provides options such as deletion mode.
 * This controller is primarily responsible for enabling drag-and-drop functionality for overlays,
 * items, and other draggable elements in the simulation.
 */
public class DragAndDropController {

    private final SimulationController simulationController;
    private boolean deletionMode = false;

    /**
     * Constructs a DragAndDropController instance with the specified SimulationController.
     *
     * @param simulationController the SimulationController instance that manages the simulation logic
     */
    public DragAndDropController(SimulationController simulationController) {
        this.simulationController = simulationController;
    }

    /**
     * Konstruktor für DragAndDropController ohne SimulationController.
     * Wird verwendet, wenn nur Drag-Detection (z.B. für Inventar) benötigt wird.
     */
    public DragAndDropController() {
        this.simulationController = null;
    }


    /**
     * Enables a drag-and-drop mechanism for the specified {@code TransparentOverlay} object,
     * allowing it to handle draggable interactions for the associated {@code Body}.
     * <p>
     * The implementation includes event handlers for drag detection, visual feedback,
     * drag-over, and drag completion. It allows only mutable physics bodies to be made draggable.
     *
     * @param overlay the TransparentOverlay instance to which drag-and-drop functionality is to be added
     * @param body    the physics body associated with the overlay, determining if it is draggable
     */
    public void makeDraggable(TransparentOverlay overlay, Body body) {
        //make only mutable bodies draggable
        if (!PhysicsFactory.isMutable(body)) {
            return;
        }

        overlay.setOnDragDetected(event -> {
            Dragboard db = overlay.startDragAndDrop(TransferMode.MOVE);

            // Create Drag View using helper
            ItemType itemType = PhysicsFactory.getItemType(body);
            DragViewHelper.createDragView(db, itemType);

            ClipboardContent content = new ClipboardContent();
            content.putString(itemType.toString());
            db.setContent(content);

            event.consume();
        });

        // Drag-Over-Handler für das Ziel
        overlay.setOnDragOver(event -> {
            if (event.getGestureSource() instanceof TransparentOverlay) {
                event.acceptTransferModes(TransferMode.MOVE);
            }
            event.consume();
        });

        // Drag-Done-Handler für die Quelle
        overlay.setOnDragDone(event -> {
            if (event.getTransferMode() == TransferMode.MOVE) {
                event.consume();
            }
        });
    }

    /**
     * Configures drag detection and handling for a given {@code ListCell} containing items of type {@code ItemType}.
     * <p>
     * This method sets up the behavior such that when a drag operation is initiated on the cell, the associated
     * item is prepared for dragging. It manages the creation of a {@code Dragboard}, populates it with the
     * item's data, and sets a visual representation for the drag operation using the item's dimensions and
     * associated image.
     *
     * @param cell the {@code ListCell} instance on which drag detection is to be set up, containing items of type {@code ItemType}
     */
    public void setupDragDetection(ListCell<ItemType> cell) {
        cell.setOnDragDetected(event -> {
            if (cell.getItem() == null) return;

            Dragboard db = cell.startDragAndDrop(TransferMode.MOVE);
            ClipboardContent content = new ClipboardContent();
            content.putString(cell.getItem().toString());
            db.setContent(content);

            // Create Drag View using helper
            DragViewHelper.createDragView(db, cell.getItem());

            event.consume();
        });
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
     */
    public void handleDragDropped(DragEvent event) {
        assert simulationController != null;
        if (simulationController.isSimulating()) return;

        Node source = (Node) event.getGestureSource();
        if (source instanceof TransparentOverlay) {
            handleOverlayDrop((TransparentOverlay) source, event);
        } else if (event.getDragboard().hasString()) {
            handleInventoryDrop(event);
        }
    }

    /**
     * Behandelt das Ablegen eines TransparentOverlay.
     *
     * @param overlay Das Overlay, das abgelegt wird
     * @param event   Das zugehörige DragEvent
     */
    private void handleOverlayDrop(TransparentOverlay overlay, DragEvent event) {
        assert simulationController != null;
        simulationController.handleObjectDrop(overlay, event);
    }

    /**
     * Behandelt das Ablegen eines Inventar-Items.
     *
     * @param event Das DragEvent mit den Daten des abgelegten Items
     */
    void handleInventoryDrop(DragEvent event) {
        assert simulationController != null;
        simulationController.handleInventoryDrop(event);
    }

    /**
     * Gibt zurück, ob der Löschmodus aktiv ist.
     *
     * @return true, wenn der Löschmodus aktiv ist, sonst false
     */
    public boolean isDeletionMode() {
        return deletionMode;
    }

    public void setDeletionMode(boolean deletionMode) {
        this.deletionMode = deletionMode;
        System.out.println("[DragAndDropController] deletionMode=" + deletionMode);

        // Optional: Cursor ändern oder visuelles Feedback geben
        if (simulationController != null && simulationController.view != null) {
            simulationController.view.setDeletionModeToggle(deletionMode); // falls View-Methode
        }
    }

    /**
     * Handles the drop event for an object represented by a TransparentOverlay during
     * a drag-and-drop operation. This method processes the drop interaction, using
     * the overlay and relevant event data to modify the simulation or environment
     * appropriately.
     *
     * @param overlay the TransparentOverlay instance representing the object being dropped.
     * @param ev      the DragEvent containing details about the drop operation.
     */
    public void handleObjectDrop(TransparentOverlay overlay, DragEvent ev) {
    }
}