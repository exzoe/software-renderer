package ru.vsu.cs.ui;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import ru.vsu.cs.geometry.GeometryEditor;
import ru.vsu.cs.geometry.Model;
import ru.vsu.cs.geometry.ModelContainer;
import ru.vsu.cs.geometry.Polygon;
import ru.vsu.cs.utils.ErrorHandler;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class GeometryEditorPanel extends VBox {

    private ListView<String> verticesList;
    private ListView<String> polygonsList;
    private ModelContainer currentModelContainer;

    private Button deleteVertexBtn;
    private Button deletePolygonBtn;
    private Button cleanOrphanVerticesBtn;
    private Button selectAllPolygonsBtn;
    private Button deselectAllPolygonsBtn;

    public GeometryEditorPanel() {
        initializeComponents();
        setupLayout();
        setupEventHandlers();
    }

    private void initializeComponents() {
        verticesList = new ListView<>();
        verticesList.setPrefHeight(120);
        verticesList.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);

        polygonsList = new ListView<>();
        polygonsList.setPrefHeight(120);
        polygonsList.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);

        deleteVertexBtn = new Button("Удалить вершины");
        deleteVertexBtn.setPrefWidth(140);
        deleteVertexBtn.setDisable(true);

        deletePolygonBtn = new Button("Удалить полигоны");
        deletePolygonBtn.setPrefWidth(140);
        deletePolygonBtn.setDisable(true);

        cleanOrphanVerticesBtn = new Button("Очистить вершины");
        cleanOrphanVerticesBtn.setPrefWidth(140);
        cleanOrphanVerticesBtn.setTooltip(new Tooltip("Удалить неиспользуемые вершины"));

        selectAllPolygonsBtn = new Button("Выбрать все");
        selectAllPolygonsBtn.setPrefWidth(100);

        deselectAllPolygonsBtn = new Button("Снять выбор");
        deselectAllPolygonsBtn.setPrefWidth(100);
    }

    private void setupLayout() {
        this.setSpacing(10);
        this.setPadding(new Insets(10));
        this.setStyle("-fx-background-color: #f5f5f5; -fx-border-color: #ddd; -fx-border-radius: 5;");

        TitledPane verticesPane = new TitledPane();
        verticesPane.setText("Вершины");
        verticesPane.setCollapsible(true);

        VBox verticesContent = new VBox(5);
        verticesContent.setPadding(new Insets(5));
        verticesContent.getChildren().addAll(verticesList, deleteVertexBtn);
        verticesPane.setContent(verticesContent);

        TitledPane polygonsPane = new TitledPane();
        polygonsPane.setText("Полигоны");
        polygonsPane.setCollapsible(true);

        VBox polygonsContent = new VBox(5);
        polygonsContent.setPadding(new Insets(5));

        HBox selectionButtons = new HBox(5);
        selectionButtons.setAlignment(Pos.CENTER);
        selectionButtons.getChildren().addAll(selectAllPolygonsBtn, deselectAllPolygonsBtn);

        polygonsContent.getChildren().addAll(polygonsList, selectionButtons, deletePolygonBtn);
        polygonsPane.setContent(polygonsContent);

        HBox cleanButtonBox = new HBox();
        cleanButtonBox.setAlignment(Pos.CENTER);
        cleanButtonBox.getChildren().add(cleanOrphanVerticesBtn);

        this.getChildren().addAll(verticesPane, polygonsPane, cleanButtonBox);
    }

    private void setupEventHandlers() {
        verticesList.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            boolean hasSelection = !verticesList.getSelectionModel().getSelectedItems().isEmpty();
            deleteVertexBtn.setDisable(!hasSelection);
        });

        polygonsList.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            boolean hasSelection = !polygonsList.getSelectionModel().getSelectedItems().isEmpty();
            deletePolygonBtn.setDisable(!hasSelection);
        });

        deleteVertexBtn.setOnAction(e -> deleteSelectedVertices());
        deletePolygonBtn.setOnAction(e -> deleteSelectedPolygons());
        cleanOrphanVerticesBtn.setOnAction(e -> cleanOrphanVertices());
        selectAllPolygonsBtn.setOnAction(e -> polygonsList.getSelectionModel().selectAll());
        deselectAllPolygonsBtn.setOnAction(e -> polygonsList.getSelectionModel().clearSelection());
    }

    public void setModelContainer(ModelContainer container) {
        this.currentModelContainer = container;
        updateLists();
    }

    private void updateLists() {
        if (currentModelContainer == null || currentModelContainer.getModel() == null) {
            verticesList.getItems().clear();
            polygonsList.getItems().clear();
            return;
        }

        Model model = currentModelContainer.getModel();

        ObservableList<String> vertexItems = FXCollections.observableArrayList();
        for (int i = 0; i < model.vertices.size(); i++) {
            ru.vsu.cs.math.Vector3f vertex = model.vertices.get(i);
            vertexItems.add(String.format("%d: (%.2f, %.2f, %.2f)",
                    i, vertex.getX(), vertex.getY(), vertex.getZ()));
        }
        verticesList.setItems(vertexItems);

        ObservableList<String> polygonItems = FXCollections.observableArrayList();
        for (int i = 0; i < model.polygons.size(); i++) {
            Polygon polygon = model.polygons.get(i);
            StringBuilder sb = new StringBuilder();
            sb.append(i).append(": [");
            List<Integer> vertexIndices = polygon.getVertexIndices();
            for (int j = 0; j < vertexIndices.size(); j++) {
                sb.append(vertexIndices.get(j));
                if (j < vertexIndices.size() - 1) {
                    sb.append(", ");
                }
            }
            sb.append("]");
            polygonItems.add(sb.toString());
        }
        polygonsList.setItems(polygonItems);
    }

    private void deleteSelectedVertices() {
        if (currentModelContainer == null) return;

        ObservableList<Integer> selectedIndices = verticesList.getSelectionModel().getSelectedIndices();
        if (selectedIndices.isEmpty()) return;

        // Сортируем в обратном порядке
        List<Integer> indices = FXCollections.observableArrayList(selectedIndices);
        indices.sort((a, b) -> b - a);

        Model model = currentModelContainer.getModel();

        try {
            for (int vertexIndex : indices) {
                GeometryEditor.deleteVertex(model, vertexIndex);
            }

            updateLists();

        } catch (Exception e) {
            ErrorHandler.showError("Ошибка удаления",
                    "Не удалось удалить вершины", e);
        }
    }

    private void deleteSelectedPolygons() {
        if (currentModelContainer == null) return;

        ObservableList<Integer> selectedIndices = polygonsList.getSelectionModel().getSelectedIndices();
        if (selectedIndices.isEmpty()) return;

        Set<Integer> indices = new HashSet<>(selectedIndices);
        Model model = currentModelContainer.getModel();

        try {
            GeometryEditor.deletePolygons(model, indices);
            updateLists();

        } catch (Exception e) {
            ErrorHandler.showError("Ошибка удаления",
                    "Не удалось удалить полигоны", e);
        }
    }

    private void cleanOrphanVertices() {
        if (currentModelContainer == null) return;

        Model model = currentModelContainer.getModel();

        try {
            List<Integer> orphans = GeometryEditor.findOrphanVertices(model);
            if (!orphans.isEmpty()) {
                GeometryEditor.removeOrphanVertices(model);
                updateLists();

                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Очистка вершин");
                alert.setHeaderText("Удалено " + orphans.size() + " неиспользуемых вершин");
                alert.setContentText("Вершины, которые не используются ни в одном полигоне, были удалены.");
                alert.showAndWait();
            } else {
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Очистка вершин");
                alert.setHeaderText("Нет неиспользуемых вершин");
                alert.setContentText("Все вершины используются в полигонах.");
                alert.showAndWait();
            }

        } catch (Exception e) {
            ErrorHandler.showError("Ошибка очистки",
                    "Не удалось очистить неиспользуемые вершины", e);
        }
    }
}