package mm;

import mm.app.MadMachinesApp;
import mm.model.Example;

/**
 * Main class serving as the entry point of the application.
 * Executes the initialization and management of the application flow.
 */
public class Main {
    /**
     * Entry point of the application. Initializes necessary components and calls the main method of
     * MadMachinesApp to launch the application.
     *
     * @param args Command-line arguments passed to the application during execution.
     */
    public static void main(String[] args) {
        Example example = new Example(0);
        System.out.println("Starting...");
        MadMachinesApp.main(args);
        System.out.println("Exiting...");
    }
}
