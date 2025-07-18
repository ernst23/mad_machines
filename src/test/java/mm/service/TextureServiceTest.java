package mm.service;

import javafx.scene.image.Image;
import mm.model.ItemType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * The TextureServiceTest class performs unit tests for the TextureService class.
 * It includes tests to ensure correct loading, handling, and retrieval of image files
 * based on both file names and predefined item types, while considering texture pack management.
 */
class TextureServiceTest {

    /**
     * Resets the texture pack configuration to ensure that the first texture pack is active.
     * This method is invoked before each test to guarantee a consistent starting state.
     * It checks the current texture pack number, and if it is not the first pack,
     * repeatedly switches to the next pack until the first one is selected.
     * <p>
     * This ensures that the state of the singleton PathService is reset to use
     * texture pack 1 before running each test.
     */
    @BeforeEach
    void resetPack() {
        // ensure we start with pack #1
        // PathService is a singleton, so reset by switching back if necessary
        while (PathService.getInstance().getCurrentPackNumber() != 1) {
            PathService.getInstance().switchToNextPack();
        }
    }

    /**
     * Tests the behavior of the {@code TextureService.getImageOrNull(String fileName)} method
     * when a non-existent file name is provided. Verifies that the method returns {@code null}
     * for a file name that does not correspond to any available image resource in the current
     * texture pack.
     * <p>
     * The test ensures that the method correctly handles cases where the file cannot be found,
     * avoiding unexpected exceptions or incorrect results.
     * <p>
     * The expected behavior is that {@code null} is returned, indicating no image could be
     * retrieved for the specified file name.
     */
    @Test
    void getImageOrNull_byFileName_notFound() {
        Image img = TextureService.getImageOrNull("doesNotExist.png");
        assertNull(img, "non-existent filename should return null");
    }

    /**
     * Tests the behavior of the {@code TextureService.getImageOrNull(ItemType itemType)} method
     * when an image file corresponding to the given {@link ItemType} does not exist in the
     * test resources.
     * <p>
     * The test ensures that the method correctly handles cases where the requested item's
     * image file cannot be found and returns {@code null} without throwing exceptions
     * or causing unexpected behavior.
     * <p>
     * The expected outcome is that {@code null} is returned since there is no image file
     * for the specified {@code ItemType.BOX}.
     */
    @Test
    void getImageOrNull_byItemType_notFound() {
        // assuming you have no BOX.png in test resources
        Image img = TextureService.getImageOrNull(ItemType.BOX);
        assertNull(img, "no BOX.png present should return null");
    }

    /**
     * Verifies that the {@code TextureService.getImageOrNull(String fileName)} method respects
     * the texture pack switching behavior implemented by {@code PathService}.
     * <p>
     * This test ensures that if the texture pack is switched to a different one (e.g., pack2),
     * assets that exist only in the previous pack (e.g., pack1) are no longer accessible.
     * <p>
     * The test first switches the active texture pack from pack1 to pack2 using the
     * {@code PathService.switchToNextPack()} method. It then verifies that the file
     * {@code "assets/TexturePack1/test.png"}, which exists only in pack1, is no longer
     * found in the current pack (pack2).
     * <p>
     * The expected behavior is that {@code TextureService.getImageOrNull("assets/TexturePack1/test.png")}
     * should return {@code null} after the switch, indicating that the asset is not accessible
     * in the current texture pack.
     */
    @Test
    void getImageOrNull_respectsTexturePackSwitching() {
        // switch to pack2 (so the same test.png isn't in pack2)
        PathService.getInstance().switchToNextPack();
        assertEquals(2, PathService.getInstance().getCurrentPackNumber());

        // now even test.png (only in pack1) should not be found
        Image img = TextureService.getImageOrNull("assets/TexturePack1/test.png");
        assertNull(img, "after switching to pack2, test.png should no longer be found");
    }

    /**
     * Stub PathService.getInstance().getAssetPath(...) für ItemType-Overload,
     * sodass kein ResourceStream gefunden wird und null zurückkommt.
     */
    @Test
    void getImageOrNull_itemType_notFound_returnsNull() {
        try (MockedStatic<PathService> psMock = mockStatic(PathService.class)) {
            PathService pathSvc = mock(PathService.class);
            psMock.when(PathService::getInstance).thenReturn(pathSvc);
            // Wir geben einen Pfad zurück, der sicher nicht existiert
            when(pathSvc.getAssetPath("PLANK.png")).thenReturn("/textures/missing/PLANK.png");

            Image img = TextureService.getImageOrNull(ItemType.PLANK);
            assertNull(img, "Bei fehlender Datei muss null zurückgegeben werden");
        }
    }

    /**
     * Stub PathService.getInstance().getAssetPath(...) für String-Overload,
     * sodass kein ResourceStream gefunden wird und null zurückkommt.
     */
    @Test
    void getImageOrNull_filename_notFound_returnsNull() {
        try (MockedStatic<PathService> psMock = mockStatic(PathService.class)) {
            PathService pathSvc = mock(PathService.class);
            psMock.when(PathService::getInstance).thenReturn(pathSvc);
            // Geben wir wieder einen ungültigen Pfad zurück
            when(pathSvc.getAssetPath("nonexistent.png")).thenReturn("/assets/does_not_exist/nonexistent.png");

            Image img = TextureService.getImageOrNull("nonexistent.png");
            assertNull(img, "Bei fehlender Datei muss null zurückgegeben werden");
        }
    }

    /**
     * Verifies the behavior of the {@code TextureService.getImageOrNull(String fileName)} method
     * when provided with a valid file name corresponding to an existing image resource in the
     * current texture pack.
     * <p>
     * This test ensures that the method correctly retrieves and returns an {@code Image} object
     * when the file is successfully located and loaded. The behavior is validated by mocking
     * the {@code PathService} class to return a specific asset path for the given file name.
     * <p>
     * The expected result of this test is that the returned {@code Image} object is not null,
     * indicating that the file was found and the image was successfully loaded.
     */
    @Test
    void getImageOrNull_itemType_found_returnsImage() {
        try (MockedStatic<PathService> ps = mockStatic(PathService.class)) {
            PathService svc = mock(PathService.class);
            ps.when(PathService::getInstance).thenReturn(svc);
            when(svc.getAssetPath("TEST.png")).thenReturn("/assets/TexturePack1/test.png");
            // davon ausgehen, dass /test.png in src/test/resources liegt
            Image img = TextureService.getImageOrNull("TEST.png");
            assertNotNull(img, "Bei vorhandener Datei muss ein Image geladen werden");
        }
    }
}
