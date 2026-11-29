package ui;

import Organization.ExerciseCatalog;
import Organization.Protocols;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

public class HomeDashboardPanel extends Application {
    private final ExerciseCatalog catalog = new ExerciseCatalog();
    private final Protocols protocols = new Protocols();
    private final ExerciseCatalogController exerciseController = new ExerciseCatalogController(catalog, protocols);
    private final ProtocolEditorController protocolController = new ProtocolEditorController(protocols, catalog);
    private final SessionMonitorController sessionController = new SessionMonitorController();
    private SessionMonitorPanel sessionMonitor;

    @Override
    public void start(Stage stage) {
        stage.setTitle("Rehab");
        stage.setScene(new Scene(createWorkspace(stage), 850, 470));
        stage.show();
    }

    @Override
    public void stop() {
        if (sessionMonitor != null) {
            sessionMonitor.stopTelemetry();
        }
    }

    private Parent createWorkspace(Stage owner) {
        sessionMonitor = new SessionMonitorPanel(catalog, exerciseController, sessionController);
        sessionMonitor.refreshProtocols(protocolController.getProtocols());
        ExerciseCatalogPanel catalogPanel = new ExerciseCatalogPanel(catalog, exerciseController);
        ProtocolsPanel protocolPanel = new ProtocolsPanel(protocolController, catalog,
                sessionController::isProtocolInUse, () -> sessionMonitor.refreshProtocols(protocolController.getProtocols()));

        Label welcomeMessage = new Label("Welcome to Rehab");
        welcomeMessage.setStyle("-fx-font-size: 20px;");
        welcomeMessage.setWrapText(true);
        StackPane home = new StackPane(welcomeMessage);
        home.setPadding(new Insets(16));

        BorderPane workspace = new BorderPane();
        Button homeButton = new Button("Home");
        homeButton.setOnAction(event -> workspace.setCenter(home));
        Button sessionButton = new Button("Session");
        sessionButton.setOnAction(event -> workspace.setCenter(sessionMonitor));
        HBox navigation = new HBox(8,
                homeButton,
                windowButton(owner, "Exercise Catalog", catalogPanel, 720, 430),
                windowButton(owner, "Therapy Protocols", protocolPanel, 760, 470),
                sessionButton);
        BorderPane.setMargin(home, new Insets(12, 0, 0, 0));
        BorderPane.setMargin(sessionMonitor, new Insets(12, 0, 0, 0));
        workspace.setPadding(new Insets(12));
        workspace.setTop(navigation);
        workspace.setCenter(home);
        return workspace;
    }

    private Button windowButton(Stage owner, String title, Parent content, int width, int height) {
        Stage window = new Stage();
        window.initOwner(owner);
        window.setTitle(title);
        window.setScene(new Scene(content, width, height));
        Button button = new Button(title);
        button.setOnAction(event -> {
            window.show();
            window.toFront();
            window.requestFocus();
        });
        return button;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
