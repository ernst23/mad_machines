package mm.controller;

import mm.TestBase;
import mm.service.NavigationService;
import mm.view.JavaFXMenuView;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertNotNull;

public class JavaFXMenuViewTest extends TestBase {

    /**
     * Tests the behavior of the `setNavigationService` method in the {@code JavaFXMenuView} class
     * when provided with a valid instance of {@code NavigationService}.
     * <p>
     * This test verifies that:
     * 1. The {@code JavaFXMenuView} instance is successfully created.
     * 2. The {@code setNavigationService} method is invoked without exceptions.
     */
    @Test
    public void testSetNavigationService_WithValidService_ShouldSetSuccessfully() {
        // Arrange
        JavaFXMenuView javaFXMenuView = new JavaFXMenuView();
        NavigationService mockNavigationService = Mockito.mock(NavigationService.class);

        // Act
        javaFXMenuView.setNavigationService(mockNavigationService);

        // Assert
        assertNotNull(javaFXMenuView, "JavaFXMenuView instance should not be null");
    }

    @Test
    public void testSetNavigationService_ShouldSetNavigationServiceField() {
        // Arrange
        JavaFXMenuView javaFXMenuView = new JavaFXMenuView();
        NavigationService mockNavigationService = Mockito.mock(NavigationService.class);

        // Act
        javaFXMenuView.setNavigationService(mockNavigationService);

        // Assert
        assertNotNull(javaFXMenuView.navigationService, "NavigationService should be set in JavaFXMenuView");
    }

    @Test
    public void testSetNavigationService_WithNullService_ShouldNotThrowException() {
        // Arrange
        JavaFXMenuView javaFXMenuView = new JavaFXMenuView();

        // Act & Assert
        Assertions.assertDoesNotThrow(() -> javaFXMenuView.setNavigationService(null),
                "Setting NavigationService to null should not throw an exception");
    }

}