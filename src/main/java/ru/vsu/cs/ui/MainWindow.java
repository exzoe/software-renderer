package ru.vsu.cs.ui;

import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.stage.FileChooser;
import ru.vsu.cs.core.Camera;
import ru.vsu.cs.math.Vector3f;
import ru.vsu.cs.utils.ErrorHandler;
import ru.vsu.cs.core.RenderEngine;
import ru.vsu.cs.core.Scene3D;
import ru.vsu.cs.geometry.Model;
import ru.vsu.cs.geometry.ModelContainer;
import ru.vsu.cs.geometry.Placement;
import ru.vsu.cs.io.ObjReader;
import ru.vsu.cs.io.ObjWriter;

import java.io.File;
import java.nio.file.Files;

public class MainWindow extends BorderPane {
    private MenuBar menuBar;
    private ScrollPane sideBar;
    private Canvas renderCanvas;
    private StatusBar statusBar;
    private ListView<ModelContainer> modelsList;

    private Scene3D scene3D;
    private ModelContainer currentModelContainer;
    private Camera currentCamera;

    private TextField scaleX = new TextField("1.0");
    private TextField scaleY = new TextField("1.0");
    private TextField scaleZ = new TextField("1.0");

    private TextField rotX = new TextField("0.0");
    private TextField rotY = new TextField("0.0");
    private TextField rotZ = new TextField("0.0");

    private TextField posX = new TextField("0.0");
    private TextField posY = new TextField("0.0");
    private TextField posZ = new TextField("0.0");

    public MainWindow() {
        scene3D = new Scene3D();
        currentCamera = new Camera();

        menuBar = createMenuBar();
        renderCanvas = new Canvas(900, 700);
        statusBar = new StatusBar();
        sideBar = createSideBar();

        setupLayout();
        setupEventHandlers();
    }

    private void setupLayout() {
        this.setTop(menuBar);
        this.setLeft(sideBar);

        VBox centerBox = new VBox(renderCanvas);
        centerBox.setStyle("-fx-padding: 10; -fx-alignment: center;");
        this.setCenter(centerBox);

        this.setBottom(statusBar);
    }

    private MenuBar createMenuBar() {
        MenuBar menuBar = new MenuBar();

        Menu fileMenu = new Menu("Файл");

        MenuItem openModelItem = new MenuItem("Открыть модель...");
        openModelItem.setOnAction(e -> openModel());

        MenuItem saveModelItem = new MenuItem("Сохранить модель...");
        saveModelItem.setOnAction(e -> saveModel());

        MenuItem exitItem = new MenuItem("Выход");
        exitItem.setOnAction(e -> System.exit(0));

        fileMenu.getItems().addAll(openModelItem, saveModelItem, new SeparatorMenuItem(), exitItem);

        Menu editMenu = new Menu("Правка");

        MenuItem clearSceneItem = new MenuItem("Очистить сцену");
        clearSceneItem.setOnAction(e -> clearScene());

        MenuItem deleteSelectedItem = new MenuItem("Удалить выделенное");
        deleteSelectedItem.setOnAction(e -> deleteSelectedModel());

        editMenu.getItems().addAll(clearSceneItem, deleteSelectedItem);

        Menu viewMenu = new Menu("Вид");

        CheckMenuItem wireframeItem = new CheckMenuItem("Отрисовка сетки");
        wireframeItem.setSelected(true);
        wireframeItem.setOnAction(e -> toggleWireframe(wireframeItem.isSelected()));

        CheckMenuItem textureItem = new CheckMenuItem("Использовать текстуру");
        textureItem.setOnAction(e -> toggleTexture(textureItem.isSelected()));

        CheckMenuItem lightingItem = new CheckMenuItem("Использовать освещение");
        lightingItem.setOnAction(e -> toggleLighting(lightingItem.isSelected()));

        viewMenu.getItems().addAll(wireframeItem, textureItem, lightingItem);

        menuBar.getMenus().addAll(fileMenu, editMenu, viewMenu);

        return menuBar;
    }

    private ScrollPane createSideBar() {
        VBox sidebarContent = new VBox(10);
        sidebarContent.setStyle("-fx-padding: 10;");

        // Блок "Объекты"
        TitledPane objectsPane = createObjectsPane();

        // Блок "Камеры"
        TitledPane camerasPane = createCamerasPane();

        // Блок "Освещение"
        TitledPane lightingPane = createLightingPane();

        // Блок "Трансформации"
        TitledPane transformPane = createTransformationsPane();

        sidebarContent.getChildren().addAll(objectsPane, camerasPane, lightingPane, transformPane);

        ScrollPane scrollPane = new ScrollPane(sidebarContent);
        scrollPane.setPrefWidth(300);
        scrollPane.setFitToWidth(true);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

        return scrollPane;
    }

    private TitledPane createObjectsPane() {
        VBox objectsBox = new VBox(10);
        objectsBox.setStyle("-fx-padding: 5;");

        Label modelsLabel = new Label("Модели:");
        modelsList = new ListView<>();
        modelsList.setPrefHeight(150);
        modelsList.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);

        // Настраиваем отображение имени модели в списке
        modelsList.setCellFactory(lv -> new ListCell<ModelContainer>() {
            @Override
            protected void updateItem(ModelContainer item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    setText(item.getName() +
                            " (v:" + item.getModel().vertices.size() +
                            ", p:" + item.getModel().polygons.size() + ")");
                }
            }
        });

        HBox modelButtons = new HBox(5);
        modelButtons.setStyle("-fx-alignment: center;");

        Button addModelBtn = new Button("+");
        addModelBtn.setPrefWidth(40);
        addModelBtn.setOnAction(e -> openModel());

        Button removeModelBtn = new Button("-");
        removeModelBtn.setPrefWidth(40);
        removeModelBtn.setOnAction(e -> deleteSelectedModel());

        modelButtons.getChildren().addAll(addModelBtn, removeModelBtn);

        objectsBox.getChildren().addAll(modelsLabel, modelsList, modelButtons);

        TitledPane pane = new TitledPane("Объекты", objectsBox);
        pane.setExpanded(true);
        return pane;
    }

    private TitledPane createCamerasPane() {
        VBox camerasBox = new VBox(10);
        camerasBox.setStyle("-fx-padding: 5;");

        // Список камер
        Label camerasLabel = new Label("Камеры:");
        ComboBox<String> camerasCombo = new ComboBox<>();
        camerasCombo.getItems().addAll("Камера 1");
        camerasCombo.setValue("Камера 1");

        camerasBox.getChildren().addAll(camerasLabel, camerasCombo);

        TitledPane pane = new TitledPane("Камеры", camerasBox);
        pane.setExpanded(false);
        return pane;
    }

    private TitledPane createLightingPane() {
        VBox lightingBox = new VBox(10);
        lightingBox.setStyle("-fx-padding: 5;");

        // Список источников света
        Label lightsLabel = new Label("Источники света:");
        ListView<String> lightsList = new ListView<>();
        lightsList.setPrefHeight(100);

        lightingBox.getChildren().addAll(lightsLabel, lightsList);

        TitledPane pane = new TitledPane("Освещение", lightingBox);
        pane.setExpanded(false);
        return pane;
    }

    private TitledPane createTransformationsPane() {
        VBox transformBox = new VBox(10);
        transformBox.setStyle("-fx-padding: 5;");

        GridPane transformGrid = new GridPane();
        transformGrid.setHgap(5);
        transformGrid.setVgap(5);

        transformGrid.add(new Label("Масштаб:"), 0, 0);
        HBox scaleBox = new HBox(5, scaleX, scaleY, scaleZ);
        scaleBox.setStyle("-fx-alignment: center;");
        transformGrid.add(scaleBox, 1, 0);

        transformGrid.add(new Label("Вращение (°):"), 0, 1);
        HBox rotBox = new HBox(5,
                new Label("X:"), rotX,
                new Label("Y:"), rotY,
                new Label("Z:"), rotZ);
        rotBox.setStyle("-fx-alignment: center;");
        transformGrid.add(rotBox, 1, 1);

        transformGrid.add(new Label("Позиция:"), 0, 2);
        HBox posBox = new HBox(5,
                new Label("X:"), posX,
                new Label("Y:"), posY,
                new Label("Z:"), posZ);
        posBox.setStyle("-fx-alignment: center;");
        transformGrid.add(posBox, 1, 2);

        HBox transformButtons = new HBox(5);
        transformButtons.setStyle("-fx-alignment: center;");

        Button applyTransformBtn = new Button("Применить");
        applyTransformBtn.setOnAction(e -> applyTransformations());

        Button resetTransformBtn = new Button("Сброс");
        resetTransformBtn.setOnAction(e -> resetTransformations());

        transformButtons.getChildren().addAll(applyTransformBtn, resetTransformBtn);

        transformBox.getChildren().addAll(transformGrid, transformButtons);

        TitledPane pane = new TitledPane("Трансформации", transformBox);
        pane.setExpanded(true);
        return pane;
    }

    private void openModel() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Открыть OBJ файл");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("OBJ Files", "*.obj")
        );

        File file = fileChooser.showOpenDialog(null);
        if (file != null) {
            try {
                String content = Files.readString(file.toPath());
                Model loadedModel = ObjReader.read(content);

                String modelName = file.getName().replace(".obj", "");
                if (modelName.isEmpty()) {
                    modelName = "Model_" + (scene3D.getModelContainers().size() + 1);
                }

                ModelContainer container = new ModelContainer(loadedModel, modelName);
                scene3D.addModelContainer(container);

                updateModelsList();
                modelsList.getSelectionModel().select(container);

                statusBar.setStatus("Загружено: " + modelName +
                        " (Вершин: " + loadedModel.vertices.size() +
                        ", Полигонов: " + loadedModel.polygons.size() + ")");

                render();

            } catch (Exception e) {
                ErrorHandler.showError("Ошибка загрузки",
                        "Не удалось загрузить модель " + file.getName(), e);
            }
        }
    }

    private void saveModel() {
        if (currentModelContainer == null) {
            ErrorHandler.showWarning("Сохранение", "Нет модели для сохранения");
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Сохранить OBJ файл");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("OBJ Files", "*.obj")
        );
        fileChooser.setInitialFileName(currentModelContainer.getName() + ".obj");

        File file = fileChooser.showSaveDialog(null);
        if (file != null) {
            try {
                ObjWriter.write(currentModelContainer.getModel(), file.getAbsolutePath());
                statusBar.setStatus("Сохранено: " + file.getName());

            } catch (Exception e) {
                ErrorHandler.showError("Ошибка сохранения",
                        "Не удалось сохранить модель", e);
            }
        }
    }

    private void clearScene() {
        scene3D.clear();
        updateModelsList();
        currentModelContainer = null;
        resetTransformFields();
        render();
        statusBar.setStatus("Сцена очищена");
    }

    private void deleteSelectedModel() {
        if (currentModelContainer != null) {
            scene3D.removeModelContainer(currentModelContainer);
            updateModelsList();
            currentModelContainer = null;
            resetTransformFields();
            render();
            statusBar.setStatus("Модель удалена");
        } else {
            ErrorHandler.showWarning("Удаление", "Выберите модель для удаления");
        }
    }

    private void toggleWireframe(boolean enabled) {
        statusBar.setStatus("Режим сетки: " + (enabled ? "включен" : "выключен"));
        render();
    }

    private void toggleTexture(boolean enabled) {
        statusBar.setStatus("Текстура: " + (enabled ? "включена" : "выключена"));
        render();
    }

    private void toggleLighting(boolean enabled) {
        statusBar.setStatus("Освещение: " + (enabled ? "включено" : "выключено"));
        render();
    }

    private void applyTransformations() {
        if (currentModelContainer == null) {
            ErrorHandler.showWarning("Трансформации", "Нет выделенной модели");
            return;
        }

        try {
            Placement placement = currentModelContainer.getPlacement();

            float sx = parseFloatSafe(scaleX.getText(), 1.0f);
            float sy = parseFloatSafe(scaleY.getText(), 1.0f);
            float sz = parseFloatSafe(scaleZ.getText(), 1.0f);

            float rxDeg = parseFloatSafe(rotX.getText(), 0.0f);
            float ryDeg = parseFloatSafe(rotY.getText(), 0.0f);
            float rzDeg = parseFloatSafe(rotZ.getText(), 0.0f);

            float px = parseFloatSafe(posX.getText(), 0.0f);
            float py = parseFloatSafe(posY.getText(), 0.0f);
            float pz = parseFloatSafe(posZ.getText(), 0.0f);

            System.out.println("=== Применение трансформаций ===");
            System.out.println("Масштаб: " + sx + ", " + sy + ", " + sz);
            System.out.println("Вращение (град): " + rxDeg + ", " + ryDeg + ", " + rzDeg);
            System.out.println("Позиция: " + px + ", " + py + ", " + pz);

            placement.setScale(sx, sy, sz);
            placement.setRotationDegrees(rxDeg, ryDeg, rzDeg);
            placement.setTranslate(px, py, pz);

            render();
            statusBar.setStatus("Трансформации применены");

        } catch (NumberFormatException e) {
            ErrorHandler.showError("Ошибка ввода", "Некорректные значения", e);
        }
    }

    private void resetTransformations() {
        if (currentModelContainer == null) {
            ErrorHandler.showWarning("Трансформации", "Нет выделенной модели");
            return;
        }

        Placement placement = currentModelContainer.getPlacement();
        placement.setScale(1.0f, 1.0f, 1.0f);
        placement.setRotationDegrees(0.0f, 0.0f, 0.0f);
        placement.setTranslate(0.0f, 0.0f, 0.0f);

        updateTransformFields(placement);
        render();
        statusBar.setStatus("Трансформации сброшены");
    }

    private float parseFloatSafe(String text, float defaultValue) {
        if (text == null || text.trim().isEmpty()) {
            return defaultValue;
        }
        try {
            return Float.parseFloat(text.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private void updateTransformFields(Placement placement) {
        if (placement == null) return;

        scaleX.setText(String.format("%.2f", placement.getS().getX()));
        scaleY.setText(String.format("%.2f", placement.getS().getY()));
        scaleZ.setText(String.format("%.2f", placement.getS().getZ()));

        Vector3f rotDegrees = placement.getRotationDegrees();
        rotX.setText(String.format("%.1f", rotDegrees.getX()));
        rotY.setText(String.format("%.1f", rotDegrees.getY()));
        rotZ.setText(String.format("%.1f", rotDegrees.getZ()));

        posX.setText(String.format("%.2f", placement.getT().getX()));
        posY.setText(String.format("%.2f", placement.getT().getY()));
        posZ.setText(String.format("%.2f", placement.getT().getZ()));
    }




    private void resetTransformFields() {
        scaleX.setText("1.0");
        scaleY.setText("1.0");
        scaleZ.setText("1.0");

        rotX.setText("0.0");
        rotY.setText("0.0");
        rotZ.setText("0.0");

        posX.setText("0.0");
        posY.setText("0.0");
        posZ.setText("0.0");
    }

    private void render() {
        GraphicsContext gc = renderCanvas.getGraphicsContext2D();
        gc.clearRect(0, 0, renderCanvas.getWidth(), renderCanvas.getHeight());

        RenderEngine.renderScene(gc, currentCamera, scene3D,
                (int)renderCanvas.getWidth(),
                (int)renderCanvas.getHeight());

        if (scene3D != null && scene3D.getModelContainers() != null) {
            for (ModelContainer container : scene3D.getModelContainers()) {
                Model mesh = container.getModel();
                Placement placement = container.getPlacement();

                if (mesh != null && mesh.vertices != null && mesh.polygons != null) {
                    RenderEngine.renderModel(gc, currentCamera, mesh,
                            (int)renderCanvas.getWidth(),
                            (int)renderCanvas.getHeight(),
                            placement);
                }
            }
        }
    }

    private void setupEventHandlers() {
        // Обработка изменения размера окна
        this.widthProperty().addListener((obs, oldVal, newVal) -> {
            double newWidth = Math.max(100, newVal.doubleValue() - 350);
            renderCanvas.setWidth(newWidth);
            render();
        });

        this.heightProperty().addListener((obs, oldVal, newVal) -> {
            double newHeight = Math.max(100, newVal.doubleValue() - 100);
            renderCanvas.setHeight(newHeight);
            render();
        });

        modelsList.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            currentModelContainer = newVal;
            if (newVal != null) {
                updateTransformFields(newVal.getPlacement());
                statusBar.setStatus("Выбрана: " + newVal.getName());
            } else {
                resetTransformFields();
            }
        });

        setupMouseHandlers();
    }

    private void updateModelsList() {
        modelsList.getItems().clear();
        if (scene3D != null && scene3D.getModelContainers() != null) {
            for (ModelContainer container : scene3D.getModelContainers()) {
                modelsList.getItems().add(container);
            }
        }
    }

    private void setupMouseHandlers() {
        final double[] dragStartX = {0};
        final double[] dragStartY = {0};
        final boolean[] isDragging = {false};
        final boolean[] isRightDragging = {false};

        renderCanvas.setOnScroll(event -> {
            float zoomDelta = (float) event.getDeltaY() * 0.3f;
            float mouseX = (float) event.getSceneX();
            float mouseY = (float) event.getSceneY();
            float width = (float) renderCanvas.getWidth();
            float height = (float) renderCanvas.getHeight();

            if (currentCamera != null) {
                currentCamera.zoomToCursor(zoomDelta, mouseX, mouseY, width, height);
                render();
            }
        });

        renderCanvas.setOnMousePressed(e -> {
            if (e.getButton() == javafx.scene.input.MouseButton.MIDDLE) {
                dragStartX[0] = e.getSceneX();
                dragStartY[0] = e.getSceneY();
                isDragging[0] = true;
                e.consume();
            } else if (e.getButton() == javafx.scene.input.MouseButton.SECONDARY) {
                dragStartX[0] = e.getSceneX();
                dragStartY[0] = e.getSceneY();
                isRightDragging[0] = true;
                e.consume();
            }
        });

        renderCanvas.setOnMouseDragged(e -> {
            if (isDragging[0] && currentCamera != null) {
                double deltaX = e.getSceneX() - dragStartX[0];
                double deltaY = e.getSceneY() - dragStartY[0];
                dragStartX[0] = e.getSceneX();
                dragStartY[0] = e.getSceneY();
                currentCamera.translateCamera((float) deltaX, (float) deltaY,
                        (float) renderCanvas.getWidth(),
                        (float) renderCanvas.getHeight());
                render();
            } else if (isRightDragging[0] && currentCamera != null) {
                double deltaX = e.getSceneX() - dragStartX[0];
                double deltaY = e.getSceneY() - dragStartY[0];
                dragStartX[0] = e.getSceneX();
                dragStartY[0] = e.getSceneY();
                currentCamera.rotateAroundTarget((float)deltaX, (float)deltaY);
                render();
            }
        });

        renderCanvas.setOnMouseReleased(e -> {
            if (e.getButton() == javafx.scene.input.MouseButton.MIDDLE && isDragging[0]) {
                isDragging[0] = false;
                e.consume();
            } else if (e.getButton() == javafx.scene.input.MouseButton.SECONDARY && isRightDragging[0]) {
                isRightDragging[0] = false;
                e.consume();
            }
        });
    }
}