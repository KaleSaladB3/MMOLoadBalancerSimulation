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
        root.setStyle("-fx-background-color: #1e1e24;");

        root.setTop(buildKpiBar());
        root.setLeft(buildControlPanel());
        root.setCenter(buildChartArea());

        Scene scene = new Scene(root, 1100, 700);
        stage.setTitle("MMO Matchmaking Load Balancer — Server Command");
        stage.setScene(scene);
        stage.show();
    }

    private HBox buildKpiBar() {
        avgWaitLabel = new Label("--");
        abandonRateLabel = new Label("--");
        utilizationLabel = new Label("--");
        matchesLabel = new Label("--");

        HBox bar = new HBox(12,
                createKpiCard("Avg Wait Time", avgWaitLabel),
                createKpiCard("Abandonment Rate", abandonRateLabel),
                createKpiCard("Server Utilization", utilizationLabel),
                createKpiCard("Matches Created", matchesLabel)
        );
        bar.setPadding(new Insets(0, 0, 12, 0));
        return bar;
    }

    private VBox createKpiCard(String title, Label valueLabel) {
        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-text-fill: #a0a0b0; -fx-font-size: 12px;");
        valueLabel.setStyle("-fx-text-fill: #ffffff; -fx-font-size: 22px; -fx-font-weight: bold;");

        VBox card = new VBox(4, titleLabel, valueLabel);
        card.setPadding(new Insets(12));
        card.setStyle("-fx-background-color: #2b2b36; -fx-background-radius: 8;");
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private ScrollPane buildControlPanel() {
        Label header = new Label("Simulation Parameters");
        header.setStyle("-fx-text-fill: #ffffff; -fx-font-size: 15px; -fx-font-weight: bold;");

        arrivalRateSpinner = createDoubleSpinner(0.1, 50.0, 0.5, 0.1);
        surgeSpinner = createDoubleSpinner(0.1, 20.0, 1.0, 0.5);
        patienceSpinner = createDoubleSpinner(1.0, 300.0, 30.0, 5.0);
        matchDurationSpinner = createDoubleSpinner(5.0, 600.0, 60.0, 5.0);
        matchSizeSpinner = createIntSpinner(1, 20, 4, 1);
        serverCountSpinner = createIntSpinner(1, 100, 3, 1);
        serverCapacitySpinner = createIntSpinner(1, 50, 2, 1);
        durationSpinner = createDoubleSpinner(100.0, 50000.0, 1000.0, 100.0);
        seedSpinner = createIntSpinner(1, 999999, 12345, 1);

        Button baselineBtn = createPresetButton("Baseline", () -> applyPreset(0.5, 1.0, 30.0, 60.0, 4, 3, 2));
        Button surgeBtn = createPresetButton("Heavy Surge", () -> applyPreset(0.5, 4.0, 30.0, 60.0, 4, 3, 2));
        Button scaledBtn = createPresetButton("Surge + Scaled", () -> applyPreset(0.5, 4.0, 30.0, 60.0, 4, 10, 2));
        HBox presets = new HBox(6, baselineBtn, surgeBtn, scaledBtn);

        clockLabel = new Label("Sim Time: 0.0 / 1000.0 s");
        clockLabel.setStyle("-fx-text-fill: #4f8ef7; -fx-font-size: 13px; -fx-font-weight: bold;");

        speedSlider = new Slider(1, 100, 20);
        speedLabel = new Label("Speed: 20x");
        speedLabel.setStyle("-fx-text-fill: #c8c8d8; -fx-font-size: 11px;");
        speedSlider.valueProperty().addListener((obs, oldVal, newVal) ->
                speedLabel.setText(String.format("Speed: %dx", newVal.intValue()))
        );

        playPauseButton = new Button("Play");
        playPauseButton.setMaxWidth(Double.MAX_VALUE);
        playPauseButton.setStyle("-fx-background-color: #4f8ef7; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10;");
        playPauseButton.setOnAction(e -> togglePlayPause());
        HBox.setHgrow(playPauseButton, Priority.ALWAYS);

        resetButton = new Button("Reset");
        resetButton.setStyle("-fx-background-color: #3a3a4a; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10;");
        resetButton.setOnAction(e -> resetSimulation());

        HBox actionButtons = new HBox(8, playPauseButton, resetButton);

        VBox panel = new VBox(8,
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
                labeledControl("Random Seed", seedSpinner),
                clockLabel, speedLabel, speedSlider, actionButtons
        );
        panel.setPadding(new Insets(14));
        panel.setStyle("-fx-background-color: #2b2b36;");

        ScrollPane scroll = new ScrollPane(panel);
        scroll.setFitToWidth(true);
        scroll.setPrefWidth(275);
        scroll.setStyle("-fx-background: #2b2b36; -fx-background-color: #2b2b36; -fx-background-radius: 8;");
        BorderPane.setMargin(scroll, new Insets(0, 12, 0, 0));
        return scroll;


    }

    private void togglePlayPause() {
        if (simTimeline != null && simTimeline.getStatus() == Timeline.Status.RUNNING) {
            simTimeline.pause();
            playPauseButton.setText("Resume");
            return;
        }

        if (activeEngine == null) {
            startNewLiveRun();
        }

        simTimeline.play();
        playPauseButton.setText("Pause");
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
        clockLabel.setText(String.format("Sim Time: %.1f / %.0f s", t, config.getSimulationDuration()));
        avgWaitLabel.setText(String.format("%.2f s", metrics.calculateAverageWaitTime()));
        abandonRateLabel.setText(String.format("%.2f%%", metrics.calculateAbandonmentRate() * 100));
        utilizationLabel.setText(String.format("%.2f%%", metrics.calculateServerUtilization() * 100));
        matchesLabel.setText(String.valueOf(metrics.getTotalMatches()));

        drawLiveView();

        if (!hasMore) {
            simTimeline.stop();
            playPauseButton.setText("Play");
            activeEngine = null;
        }
    }

    private void resetSimulation() {
        if (simTimeline != null) {
            simTimeline.stop();
        }
        activeEngine = null;
        playPauseButton.setText("Play");
        clockLabel.setText(String.format("Sim Time: 0.0 / %.0f s", durationSpinner.getValue()));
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
        label.setStyle("-fx-text-fill: #c8c8d8; -fx-font-size: 11px;");
        return new VBox(3, label, spinner);
    }

    private Button createPresetButton(String text, Runnable action) {
        Button btn = new Button(text);
        btn.setStyle("-fx-background-color: #3a3a4a; -fx-text-fill: #e0e0f0; -fx-font-size: 10px;");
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
        waitHistogramChart.setTitle("Matched-Player Wait-Time Distribution");
        waitHistogramChart.setLegendVisible(false);
        waitHistogramChart.setAnimated(false);

        liveCanvas = new Canvas(780, 520);
        StackPane canvasPane = new StackPane(liveCanvas);
        canvasPane.setStyle("-fx-background-color: #181820;");
        liveCanvas.widthProperty().bind(canvasPane.widthProperty());
        liveCanvas.heightProperty().bind(canvasPane.heightProperty());

        Tab liveTab = new Tab("Live View", canvasPane);
        Tab queueTab = new Tab("Queue Length", queueChart);
        Tab utilTab = new Tab("Server Utilization", utilizationChart);
        Tab waitTab = new Tab("Wait-Time Histogram", waitHistogramChart);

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

        // Background
        gc.setFill(Color.web("#181820"));
        gc.fillRect(0, 0, w, h);

        if (activeEngine == null) {
            gc.setFill(Color.web("#7a7a8c"));
            gc.setFont(Font.font(16));
            gc.fillText("Press Play to start live server visualization", w / 2 - 150, h / 2);
            return;
        }

        int queueLen = activeEngine.getCurrentQueueLength();
        List<GameServer> servers = activeEngine.getServers();

        // --- 1. MATCHMAKING QUEUE (Left) ---
        double qX = 24, qY = 50, qW = 200, qH = h - 80;
        gc.setFill(Color.web("#23232e"));
        gc.fillRoundRect(qX, qY, qW, qH, 12, 12);
        gc.setStroke(Color.web("#3a3a4a"));
        gc.strokeRoundRect(qX, qY, qW, qH, 12, 12);

        gc.setFill(Color.WHITE);
        gc.setFont(Font.font(14));
        gc.fillText("Matchmaking Queue (" + queueLen + ")", qX + 12, qY - 12);

        // Draw waiting players as dots (capped so huge surges don't overflow the box)
        int maxDots = 180;
        int dotsToDraw = Math.min(queueLen, maxDots);
        int cols = 10;
        double dotSize = 11, gap = 6;
        for (int i = 0; i < dotsToDraw; i++) {
            int col = i % cols;
            int row = i / cols;
            double dx = qX + 14 + col * (dotSize + gap);
            double dy = qY + 16 + row * (dotSize + gap);
            if (dy + dotSize > qY + qH - 10) break;

            // Color shifts yellow/red when queue gets crowded
            gc.setFill(queueLen > 40 ? Color.web("#f76c6c") : Color.web("#4f8ef7"));
            gc.fillOval(dx, dy, dotSize, dotSize);
        }

        // --- 2. LOAD BALANCER NODE (Center) ---
        double lbX = qX + qW + 65;
        double lbY = h / 2;
        gc.setStroke(Color.web("#4f8ef7"));
        gc.setLineWidth(2);
        gc.strokeLine(qX + qW, lbY, lbX - 28, lbY);

        gc.setFill(Color.web("#2b2b36"));
        gc.fillOval(lbX - 28, lbY - 28, 56, 56);
        gc.setStroke(Color.web("#4f8ef7"));
        gc.strokeOval(lbX - 28, lbY - 28, 56, 56);
        gc.setFill(Color.WHITE);
        gc.setFont(Font.font(12));
        gc.fillText("LB", lbX - 8, lbY + 4);

        // --- 3. SERVER POOL (Right) ---
        double sStartX = lbX + 75;
        double sAreaW = w - sStartX - 24;
        int serverCount = servers.size();
        int gridCols = serverCount > 6 ? 2 : 1;
        int gridRows = (int) Math.ceil(serverCount / (double) gridCols);

        double cardW = (sAreaW - (gridCols - 1) * 14) / gridCols;
        double cardH = Math.min(72, (h - 90 - (gridRows - 1) * 10) / Math.max(1, gridRows));

        gc.setFill(Color.WHITE);
        gc.setFont(Font.font(14));
        gc.fillText("Server Pool (" + serverCount + " servers)", sStartX, qY - 12);

        for (int i = 0; i < serverCount; i++) {
            GameServer server = servers.get(i);
            int col = i % gridCols;
            int row = i / gridCols;
            double sx = sStartX + col * (cardW + 14);
            double sy = qY + row * (cardH + 10);

            int load = server.getCurrentLoad();
            int cap = server.getMaxCapacity();
            boolean isFull = load >= cap;

            // Routing line from Load Balancer to left-column servers
            if (col == 0) {
                gc.setStroke(isFull ? Color.web("#55333a") : Color.web("#3a3a4a"));
                gc.setLineWidth(1.5);
                gc.strokeLine(lbX + 28, lbY, sx, sy + cardH / 2);
            }

            // Server card
            gc.setFill(Color.web("#23232e"));
            gc.fillRoundRect(sx, sy, cardW, cardH, 10, 10);
            gc.setStroke(isFull ? Color.web("#f76c6c") : Color.web("#4cd964"));
            gc.setLineWidth(1.5);
            gc.strokeRoundRect(sx, sy, cardW, cardH, 10, 10);

            // Server label
            gc.setFill(Color.web("#d0d0e0"));
            gc.setFont(Font.font(12));
            gc.fillText("Server " + server.getServerId() + " (" + load + "/" + cap + ")", sx + 10, sy + 18);

            // Match slots inside the server
            double slotY = sy + 28;
            double slotH = Math.max(14, cardH - 38);
            double slotGap = 6;
            double slotW = (cardW - 20 - (cap - 1) * slotGap) / Math.max(1, cap);

            for (int s = 0; s < cap; s++) {
                double slotX = sx + 10 + s * (slotW + slotGap);
                if (s < load) {
                    gc.setFill(isFull ? Color.web("#f76c6c") : Color.web("#4cd964"));
                    gc.fillRoundRect(slotX, slotY, slotW, slotH, 5, 5);
                } else {
                    gc.setFill(Color.web("#181820"));
                    gc.fillRoundRect(slotX, slotY, slotW, slotH, 5, 5);
                    gc.setStroke(Color.web("#3a3a4a"));
                    gc.strokeRoundRect(slotX, slotY, slotW, slotH, 5, 5);
                }
            }
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}