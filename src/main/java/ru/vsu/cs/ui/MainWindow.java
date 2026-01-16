package ru.vsu.cs.ui;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.geometry.HPos;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.*;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.stage.FileChooser;
import javafx.util.Duration;
import ru.vsu.cs.Config;
import ru.vsu.cs.core.Camera;
import ru.vsu.cs.utils.ErrorHandler;
import ru.vsu.cs.core.RenderEngine;
import ru.vsu.cs.core.Scene3D;
import ru.vsu.cs.geometry.Model;
import ru.vsu.cs.geometry.Placement;
import ru.vsu.cs.io.ObjReader;
import ru.vsu.cs.io.ObjWriter;

import java.io.File;
import java.nio.file.Files;
import java.util.HashMap;

public class MainWindow extends BorderPane {
    private MenuBar menuBar;
    private ScrollPane sideBar;
    private Canvas renderCanvas;
    private StatusBar statusBar;
    private ListView<String> modelsList;
    private Placement currentPlacement = new Placement();
    private HashMap<KeyCode, Boolean> keys = new HashMap<>();
    private Timeline inputTimeline;

    private Scene3D scene3D;
    private Model currentModel;
    private Camera currentCamera;


    public MainWindow() {
        initializeComponents();
        setupLayout();
        setupEventHandlers();
        setupKeyboardHandlers();
    }

    private void initializeComponents() {
        menuBar = createMenuBar();
        sideBar = createSideBar();
        renderCanvas = new Canvas(900, 700);
        statusBar = new StatusBar();

        scene3D = new Scene3D();
        currentCamera = new Camera(Config.cameraPosition, Config.cameraTarget, Config.cameraFov, (float) (renderCanvas.getWidth()/renderCanvas.getHeight()), Config.cameraNearPlane, Config.cameraFarPlane);
    }

    private void setupLayout() {
        this.setTop(menuBar);

        this.setLeft(sideBar);

        VBox centerBox = new VBox(renderCanvas);
        centerBox.setStyle("-fx-padding: 10;");
        this.setCenter(centerBox);

        this.setBottom(statusBar);
    }

    private MenuBar createMenuBar() {
        MenuBar menuBar = new MenuBar();
        System.out.println(menuBar.getHeight());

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
        deleteSelectedItem.setOnAction(e -> deleteSelected());

        editMenu.getItems().addAll(clearSceneItem, deleteSelectedItem);

        Menu viewMenu = new Menu("Вид");

        CheckMenuItem wireframeItem = new CheckMenuItem("Отрисовка сетки");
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
        scrollPane.setPrefWidth(310);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        return scrollPane;
    }

    private TitledPane createObjectsPane() {
        VBox objectsBox = new VBox(8);
        objectsBox.setStyle("-fx-padding: 8;");

        Label modelsLabel = new Label("Модели:");
        modelsList = new ListView<>();
        modelsList.setPrefHeight(120);

        HBox modelButtons = new HBox(5);
        modelButtons.setAlignment(Pos.CENTER);

        Button addModelBtn = new Button("+");
        addModelBtn.setPrefWidth(40);
        addModelBtn.setOnAction(e -> openModel());

        Button removeModelBtn = new Button("-");
        removeModelBtn.setPrefWidth(40);
        removeModelBtn.setOnAction(e -> removeSelectedModel());

        Button addTextureBtn = new Button("Текстура");
        addTextureBtn.setPrefWidth(80);
        addTextureBtn.setOnAction(e -> addTextureToModel());

        Button removeTextureBtn = new Button("Убрать");
        removeTextureBtn.setPrefWidth(80);
        removeTextureBtn.setOnAction(e -> removeTextureFromModel());

        modelButtons.getChildren().addAll(addModelBtn, removeModelBtn, addTextureBtn, removeTextureBtn);

        objectsBox.getChildren().addAll(modelsLabel, modelsList, modelButtons);

        return new TitledPane("Объекты", objectsBox);
    }

    private TitledPane createCamerasPane() {
        VBox camerasBox = new VBox(8);
        camerasBox.setStyle("-fx-padding: 8;");

        // Список камер
        Label camerasLabel = new Label("Камеры:");
        ComboBox<String> camerasCombo = new ComboBox<>();
        camerasCombo.getItems().addAll("Камера 1", "Камера 2");
        camerasCombo.setValue("Камера 1");
        camerasCombo.setPrefWidth(250);

        // Параметры камеры
        GridPane cameraParams = new GridPane();
        cameraParams.setHgap(5);
        cameraParams.setVgap(5);
        cameraParams.setStyle("-fx-padding: 5;");

        ColumnConstraints labelCol = new ColumnConstraints();
        labelCol.setMinWidth(90);
        labelCol.setPrefWidth(90);

        ColumnConstraints fieldCol = new ColumnConstraints();
        fieldCol.setMinWidth(140);
        fieldCol.setPrefWidth(140);

        cameraParams.getColumnConstraints().addAll(labelCol, fieldCol);

        // Позиция (eye)
        Label positionLabel = new Label("Позиция:");
        positionLabel.setMinWidth(85);
        cameraParams.add(positionLabel, 0, 0);

        HBox eyeBox = new HBox(3);
        TextField eyeX = createCompactNumberField("0");
        TextField eyeY = createCompactNumberField("0");
        TextField eyeZ = createCompactNumberField("5");
        eyeBox.getChildren().addAll(eyeX, eyeY, eyeZ);
        eyeBox.setAlignment(Pos.CENTER_LEFT);
        cameraParams.add(eyeBox, 1, 0);

        // Направление (target)
        Label directionLabel = new Label("Направление:");
        directionLabel.setMinWidth(85);
        cameraParams.add(directionLabel, 0, 1);

        HBox targetBox = new HBox(3);
        TextField targetX = createCompactNumberField("0");
        TextField targetY = createCompactNumberField("0");
        TextField targetZ = createCompactNumberField("0");
        targetBox.getChildren().addAll(targetX, targetY, targetZ);
        targetBox.setAlignment(Pos.CENTER_LEFT);
        cameraParams.add(targetBox, 1, 1);

        // Кнопки управления камерами
        HBox cameraButtons = new HBox(5);
        cameraButtons.setAlignment(Pos.CENTER);
        cameraButtons.setStyle("-fx-padding: 5 0 0 0;");

        Button addCameraBtn = new Button("Добавить");
        addCameraBtn.setPrefWidth(100);
        addCameraBtn.setOnAction(e -> addCamera());

        Button removeCameraBtn = new Button("Удалить");
        removeCameraBtn.setPrefWidth(100);
        removeCameraBtn.setOnAction(e -> removeCamera());

        cameraButtons.getChildren().addAll(addCameraBtn, removeCameraBtn);

        camerasBox.getChildren().addAll(camerasLabel, camerasCombo, cameraParams, cameraButtons);

        return new TitledPane("Камеры", camerasBox);
    }

    private TitledPane createLightingPane() {
        VBox lightingBox = new VBox(8);
        lightingBox.setStyle("-fx-padding: 8;");

        // Список источников света
        Label lightsLabel = new Label("Источники света:");
        ListView<String> lightsList = new ListView<>();
        lightsList.setPrefHeight(80);

        // Параметры света
        GridPane lightParams = new GridPane();
        lightParams.setHgap(5);
        lightParams.setVgap(5);
        lightParams.setStyle("-fx-padding: 5;");

        ColumnConstraints labelCol = new ColumnConstraints();
        labelCol.setMinWidth(100);
        labelCol.setPrefWidth(100);

        ColumnConstraints fieldCol = new ColumnConstraints();
        fieldCol.setMinWidth(140);
        fieldCol.setPrefWidth(140);

        lightParams.getColumnConstraints().addAll(labelCol, fieldCol);

        Label directionLabel = new Label("Направление:");
        directionLabel.setMinWidth(95);
        lightParams.add(directionLabel, 0, 0);

        HBox lightDirBox = new HBox(3);
        TextField lightX = createCompactNumberField("0");
        TextField lightY = createCompactNumberField("1");
        TextField lightZ = createCompactNumberField("1");
        lightDirBox.getChildren().addAll(lightX, lightY, lightZ);
        lightDirBox.setAlignment(Pos.CENTER_LEFT);
        lightParams.add(lightDirBox, 1, 0);

        // Кнопки управления
        HBox lightButtons = new HBox(5);
        lightButtons.setAlignment(Pos.CENTER);
        lightButtons.setStyle("-fx-padding: 5 0 0 0;");

        Button addLightBtn = new Button("Добавить");
        addLightBtn.setPrefWidth(100);
        addLightBtn.setOnAction(e -> addLightSource());

        Button removeLightBtn = new Button("Удалить");
        removeLightBtn.setPrefWidth(100);
        removeLightBtn.setOnAction(e -> removeLightSource());

        lightButtons.getChildren().addAll(addLightBtn, removeLightBtn);

        lightingBox.getChildren().addAll(lightsLabel, lightsList, lightParams, lightButtons);

        return new TitledPane("Освещение", lightingBox);
    }

    private TextField createCompactNumberField(String defaultValue) {
        TextField field = new TextField(defaultValue);
        field.setPrefColumnCount(4);
        field.setMinWidth(40);
        field.setPrefWidth(40);
        field.setMaxWidth(45);
        field.setAlignment(Pos.CENTER);
        return field;
    }

    private TitledPane createTransformationsPane() {
        VBox transformBox = new VBox(8);
        transformBox.setStyle("-fx-padding: 8;");

        GridPane transformGrid = new GridPane();
        transformGrid.setHgap(5);
        transformGrid.setVgap(6);
        transformGrid.setStyle("-fx-padding: 3;");

        transformGrid.add(new Label(""), 0, 0);

        Label xLabel = new Label("X");
        xLabel.setMinWidth(35);
        xLabel.setPrefWidth(35);
        xLabel.setAlignment(Pos.CENTER);
        transformGrid.add(xLabel, 1, 0);

        Label yLabel = new Label("Y");
        yLabel.setMinWidth(35);
        yLabel.setPrefWidth(35);
        yLabel.setAlignment(Pos.CENTER);
        transformGrid.add(yLabel, 2, 0);

        Label zLabel = new Label("Z");
        zLabel.setMinWidth(35);
        zLabel.setPrefWidth(35);
        zLabel.setAlignment(Pos.CENTER);
        transformGrid.add(zLabel, 3, 0);

        // Масштабирование
        Label scaleLabel = new Label("Масштаб:");
        scaleLabel.setMinWidth(65);
        scaleLabel.setPrefWidth(65);
        transformGrid.add(scaleLabel, 0, 1);

        TextField scaleX = new TextField("1.0");
        scaleX.setPrefWidth(40);
        scaleX.setAlignment(Pos.CENTER);
        TextField scaleY = new TextField("1.0");
        scaleY.setPrefWidth(40);
        scaleY.setAlignment(Pos.CENTER);
        TextField scaleZ = new TextField("1.0");
        scaleZ.setPrefWidth(40);
        scaleZ.setAlignment(Pos.CENTER);

        transformGrid.add(scaleX, 1, 1);
        transformGrid.add(scaleY, 2, 1);
        transformGrid.add(scaleZ, 3, 1);

        // Вращение
        Label rotationLabel = new Label("Вращение:");
        rotationLabel.setMinWidth(65);
        rotationLabel.setPrefWidth(65);
        transformGrid.add(rotationLabel, 0, 2);

        TextField rotX = new TextField("0");
        rotX.setPrefWidth(40);
        rotX.setAlignment(Pos.CENTER);
        TextField rotY = new TextField("0");
        rotY.setPrefWidth(40);
        rotY.setAlignment(Pos.CENTER);
        TextField rotZ = new TextField("0");
        rotZ.setPrefWidth(40);
        rotZ.setAlignment(Pos.CENTER);

        transformGrid.add(rotX, 1, 2);
        transformGrid.add(rotY, 2, 2);
        transformGrid.add(rotZ, 3, 2);

        // Позиция
        Label positionLabel = new Label("Позиция:");
        positionLabel.setMinWidth(65);
        positionLabel.setPrefWidth(65);
        transformGrid.add(positionLabel, 0, 3);

        TextField posX = new TextField("0");
        posX.setPrefWidth(40);
        posX.setAlignment(Pos.CENTER);
        TextField posY = new TextField("0");
        posY.setPrefWidth(40);
        posY.setAlignment(Pos.CENTER);
        TextField posZ = new TextField("0");
        posZ.setPrefWidth(40);
        posZ.setAlignment(Pos.CENTER);

        transformGrid.add(posX, 1, 3);
        transformGrid.add(posY, 2, 3);
        transformGrid.add(posZ, 3, 3);

        ColumnConstraints labelCol = new ColumnConstraints();
        labelCol.setMinWidth(70);
        labelCol.setPrefWidth(70);
        labelCol.setMaxWidth(70);

        ColumnConstraints fieldCol = new ColumnConstraints();
        fieldCol.setMinWidth(45);
        fieldCol.setPrefWidth(45);
        fieldCol.setMaxWidth(45);
        fieldCol.setHalignment(HPos.CENTER);

        transformGrid.getColumnConstraints().addAll(labelCol, fieldCol, fieldCol, fieldCol);

        HBox transformButtons = new HBox(8);
        transformButtons.setAlignment(Pos.CENTER);
        transformButtons.setStyle("-fx-padding: 8 0 0 0;");

        Button applyTransformBtn = new Button("Применить");
        applyTransformBtn.setPrefWidth(100);
        applyTransformBtn.setMinWidth(100);
        applyTransformBtn.setOnAction(e -> applyTransformations(
                scaleX.getText(), scaleY.getText(), scaleZ.getText(),
                rotX.getText(), rotY.getText(), rotZ.getText(),
                posX.getText(), posY.getText(), posZ.getText()
        ));

        Button recalcNormalsBtn = new Button("Нормали");
        recalcNormalsBtn.setPrefWidth(100);
        recalcNormalsBtn.setMinWidth(100);
        recalcNormalsBtn.setOnAction(e -> recalculateNormals());

        transformButtons.getChildren().addAll(applyTransformBtn, recalcNormalsBtn);

        transformBox.getChildren().addAll(transformGrid, transformButtons);

        return new TitledPane("Трансформации", transformBox);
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
                scene3D.addModel(loadedModel);
                currentModel = loadedModel;

                updateModelsList();

                statusBar.setStatus("Загружено: " + file.getName() +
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
        if (currentModel == null) {
            ErrorHandler.showWarning("Сохранение", "Нет модели для сохранения");
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Сохранить OBJ файл");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("OBJ Files", "*.obj")
        );
        fileChooser.setInitialFileName("model.obj");

        File file = fileChooser.showSaveDialog(null);
        if (file != null) {
            try {
                ObjWriter.write(currentModel, file.getAbsolutePath());
                statusBar.setStatus("Сохранено: " + file.getName());

            } catch (Exception e) {
                ErrorHandler.showError("Ошибка сохранения",
                        "Не удалось сохранить модель", e);
            }
        }
    }

    private void clearScene() {
        clearAllModels();
    }

    private void deleteSelected() {
        // TODO: Реализовать удаление выделенного объекта
        showAlert("Info", "Delete Selected", "Функция удаления выделенного объекта будет реализована позже");
    }

    private void toggleWireframe(boolean enabled) {
        // TODO: Переключение режима отрисовки сетки
        showAlert("Info", "Wireframe", "Режим сетки: " + (enabled ? "включен" : "выключен"));
        render();
    }

    private void toggleTexture(boolean enabled) {
        // TODO: Переключение режима текстуры
        showAlert("Info", "Texture", "Текстура: " + (enabled ? "включена" : "выключена"));
        render();
    }

    private void toggleLighting(boolean enabled) {
        // TODO: Переключение режима освещения
        showAlert("Info", "Lighting", "Освещение: " + (enabled ? "включено" : "выключено"));
        render();
    }

    private void addTextureToModel() {
        // TODO: Добавление текстуры к модели
        showAlert("Info", "Add Texture", "Добавление текстуры будет реализовано позже");
    }

    private void removeTextureFromModel() {
        // TODO: Удаление текстуры с модели
        showAlert("Info", "Remove Texture", "Удаление текстуры будет реализовано позже");
    }

    private void addCamera() {
        // TODO: Добавление новой камеры
        showAlert("Info", "Add Camera", "Добавление камеры будет реализовано позже");
    }

    private void removeCamera() {
        // TODO: Удаление камеры
        showAlert("Info", "Remove Camera", "Удаление камеры будет реализовано позже");
    }

    private void addLightSource() {
        // TODO: Добавление источника света
        showAlert("Info", "Add Light", "Добавление источника света будет реализовано позже");
    }

    private void removeLightSource() {
        // TODO: Удаление источника света
        showAlert("Info", "Remove Light", "Удаление источника света будет реализовано позже");
    }

    private void applyTransformations(String scaleX, String scaleY, String scaleZ,
                                      String rotX, String rotY, String rotZ,
                                      String posX, String posY, String posZ) {
        if (currentModel == null) {
            ErrorHandler.showWarning("Трансформации", "Нет выделенной модели");
            return;
        }

        try {
            float sx = Float.parseFloat(scaleX);
            float sy = Float.parseFloat(scaleY);
            float sz = Float.parseFloat(scaleZ);

            float rx = Float.parseFloat(rotX);
            float ry = Float.parseFloat(rotY);
            float rz = Float.parseFloat(rotZ);

            float px = Float.parseFloat(posX);
            float py = Float.parseFloat(posY);
            float pz = Float.parseFloat(posZ);

            // TODO: Нужно сохранять Placement для каждой модели
            currentPlacement.setPlacement(sx,  sy, sz, rx, ry, rz, px, py, pz);
            render();
            statusBar.setStatus("Трансформации применены: S(" + sx + "," + sy + "," + sz +
                    ") R(" + rx + "," + ry + "," + rz +
                    ") P(" + px + "," + py + "," + pz + ")");

        } catch (NumberFormatException e) {
            ErrorHandler.showError("Ошибка ввода", "Некорректные числовые значения", e);
        }
    }

    private void recalculateNormals() {
        // TODO: Пересчет нормалей модели
        showAlert("Info", "Recalculate Normals", "Пересчет нормалей будет реализован позже");
    }

    private void render() {
        GraphicsContext gc = renderCanvas.getGraphicsContext2D();
        gc.clearRect(0, 0, renderCanvas.getWidth(), renderCanvas.getHeight());

        if (scene3D != null && !scene3D.getModels().isEmpty()) {
            RenderEngine.renderAxes(gc, currentCamera,
                    (int)renderCanvas.getWidth(),
                    (int)renderCanvas.getHeight());
            for (Model model : scene3D.getModels()) {
                RenderEngine.renderModel(gc, currentCamera, model,
                        (int)renderCanvas.getWidth(),
                        (int)renderCanvas.getHeight(), currentPlacement);
            }
        } else {
            RenderEngine.renderAxes(gc, currentCamera,
                    (int)renderCanvas.getWidth(),
                    (int)renderCanvas.getHeight());
        }
    }

    private void setupEventHandlers() {
        // Обработка изменения размера окна
        this.widthProperty().addListener((obs, oldVal, newVal) -> {
            renderCanvas.setWidth(newVal.doubleValue() - 350);
            currentCamera.setAspectRatio(getAspectRatio());
            render();
        });

        this.heightProperty().addListener((obs, oldVal, newVal) -> {
            renderCanvas.setHeight(newVal.doubleValue() - 100);
            currentCamera.setAspectRatio(getAspectRatio());
            render();
        });
        setupMouseHandlers();
    }

    private void setupKeyboardHandlers() {
        Platform.runLater(() -> {
            Scene scene = this.getScene();
            if (scene == null) return;

            scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {

                KeyCode code = event.getCode();
                keys.put(code, true);
                startInputLoop();
                event.consume();
            });

            scene.addEventFilter(KeyEvent.KEY_RELEASED, event -> {
                KeyCode code = event.getCode();
                keys.put(code, false);
                stopInputLoopIfNeeded();
                event.consume();
            });
        });
    }

    private void startInputLoop() {
        if (inputTimeline != null) return;

        inputTimeline = new Timeline(
                new KeyFrame(Duration.millis(16), e -> handleKeyEvent()) // ~60 FPS
        );
        inputTimeline.setCycleCount(Timeline.INDEFINITE);
        inputTimeline.play();
    }

    private void stopInputLoopIfNeeded() {
        if (inputTimeline != null) {
            inputTimeline.stop();
            inputTimeline = null;
        }
    }

    private void handleKeyEvent() {
        if (currentModel == null) return;

        float delta = Config.placementScaleDelta;

        boolean scale = keys.getOrDefault(KeyCode.S, false);
        boolean rotate = keys.getOrDefault(KeyCode.R, false);
        boolean translate = keys.getOrDefault(KeyCode.T, false);

        int dir = 0;
        if (keys.getOrDefault(KeyCode.UP, false)) dir = 1;
        if (keys.getOrDefault(KeyCode.DOWN, false)) dir = -1;

        if (dir == 0) return;

        // SCALE
        if (scale) {
            if (!keys.getOrDefault(KeyCode.X, false) && !keys.getOrDefault(KeyCode.Y, false) && !keys.getOrDefault(KeyCode.Z, false)) currentPlacement.addScale(dir * delta);
            if (keys.getOrDefault(KeyCode.X, false)) currentPlacement.addScaleToX(dir * delta);
            if (keys.getOrDefault(KeyCode.Y, false)) currentPlacement.addScaleToY(dir * delta);
            if (keys.getOrDefault(KeyCode.Z, false)) currentPlacement.addScaleToZ(dir * delta);
        }

        // ROTATE
        if (rotate) {
            float rotDelta = Config.placementRotationDelta;
            if (keys.getOrDefault(KeyCode.X, false)) currentPlacement.addRotationToX(dir * rotDelta);
            if (keys.getOrDefault(KeyCode.Y, false)) currentPlacement.addRotationToY(dir * rotDelta);
            if (keys.getOrDefault(KeyCode.Z, false)) currentPlacement.addRotationToZ(dir * rotDelta);
        }

        // TRANSLATE
        if (translate) {
            float moveDelta = Config.placementTranslationDelta;
            if (keys.getOrDefault(KeyCode.X, false)) currentPlacement.addTranslationToX(dir * moveDelta);
            if (keys.getOrDefault(KeyCode.Y, false)) currentPlacement.addTranslationToY(dir * moveDelta);
            if (keys.getOrDefault(KeyCode.Z, false)) currentPlacement.addTranslationToZ(dir * moveDelta);
        }

        render();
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
                currentCamera.zoomToCursor(zoomDelta, mouseX, mouseY, width + 500, height);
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

    private void showAlert(String type, String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void updateModelsList() {
        System.out.println("DEBUG: Updating models list. Models in scene: " + scene3D.getModels().size());

        modelsList.getItems().clear();
        for (Model model : scene3D.getModels()) {
            String item = "Model: " + model.vertices.size() + " vertices, " +
                    model.polygons.size() + " polygons";
            modelsList.getItems().add(item);
            System.out.println("DEBUG: Added to list: " + item);
        }

        System.out.println("DEBUG: List now has " + modelsList.getItems().size() + " items");
    }

    private void removeSelectedModel() {
        int selectedIndex = modelsList.getSelectionModel().getSelectedIndex();
        if (selectedIndex >= 0 && selectedIndex < scene3D.getModels().size()) {
            Model modelToRemove = scene3D.getModels().get(selectedIndex);
            scene3D.removeModel(modelToRemove);
            updateModelsList();
            render();
            statusBar.setStatus("Модель удалена");
        } else {
            ErrorHandler.showWarning("Удаление", "Выберите модель для удаления");
        }
    }

    private void clearAllModels() {
        scene3D.clear();
        updateModelsList();
        render();
        statusBar.setStatus("Все модели удалены");
    }

    private float getAspectRatio() {
        if (renderCanvas != null) {
            return (float) (renderCanvas.getWidth() / renderCanvas.getHeight());
        }
        throw new RuntimeException("Canvas is null");
    }
}