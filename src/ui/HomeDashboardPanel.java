package ui;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Funcions.commands.protocolUndoManager;
import Organization.ExerciseCatalog;
import Organization.Protocols;
import Organization.TherapyProtocol;
import Session.DashboardStatistics;
import javafx.application.Application;
import javafx.beans.Observable;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.Priority;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.control.ScrollPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.ClosePath;
import javafx.scene.shape.CubicCurveTo;
import javafx.scene.shape.Line;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.stage.Stage;
import medsim.ClinicalProfileType;
import ui.session.SessionMonitorPane;
import ui.session.SafetyAlertPopup;
import Exercise.RehabilitationExercise;

public class HomeDashboardPanel extends Application {
    private static final String STYLESHEET = "/rehab.css";

    private final ExerciseCatalog catalog = new ExerciseCatalog();
    private final Protocols protocols = new Protocols();
    private final protocolUndoManager protocolUndoManager = new protocolUndoManager();
    private final DashboardStatistics dashboardStatistics = new DashboardStatistics();
    private final ExerciseCatalogController exerciseController = new ExerciseCatalogController(catalog, protocols);
    private VBox frequentlyPrescribedList;
    private Label frequentlyPrescribedEmpty;
    private VBox recentlyCompletedProtocolsList;
    private VBox recentlyCompletedProtocolsCard;
    private Label recentlyCompletedProtocolsEmpty;
    private SessionMonitorPane sessionMonitor;
    private final ProtocolEditorController protocolController =
            new ProtocolEditorController(protocols, catalog,
                    () -> sessionMonitor == null ? null : sessionMonitor.getCurrentProtocol());

    @Override
    public void init() {
        if (getParameters().getRaw().contains("--demo")) {
            populateDemoData();
        }
    }

    private void populateDemoData() {
        var safety = protocols.createProtocol("Safety Alert Demo", ClinicalProfileType.PULMONARY_COPD);
        // The simulator clamps heart rate to at least 40 BPM, so the first tick exceeds this demo limit.
        safety.addExercise(catalog.createExercise("Seated March (Safety Demo)", AnatomicalDistrict.LOWER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.DURATION, 20), 8, 39));

        var modalities = protocols.createProtocol("Modalities Demo", ClinicalProfileType.ATHLETIC);
        modalities.addExercise(catalog.createExercise("Seated March", AnatomicalDistrict.LOWER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 10), 1, 220));
        modalities.addExercise(catalog.createExercise("Sit-to-Stand", AnatomicalDistrict.LOWER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.DURATION, 20), 8, 150));
        modalities.addExercise(catalog.createExercise("Standing Balance", AnatomicalDistrict.LOWER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.DURATION, 20), 4, 150));

        catalog.createExercise("Seated Heel Raises", AnatomicalDistrict.LOWER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.DURATION, 10), 1, 220);
        catalog.createExercise("Shoulder Rolls", AnatomicalDistrict.UPPER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.DURATION, 10), 1, 220);
    }

    @Override
    public void start(Stage stage) {
        stage.setTitle("Rehab");
        Scene scene = new Scene(createWorkspace(), 960, 640);
        var stylesheet = getClass().getResource(STYLESHEET);
        if (stylesheet != null) {
            scene.getStylesheets().add(stylesheet.toExternalForm());
        }
        stage.setScene(scene);
        stage.setMinWidth(520);
        stage.setMinHeight(420);
        stage.show();
    }

    @Override
    public void stop() {
        if (sessionMonitor != null) {
            sessionMonitor.stopTimer();
        }
    }

    Parent createWorkspace() {
        sessionMonitor = new SessionMonitorPane(catalog);
        sessionMonitor.setOnProtocolCompleted(protocol -> {
            dashboardStatistics.recordCompletedProtocol(protocol);
            refreshRecentlyCompletedProtocols();
        });
        sessionMonitor.refreshProtocols(protocolController.getProtocols());
        ExerciseCatalogPanel catalogPanel = new ExerciseCatalogPanel(catalog, exerciseController);
        ProtocolsPanel protocolPanel = new ProtocolsPanel(protocolController, catalog, protocolUndoManager,
                () -> sessionMonitor.refreshProtocols(protocolController.getProtocols()));

        fitTableColumns(catalogPanel);
        fitTableColumns(protocolPanel);

        BorderPane workspace = new BorderPane();
        workspace.getStyleClass().add("workspace");

        // every page is shown in the centre of this same window, never in a new one
        Node home = createHomePage();
        ToggleGroup pages = new ToggleGroup();
        // clicking the page already shown must not leave the navigation with nothing selected
        pages.selectedToggleProperty().addListener((observable, previous, current) -> {
            if (current == null && previous != null) {
                previous.setSelected(true);
            }
        });

        ToggleButton homeButton = pageButton("Home", pages, workspace, home,
                catalogPanel::closeSessionAdditionMode);
        pages.selectedToggleProperty().addListener((observable, previous, current) -> {
            if (current == homeButton) {
                refreshFrequentlyPrescribedExercises();
            }
        });
        pageButton("Session", pages, workspace, sessionMonitor,
                catalogPanel::closeSessionAdditionMode);
        ToggleButton catalogButton = pageButton("Exercise Catalog", pages, workspace, catalogPanel,
                catalogPanel::closeSessionAdditionMode);
        pageButton("Therapy Protocols", pages, workspace, protocolPanel,
                catalogPanel::closeSessionAdditionMode);
        sessionMonitor.setOpenExerciseCatalogForAddition(() -> {
            catalogPanel.openSessionAdditionMode(sessionMonitor::addUpcomingExerciseFromCatalog);
            catalogButton.setSelected(true);
            workspace.setCenter(catalogPanel);
        });

        Label brand = new Label("Rehab", createStretchingIcon());
        brand.setGraphicTextGap(10);
        brand.getStyleClass().add("brand");
        FlowPane navigation = new FlowPane(8, 8, brand);
        navigation.getStyleClass().add("nav-bar");
        navigation.setAlignment(Pos.CENTER_LEFT);
        pages.getToggles().forEach(toggle -> navigation.getChildren().add((ToggleButton) toggle));

        workspace.setTop(navigation);
        homeButton.setSelected(true);
        workspace.setCenter(home);
        BorderPane.setMargin(home, new Insets(16));
        BorderPane.setMargin(sessionMonitor, new Insets(16));
        BorderPane.setMargin(catalogPanel, new Insets(16));
        BorderPane.setMargin(protocolPanel, new Insets(16));
        SafetyAlertPopup safetyAlertPopup = new SafetyAlertPopup(
                sessionMonitor::endSafetyPausedSession,
                sessionMonitor::confirmSafetyResume);
        safetyAlertPopup.render(sessionMonitor.safetyAlertPresentationProperty().get());
        sessionMonitor.safetyAlertPresentationProperty().addListener(
                (observable, previous, current) -> safetyAlertPopup.render(current));
        return new StackPane(workspace, safetyAlertPopup);
    }

    // an app-style icon: a person doing a side stretch (one arm raised over the head, the other hanging)
    // on a round badge. It is drawn with shapes because an emoji would be drawn by JavaFX as a small
    // grey symbol, without colours
    private static Node createStretchingIcon() {
        Color badgeColor = Color.web("#2DD4BF");
        Color figureColor = Color.web("#0B3B37");
        Circle badge = new Circle(20, 20, 19, badgeColor);

        // smooth tapered torso, curving from the shoulder into the waist
        Path body = new Path(
                new MoveTo(16.4, 13.7),
                new CubicCurveTo(18.0, 12.7, 20.0, 13.4, 21.5, 15.2),
                new CubicCurveTo(23.4, 17.5, 25.2, 20.0, 25.5, 22.0),
                new CubicCurveTo(25.8, 23.5, 24.3, 24.8, 22.8, 25.0),
                new CubicCurveTo(20.7, 25.3, 18.3, 23.2, 16.8, 20.5),
                new CubicCurveTo(15.6, 18.3, 15.3, 15.3, 16.4, 13.7),
                new ClosePath());
        body.setFill(figureColor);
        body.setStroke(figureColor);
        body.setStrokeWidth(0.8);
        body.setStrokeLineJoin(StrokeLineJoin.ROUND);

        Group person = new Group(
                new Circle(13.0, 15.6, 2.5, figureColor),         // head, bent to the side
                body,
                limb(18.4, 13.4, 12.9, 5.8, figureColor, 2.8),    // raised arm, over the head
                limb(16.2, 17.2, 15.8, 27.0, figureColor, 2.4),   // hanging arm, separated from the leg
                limb(21.0, 24.0, 18.2, 34.6, figureColor, 3.4),   // left leg, apart
                limb(23.6, 24.0, 27.4, 34.6, figureColor, 3.4));  // right leg, apart

        StackPane icon = new StackPane(new Group(badge, person));
        icon.setMinSize(40, 40);
        icon.setPrefSize(40, 40);
        icon.setMaxSize(40, 40);
        return icon;
    }

    // a straight stroke with rounded ends
    private static Line limb(double startX, double startY, double endX, double endY, Color color, double width) {
        Line line = new Line(startX, startY, endX, endY);
        line.setStroke(color);
        line.setStrokeWidth(width);
        line.setStrokeLineCap(StrokeLineCap.ROUND);
        return line;
    }

    // every column takes an equal share of the table width, so the columns always follow the window size
    private static void fitTableColumns(Node page) {
        for (Node node : page.lookupAll(".table-view")) {
            TableView<?> table = (TableView<?>) node;
            Observable[] widthDependencies = new Observable[table.getColumns().size() + 1];
            widthDependencies[0] = table.widthProperty();
            for (int index = 0; index < table.getColumns().size(); index++) {
                widthDependencies[index + 1] = table.getColumns().get(index).visibleProperty();
            }
            for (TableColumn<?, ?> column : table.getColumns()) {
                column.prefWidthProperty().bind(Bindings.createDoubleBinding(() -> {
                    long visibleColumns = table.getColumns().stream().filter(TableColumn::isVisible).count();
                    return visibleColumns == 0 ? 0 : (table.getWidth() - 4) / visibleColumns;
                }, widthDependencies));
            }
        }
    }

    private Node createHomePage() {
        Label title = new Label("Welcome to Rehab");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("Telerehabilitation & Biofeedback Session Manager");
        subtitle.getStyleClass().add("subtitle");
        Label statisticsTitle = new Label("Most frequently prescribed exercises");
        statisticsTitle.getStyleClass().add("dashboard-section-title");
        statisticsTitle.setWrapText(true);
        frequentlyPrescribedList = new VBox(8);
        frequentlyPrescribedEmpty = new Label("No prescription data yet");
        frequentlyPrescribedEmpty.getStyleClass().add("dashboard-empty-state");
        VBox statisticsCard = new VBox(12, statisticsTitle, frequentlyPrescribedList, frequentlyPrescribedEmpty);
        statisticsCard.getStyleClass().add("dashboard-statistics-card");
        statisticsCard.setMaxWidth(620);
        statisticsCard.setMinWidth(0);
        Label completedProtocolsTitle = new Label("Recently completed protocols");
        completedProtocolsTitle.getStyleClass().add("dashboard-section-title");
        completedProtocolsTitle.setWrapText(true);
        recentlyCompletedProtocolsList = new VBox(8);
        recentlyCompletedProtocolsEmpty = new Label("No completed protocols yet");
        recentlyCompletedProtocolsEmpty.getStyleClass().add("dashboard-empty-state");
        recentlyCompletedProtocolsCard = new VBox(12, completedProtocolsTitle,
                recentlyCompletedProtocolsList, recentlyCompletedProtocolsEmpty);
        recentlyCompletedProtocolsCard.getStyleClass().add("dashboard-statistics-card");
        recentlyCompletedProtocolsCard.setMaxWidth(620);
        recentlyCompletedProtocolsCard.setMinWidth(0);
        VBox home = new VBox(12, title, subtitle, statisticsCard, recentlyCompletedProtocolsCard);
        home.setAlignment(Pos.TOP_CENTER);
        home.setPadding(new Insets(36, 24, 24, 24));
        home.setMinWidth(0);
        home.getStyleClass().add("home-page");
        refreshFrequentlyPrescribedExercises();
        refreshRecentlyCompletedProtocols();
        ScrollPane scrollableHome = new ScrollPane(home);
        scrollableHome.setFitToWidth(true);
        scrollableHome.setFitToHeight(false);
        scrollableHome.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollableHome.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollableHome.setPannable(true);
        scrollableHome.getStyleClass().add("home-scroll");
        return scrollableHome;
    }

    /** Shows protocol runs recorded as completed in the dashboard statistics model. */
    private void refreshRecentlyCompletedProtocols() {
        if (recentlyCompletedProtocolsList == null || recentlyCompletedProtocolsCard == null
                || recentlyCompletedProtocolsEmpty == null) {
            return;
        }
        recentlyCompletedProtocolsList.getChildren().clear();
        for (TherapyProtocol protocol : dashboardStatistics.getRecentlyCompletedProtocols()) {
            Label name = new Label(protocol.name());
            name.getStyleClass().add("dashboard-exercise-name");
            Label profile = new Label(protocol.getTargetProfile().toString());
            profile.getStyleClass().add("dashboard-exercise-count");
            HBox row = new HBox(12, name, profile);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("dashboard-exercise-row");
            HBox.setHgrow(name, Priority.ALWAYS);
            recentlyCompletedProtocolsList.getChildren().add(row);
        }
        boolean hasCompletedProtocols = !recentlyCompletedProtocolsList.getChildren().isEmpty();
        recentlyCompletedProtocolsList.setVisible(hasCompletedProtocols);
        recentlyCompletedProtocolsList.setManaged(hasCompletedProtocols);
        recentlyCompletedProtocolsEmpty.setVisible(!hasCompletedProtocols);
        recentlyCompletedProtocolsEmpty.setManaged(!hasCompletedProtocols);
    }

    /** Refreshes the home dashboard ranking from the current prescription counts. */
    private void refreshFrequentlyPrescribedExercises() {
        if (frequentlyPrescribedList == null || frequentlyPrescribedEmpty == null) {
            return;
        }
        frequentlyPrescribedList.getChildren().clear();
        var ranked = dashboardStatistics.rankFrequentlyPrescribedExercises(catalog.getExercises()).stream()
                .filter(exercise -> exercise.getPrescriptionCount() > 0)
                .toList();
        int displayed = Math.min(5, ranked.size());
        if (displayed > 0 && ranked.size() > displayed) {
            int cutoffCount = ranked.get(displayed - 1).getPrescriptionCount();
            while (displayed < ranked.size()
                    && ranked.get(displayed).getPrescriptionCount() == cutoffCount) {
                displayed++;
            }
        }
        int previousCount = -1;
        int currentRank = 0;
        for (int index = 0; index < displayed; index++) {
            RehabilitationExercise exercise = ranked.get(index);
            int countValue = exercise.getPrescriptionCount();
            if (countValue != previousCount) {
                currentRank = index + 1;
                previousCount = countValue;
            }
            Label rank = new Label(currentRank + ".");
            rank.getStyleClass().add("dashboard-exercise-rank");
            Label name = new Label(exercise.name());
            name.getStyleClass().add("dashboard-exercise-name");
            VBox exerciseDetails = new VBox(2, name);
            Label tags = new Label("Clinical tags / contraindications:");
            tags.getStyleClass().add("dashboard-exercise-tags");
            exerciseDetails.getChildren().addAll(tags, new ClinicalTagsView(exercise));
            Label count = new Label(exercise.getPrescriptionCount() + " prescriptions");
            count.getStyleClass().add("dashboard-exercise-count");
            HBox row = new HBox(12, rank, exerciseDetails, count);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("dashboard-exercise-row");
            HBox.setHgrow(exerciseDetails, Priority.ALWAYS);
            frequentlyPrescribedList.getChildren().add(row);
        }
        boolean hasExercises = displayed > 0;
        frequentlyPrescribedList.setVisible(hasExercises);
        frequentlyPrescribedList.setManaged(hasExercises);
        frequentlyPrescribedEmpty.setVisible(!hasExercises);
        frequentlyPrescribedEmpty.setManaged(!hasExercises);
    }

    private ToggleButton pageButton(String title, ToggleGroup group, BorderPane workspace, Node page,
                                   Runnable beforeNavigate) {
        ToggleButton button = new ToggleButton(title);
        button.getStyleClass().add("nav-button");
        button.setToggleGroup(group);
        button.setOnAction(event -> {
            beforeNavigate.run();
            workspace.setCenter(page);
        });
        return button;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
