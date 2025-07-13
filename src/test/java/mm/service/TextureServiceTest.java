package mm.service;

import javafx.scene.image.Image;
import mm.model.ItemType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TextureServiceTest {

    @BeforeEach
    void resetPack() {
        // ensure we start with pack #1
        // PathService is a singleton, so reset by switching back if necessary
        while (PathService.getInstance().getCurrentPackNumber() != 1) {
            PathService.getInstance().switchToNextPack();
        }
    }

    @Test
    void getImageOrNull_byFileName_notFound() {
        Image img = TextureService.getImageOrNull("doesNotExist.png");
        assertNull(img, "non-existent filename should return null");
    }

    @Test
    void getImageOrNull_byItemType_notFound() {
        // assuming you have no BOX.png in test resources
        Image img = TextureService.getImageOrNull(ItemType.BOX);
        assertNull(img, "no BOX.png present should return null");
    }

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
