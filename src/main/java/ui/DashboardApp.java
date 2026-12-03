package ui;

import config.SimulationConfig;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import metrics.SimulationMetrics;
import simulation.SimulationEngine;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.control.Slider;
import javafx.util.Duration;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import models.GameServer;

import java.util.List;

//dont run dashboard here. run via dashboard launcher
public class DashboardApp extends Application {

    private Label avgWaitLabel;
    private Label abandonRateLabel;
    private Label utilizationLabel;
    private Label matchesLabel;
    private Spinner<Double> arrivalRateSpinner;
    private Spinner<Double> surgeSpinner;
    private Spinner<Double> patienceSpinner;
    private Spinner<Double> matchDurationSpinner;
    private Spinner<Integer> matchSizeSpinner;
    private Spinner<Integer> serverCountSpinner;
    private Spinner<Integer> serverCapacitySpinner;
    private Spinner<Double> durationSpinner;
    private Spinner<Integer> seedSpinner;
    private LineChart<Number, Number> queueChart;
    private LineChart<Number, Number> utilizationChart;
    private BarChart<String, Number> waitHistogramChart;
    private SimulationEngine activeEngine;
    private Timeline simTimeline;
    private XYChart.Series<Number, Number> queueSeries;
    private XYChart.Series<Number, Number> utilizationSeries;
    private Canvas liveCanvas;

    private Button playPauseButton;
    private Button resetButton;
    private Slider speedSlider;
    private Label speedLabel;
    private Label clockLabel;


    @Override
    public void start(Stage stage) {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(12));
        root.getStyleClass().add("dashboard-root");

        root.setTop(buildKpiBar());
        root.setLeft(buildControlPanel());
        root.setCenter(buildChartArea());
        root.setBottom(buildPlaybackBar());

        Scene scene = new Scene(root, 1100, 700);
        scene.getStylesheets().add(getClass().getResource("dashboard.css").toExternalForm());
        stage.setTitle("MMO Matchmaking Load Balancer");
        stage.setScene(scene);
        stage.show();
        drawLiveView();
    }

    private HBox buildKpiBar() {
        avgWaitLabel = new Label("--");
        abandonRateLabel = new Label("--");
        utilizationLabel = new Label("--");
        matchesLabel = new Label("--");

        HBox bar = new HBox(12,
                createKpiCard("♡  Avg Wait Time", avgWaitLabel),
                createKpiCard("☁  Abandonment Rate", abandonRateLabel),
                createKpiCard("✦  Mean Utilization", utilizationLabel),
                createKpiCard("🎮  Matches Created", matchesLabel)
        );
        bar.setPadding(new Insets(0, 0, 12, 0));
        return bar;
    }

    private VBox createKpiCard(String title, Label valueLabel) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("kpi-title");
        valueLabel.getStyleClass().add("kpi-value");

        VBox card = new VBox(4, titleLabel, valueLabel);
        card.setPadding(new Insets(12));
        card.getStyleClass().add("kpi-card");
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private ScrollPane buildControlPanel() {
        Label header = new Label("⚙  Simulation setup");
        header.getStyleClass().add("section-title");

        arrivalRateSpinner = createDoubleSpinner(0.1, 50.0, 0.5, 0.1);
        surgeSpinner = createDoubleSpinner(0.1, 20.0, 1.0, 0.5);
        patienceSpinner = createDoubleSpinner(1.0, 300.0, 30.0, 5.0);
        matchDurationSpinner = createDoubleSpinner(5.0, 600.0, 60.0, 5.0);
        matchSizeSpinner = createIntSpinner(1, 20, 4, 1);
        serverCountSpinner = createIntSpinner(1, 100, 3, 1);
        serverCapacitySpinner = createIntSpinner(1, 50, 2, 1);
        durationSpinner = createDoubleSpinner(100.0, 50000.0, 1000.0, 100.0);
        seedSpinner = createIntSpinner(1, 999999, 12345, 1);

        Button baselineBtn = createPresetButton("☁ Baseline", () -> applyPreset(0.5, 1.0, 30.0, 60.0, 4, 3, 2));
        Button surgeBtn = createPresetButton("⚡ Surge", () -> applyPreset(0.5, 4.0, 30.0, 60.0, 4, 3, 2));
        Button scaledBtn = createPresetButton("✦ Scaled", () -> applyPreset(0.5, 4.0, 30.0, 60.0, 4, 10, 2));
        HBox presets = new HBox(6, baselineBtn, surgeBtn, scaledBtn);

        VBox panel = new VBox(12,
                header,
                presets,
                labeledControl("Arrival Rate (players/s)", arrivalRateSpinner),
                labeledControl("Surge Multiplier", surgeSpinner),
                labeledControl("Mean Patience (s)", patienceSpinner),
                labeledControl("Mean Match Duration (s)", matchDurationSpinner),
                labeledControl("Match Size", matchSizeSpinner),
                labeledControl("Server Count", serverCountSpinner),
                labeledControl("Server Capacity", serverCapacitySpinner),
                labeledControl("Simulation Duration (s)", durationSpinner),
                labeledControl("Random Seed", seedSpinner)
        );
        panel.setPadding(new Insets(16));
        panel.getStyleClass().add("parameter-panel");

        ScrollPane scroll = new ScrollPane(panel);
        scroll.setFitToWidth(true);
        scroll.setPrefWidth(285);
        scroll.getStyleClass().add("parameter-scroll");
        BorderPane.setMargin(scroll, new Insets(0, 12, 0, 0));
        return scroll;
    }

    private HBox buildPlaybackBar() {
        clockLabel = new Label("◷  Sim Time: 0.0 / 1000.0 s");
        clockLabel.getStyleClass().add("simulation-clock");

        speedSlider = new Slider(1, 100, 20);
        speedSlider.setPrefWidth(150);
        speedLabel = new Label("Speed 20×");
        speedLabel.getStyleClass().add("playback-speed");
        speedSlider.valueProperty().addListener((obs, oldVal, newVal) ->
                speedLabel.setText(String.format("Speed %d×", newVal.intValue()))
        );

        playPauseButton = new Button("▶  Play");
        playPauseButton.getStyleClass().add("play-button");
        playPauseButton.setOnAction(e -> togglePlayPause());

        resetButton = new Button("↻  Reset");
        resetButton.getStyleClass().add("reset-button");
        resetButton.setOnAction(e -> resetSimulation());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox speedControls = new HBox(10, speedLabel, speedSlider);
        speedControls.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        HBox controls = new HBox(10, clockLabel, spacer, speedControls, playPauseButton, resetButton);
        controls.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        controls.setPadding(new Insets(12, 16, 12, 16));
        controls.getStyleClass().add("playback-bar");
        BorderPane.setMargin(controls, new Insets(12, 0, 0, 0));
        return controls;
    }

    private void togglePlayPause() {
        if (simTimeline != null && simTimeline.getStatus() == Timeline.Status.RUNNING) {
            simTimeline.pause();
            playPauseButton.setText("▶  Resume");
            return;
        }

        if (activeEngine == null) {
            startNewLiveRun();
        }

        simTimeline.play();
        playPauseButton.setText("Ⅱ  Pause");
    }

    private void startNewLiveRun() {
        SimulationConfig config = new SimulationConfig(
                arrivalRateSpinner.getValue(),
                surgeSpinner.getValue(),
                patienceSpinner.getValue(),
                matchDurationSpinner.getValue(),
                matchSizeSpinner.getValue(),
                serverCountSpinner.getValue(),
                serverCapacitySpinner.getValue(),
                durationSpinner.getValue(),
                seedSpinner.getValue()
        );

        activeEngine = new SimulationEngine(config);
        activeEngine.initialize();

        queueSeries = new XYChart.Series<>();
        utilizationSeries = new XYChart.Series<>();
        queueChart.getData().setAll(queueSeries);
        utilizationChart.getData().setAll(utilizationSeries);

        simTimeline = new Timeline(new KeyFrame(Duration.millis(100), e -> tickLiveSimulation(config)));
        simTimeline.setCycleCount(Timeline.INDEFINITE);
    }

    private void tickLiveSimulation(SimulationConfig config) {
        double simStep = 0.1 * speedSlider.getValue();
        boolean hasMore = activeEngine.stepTo(activeEngine.getCurrentTime() + simStep);

        double t = activeEngine.getCurrentTime();
        SimulationMetrics metrics = activeEngine.getMetrics();

        // Update live charts
        queueSeries.getData().add(new XYChart.Data<>(t, activeEngine.getCurrentQueueLength()));
        utilizationSeries.getData().add(new XYChart.Data<>(t, activeEngine.getCurrentUtilization() * 100.0));
        populateWaitHistogram(metrics.getWaitTimes());

        // Update clock & KPI cards
        clockLabel.setText(String.format("◷  Sim Time: %.1f / %.0f s", t, config.getSimulationDuration()));
        avgWaitLabel.setText(String.format("%.2f s", metrics.calculateAverageWaitTime()));
        abandonRateLabel.setText(String.format("%.2f%%", metrics.calculateAbandonmentRate() * 100));
        utilizationLabel.setText(String.format("%.2f%%", metrics.calculateServerUtilization() * 100));
        matchesLabel.setText(String.valueOf(metrics.getTotalMatches()));

        drawLiveView();

        if (!hasMore) {
            simTimeline.stop();
            playPauseButton.setText("▶  Play");
            activeEngine = null;
        }
    }

    private void resetSimulation() {
        if (simTimeline != null) {
            simTimeline.stop();
        }
        activeEngine = null;
        playPauseButton.setText("▶  Play");
        clockLabel.setText(String.format("◷  Sim Time: 0.0 / %.0f s", durationSpinner.getValue()));
        avgWaitLabel.setText("--");
        abandonRateLabel.setText("--");
        utilizationLabel.setText("--");
        matchesLabel.setText("--");
        queueChart.getData().clear();
        utilizationChart.getData().clear();
        waitHistogramChart.getData().clear();
        drawLiveView();
    }

    private void applyPreset(double arrival, double surge, double patience, double matchDur, int matchSize, int servers, int capacity) {
        arrivalRateSpinner.getValueFactory().setValue(arrival);
        surgeSpinner.getValueFactory().setValue(surge);
        patienceSpinner.getValueFactory().setValue(patience);
        matchDurationSpinner.getValueFactory().setValue(matchDur);
        matchSizeSpinner.getValueFactory().setValue(matchSize);
        serverCountSpinner.getValueFactory().setValue(servers);
        serverCapacitySpinner.getValueFactory().setValue(capacity);
    }

    private Spinner<Double> createDoubleSpinner(double min, double max, double init, double step) {
        Spinner<Double> spinner = new Spinner<>(min, max, init, step);
        spinner.setEditable(true);
        spinner.setMaxWidth(Double.MAX_VALUE);
        return spinner;
    }

    private Spinner<Integer> createIntSpinner(int min, int max, int init, int step) {
        Spinner<Integer> spinner = new Spinner<>(min, max, init, step);
        spinner.setEditable(true);
        spinner.setMaxWidth(Double.MAX_VALUE);
        return spinner;
    }

    private VBox labeledControl(String text, Spinner<?> spinner) {
        Label label = new Label(text);
        label.getStyleClass().add("control-label");
        return new VBox(3, label, spinner);
    }

    private Button createPresetButton(String text, Runnable action) {
        Button btn = new Button(text);
        btn.getStyleClass().add("preset-button");
        btn.setOnAction(e -> action.run());
        HBox.setHgrow(btn, Priority.ALWAYS);
        btn.setMaxWidth(Double.MAX_VALUE);
        return btn;
    }

    private TabPane buildChartArea() {
        queueChart = createLineChart("Queue Length Over Time", "Simulation Time (s)", "Players in Queue");
        utilizationChart = createLineChart("Server Utilization Over Time", "Simulation Time (s)", "Utilization (%)");

        CategoryAxis histX = new CategoryAxis();
        histX.setLabel("Wait Time Bucket");
        NumberAxis histY = new NumberAxis();
        histY.setLabel("Matched Players");
        waitHistogramChart = new BarChart<>(histX, histY);
        waitHistogramChart.setTitle("♡  Matched-Player Wait-Time Distribution");
        waitHistogramChart.setLegendVisible(false);
        waitHistogramChart.setAnimated(false);

        liveCanvas = new Canvas(780, 520);
        StackPane canvasPane = new StackPane(liveCanvas);
        canvasPane.getStyleClass().add("live-view");
        liveCanvas.widthProperty().bind(canvasPane.widthProperty());
        liveCanvas.heightProperty().bind(canvasPane.heightProperty());
        liveCanvas.widthProperty().addListener((obs, oldValue, newValue) -> drawLiveView());
        liveCanvas.heightProperty().addListener((obs, oldValue, newValue) -> drawLiveView());

        Tab liveTab = new Tab("✦ Live View", canvasPane);
        Tab queueTab = new Tab("☁ Queue Length", queueChart);
        Tab utilTab = new Tab("♡ Utilization", utilizationChart);
        Tab waitTab = new Tab("◷ Wait Times", waitHistogramChart);

        TabPane tabs = new TabPane(liveTab, queueTab, utilTab, waitTab);
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.setStyle("-fx-background-color: #2b2b36; -fx-background-radius: 8;");
        return tabs;
    }

    private LineChart<Number, Number> createLineChart(String title, String xLabel, String yLabel) {
        NumberAxis xAxis = new NumberAxis();
        xAxis.setLabel(xLabel);
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel(yLabel);

        LineChart<Number, Number> chart = new LineChart<>(xAxis, yAxis);
        chart.setTitle(title);
        chart.setCreateSymbols(false);
        chart.setAnimated(false);
        chart.setLegendVisible(false);
        return chart;
    }


    private void populateWaitHistogram(List<Double> waitTimes) {
        String[] labels = {"0–5s", "5–10s", "10–15s", "15–20s", "20–30s", "30s+"};
        int[] counts = new int[labels.length];

        for (double w : waitTimes) {
            if (w < 5) counts[0]++;
            else if (w < 10) counts[1]++;
            else if (w < 15) counts[2]++;
            else if (w < 20) counts[3]++;
            else if (w < 30) counts[4]++;
            else counts[5]++;
        }

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (int i = 0; i < labels.length; i++) {
            series.getData().add(new XYChart.Data<>(labels[i], counts[i]));
        }
        waitHistogramChart.getData().setAll(series);
    }

    private void drawLiveView() {
        GraphicsContext gc = liveCanvas.getGraphicsContext2D();
        double w = liveCanvas.getWidth();
        double h = liveCanvas.getHeight();

        gc.setFill(Color.web("#201f2b"));
        gc.fillRect(0, 0, w, h);

        if (activeEngine == null) {
            gc.setFill(Color.web("#f4eaff"));
            gc.setFont(Font.font(20));
            gc.fillText("✦  Ready when you are!", Math.max(24, w / 2 - 115), h / 2 - 8);
            gc.setFill(Color.web("#b7aec8"));
            gc.setFont(Font.font(13));
            gc.fillText("Press Play below to watch your matchmaking system come to life.",
                    Math.max(24, w / 2 - 205), h / 2 + 20);
            return;
        }

        int queueLen = activeEngine.getCurrentQueueLength();
        List<GameServer> servers = activeEngine.getServers();
        double pad = 22;
        double top = 58;
        double contentHeight = Math.max(100, h - top - 22);
        double queueX = pad;
        double queueWidth = Math.max(150, w * 0.24);
        double queueHeight = contentHeight;
        double queueRight = queueX + queueWidth;
        double balancerX = queueRight + Math.max(44, w * 0.07);
        double centerY = top + contentHeight / 2;
        double nodeRadius = 27;
        double serverStart = balancerX + nodeRadius + 26;
        double serverAreaWidth = Math.max(120, w - serverStart - pad);

        gc.setFill(Color.web("#aaa0bd"));
        gc.setFont(Font.font(12));
        gc.fillText("🧺  MATCHMAKING QUEUE", queueX, top - 16);
        gc.fillText("🖥  SERVER POOL  ·  " + servers.size(), serverStart, top - 16);

        gc.setFill(Color.web("#2b2938"));
        gc.fillRoundRect(queueX, top, queueWidth, queueHeight, 18, 18);
        gc.setStroke(Color.web("#544b68"));
        gc.setLineWidth(1.2);
        gc.strokeRoundRect(queueX, top, queueWidth, queueHeight, 18, 18);
        gc.setFill(Color.web("#c9b8ff"));
        gc.setFont(Font.font(13));
        gc.fillText("Waiting players", queueX + 16, top + 28);
        gc.setFill(queueLen > 40 ? Color.web("#ff91aa") : Color.web("#f4eaff"));
        gc.setFont(Font.font(30));
        gc.fillText(String.valueOf(queueLen), queueX + 16, top + 66);
        gc.setFill(Color.web("#9187a3"));
        gc.setFont(Font.font(11));
        gc.fillText("in matchmaking", queueX + 18, top + 86);

        int dotColumns = Math.max(5, (int) ((queueWidth - 30) / 15));
        double dotSize = 7;
        double dotGap = 7;
        double dotsTop = top + 106;
        for (int i = 0; i < Math.min(queueLen, 160); i++) {
            double dx = queueX + 16 + (i % dotColumns) * (dotSize + dotGap);
            double dy = dotsTop + (i / dotColumns) * (dotSize + dotGap);
            if (dy + dotSize > top + queueHeight - 14) {
                break;
            }
            gc.setFill(queueLen > 40 ? Color.web("#ff91aa") : Color.web("#aa9bff"));
            gc.fillOval(dx, dy, dotSize, dotSize);
        }

        gc.setStroke(Color.web("#8274a8"));
        gc.setLineWidth(2);
        gc.strokeLine(queueRight, centerY, balancerX - nodeRadius, centerY);
        gc.strokeLine(balancerX + nodeRadius, centerY, serverStart - 12, centerY);
        gc.setFill(Color.web("#51466f"));
        gc.fillOval(balancerX - nodeRadius, centerY - nodeRadius, nodeRadius * 2, nodeRadius * 2);
        gc.setStroke(Color.web("#c9b8ff"));
        gc.strokeOval(balancerX - nodeRadius, centerY - nodeRadius, nodeRadius * 2, nodeRadius * 2);
        gc.setFill(Color.web("#fff7ff"));
        gc.setFont(Font.font(12));
        gc.fillText("♡ LB", balancerX - 15, centerY + 4);

        int serverCount = servers.size();
        int columns = Math.min(3, Math.max(1, serverCount));
        int rows = (int) Math.ceil(serverCount / (double) columns);
        double gap = 12;
        double cardWidth = (serverAreaWidth - gap * (columns - 1)) / columns;
        double cardHeight = Math.max(60, Math.min(104,
                (contentHeight - gap * (rows - 1)) / Math.max(1, rows)));

        for (int i = 0; i < serverCount; i++) {
            GameServer server = servers.get(i);
            int column = i % columns;
            int row = i / columns;
            double x = serverStart + column * (cardWidth + gap);
            double y = top + row * (cardHeight + gap);
            int load = server.getCurrentLoad();
            int capacity = server.getMaxCapacity();
            boolean full = load >= capacity;
            Color accent = full ? Color.web("#ff91aa") : Color.web("#9be7c4");

            gc.setFill(Color.web("#2b2938"));
            gc.fillRoundRect(x, y, cardWidth, cardHeight, 16, 16);
            gc.setStroke(full ? Color.web("#8b5267") : Color.web("#514a63"));
            gc.setLineWidth(1.2);
            gc.strokeRoundRect(x, y, cardWidth, cardHeight, 16, 16);
            gc.setFill(accent);
            gc.fillRoundRect(x + 12, y + 13, 8, 8, 8, 8);
            gc.setFill(Color.web("#f4eaff"));
            gc.setFont(Font.font(13));
            gc.fillText("Server " + server.getServerId(), x + 28, y + 21);
            gc.setFill(Color.web("#bbb2ca"));
            gc.setFont(Font.font(11));
            gc.fillText(full ? "At capacity" : "Ready for matches", x + 14, y + 43);
            gc.setFill(Color.web("#454052"));
            gc.fillRoundRect(x + 14, y + cardHeight - 22, Math.max(12, cardWidth - 28), 8, 8, 8);
            gc.setFill(accent);
            double loadWidth = (cardWidth - 28) * load / (double) capacity;
            if (loadWidth > 0) {
                gc.fillRoundRect(x + 14, y + cardHeight - 22, loadWidth, 8, 8, 8);
            }
            gc.setFill(Color.web("#ded5ec"));
            gc.setFont(Font.font(10));
            gc.fillText(load + " / " + capacity + " matches", x + 14, y + cardHeight - 28);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}