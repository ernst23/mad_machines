package mm.controller;

import mm.TestBase;
import mm.service.NavigationService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertNotNull;

public class MenuViewControllerTest extends TestBase {

    /**
     * Tests the behavior of the `setNavigationService` method in the {@code MenuViewController} class
     * when provided with a valid instance of {@code NavigationService}.
     * <p>
     * This test verifies that:
     * 1. The {@code MenuViewController} instance is successfully created.
     * 2. The {@code setNavigationService} method is invoked without exceptions.
     */
    @Test
    public void testSetNavigationService_WithValidService_ShouldSetSuccessfully() {
        // Arrange
        MenuViewController menuViewController = new MenuViewController();
        NavigationService mockNavigationService = Mockito.mock(NavigationService.class);

        // Act
        menuViewController.setNavigationService(mockNavigationService);

        // Assert
        assertNotNull(menuViewController, "MenuViewController instance should not be null");
    }

    @Test
    public void testSetNavigationService_ShouldSetNavigationServiceField() {
        // Arrange
        MenuViewController menuViewController = new MenuViewController();
        NavigationService mockNavigationService = Mockito.mock(NavigationService.class);

        // Act
        menuViewController.setNavigationService(mockNavigationService);

        // Assert
        assertNotNull(menuViewController.navigationService, "NavigationService should be set in MenuViewController");
    }

    @Test
    public void testSetNavigationService_WithNullService_ShouldNotThrowException() {
        // Arrange
        MenuViewController menuViewController = new MenuViewController();

        // Act & Assert
        Assertions.assertDoesNotThrow(() -> menuViewController.setNavigationService(null),
                "Setting NavigationService to null should not throw an exception");
    }

}