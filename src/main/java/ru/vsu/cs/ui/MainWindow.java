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
import ru.vsu.cs.geometry.ModelContainer;
import ru.vsu.cs.geometry.Placement;
import ru.vsu.cs.io.ObjReader;
import ru.vsu.cs.io.ObjWriter;
import ru.vsu.cs.render.ZBuffer;
import java.io.File;
import java.nio.file.Files;
import java.util.HashMap;
import javafx.scene.image.WritableImage;
import ru.vsu.cs.render.SupersampleBuffer;
import ru.vsu.cs.render.WireframeAA;
import ru.vsu.cs.core.CameraManager;
import ru.vsu.cs.math.Vector3f;


public class MainWindow extends BorderPane {
    private MenuBar menuBar;
    private ScrollPane sideBar;
    private Canvas renderCanvas;
    private StatusBar statusBar;
    private ListView<String> modelsList;
    private HashMap<KeyCode, Boolean> keys = new HashMap<>();

    private Scene3D scene3D;
    private ModelContainer currentModelContainer;
    private Camera currentCamera;

    private TextField scaleXField, scaleYField, scaleZField;
    private TextField rotXField, rotYField, rotZField;
    private TextField posXField, posYField, posZField;

    private boolean wireframeEnabled = false;
    private boolean textureEnabled = false;
    private boolean lightingEnabled = false;

    private Timeline inputTimeline;
    private ZBuffer zBuffer;

    private final int ssaaFactor = 2;
    private boolean ssaaEnabled = true;


    private ru.vsu.cs.render.SupersampleBuffer ssaa;


    private boolean antialiasingEnabled = true;
    private int aaScale = 2;

    public MainWindow() {
        initializeComponents();
        setupLayout();
        setupEventHandlers();
        setupKeyboardHandlers();
    }

    private void initializeComponents() {
        // 1) Сцена должна быть создана ДО UI, потому что createSideBar()
        //    (и панели внутри) используют scene3D / cameraManager / modelsList и т.д.
        scene3D = new Scene3D();

        // 2) Canvas + буферы
        renderCanvas = new Canvas(900, 700);
        zBuffer = new ZBuffer((int) renderCanvas.getWidth(), (int) renderCanvas.getHeight());

        // 3) Активная камера из менеджера сцены
        currentCamera = scene3D.getActiveCamera();
        if (currentCamera != null) {
            currentCamera.setAspectRatio((float) (renderCanvas.getWidth() / renderCanvas.getHeight()));
        }

        // 4) UI (после scene3D, иначе sidebar может упасть)
        menuBar = createMenuBar();
        sideBar = createSideBar();
        statusBar = new StatusBar();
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
        MenuBar mb = new MenuBar();

        // ===== Файл =====
        Menu fileMenu = new Menu("Файл");

        MenuItem openModelItem = new MenuItem("Открыть модель...");
        openModelItem.setOnAction(e -> openModel());

        MenuItem saveModelItem = new MenuItem("Сохранить измененную...");
        saveModelItem.setOnAction(e -> saveModel(true));

        MenuItem saveModelOriginal = new MenuItem("Сохранить изначальную...");
        saveModelOriginal.setOnAction(e -> saveModel(false));

        MenuItem exitItem = new MenuItem("Выход");
        exitItem.setOnAction(e -> System.exit(0));

        fileMenu.getItems().addAll(openModelItem, saveModelItem, saveModelOriginal, new SeparatorMenuItem(), exitItem);

        // ===== Правка =====
        Menu editMenu = new Menu("Правка");

        MenuItem clearSceneItem = new MenuItem("Очистить сцену");
        clearSceneItem.setOnAction(e -> clearScene());

        MenuItem deleteSelectedItem = new MenuItem("Удалить выделенное");
        deleteSelectedItem.setOnAction(e -> deleteSelected());

        editMenu.getItems().addAll(clearSceneItem, deleteSelectedItem);

        // ===== Вид =====
        Menu viewMenu = new Menu("Вид");

        CheckMenuItem wireframeItem = new CheckMenuItem("Отрисовка сетки");
        wireframeItem.setSelected(wireframeEnabled);
        wireframeItem.setOnAction(e -> {
            wireframeEnabled = wireframeItem.isSelected();
            statusBar.setStatus("Сетка: " + (wireframeEnabled ? "вкл" : "выкл"));
            render();
        });

        CheckMenuItem textureItem = new CheckMenuItem("Использовать текстуру");
        textureItem.setSelected(textureEnabled);

        textureItem.setOnAction(e -> {
            boolean wantEnable = textureItem.isSelected();

            if (wantEnable) {
                // включаем → обязательно выбираем текстуру
                if (currentModelContainer == null) {
                    ErrorHandler.showWarning("Текстура", "Сначала выберите модель");
                    textureItem.setSelected(false);
                    textureEnabled = false;
                    return;
                }

                // запоминаем, была ли уже текстура у модели
                boolean hadTexture = currentModelContainer.hasTexture();

                // откроет окно выбора и назначит текстуру
                addTextureToModel();

                // если пользователь отменил выбор или не загрузилось — текстуры нет
                if (!currentModelContainer.hasTexture()) {
                    // если раньше тоже не было — откатываем галочку
                    if (!hadTexture) {
                        textureItem.setSelected(false);
                        textureEnabled = false;
                        statusBar.setStatus("Текстура не выбрана");
                        render();
                        return;
                    }
                    // если была ранее — оставим её (ничего не делаем)
                }

                textureEnabled = true;
                statusBar.setStatus("Текстуры: вкл");
                render();

            } else {
                // выключаем → просто отключаем использование
                textureEnabled = false;
                statusBar.setStatus("Текстуры: выкл");
                render();
            }
        });


        CheckMenuItem lightingItem = new CheckMenuItem("Использовать освещение");
        lightingItem.setSelected(lightingEnabled);
        lightingItem.setOnAction(e -> {
            lightingEnabled = lightingItem.isSelected();
            statusBar.setStatus("Освещение: " + (lightingEnabled ? "вкл" : "выкл"));
            render();
        });

        CheckMenuItem ssaaItem = new CheckMenuItem("Сглаживание SSAA x2");
        ssaaItem.setSelected(ssaaEnabled);
        ssaaItem.setOnAction(e -> {
            ssaaEnabled = ssaaItem.isSelected();
            statusBar.setStatus("SSAA x2: " + (ssaaEnabled ? "вкл" : "выкл"));
            render();
        });

        viewMenu.getItems().addAll(wireframeItem, textureItem, lightingItem, new SeparatorMenuItem(), ssaaItem);

        mb.getMenus().addAll(fileMenu, editMenu, viewMenu);
        return mb;
    }



    private ScrollPane createSideBar() {
        VBox sidebarContent = new VBox(10);
        sidebarContent.setStyle("-fx-padding: 10;");

        // Блок "Объекты"
        TitledPane objectsPane = createObjectsPane();

        // Блок "Трансформации"
        TitledPane transformPane = createTransformationsPane();

        // Блок "Геометрия"
        TitledPane geometryPane = createGeometryPane();

        // Блок "Камеры"
        TitledPane camerasPane = createCamerasPane();

        // Блок "Освещение"
        TitledPane lightingPane = createLightingPane();

        sidebarContent.getChildren().addAll(objectsPane, transformPane, geometryPane, camerasPane, lightingPane);

        ScrollPane scrollPane = new ScrollPane(sidebarContent);
        scrollPane.setPrefWidth(310);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        return scrollPane;
    }

    private TitledPane createGeometryPane() {
        GeometryEditorPanel geometryPanel = new GeometryEditorPanel();

        // Привязываем к текущей модели
        geometryPanel.setModelContainer(currentModelContainer);

        // Обновляем при смене модели
        modelsList.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                int selectedIndex = modelsList.getSelectionModel().getSelectedIndex();
                if (selectedIndex >= 0 && selectedIndex < scene3D.getModelContainers().size()) {
                    currentModelContainer = scene3D.getModelContainers().get(selectedIndex);
                    geometryPanel.setModelContainer(currentModelContainer);
                }
            }
        });

        return new TitledPane("Геометрия", geometryPanel);
    }

    private TitledPane createObjectsPane() {
        VBox objectsBox = new VBox(8);
        objectsBox.setStyle("-fx-padding: 8;");

        Label modelsLabel = new Label("Модели:");
        modelsList = new ListView<>();
        modelsList.setPrefHeight(120);

        modelsList.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                int selectedIndex = modelsList.getSelectionModel().getSelectedIndex();
                if (selectedIndex >= 0 && selectedIndex < scene3D.getModelContainers().size()) {
                    currentModelContainer = scene3D.getModelContainers().get(selectedIndex);
                    updateTransformFields();
                    statusBar.setStatus("Выбрана модель: " + currentModelContainer.getName());
                }
            }
        });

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

    private ComboBox<String> camerasCombo;
    private TextField camEyeX, camEyeY, camEyeZ;
    private TextField camTargetX, camTargetY, camTargetZ;

    private TitledPane createCamerasPane() {
        VBox camerasBox = new VBox(8);
        camerasBox.setStyle("-fx-padding: 8;");

        Label camerasLabel = new Label("Камеры:");

        camerasCombo = new ComboBox<>();
        camerasCombo.setPrefWidth(250);

        refreshCamerasCombo();

        GridPane cameraParams = new GridPane();
        cameraParams.setHgap(5);
        cameraParams.setVgap(5);
        cameraParams.setStyle("-fx-padding: 5;");

        Label positionLabel = new Label("Позиция:");
        cameraParams.add(positionLabel, 0, 0);

        HBox eyeBox = new HBox(3);
        camEyeX = createCompactNumberField("0");
        camEyeY = createCompactNumberField("0");
        camEyeZ = createCompactNumberField("50");
        eyeBox.getChildren().addAll(camEyeX, camEyeY, camEyeZ);
        cameraParams.add(eyeBox, 1, 0);

        Label targetLabel = new Label("Цель:");
        cameraParams.add(targetLabel, 0, 1);

        HBox targetBox = new HBox(3);
        camTargetX = createCompactNumberField("0");
        camTargetY = createCompactNumberField("0");
        camTargetZ = createCompactNumberField("0");
        targetBox.getChildren().addAll(camTargetX, camTargetY, camTargetZ);
        cameraParams.add(targetBox, 1, 1);

        HBox cameraButtons = new HBox(6);
        cameraButtons.setAlignment(Pos.CENTER);

        Button addBtn = new Button("Добавить");
        addBtn.setPrefWidth(100);
        addBtn.setOnAction(e -> {
            // ✅ добавим новую камеру как копию активной (или дефолтную)
            Camera cur = scene3D.getCameraManager().getActiveCamera();
            Camera newCam;
            if (cur != null) {
                newCam = new Camera(
                        new Vector3f(cur.getPosition()), // копия
                        new Vector3f(cur.getTarget()),
                        cur.getFov(),
                        cur.getAspectRatio(),
                        cur.getNearPlane(),
                        cur.getFarPlane()
                );
            } else {
                newCam = new Camera(
                        new Vector3f(0,0,50),
                        new Vector3f(0,0,0),
                        Config.cameraFov,
                        getAspectRatio(),
                        Config.cameraNearPlane,
                        Config.cameraFarPlane
                );
            }
            scene3D.getCameraManager().addCamera(newCam);

            refreshCamerasCombo();
            loadActiveCameraToFields();
            currentCamera = scene3D.getCameraManager().getActiveCamera();
            currentCamera.setAspectRatio(getAspectRatio());
            render();
        });

        Button removeBtn = new Button("Удалить");
        removeBtn.setPrefWidth(100);
        removeBtn.setOnAction(e -> {
            int idx = scene3D.getCameraManager().getActiveCameraIndex();
            // ✅ не даём удалить последнюю камеру
            if (scene3D.getCameraManager().getCameras().size() <= 1) return;

            scene3D.getCameraManager().removeCamera(idx);

            refreshCamerasCombo();
            currentCamera = scene3D.getCameraManager().getActiveCamera();
            if (currentCamera != null) currentCamera.setAspectRatio(getAspectRatio());
            loadActiveCameraToFields();
            render();
        });

        Button applyBtn = new Button("Применить");
        applyBtn.setPrefWidth(100);
        applyBtn.setOnAction(e -> {
            applyCameraFieldsToActive();
            render();
        });

        cameraButtons.getChildren().addAll(addBtn, removeBtn, applyBtn);

        camerasCombo.setOnAction(e -> {
            int idx = camerasCombo.getSelectionModel().getSelectedIndex();
            scene3D.getCameraManager().setActiveCamera(idx);
            currentCamera = scene3D.getCameraManager().getActiveCamera();
            if (currentCamera != null) currentCamera.setAspectRatio(getAspectRatio());
            loadActiveCameraToFields();
            render();
        });

        loadActiveCameraToFields();

        camerasBox.getChildren().addAll(camerasLabel, camerasCombo, cameraParams, cameraButtons);
        return new TitledPane("Камеры", camerasBox);
    }

    private void refreshCamerasCombo() {
        camerasCombo.getItems().clear();
        int count = scene3D.getCameraManager().getCameras().size();
        for (int i = 0; i < count; i++) {
            camerasCombo.getItems().add("Камера " + (i + 1));
        }
        if (count > 0) {
            camerasCombo.getSelectionModel().select(scene3D.getCameraManager().getActiveCameraIndex());
        }
    }

    private void loadActiveCameraToFields() {
        Camera cam = scene3D.getCameraManager().getActiveCamera();
        if (cam == null) return;

        Vector3f pos = cam.getPosition();
        Vector3f tgt = cam.getTarget();

        camEyeX.setText(formatFloat(pos.getX(), 2));
        camEyeY.setText(formatFloat(pos.getY(), 2));
        camEyeZ.setText(formatFloat(pos.getZ(), 2));

        camTargetX.setText(formatFloat(tgt.getX(), 2));
        camTargetY.setText(formatFloat(tgt.getY(), 2));
        camTargetZ.setText(formatFloat(tgt.getZ(), 2));
    }

    private void applyCameraFieldsToActive() {
        Camera cam = scene3D.getCameraManager().getActiveCamera();
        if (cam == null) return;

        float px = parseFloat(camEyeX.getText(), 0);
        float py = parseFloat(camEyeY.getText(), 0);
        float pz = parseFloat(camEyeZ.getText(), 50);

        float tx = parseFloat(camTargetX.getText(), 0);
        float ty = parseFloat(camTargetY.getText(), 0);
        float tz = parseFloat(camTargetZ.getText(), 0);

        cam.setPosition(new Vector3f(px, py, pz));
        cam.setTarget(new Vector3f(tx, ty, tz));
        cam.setAspectRatio(getAspectRatio());
    }


    private TitledPane createLightingPane() {
        VBox lightingBox = new VBox(8);
        lightingBox.setStyle("-fx-padding: 8;");

        Label lightsLabel = new Label("Источники света:");
        ListView<String> lightsList = new ListView<>();
        lightsList.setPrefHeight(80);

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

        field.textProperty().addListener((observable, oldValue, newValue) -> {
            if (!newValue.matches("-?\\d*(\\.\\d*)?")) {
                field.setText(oldValue);
            }
        });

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

        scaleXField = createTransformField("1.00", false);
        scaleYField = createTransformField("1.00", false);
        scaleZField = createTransformField("1.00", false);

        transformGrid.add(scaleXField, 1, 1);
        transformGrid.add(scaleYField, 2, 1);
        transformGrid.add(scaleZField, 3, 1);

        // Вращение
        Label rotationLabel = new Label("Вращение:");
        rotationLabel.setMinWidth(65);
        rotationLabel.setPrefWidth(65);
        transformGrid.add(rotationLabel, 0, 2);

        rotXField = createTransformField("0.0", true);
        rotYField = createTransformField("0.0", true);
        rotZField = createTransformField("0.0", true);

        transformGrid.add(rotXField, 1, 2);
        transformGrid.add(rotYField, 2, 2);
        transformGrid.add(rotZField, 3, 2);

        // Позиция
        Label positionLabel = new Label("Позиция:");
        positionLabel.setMinWidth(65);
        positionLabel.setPrefWidth(65);
        transformGrid.add(positionLabel, 0, 3);

        posXField = createTransformField("0.00", true);
        posYField = createTransformField("0.00", true);
        posZField = createTransformField("0.00", true);

        transformGrid.add(posXField, 1, 3);
        transformGrid.add(posYField, 2, 3);
        transformGrid.add(posZField, 3, 3);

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
        applyTransformBtn.setPrefWidth(120);
        applyTransformBtn.setMinWidth(120);
        applyTransformBtn.setOnAction(e -> applyTransformations(
                scaleXField.getText(), scaleYField.getText(), scaleZField.getText(),
                rotXField.getText(), rotYField.getText(), rotZField.getText(),
                posXField.getText(), posYField.getText(), posZField.getText()
        ));

        Button recalcNormalsBtn = new Button("Нормали");
        recalcNormalsBtn.setPrefWidth(120);
        recalcNormalsBtn.setMinWidth(120);
        recalcNormalsBtn.setOnAction(e -> recalculateNormals());

        transformButtons.getChildren().addAll(applyTransformBtn, recalcNormalsBtn);

        transformBox.getChildren().addAll(transformGrid, transformButtons);

        return new TitledPane("Трансформации", transformBox);
    }

    private TextField createTransformField(String defaultValue, boolean allowNegative) {
        TextField field = new TextField(defaultValue);
        field.setPrefWidth(45);
        field.setMinWidth(40);
        field.setMaxWidth(50);
        field.setAlignment(Pos.CENTER);

        field.textProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue.isEmpty()) {
                return;
            }

            String regex = allowNegative ? "-?\\d*(\\.\\d*)?" : "\\d*(\\.\\d*)?";

            if (!newValue.matches(regex)) {
                field.setText(oldValue);
                return;
            }

            int dotCount = newValue.length() - newValue.replace(".", "").length();
            if (dotCount > 1) {
                field.setText(oldValue);
            }

            if (newValue.equals("-")) {
                field.setText("-0");
            }
        });

        return field;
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
                Model loadedModel = ObjReader.readAndTriangulate(content);
                ru.vsu.cs.geometry.Normals.recomputeSmoothNormalsWelded(loadedModel, 60.0f, 1e-5f);

                scene3D.addModel(loadedModel);

                java.util.ArrayList<ModelContainer> containers = scene3D.getModelContainers();
                currentModelContainer = containers.get(containers.size() - 1);

                updateModelsList();
                updateTransformFields();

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

    private void saveModel(boolean isSaveChanged) {
        if (currentModelContainer == null || currentModelContainer.getModel() == null) {
            ErrorHandler.showWarning("Сохранение", "Нет модели для сохранения");
            return;
        }
        Model transformedModel = currentModelContainer.applyPlacementToModel();
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Сохранить OBJ файл");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("OBJ Files", "*.obj")
        );
        fileChooser.setInitialFileName(currentModelContainer.getName() + ".obj");

        File file = fileChooser.showSaveDialog(null);
        if (file != null) {
            try {
                if (isSaveChanged) {
                    ObjWriter.write(transformedModel, file.getAbsolutePath());
                }
                else {
                    ObjWriter.write(currentModelContainer.getModel(), file.getAbsolutePath());
                }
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
        showAlert("Info", "Delete Selected", "Функция удаления выделенного объекта будет реализована позже");
    }

    private void toggleWireframe(boolean enabled) {
        wireframeEnabled = enabled;
        statusBar.setStatus("Сетка: " + (enabled ? "вкл" : "выкл"));
        render();
    }

    private void toggleTexture(boolean enabled) {
        textureEnabled = enabled;
        statusBar.setStatus("Текстуры: " + (enabled ? "вкл" : "выкл"));
        render();
    }

    private void toggleLighting(boolean enabled) {
        lightingEnabled = enabled;
        statusBar.setStatus("Освещение: " + (enabled ? "вкл" : "выкл"));
        render();
    }


    private void addTextureToModel() {
        if (currentModelContainer == null) {
            ErrorHandler.showWarning("Текстура", "Сначала выберите модель");
            return;
        }

        FileChooser fc = new FileChooser();
        fc.setTitle("Выберите текстуру");
        fc.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg")
        );

        File file = fc.showOpenDialog(null);
        if (file == null) return;

        ru.vsu.cs.texture.Texture tex = new ru.vsu.cs.texture.Texture(file.getAbsolutePath());
        if (!tex.isValid()) {
            ErrorHandler.showWarning("Текстура", "Не удалось загрузить изображение");
            return;
        }

        currentModelContainer.setTexture(tex);
        statusBar.setStatus("Текстура назначена: " + file.getName());
        render();
    }

    private void removeTextureFromModel() {
        if (currentModelContainer == null) {
            ErrorHandler.showWarning("Текстура", "Сначала выберите модель");
            return;
        }
        currentModelContainer.removeTexture();
        statusBar.setStatus("Текстура убрана");
        render();
    }

    private void addCamera() {
        showAlert("Info", "Add Camera", "Добавление камеры будет реализовано позже");
    }

    private void removeCamera() {
        showAlert("Info", "Remove Camera", "Удаление камеры будет реализовано позже");
    }

    private void addLightSource() {
        showAlert("Info", "Add Light", "Добавление источника света будет реализовано позже");
    }

    private void removeLightSource() {
        showAlert("Info", "Remove Light", "Удаление источника света будет реализовано позже");
    }

    private void applyTransformations(String scaleX, String scaleY, String scaleZ,
                                      String rotX, String rotY, String rotZ,
                                      String posX, String posY, String posZ) {
        if (currentModelContainer == null) {
            ErrorHandler.showWarning("Трансформации", "Нет выделенной модели");
            return;
        }

        try {
            float sx = parseFloat(scaleX, 1.0f);
            float sy = parseFloat(scaleY, 1.0f);
            float sz = parseFloat(scaleZ, 1.0f);

            float rx = parseFloat(rotX, 0.0f);
            float ry = parseFloat(rotY, 0.0f);
            float rz = parseFloat(rotZ, 0.0f);

            float px = parseFloat(posX, 0.0f);
            float py = parseFloat(posY, 0.0f);
            float pz = parseFloat(posZ, 0.0f);

            // Применяем трансформации к Placement текущего ModelContainer
            currentModelContainer.getPlacement().setPlacement(sx, sy, sz, rx, ry, rz, px, py, pz);

            // Обновляем поля после применения
            updateTransformFields();
            render();

            statusBar.setStatus("Трансформации применены к '" + currentModelContainer.getName() +
                    "': S(" + formatFloat(sx, 2) + "," + formatFloat(sy, 2) + "," + formatFloat(sz, 2) +
                    ") R(" + formatFloat(rx, 1) + "," + formatFloat(ry, 1) + "," + formatFloat(rz, 1) +
                    ") P(" + formatFloat(px, 2) + "," + formatFloat(py, 2) + "," + formatFloat(pz, 2) + ")");

        } catch (NumberFormatException e) {
            ErrorHandler.showError("Ошибка ввода", "Некорректные числовые значения", e);
        }
    }

    private float parseFloat(String value, float defaultValue) {
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        try {
            return Float.parseFloat(value);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private void recalculateNormals() {
        if (currentModelContainer == null || currentModelContainer.getModel() == null) return;

        try {
            // 60° — обычный вариант. Если хочешь "без граней вообще" — поставь 180.
            ru.vsu.cs.geometry.Normals.recomputeSmoothNormalsWelded(
                    currentModelContainer.getModel(),
                    60.0f,
                    1e-5f
            );
            statusBar.setStatus("Нормали пересчитаны (smooth + weld)");
            render();
        } catch (Exception e) {
            ErrorHandler.showError("Нормали", "Не удалось пересчитать нормали", e);
        }
    }



    private void render() {
        GraphicsContext gc = renderCanvas.getGraphicsContext2D();

        int w = (int) renderCanvas.getWidth();
        int h = (int) renderCanvas.getHeight();
        if (w <= 0 || h <= 0) return;

        // обычный ZBuffer под экран
        if (zBuffer == null || zBuffer.getWidth() != w || zBuffer.getHeight() != h) {
            zBuffer = new ru.vsu.cs.render.ZBuffer(w, h);
        }

        if (ssaaEnabled) {
            int factor = 2;

            if (ssaa == null || ssaa.getOutW() != w || ssaa.getOutH() != h || ssaa.getFactor() != factor) {
                ssaa = new ru.vsu.cs.render.SupersampleBuffer(w, h, factor);
            } else {
                ssaa.clear(0xFFFFFFFF);
            }

            // рисуем в SSAA (заливка + сетка + z)
            RenderEngine.renderSceneSSAA(
                    gc,
                    ssaa,
                    currentCamera,
                    scene3D,
                    w, h,
                    wireframeEnabled,
                    textureEnabled,
                    lightingEnabled
            );

            // выводим на экран
            gc.clearRect(0, 0, w, h);
            ssaa.resolveTo(gc.getPixelWriter());

            // оси рисуем поверх (иначе ssaa их затрет)
            RenderEngine.renderAxes(gc, currentCamera, w, h);

        } else {
            // обычный путь
            RenderEngine.renderScene(
                    gc,
                    currentCamera,
                    scene3D,
                    w, h,
                    zBuffer,
                    wireframeEnabled,
                    textureEnabled,
                    lightingEnabled
            );
        }
    }




    private void setupEventHandlers() {
        this.widthProperty().addListener((obs, oldVal, newVal) -> {
            double w = Math.max(1, newVal.doubleValue() - 350);
            renderCanvas.setWidth(w);

            currentCamera.setAspectRatio(getAspectRatio());

            // ВАЖНО: пересоздаём ZBuffer под новый размер
            zBuffer = new ZBuffer((int) renderCanvas.getWidth(), (int) renderCanvas.getHeight());

            render();
        });

        this.heightProperty().addListener((obs, oldVal, newVal) -> {
            double h = Math.max(1, newVal.doubleValue() - 100);
            renderCanvas.setHeight(h);

            currentCamera.setAspectRatio(getAspectRatio());

            // ВАЖНО: пересоздаём ZBuffer под новый размер
            zBuffer = new ZBuffer((int) renderCanvas.getWidth(), (int) renderCanvas.getHeight());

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
                lookAtAxes();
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

    private void lookAtAxes() {
        boolean lookAt = keys.getOrDefault(KeyCode.ALT, false);
        if (lookAt) {
            if (keys.getOrDefault(KeyCode.X, false)) currentCamera.lookAtX();
            if (keys.getOrDefault(KeyCode.Y, false)) currentCamera.lookAtY();
            if (keys.getOrDefault(KeyCode.Z, false)) currentCamera.lookAtZ();
        }
        render();
    }

    private void handleKeyEvent() {
        if (currentModelContainer == null) return;

        float delta = Config.placementScaleDelta;

        boolean scale = keys.getOrDefault(KeyCode.S, false);
        boolean rotate = keys.getOrDefault(KeyCode.R, false);
        boolean translate = keys.getOrDefault(KeyCode.T, false);

        int dir = 0;
        if (keys.getOrDefault(KeyCode.UP, false)) dir = 1;
        if (keys.getOrDefault(KeyCode.DOWN, false)) dir = -1;

        if (dir == 0) return;

        if (scale) {
            if (!keys.getOrDefault(KeyCode.X, false) && !keys.getOrDefault(KeyCode.Y, false) && !keys.getOrDefault(KeyCode.Z, false)) currentModelContainer.getPlacement().addScale(dir * delta);
            if (keys.getOrDefault(KeyCode.X, false)) currentModelContainer.getPlacement().addScaleToX(dir * delta);
            if (keys.getOrDefault(KeyCode.Y, false)) currentModelContainer.getPlacement().addScaleToY(dir * delta);
            if (keys.getOrDefault(KeyCode.Z, false)) currentModelContainer.getPlacement().addScaleToZ(dir * delta);
        }

        if (rotate) {
            float rotDelta = Config.placementRotationDelta;
            if (keys.getOrDefault(KeyCode.X, false)) currentModelContainer.getPlacement().addRotationToX(dir * rotDelta);
            if (keys.getOrDefault(KeyCode.Y, false)) currentModelContainer.getPlacement().addRotationToY(dir * rotDelta);
            if (keys.getOrDefault(KeyCode.Z, false)) currentModelContainer.getPlacement().addRotationToZ(dir * rotDelta);
        }

        if (translate) {
            float moveDelta = Config.placementTranslationDelta;
            if (keys.getOrDefault(KeyCode.X, false)) currentModelContainer.getPlacement().addTranslationToX(dir * moveDelta);
            if (keys.getOrDefault(KeyCode.Y, false)) currentModelContainer.getPlacement().addTranslationToY(dir * moveDelta);
            if (keys.getOrDefault(KeyCode.Z, false)) currentModelContainer.getPlacement().addTranslationToZ(dir * moveDelta);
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
                currentCamera.zoomToCursor(zoomDelta, mouseX - 320, mouseY, width, height);
                render();
            }
            event.consume();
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
        modelsList.getItems().clear();
        for (ModelContainer container : scene3D.getModelContainers()) {
            Model model = container.getModel();
            String item = container.getName() + ": " +
                    model.vertices.size() + " вершин, " +
                    model.polygons.size() + " полигонов";
            modelsList.getItems().add(item);
        }

        if (!modelsList.getItems().isEmpty()) {
            modelsList.getSelectionModel().select(modelsList.getItems().size() - 1);
        }
    }

    private void updateTransformFields() {
        if (currentModelContainer != null && currentModelContainer.getPlacement() != null) {
            Placement placement = currentModelContainer.getPlacement();

            try {
                // Получаем векторы из Placement
                ru.vsu.cs.math.Vector3f scaleVec = placement.getS();
                ru.vsu.cs.math.Vector3f rotationVec = placement.getR();
                ru.vsu.cs.math.Vector3f positionVec = placement.getT();

                // Устанавливаем значения масштабирования
                scaleXField.setText(formatFloat(scaleVec.getX(), 2));
                scaleYField.setText(formatFloat(scaleVec.getY(), 2));
                scaleZField.setText(formatFloat(scaleVec.getZ(), 2));

                // Устанавливаем значения вращения
                rotXField.setText(formatFloat(rotationVec.getX(), 1));
                rotYField.setText(formatFloat(rotationVec.getY(), 1));
                rotZField.setText(formatFloat(rotationVec.getZ(), 1));

                // Устанавливаем значения позиции
                posXField.setText(formatFloat(positionVec.getX(), 2));
                posYField.setText(formatFloat(positionVec.getY(), 2));
                posZField.setText(formatFloat(positionVec.getZ(), 2));

                statusBar.setStatus("Загружены трансформации модели: " +
                        currentModelContainer.getName());

            } catch (Exception e) {
                resetTransformFields();
                ErrorHandler.showError("Ошибка обновления",
                        "Не удалось обновить поля трансформаций", e);
            }
        } else {
            resetTransformFields();
            if (scene3D.getModelContainers().isEmpty()) {
                statusBar.setStatus("Нет загруженных моделей");
            } else {
                statusBar.setStatus("Выберите модель для редактирования трансформаций");
            }
        }
    }

    private String formatFloat(float value, int decimalPlaces) {
        if (Math.abs(value) < 0.0001f) {
            value = 0.0f;
        }

        String format = "%." + decimalPlaces + "f";
        return String.format(format, value).replace(",", ".");
    }

    private void resetTransformFields() {
        scaleXField.setText("1.00");
        scaleYField.setText("1.00");
        scaleZField.setText("1.00");

        rotXField.setText("0.0");
        rotYField.setText("0.0");
        rotZField.setText("0.0");

        posXField.setText("0.00");
        posYField.setText("0.00");
        posZField.setText("0.00");
    }

    private void removeSelectedModel() {
        int selectedIndex = modelsList.getSelectionModel().getSelectedIndex();
        if (selectedIndex >= 0 && selectedIndex < scene3D.getModelContainers().size()) {
            ModelContainer containerToRemove = scene3D.getModelContainers().get(selectedIndex);
            scene3D.removeModelContainer(containerToRemove);

            if (currentModelContainer == containerToRemove) {
                currentModelContainer = null;
                updateTransformFields();
            }

            updateModelsList();
            render();
            statusBar.setStatus("Модель удалена: " + containerToRemove.getName());
        } else {
            ErrorHandler.showWarning("Удаление", "Выберите модель для удаления");
        }
    }

    private void clearAllModels() {
        scene3D.clear();
        currentModelContainer = null;
        updateTransformFields();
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