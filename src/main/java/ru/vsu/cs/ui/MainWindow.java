package ru.vsu.cs.ui;

import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.*;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.stage.FileChooser;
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
    private Placement placement = new Placement();
    private HashMap<KeyCode, Boolean> keys = new HashMap<>();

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
        scrollPane.setPrefWidth(300);
        scrollPane.setFitToWidth(true);

        return scrollPane;
    }

    private TitledPane createObjectsPane() {
        VBox objectsBox = new VBox(10);

        Label modelsLabel = new Label("Модели:");
        modelsList = new ListView<>();
        modelsList.setPrefHeight(150);

        HBox modelButtons = new HBox(5);
        Button addModelBtn = new Button("+");
        addModelBtn.setOnAction(e -> openModel());

        Button removeModelBtn = new Button("-");
        removeModelBtn.setOnAction(e -> removeSelectedModel());

        Button addTextureBtn = new Button("Текстура");
        addTextureBtn.setOnAction(e -> addTextureToModel());

        Button removeTextureBtn = new Button("Убрать текстуру");
        removeTextureBtn.setOnAction(e -> removeTextureFromModel());

        modelButtons.getChildren().addAll(addModelBtn, removeModelBtn, addTextureBtn, removeTextureBtn);

        objectsBox.getChildren().addAll(modelsLabel, modelsList, modelButtons);

        return new TitledPane("Объекты", objectsBox);
    }

    private TitledPane createCamerasPane() {
        VBox camerasBox = new VBox(10);

        // Список камер
        Label camerasLabel = new Label("Камеры:");
        ComboBox<String> camerasCombo = new ComboBox<>();
        camerasCombo.getItems().addAll("Камера 1", "Камера 2");
        camerasCombo.setValue("Камера 1");

        // Параметры камеры
        GridPane cameraParams = new GridPane();
        cameraParams.setHgap(5);
        cameraParams.setVgap(5);

        // Позиция (eye)
        cameraParams.add(new Label("Позиция:"), 0, 0);
        TextField eyeX = new TextField("0");
        TextField eyeY = new TextField("0");
        TextField eyeZ = new TextField("5");
        HBox eyeBox = new HBox(5, eyeX, eyeY, eyeZ);
        cameraParams.add(eyeBox, 1, 0);

        // Направление (target)
        cameraParams.add(new Label("Направление:"), 0, 1);
        TextField targetX = new TextField("0");
        TextField targetY = new TextField("0");
        TextField targetZ = new TextField("0");
        HBox targetBox = new HBox(5, targetX, targetY, targetZ);
        cameraParams.add(targetBox, 1, 1);

        // Кнопки управления камерами
        HBox cameraButtons = new HBox(5);
        Button addCameraBtn = new Button("Добавить камеру");
        addCameraBtn.setOnAction(e -> addCamera());

        Button removeCameraBtn = new Button("Удалить камеру");
        removeCameraBtn.setOnAction(e -> removeCamera());

        cameraButtons.getChildren().addAll(addCameraBtn, removeCameraBtn);

        camerasBox.getChildren().addAll(camerasLabel, camerasCombo, cameraParams, cameraButtons);

        return new TitledPane("Камеры", camerasBox);
    }

    private TitledPane createLightingPane() {
        VBox lightingBox = new VBox(10);

        // Список источников света
        Label lightsLabel = new Label("Источники света:");
        ListView<String> lightsList = new ListView<>();
        lightsList.setPrefHeight(100);

        // Параметры света
        GridPane lightParams = new GridPane();
        lightParams.setHgap(5);
        lightParams.setVgap(5);

        lightParams.add(new Label("Направление:"), 0, 0);
        TextField lightX = new TextField("0");
        TextField lightY = new TextField("1");
        TextField lightZ = new TextField("1");
        HBox lightDirBox = new HBox(5, lightX, lightY, lightZ);
        lightParams.add(lightDirBox, 1, 0);

        // Кнопки управления
        HBox lightButtons = new HBox(5);
        Button addLightBtn = new Button("Добавить свет");
        addLightBtn.setOnAction(e -> addLightSource());

        Button removeLightBtn = new Button("Удалить свет");
        removeLightBtn.setOnAction(e -> removeLightSource());

        lightButtons.getChildren().addAll(addLightBtn, removeLightBtn);

        lightingBox.getChildren().addAll(lightsLabel, lightsList, lightParams, lightButtons);

        return new TitledPane("Освещение", lightingBox);
    }

    private TitledPane createTransformationsPane() {
        VBox transformBox = new VBox(10);

        GridPane transformGrid = new GridPane();
        transformGrid.setHgap(5);
        transformGrid.setVgap(5);

        // Масштабирование
        transformGrid.add(new Label("Масштаб:"), 0, 0);
        TextField scaleX = new TextField("1.0");
        TextField scaleY = new TextField("1.0");
        TextField scaleZ = new TextField("1.0");
        HBox scaleBox = new HBox(5, scaleX, scaleY, scaleZ);
        transformGrid.add(scaleBox, 1, 0);

        // Вращение
        transformGrid.add(new Label("Вращение:"), 0, 1);
        TextField rotX = new TextField("0");
        TextField rotY = new TextField("0");
        TextField rotZ = new TextField("0");
        HBox rotBox = new HBox(5, new Label("X:"), rotX, new Label("Y:"), rotY, new Label("Z:"), rotZ);
        transformGrid.add(rotBox, 1, 1);

        // Позиция
        transformGrid.add(new Label("Позиция:"), 0, 2);
        TextField posX = new TextField("0");
        TextField posY = new TextField("0");
        TextField posZ = new TextField("0");
        HBox posBox = new HBox(5, new Label("X:"), posX, new Label("Y:"), posY, new Label("Z:"), posZ);
        transformGrid.add(posBox, 1, 2);

        // Кнопки применения трансформаций
        HBox transformButtons = new HBox(5);
        Button applyTransformBtn = new Button("Применить");
        applyTransformBtn.setOnAction(e -> applyTransformations(scaleX.getText(), scaleY.getText(), scaleZ.getText(),
                rotX.getText(), rotY.getText(), rotZ.getText(),
                posX.getText(), posY.getText(), posZ.getText()));

        Button recalcNormalsBtn = new Button("Пересчитать нормали");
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
            // Парсим значения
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
            placement.setPlacement(sx,  sy, sz, rx, ry, rz, px, py, pz);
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
                RenderEngine.render(gc, currentCamera, model,
                        (int)renderCanvas.getWidth(),
                        (int)renderCanvas.getHeight(), placement);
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
        // Делаем окно фокусируемым
        this.setFocusTraversable(true);
        this.requestFocus();

        this.setOnKeyPressed(keyEvent -> {
            System.out.println("Зажата");
            KeyCode code = keyEvent.getCode();
            keys.put(code, true);
            handleKeyEvent(keyEvent);
        });

        this.setOnKeyReleased(keyEvent -> {

            KeyCode code = keyEvent.getCode();
            keys.put(code, false);
        });
    }

    private void handleKeyEvent(KeyEvent e) {
        if (keys.getOrDefault(KeyCode.ALT, false)) {
            if (keys.getOrDefault(KeyCode.X, false)) {
                currentCamera.lookAtX();
            }
            else if (keys.getOrDefault(KeyCode.Y, false)) {
                currentCamera.lookAtY();
            }
            else if (keys.getOrDefault(KeyCode.Z, false)) {
                currentCamera.lookAtZ();
            }
            render();
        }
        else if (keys.getOrDefault(KeyCode.S, false)) {
            if (keys.getOrDefault(KeyCode.X, false)) {
                if (keys.getOrDefault(KeyCode.UP, false)) {

                }
                else {

                }
                currentCamera.lookAtX();
            }
            else if (keys.getOrDefault(KeyCode.Y, false)) {
                currentCamera.lookAtY();
            }
            else if (keys.getOrDefault(KeyCode.Z, false)) {
                currentCamera.lookAtZ();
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