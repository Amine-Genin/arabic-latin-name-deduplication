package com.doublons.ui;

import com.doublons.clustering.Cluster;
import com.doublons.clustering.DendrogramNode;
import com.doublons.clustering.DistanceMatrix;
import com.doublons.clustering.HierarchicalClustering;
import com.doublons.clustering.LinkageMethod;
import com.doublons.io.CSVReader;
import com.doublons.model.NameRecord;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.control.TextArea;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Interface JavaFX pour la détection de doublons de noms.
 */
public class App extends Application {

    private static final double DEFAULT_THRESHOLD = 0.8;
    /** Nombre max de groupes affichés dans le dendrogramme (évite le lag). */
    private static final int MAX_DENDROGRAM_GROUPS = 30;
    /** Fichier d'exemple du projet (latin_name, arabic_name). */
    private static final Path DEFAULT_CSV = Path.of("..", "arabic_names_clean.csv");

    private Label filePathLabel;
    private Label statusLabel;
    private ProgressIndicator progressIndicator;
    private Button runButton;
    private ComboBox<LinkageMethod> linkageComboBox;
    private Slider thresholdSlider;
    private Label thresholdValueLabel;
    private TextArea resultsArea;
    private TreeView<String> dendrogramTree;
    private ScrollPane dendrogramScrollPane;

    private File selectedFile;
    private List<NameRecord> loadedRecords;

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("Détection des doublons des noms");

        Button chooseFileButton = new Button("Choisir fichier CSV");
        chooseFileButton.setOnAction(e -> chooseCsvFile(primaryStage));

        filePathLabel = new Label("Aucun fichier sélectionné");
        filePathLabel.setWrapText(true);

        statusLabel = new Label("");
        progressIndicator = new ProgressIndicator();
        progressIndicator.setVisible(false);
        progressIndicator.setPrefSize(24, 24);

        linkageComboBox = new ComboBox<>();
        linkageComboBox.getItems().addAll(LinkageMethod.values());
        linkageComboBox.setValue(LinkageMethod.AVERAGE);

        thresholdSlider = new Slider(0.0, 1.0, DEFAULT_THRESHOLD);
        thresholdSlider.setMajorTickUnit(0.1);
        thresholdSlider.setMinorTickCount(4);
        thresholdSlider.setShowTickLabels(true);
        thresholdSlider.setShowTickMarks(true);
        thresholdSlider.setBlockIncrement(0.05);

        thresholdValueLabel = new Label(String.format("Seuil : %.2f", DEFAULT_THRESHOLD));
        thresholdSlider.valueProperty().addListener((obs, oldVal, newVal) ->
                thresholdValueLabel.setText(String.format("Seuil : %.2f", newVal.doubleValue())));

        runButton = new Button("Lancer détection");
        runButton.setOnAction(e -> runDetection());

        HBox controlsRow1 = new HBox(10, chooseFileButton, filePathLabel);
        HBox.setHgrow(filePathLabel, Priority.ALWAYS);
        filePathLabel.setMaxWidth(Double.MAX_VALUE);

        HBox controlsRow2 = new HBox(15,
                new Label("Linkage :"), linkageComboBox,
                thresholdValueLabel, thresholdSlider,
                runButton, progressIndicator, statusLabel);
        HBox.setHgrow(thresholdSlider, Priority.ALWAYS);
        thresholdSlider.setMaxWidth(Double.MAX_VALUE);

        VBox topPanel = new VBox(10, controlsRow1, controlsRow2);
        topPanel.setPadding(new Insets(10));

        resultsArea = new TextArea();
        resultsArea.setEditable(false);
        resultsArea.setWrapText(true);
        resultsArea.setPrefRowCount(12);
        resultsArea.setPromptText("Les groupes de doublons s'afficheront ici...");

        dendrogramTree = new TreeView<>();
        dendrogramTree.setShowRoot(false);
        dendrogramTree.setPrefHeight(280);
        dendrogramScrollPane = new ScrollPane(dendrogramTree);
        dendrogramScrollPane.setFitToWidth(true);
        dendrogramScrollPane.setPrefHeight(300);

        VBox centerPanel = new VBox(10,
                new Label("Résultats de la détection :"),
                resultsArea,
                new Label("Dendrogramme (groupes de doublons) :"),
                dendrogramScrollPane);
        centerPanel.setPadding(new Insets(0, 10, 10, 10));
        VBox.setVgrow(resultsArea, Priority.ALWAYS);

        BorderPane root = new BorderPane();
        root.setTop(topPanel);
        root.setCenter(centerPanel);

        Scene scene = new Scene(root, 950, 750);
        primaryStage.setScene(scene);
        primaryStage.show();

        loadDefaultCsvIfPresent();
    }

    private void loadDefaultCsvIfPresent() {
        if (!Files.isRegularFile(DEFAULT_CSV)) {
            return;
        }

        selectedFile = DEFAULT_CSV.toFile().getAbsoluteFile();
        filePathLabel.setText(selectedFile.getAbsolutePath());
        loadCsv(DEFAULT_CSV.toAbsolutePath().normalize());
    }

    private void chooseCsvFile(Stage stage) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Sélectionner un fichier CSV");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Fichiers CSV", "*.csv"));

        Path defaultDir = DEFAULT_CSV.getParent();
        if (defaultDir != null && Files.isDirectory(defaultDir)) {
            fileChooser.setInitialDirectory(defaultDir.toFile().getAbsoluteFile());
        }
        if (Files.isRegularFile(DEFAULT_CSV)) {
            fileChooser.setInitialFileName(DEFAULT_CSV.getFileName().toString());
        }

        File file = fileChooser.showOpenDialog(stage);
        if (file != null) {
            selectedFile = file;
            filePathLabel.setText(file.getAbsolutePath());
            loadCsv(file.toPath());
        }
    }

    private void loadCsv(Path path) {
        try {
            CSVReader reader = new CSVReader();
            loadedRecords = reader.read(path);
            String info = "Fichier chargé : " + loadedRecords.size() + " enregistrement(s).\n"
                    + "Cliquez sur « Lancer détection » pour analyser les doublons.";
            if (loadedRecords.size() > 500) {
                info += "\n\nNote : avec plus de 500 noms, le calcul peut prendre 1 à 2 minutes.";
            }
            resultsArea.setText(info);
            statusLabel.setText("");
            dendrogramTree.setRoot(null);
        } catch (Exception e) {
            showError("Erreur de lecture CSV", e.getMessage());
            loadedRecords = null;
        }
    }

    /**
     * Lance le clustering dans un thread séparé pour ne pas bloquer l'interface.
     */
    private void runDetection() {
        if (loadedRecords == null || loadedRecords.isEmpty()) {
            showError("Fichier manquant", "Veuillez d'abord choisir un fichier CSV valide.");
            return;
        }

        LinkageMethod method = linkageComboBox.getValue();
        double threshold = thresholdSlider.getValue();
        List<NameRecord> records = loadedRecords;

        setUiBusy(true, "Calcul en cours...");

        Task<HierarchicalClustering.ClusteringResult> task = new Task<>() {
            @Override
            protected HierarchicalClustering.ClusteringResult call() {
                updateMessage("Construction de la matrice de similarité...");
                DistanceMatrix matrix = new DistanceMatrix(records);
                updateMessage("Clustering hiérarchique...");
                HierarchicalClustering clustering = new HierarchicalClustering(matrix, method, threshold);
                return clustering.cluster();
            }
        };

        task.setOnSucceeded(event -> {
            HierarchicalClustering.ClusteringResult result = task.getValue();
            displayResults(result, method, threshold);
            buildDendrogramTree(result);
            setUiBusy(false, "Terminé.");
        });

        task.setOnFailed(event -> {
            Throwable error = task.getException();
            setUiBusy(false, "Erreur.");
            showError("Erreur de détection",
                    error != null ? error.getMessage() : "Erreur inconnue");
        });

        statusLabel.textProperty().bind(task.messageProperty());

        Thread thread = new Thread(task, "clustering-worker");
        thread.setDaemon(true);
        thread.start();
    }

    private void setUiBusy(boolean busy, String message) {
        runButton.setDisable(busy);
        linkageComboBox.setDisable(busy);
        thresholdSlider.setDisable(busy);
        progressIndicator.setVisible(busy);
        if (!busy) {
            statusLabel.textProperty().unbind();
            statusLabel.setText(message);
        }
    }

    private void displayResults(HierarchicalClustering.ClusteringResult result,
                                LinkageMethod method,
                                double threshold) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Méthode : %s | Seuil : %.2f | Noms : %d%n%n",
                method.getDisplayName(), threshold, loadedRecords.size()));

        List<Cluster> duplicates = result.getDuplicateClusters();

        if (duplicates.isEmpty()) {
            sb.append("Aucun doublon détecté avec ce seuil.\n");
        } else {
            sb.append(String.format("%d groupe(s) de doublons détecté(s) :%n%n", duplicates.size()));
            int groupNum = 1;
            for (Cluster cluster : duplicates) {
                sb.append(String.format("--- Groupe %d (%d noms) ---%n", groupNum, cluster.size()));
                for (NameRecord record : cluster.getMembers(loadedRecords)) {
                    sb.append(String.format("  id=%d | latin=%s | arabic=%s%n",
                            record.getId(), record.getLatinName(), record.getArabicName()));
                }
                sb.append("\n");
                groupNum++;
            }
        }

        resultsArea.setText(sb.toString());
    }

    /**
     * Construit un TreeView textuel pour les groupes de doublons (sans Canvas).
     */
    private void buildDendrogramTree(HierarchicalClustering.ClusteringResult result) {
        List<Cluster> duplicates = result.getDuplicateClusters();

        if (duplicates.isEmpty()) {
            TreeItem<String> emptyRoot = new TreeItem<>("Aucun doublon — dendrogramme vide");
            dendrogramTree.setRoot(emptyRoot);
            return;
        }

        TreeItem<String> root = new TreeItem<>("Dendrogramme");
        int shown = 0;

        for (Cluster cluster : duplicates) {
            if (shown >= MAX_DENDROGRAM_GROUPS) {
                root.getChildren().add(new TreeItem<>(
                        "... " + (duplicates.size() - MAX_DENDROGRAM_GROUPS)
                                + " autres groupes (voir la zone de texte)"));
                break;
            }

            TreeItem<String> groupItem = new TreeItem<>(
                    String.format("Groupe %d (%d noms)", shown + 1, cluster.size()));
            groupItem.getChildren().add(buildTreeItem(cluster.getDendrogramNode()));
            groupItem.setExpanded(shown < 5);
            root.getChildren().add(groupItem);
            shown++;
        }

        dendrogramTree.setRoot(root);
    }

    private TreeItem<String> buildTreeItem(DendrogramNode node) {
        if (node.isLeaf()) {
            NameRecord record = node.getLeafRecord();
            return new TreeItem<>(String.format("id=%d | %s / %s",
                    record.getId(), record.getLatinName(), record.getArabicName()));
        }

        TreeItem<String> item = new TreeItem<>(
                String.format("Fusion (similarité = %.2f)", node.getMergeSimilarity()));
        item.getChildren().add(buildTreeItem(node.getLeft()));
        item.getChildren().add(buildTreeItem(node.getRight()));
        item.setExpanded(true);
        return item;
    }

    private void showError(String title, String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle(title);
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }

    public static void main(String[] args) {
        launch(args);
    }
}
