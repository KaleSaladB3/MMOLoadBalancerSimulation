package com.mmoloadbalancer;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

public class SimulationDashboard extends Application {
    private static final int SERVER_CAPACITY = 1_000;

    private final Random random = new Random();
    private final List<ServerCard> servers = new ArrayList<>();
    private final Label totalPlayers = new Label();
    private final Label averageLoad = new Label();
    private final Label status = new Label("Running");

    @Override
    public void start(Stage stage) {
        VBox serverList = new VBox(12);
        serverList.setPadding(new Insets(16));

        servers.add(new ServerCard("North America", "NA-01", 620));
        servers.add(new ServerCard("Europe", "EU-01", 480));
        servers.add(new ServerCard("Asia Pacific", "AP-01", 710));
        serverList.getChildren().addAll(servers);

        Label title = new Label("MMO Load Balancer Simulation");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");
        Label subtitle = new Label("Regional game server activity (simulated)");
        VBox heading = new VBox(4, title, subtitle);
        heading.setPadding(new Insets(20, 20, 8, 20));

        HBox metrics = new HBox(24,
                metric("Players online", totalPlayers),
                metric("Average server load", averageLoad),
                metric("Simulation", status));
        metrics.setPadding(new Insets(12, 20, 16, 20));
        metrics.setAlignment(Pos.CENTER_LEFT);

        VBox content = new VBox(8, heading, metrics, serverList);
        BorderPane root = new BorderPane(content);
        root.setStyle("-fx-background-color: #f3f6fa; -fx-font-family: 'Arial';");

        updateSummary();
        Timeline simulation = new Timeline(new KeyFrame(Duration.seconds(1), event -> updateLoads()));
        simulation.setCycleCount(Timeline.INDEFINITE);
        simulation.play();
        stage.setOnCloseRequest(event -> simulation.stop());

        stage.setTitle("MMO Load Balancer Simulation");
        stage.setScene(new Scene(root, 760, 560));
        stage.show();
    }

    private VBox metric(String heading, Label value) {
        Label label = new Label(heading);
        label.setStyle("-fx-text-fill: #526174;");
        value.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
        return new VBox(4, label, value);
    }

    private void updateLoads() {
        for (ServerCard server : servers) {
            int change = random.nextInt(81) - 40;
            server.setPlayers(Math.max(0, Math.min(SERVER_CAPACITY, server.players + change)));
        }
        updateSummary();
    }

    private void updateSummary() {
        int players = servers.stream().mapToInt(server -> server.players).sum();
        double load = servers.stream().mapToDouble(server -> server.players / (double) SERVER_CAPACITY)
                .average().orElse(0);
        totalPlayers.setText(String.format("%,d", players));
        averageLoad.setText(String.format("%.0f%%", load * 100));
    }

    private static class ServerCard extends HBox {
        private final int playersCapacity = SERVER_CAPACITY;
        private final Label playerCount = new Label();
        private final Label utilization = new Label();
        private final ProgressBar loadBar = new ProgressBar();
        private int players;

        private ServerCard(String region, String serverId, int initialPlayers) {
            players = initialPlayers;
            Label name = new Label(serverId);
            name.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
            Label location = new Label(region);
            VBox identity = new VBox(4, name, location);
            identity.setMinWidth(150);

            loadBar.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(loadBar, Priority.ALWAYS);

            setAlignment(Pos.CENTER_LEFT);
            setSpacing(16);
            setPadding(new Insets(16));
            setStyle("-fx-background-color: white; -fx-background-radius: 8px;");
            getChildren().addAll(identity, playerCount, loadBar, utilization);
            setPlayers(players);
        }

        private void setPlayers(int value) {
            players = value;
            double load = players / (double) playersCapacity;
            playerCount.setText(String.format("%,d / %,d players", players, playersCapacity));
            loadBar.setProgress(load);
            utilization.setText(String.format("%.0f%%", load * 100));
            loadBar.setStyle(load >= 0.85 ? "-fx-accent: #d9534f;" : "-fx-accent: #2e9d72;");
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
