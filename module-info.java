module mm {
    requires com.fasterxml.jackson.databind;
    requires javafx.controls;
    requires javafx.fxml;
    requires org.jbox2d;
    
    opens mm.model to com.fasterxml.jackson.databind;
    opens mm.controller to javafx.fxml;
}