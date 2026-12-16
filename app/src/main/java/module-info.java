module com.printlab.app {
    requires javafx.controls;
    requires javafx.fxml;

    opens com.printlab.app to javafx.fxml;
    exports com.printlab.app;
}
