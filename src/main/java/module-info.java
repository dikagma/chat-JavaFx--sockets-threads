module com.bassagou.chat {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.desktop;


    opens com.bassagou.chat to javafx.fxml;
    exports com.bassagou.chat;
}