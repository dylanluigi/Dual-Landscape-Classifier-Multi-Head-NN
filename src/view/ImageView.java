package view;

/**
 * Vista principal de l'aplicació de classificació d'imatges amb xarxa neuronal.
 * Aquesta classe gestiona tota la interfície d'usuari utilitzant JavaFX, incloent:
 * - Panell de control per carregar i processar imatges
 * - Configuració de paràmetres d'entrenament i optimització
 * - Visualització de resultats i informació d'imatges
 * - Panell d'informació detallada amb anàlisi de colors HSV
 * 
 * @author Sistema de Classificació d'Imatges
 * @version 2.0
 * @since 1.0
 */

import controller.ImageController;
import model.data.ImageData;
import model.data.ClassificationResult;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.shape.Rectangle;
import javafx.scene.effect.DropShadow;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.awt.image.ColorModel;
import java.awt.image.Raster;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.util.List;

public class ImageView {
    
    // ========== CONSTANTS I CONFIGURACIÓ ==========
    
    /** Amplada mínima del panell esquerre de controls */
    private static final int LEFT_PANEL_WIDTH = 320;
    
    /** Amplada del panell dret d'informació d'imatges */
    private static final int RIGHT_PANEL_WIDTH = 350;
    
    /** Amplada de la finestra principal */
    private static final int MAIN_WINDOW_WIDTH = 1300;
    
    /** Alçada de la finestra principal */
    private static final int MAIN_WINDOW_HEIGHT = 900;
    
    // ========== COMPONENTS PRINCIPALS DE LA INTERFÍCIE ==========
    
    /** Controlador principal que gestiona la lògica de l'aplicació */
    private ImageController controller;
    
    /** Finestra principal de l'aplicació JavaFX */
    private Stage primaryStage;
    
    // ========== COMPONENTS PRINCIPALS DEL LAYOUT ==========
    
    /** Panell principal amb layout BorderPane */
    private BorderPane mainPane;
    
    /** Panell esquerre amb controls i configuració */
    private VBox leftPanel;
    
    /** Panell dret amb informació d'imatges */
    private VBox rightPanel;
    
    /** Panell central amb pestanyes d'informació */
    private TabPane centerTabPane;
    
    // ========== COMPONENTS D'ESTAT I PROGRÉS ==========
    
    /** Etiqueta d'estat de l'aplicació */
    private Label statusLabel;
    
    /** Barra de progrés per operacions llargues */
    private ProgressBar progressBar;
    
    /** Etiqueta descriptiva del progrés actual */
    private Label progressLabel;
    
    /** Diàleg de progrés (actualment no utilitzat) */
    private Alert progressDialog;
    
    // ========== BOTONS DE CONTROL PRINCIPALS ==========
    
    /** Botó per carregar imatges des del sistema de fitxers */
    private Button loadImagesBtn;
    
    /** Botó per processar les imatges carregades */
    private Button processImagesBtn;
    
    /** Botó per iniciar l'entrenament de la xarxa neuronal */
    private Button trainNetworkBtn;
    
    /** Botó per classificar una imatge individual */
    private Button classifyImageBtn;
    
    /** Botó per guardar el model entrenat */
    private Button saveModelBtn;
    
    /** Botó per carregar un model prèviament guardat */
    private Button loadModelBtn;
    
    // ========== OPCIONS D'EXTRACCIÓ DE CARACTERÍSTIQUES ==========
    
    /** Opció per utilitzar histograma HSV (256 característiques) */
    private RadioButton hsvFeaturesRadio;
    
    /** Opció per utilitzar 9 colors bàsics (9 característiques) */
    private RadioButton colorFeaturesRadio;
    
    /** Grup d'opcions mutuament exclusives per tipus de característiques */
    private ToggleGroup featureGroup;
    
    // ========== PARÀMETRES D'ENTRENAMENT ==========
    
    /** Camp de text per especificar el nombre d'èpoques */
    private TextField epochsField;
    
    /** Camp de text per especificar la mida del lot */
    private TextField batchSizeField;
    
    /** Camp de text per especificar la taxa d'aprenentatge */
    private TextField learningRateField;
    
    // ========== CONTROLS D'OPTIMITZACIÓ ==========
    
    /** Checkbox per activar dropout (regularització) */
    private CheckBox enableDropoutCheck;
    
    /** Checkbox per activar aturada anticipada */
    private CheckBox enableEarlyStoppingCheck;
    
    /** Checkbox per activar divisió de validació */
    private CheckBox enableValidationSplitCheck;
    
    /** Checkbox per activar augment de dades */
    private CheckBox enableDataAugmentationCheck;
    
    /** Checkbox per activar monitorització per cap de xarxa */
    private CheckBox enablePerHeadMonitoringCheck;
    
    /** Checkbox per activar programació de taxa d'aprenentatge */
    private CheckBox enableLRSchedulingCheck;
    
    /** Checkbox per activar ponderació de classes */
    private CheckBox enableClassWeightingCheck;
    
    /** Slider per ajustar la taxa de dropout */
    private Slider dropoutRateSlider;
    
    /** Etiqueta que mostra el valor actual del dropout */
    private Label dropoutRateLabel;
    
    /** ComboBox per seleccionar l'estratègia d'entrenament */
    private ComboBox<String> trainingStrategyCombo;
    
    // ========== CONTROLS AVANÇATS ==========
    
    /** Checkbox mestre per activar/desactivar totes les optimitzacions */
    private CheckBox enableAllOptimizationsCheck;
    
    // ========== ÀREES D'INFORMACIÓ I RESULTATS ==========
    
    /** Àrea de text amb resum de les imatges carregades */
    private TextArea imagesSummaryArea;
    
    /** Àrea de text amb resum del processament */
    private TextArea processingSummaryArea;
    
    /** Àrea de text amb resum de l'entrenament */
    private TextArea trainingSummaryArea;
    
    /** Llista de resultats de classificació */
    private ListView<String> classificationResultsList;
    
    /** Vista d'imatge per mostrar la imatge seleccionada */
    private javafx.scene.image.ImageView selectedImageView;
    
    // ========== PANELL D'INFORMACIÓ D'IMATGE ==========
    
    /** Panell principal d'informació d'imatge */
    private VBox imageInfoPanel;
    
    /** Etiqueta amb el nom de la imatge */
    private Label imageNameLabel;
    
    /** Etiqueta amb les dimensions de la imatge */
    private Label imageSizeLabel;
    
    /** Etiqueta amb el format de la imatge */
    private Label imageFormatLabel;
    
    /** Àrea de text amb valors HSV detallats */
    private TextArea hsvValuesArea;
    
    /** Àrea de text amb anàlisi cromàtic */
    private TextArea colorAnalysisArea;
    
    /** Barra de progrés per mostrar la tonalitat mitjana */
    private ProgressBar hueBar;
    
    /** Barra de progrés per mostrar la saturació mitjana */
    private ProgressBar saturationBar;
    
    /** Barra de progrés per mostrar la brillantor mitjana */
    private ProgressBar brightnessBar;
    
    /** Etiqueta amb el valor numèric de la tonalitat */
    private Label hueLabel;
    
    /** Etiqueta amb el valor numèric de la saturació */
    private Label saturationLabel;
    
    /** Etiqueta amb el valor numèric de la brillantor */
    private Label brightnessLabel;
    
    // ========== DADES ==========
    
    /** Llista observable dels resultats de classificació per mostrar a la UI */
    private ObservableList<String> classificationResults;
    
    /**
     * Constructor de la vista principal.
     * Inicialitza tots els components de la interfície d'usuari i configura el layout.
     * 
     * @param primaryStage Finestra principal de JavaFX on es mostrarà la interfície
     */
    public ImageView(Stage primaryStage) {
        this.primaryStage = primaryStage;
        this.classificationResults = FXCollections.observableArrayList();
        initializeUI(); // Inicialitza tots els components de la UI
    }
    
    /**
     * Inicialitza tots els components de la interfície d'usuari.
     * Crea els panells principals, configura el layout, aplica els estils CSS
     * i estableix les configuracions inicials de la finestra.
     */
    private void initializeUI() {
        mainPane = new BorderPane();
        
        // Crear les seccions principals de la interfície
        createLeftPanel();   // Panell de controls i configuració
        createCenterPanel(); // Panell central amb pestanyes d'informació
        createRightPanel();  // Panell d'informació d'imatge
        createBottomPanel(); // Panell inferior amb estat i progrés
        
        // Muntar el layout principal utilitzant BorderPane
        mainPane.setLeft(leftPanel);
        mainPane.setCenter(centerTabPane);
        mainPane.setRight(rightPanel);
        mainPane.setBottom(createBottomPanel());
        
        // Crear l'escena amb les dimensions especificades
        Scene scene = new Scene(mainPane, MAIN_WINDOW_WIDTH, MAIN_WINDOW_HEIGHT);
        
        // Aplicar estils CSS si estan disponibles
        try {
            String cssPath = getClass().getResource("/styles/application.css").toExternalForm();
            scene.getStylesheets().add(cssPath);
        } catch (Exception e) {
            System.out.println("Fitxer CSS no trobat, utilitzant estils per defecte");
        }
        
        // Configurar la finestra principal
        primaryStage.setTitle("Classificador d'Imatges amb Xarxa Neuronal");
        primaryStage.setScene(scene);
        
        // Configurar el tancament de l'aplicació per alliberar recursos
        primaryStage.setOnCloseRequest(e -> {
            if (controller != null) {
                controller.shutdown(); // Aturar processos en segon pla
            }
        });
        
        // Inicialment desactivar funcions que requereixen imatges carregades/processades
        enableProcessingFeatures(false);    // Desactivar processament fins carregar imatges
        enableTrainingFeatures(false);      // Desactivar entrenament fins processar imatges
        enableTrainedModelFeatures(false);  // Desactivar classificació fins entrenar model
    }
    
    /**
     * Crea el panell esquerre amb controls i configuració.
     * Inclou botons principals, opcions d'extracció de característiques,
     * paràmetres d'entrenament i opcions d'optimització.
     */
    private void createLeftPanel() {
        leftPanel = new VBox(10);
        leftPanel.setPadding(new Insets(10));
        leftPanel.setPrefWidth(LEFT_PANEL_WIDTH);
        // Aplicar gradient de fons i vora dreta
        leftPanel.setStyle("-fx-background-color: linear-gradient(to bottom, #f8f9fa, #e9ecef); -fx-border-color: #dee2e6; -fx-border-width: 0 1 0 0;");
        
        // Crear contingut desplacable per acomodar tots els controls
        ScrollPane scrollPane = new ScrollPane();
        VBox content = new VBox(8);
        content.setPadding(new Insets(5));
        scrollPane.setContent(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        
        // Títol principal amb estil modern
        Label titleLabel = new Label("Classificació d'Imatges");
        titleLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #2c3e50; -fx-padding: 10 0;");
        
        // Crear botons principals de control del flux de treball
        
        // Botó per carregar imatges del sistema de fitxers
        loadImagesBtn = new Button("Carregar Imatges");
        loadImagesBtn.setPrefWidth(280);
        loadImagesBtn.getStyleClass().add("primary-button"); // Estil blau per acció principal
        loadImagesBtn.setOnAction(e -> handleLoadImages());
        
        // Botó per processar les imatges carregades (extracció de característiques)
        processImagesBtn = new Button("Processar Imatges");
        processImagesBtn.setPrefWidth(280);
        processImagesBtn.getStyleClass().add("secondary-button"); // Estil gris per acció secundària
        processImagesBtn.setOnAction(e -> handleProcessImages());
        
        // Botó per iniciar l'entrenament de la xarxa neuronal
        trainNetworkBtn = new Button("Entrenar Xarxa");
        trainNetworkBtn.setPrefWidth(280);
        trainNetworkBtn.getStyleClass().add("success-button"); // Estil verd per èxit
        trainNetworkBtn.setOnAction(e -> handleTrainNetwork());
        
        // Opcions d'extracció de característiques amb estil modern
        Label featureLabel = new Label("Extracció de Característiques:");
        featureLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #495057;");
        
        // Grup d'opcions mutuament exclusives per al tipus de característiques
        featureGroup = new ToggleGroup();
        
        // Opció 1: Histograma HSV - Més detallat, millor per imatges complexes
        hsvFeaturesRadio = new RadioButton("Histograma HSV (256 característiques)");
        hsvFeaturesRadio.setToggleGroup(featureGroup);
        hsvFeaturesRadio.setStyle("-fx-font-size: 12px; -fx-text-fill: #495057;");
        
        // Opció 2: 9 colors bàsics - Més simple, ràpid i efectiu per classificació general
        colorFeaturesRadio = new RadioButton("9 Colors Bàsics (9 característiques)");
        colorFeaturesRadio.setToggleGroup(featureGroup);
        colorFeaturesRadio.setSelected(true); // Per defecte: 9 colors (més ràpid)
        colorFeaturesRadio.setStyle("-fx-font-size: 12px; -fx-text-fill: #495057;");
        
        // Crear configuració amb pestanyes
        TabPane configTabs = new TabPane();
        configTabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        configTabs.setPrefHeight(400);
        
        // Pestanya bàsica
        Tab basicTab = new Tab("Bàsic");
        VBox basicContent = createBasicTab();
        basicTab.setContent(basicContent);
        
        // Pestanya d'entrenament
        Tab trainingTab = new Tab("Entrenament");
        VBox trainingContent = createTrainingTab();
        trainingTab.setContent(trainingContent);
        
        // Pestanya d'optimització
        Tab optimizationTab = new Tab("Optimització");
        VBox optimizationContent = createOptimizationTab();
        optimizationTab.setContent(optimizationContent);
        
        configTabs.getTabs().addAll(basicTab, trainingTab, optimizationTab);
        
        // Secció de botons d'acció
        VBox actionSection = new VBox(8);
        actionSection.setPadding(new Insets(10));
        
        Label actionsLabel = new Label("Accions");
        actionsLabel.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        
        VBox actionButtons = new VBox(8);
        
        classifyImageBtn = new Button("Classificar Imatge");
        classifyImageBtn.setPrefWidth(280);
        classifyImageBtn.getStyleClass().add("classify-button");
        classifyImageBtn.setOnAction(e -> handleClassifyImage());
        
        Separator separator = new Separator();
        separator.setStyle("-fx-background-color: #dee2e6;");
        
        saveModelBtn = new Button("Guardar Model");
        saveModelBtn.setPrefWidth(280);
        saveModelBtn.getStyleClass().add("secondary-button");
        saveModelBtn.setOnAction(e -> handleSaveModel());
        
        loadModelBtn = new Button("Carregar Model");
        loadModelBtn.setPrefWidth(280);
        loadModelBtn.getStyleClass().add("secondary-button");
        loadModelBtn.setOnAction(e -> handleLoadModel());
        
        actionButtons.getChildren().addAll(classifyImageBtn, separator, saveModelBtn, loadModelBtn);
        actionSection.getChildren().addAll(actionsLabel, actionButtons);
        
        content.getChildren().addAll(
            titleLabel,
            new Separator(),
            loadImagesBtn,
            processImagesBtn,
            featureLabel,
            hsvFeaturesRadio,
            colorFeaturesRadio,
            new Separator(),
            configTabs,
            new Separator(),
            trainNetworkBtn
        );
        
        scrollPane.setContent(content);
        leftPanel.getChildren().addAll(scrollPane, actionSection);
    }
    
    private VBox createBasicTab() {
        VBox basicContent = new VBox(8);
        basicContent.setPadding(new Insets(10));
        
        // Estratègia d'entrenament
        Label strategyLabel = new Label("Estratègia:");
        strategyLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #495057;");
        
        trainingStrategyCombo = new ComboBox<>();
        trainingStrategyCombo.getItems().addAll("bàsica", "lleugera", "moderada", "agressiva");
        trainingStrategyCombo.setValue("moderada");
        trainingStrategyCombo.setPrefWidth(200);
        trainingStrategyCombo.setStyle("-fx-font-size: 11px;");
        
        // Commutador mestre d'optimització
        enableAllOptimizationsCheck = new CheckBox("Activar Totes les Optimitzacions");
        enableAllOptimizationsCheck.setSelected(true);
        enableAllOptimizationsCheck.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #28a745;");
        enableAllOptimizationsCheck.setOnAction(e -> updateOptimizationToggles());
        
        basicContent.getChildren().addAll(
            strategyLabel,
            trainingStrategyCombo,
            new Separator(),
            enableAllOptimizationsCheck
        );
        
        return basicContent;
    }
    
    private VBox createTrainingTab() {
        VBox trainingContent = new VBox(8);
        trainingContent.setPadding(new Insets(10));
        
        // Paràmetres d'entrenament
        Label paramsLabel = new Label("Paràmetres:");
        paramsLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #495057;");
        
        // Layout compacte de paràmetres
        GridPane paramGrid = new GridPane();
        paramGrid.setHgap(5);
        paramGrid.setVgap(5);
        
        Label epochsLabel = new Label("Èpoques:");
        epochsLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #495057;");
        epochsField = new TextField("200");
        epochsField.setPrefWidth(90);
        epochsField.setStyle("-fx-font-size: 12px; -fx-border-color: #ced4da; -fx-border-radius: 4;");
        
        Label batchLabel = new Label("Lot:");
        batchLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #495057;");
        batchSizeField = new TextField("16");
        batchSizeField.setPrefWidth(90);
        batchSizeField.setStyle("-fx-font-size: 12px; -fx-border-color: #ced4da; -fx-border-radius: 4;");
        
        Label learningRateLabel = new Label("Taxa Apren.:");
        learningRateLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #495057;");
        learningRateField = new TextField("0.003");
        learningRateField.setPrefWidth(90);
        learningRateField.setStyle("-fx-font-size: 12px; -fx-border-color: #ced4da; -fx-border-radius: 4;");
        
        paramGrid.add(epochsLabel, 0, 0);
        paramGrid.add(epochsField, 1, 0);
        paramGrid.add(batchLabel, 0, 1);
        paramGrid.add(batchSizeField, 1, 1);
        paramGrid.add(learningRateLabel, 0, 2);
        paramGrid.add(learningRateField, 1, 2);
        
        trainingContent.getChildren().addAll(
            paramsLabel,
            paramGrid
        );
        
        return trainingContent;
    }
    
    private VBox createOptimizationTab() {
        VBox optimizationContent = new VBox(6);
        optimizationContent.setPadding(new Insets(10));
        
        // Optimitzacions principals
        Label coreLabel = new Label("Nucli:");
        coreLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #495057;");
        
        enableDropoutCheck = new CheckBox("Dropout");
        enableDropoutCheck.setSelected(true);
        enableDropoutCheck.setStyle("-fx-font-size: 12px; -fx-text-fill: #495057;");
        
        // Slider compacte de taxa de dropout
        HBox dropoutBox = new HBox(5);
        dropoutBox.setAlignment(Pos.CENTER_LEFT);
        Label dropoutSliderLabel = new Label("Taxa:");
        dropoutSliderLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #6c757d;");
        dropoutRateSlider = new Slider(0.0, 0.3, 0.1);
        dropoutRateSlider.setPrefWidth(80);
        dropoutRateLabel = new Label("10%");
        dropoutRateLabel.setStyle("-fx-font-size: 10px;");
        dropoutRateSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            dropoutRateLabel.setText(String.format("%.0f%%", newVal.doubleValue() * 100));
        });
        dropoutBox.getChildren().addAll(dropoutSliderLabel, dropoutRateSlider, dropoutRateLabel);
        
        enableEarlyStoppingCheck = new CheckBox("Aturada Anticipada");
        enableEarlyStoppingCheck.setSelected(true);
        enableEarlyStoppingCheck.setStyle("-fx-font-size: 12px; -fx-text-fill: #495057;");
        
        enableValidationSplitCheck = new CheckBox("Divisió Validació");
        enableValidationSplitCheck.setSelected(true);
        enableValidationSplitCheck.setStyle("-fx-font-size: 12px; -fx-text-fill: #495057;");
        
        // Optimitzacions avançades
        Label advancedLabel = new Label("Avançat:");
        advancedLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #495057;");
        
        enableDataAugmentationCheck = new CheckBox("Augment Dades");
        enableDataAugmentationCheck.setSelected(true);
        enableDataAugmentationCheck.setStyle("-fx-font-size: 12px; -fx-text-fill: #495057;");
        
        enablePerHeadMonitoringCheck = new CheckBox("Monitor per Cap");
        enablePerHeadMonitoringCheck.setSelected(true);
        enablePerHeadMonitoringCheck.setStyle("-fx-font-size: 12px; -fx-text-fill: #495057;");
        
        enableLRSchedulingCheck = new CheckBox("Programa Taxa");
        enableLRSchedulingCheck.setSelected(false);
        enableLRSchedulingCheck.setStyle("-fx-font-size: 12px; -fx-text-fill: #495057;");
        
        enableClassWeightingCheck = new CheckBox("Pes Classes");
        enableClassWeightingCheck.setSelected(false);
        enableClassWeightingCheck.setStyle("-fx-font-size: 12px; -fx-text-fill: #495057;");
        
        optimizationContent.getChildren().addAll(
            coreLabel,
            enableDropoutCheck,
            dropoutBox,
            enableEarlyStoppingCheck,
            enableValidationSplitCheck,
            new Separator(),
            advancedLabel,
            enableDataAugmentationCheck,
            enablePerHeadMonitoringCheck,
            enableLRSchedulingCheck,
            enableClassWeightingCheck
        );
        
        return optimizationContent;
    }
    
    private void createCenterPanel() {
        centerTabPane = new TabPane();
        
        // Pestanya de resum d'imatges
        Tab imagesSummaryTab = new Tab("Imatges");
        imagesSummaryArea = new TextArea();
        imagesSummaryArea.setEditable(false);
        imagesSummaryArea.setPrefRowCount(10);
        imagesSummaryArea.getStyleClass().add("summary-area");
        imagesSummaryTab.setContent(new ScrollPane(imagesSummaryArea));
        
        // Pestanya de resum de processament
        Tab processingSummaryTab = new Tab("Processament");
        processingSummaryArea = new TextArea();
        processingSummaryArea.setEditable(false);
        processingSummaryArea.setPrefRowCount(10);
        processingSummaryArea.getStyleClass().add("summary-area");
        processingSummaryTab.setContent(new ScrollPane(processingSummaryArea));
        
        // Pestanya de resum d'entrenament
        Tab trainingSummaryTab = new Tab("Entrenament");
        trainingSummaryArea = new TextArea();
        trainingSummaryArea.setEditable(false);
        trainingSummaryArea.setPrefRowCount(10);
        trainingSummaryArea.getStyleClass().add("summary-area");
        trainingSummaryTab.setContent(new ScrollPane(trainingSummaryArea));
        
        // Pestanya de resultats de classificació
        Tab resultsTab = new Tab("Resultats");
        classificationResultsList = new ListView<>(classificationResults);
        classificationResultsList.setPrefHeight(300);
        classificationResultsList.getStyleClass().add("results-list");
        resultsTab.setContent(classificationResultsList);
        
        centerTabPane.getTabs().addAll(imagesSummaryTab, processingSummaryTab, trainingSummaryTab, resultsTab);
    }
    
    private void createRightPanel() {
        rightPanel = new VBox(15);
        rightPanel.setPadding(new Insets(15));
        rightPanel.setPrefWidth(350);
        rightPanel.setStyle("-fx-background-color: linear-gradient(to bottom, #f8f9fa, #e9ecef); -fx-border-color: #dee2e6; -fx-border-width: 0 0 0 1;");
        
        // Secció d'imatge
        Label imageLabel = new Label("Imatge Seleccionada");
        imageLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        
        // Contenidor d'imatge amb vora
        VBox imageContainer = new VBox(5);
        imageContainer.setStyle("-fx-background-color: white; -fx-border-color: #dee2e6; -fx-border-width: 2; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 10;");
        
        selectedImageView = new javafx.scene.image.ImageView();
        selectedImageView.setFitWidth(280);
        selectedImageView.setFitHeight(200);
        selectedImageView.setPreserveRatio(true);
        selectedImageView.setStyle("-fx-background-color: #f8f9fa;");
        
        imageContainer.getChildren().add(selectedImageView);
        
        // Crear el panell d'informació d'imatge
        createImageInfoPanel();
        
        // Crear contingut desplaçable
        ScrollPane rightScrollPane = new ScrollPane();
        VBox rightContent = new VBox(15);
        rightContent.getChildren().addAll(imageLabel, imageContainer, imageInfoPanel);
        rightScrollPane.setContent(rightContent);
        rightScrollPane.setFitToWidth(true);
        rightScrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        rightScrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        rightScrollPane.setStyle("-fx-background-color: transparent;");
        
        rightPanel.getChildren().add(rightScrollPane);
    }
    
    private void createImageInfoPanel() {
        imageInfoPanel = new VBox(10);
        imageInfoPanel.setStyle("-fx-background-color: white; -fx-border-color: #dee2e6; -fx-border-width: 2; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 15;");
        
        Label infoTitle = new Label("Informació de la Imatge");
        infoTitle.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        
        // Informació bàsica d'imatge
        VBox basicInfo = new VBox(5);
        imageNameLabel = new Label("Nom: -");
        imageNameLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #495057;");
        
        imageSizeLabel = new Label("Mida: -");
        imageSizeLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #495057;");
        
        imageFormatLabel = new Label("Format: -");
        imageFormatLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #495057;");
        
        basicInfo.getChildren().addAll(imageNameLabel, imageSizeLabel, imageFormatLabel);
        
        // Secció d'anàlisi de color
        Label colorTitle = new Label("Anàlisi de Color");
        colorTitle.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #495057; -fx-padding: 10 0 5 0;");
        
        // Barres HSV
        VBox hsvBars = new VBox(8);
        
        // Barra de tonalitat
        HBox hueBox = new HBox(8);
        hueBox.setAlignment(Pos.CENTER_LEFT);
        Label hueTitle = new Label("Tonalitat:");
        hueTitle.setStyle("-fx-font-size: 11px; -fx-text-fill: #6c757d; -fx-min-width: 70;");
        hueBar = new ProgressBar();
        hueBar.setPrefWidth(120);
        hueBar.getStyleClass().add("hue-bar");
        hueLabel = new Label("0°");
        hueLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #495057; -fx-min-width: 30;");
        hueBox.getChildren().addAll(hueTitle, hueBar, hueLabel);
        
        // Barra de saturació
        HBox saturationBox = new HBox(8);
        saturationBox.setAlignment(Pos.CENTER_LEFT);
        Label saturationTitle = new Label("Saturació:");
        saturationTitle.setStyle("-fx-font-size: 11px; -fx-text-fill: #6c757d; -fx-min-width: 70;");
        saturationBar = new ProgressBar();
        saturationBar.setPrefWidth(120);
        saturationBar.getStyleClass().add("saturation-bar");
        saturationLabel = new Label("0%");
        saturationLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #495057; -fx-min-width: 30;");
        saturationBox.getChildren().addAll(saturationTitle, saturationBar, saturationLabel);
        
        // Barra de brillantor
        HBox brightnessBox = new HBox(8);
        brightnessBox.setAlignment(Pos.CENTER_LEFT);
        Label brightnessTitle = new Label("Brillantor:");
        brightnessTitle.setStyle("-fx-font-size: 11px; -fx-text-fill: #6c757d; -fx-min-width: 70;");
        brightnessBar = new ProgressBar();
        brightnessBar.setPrefWidth(120);
        brightnessBar.getStyleClass().add("brightness-bar");
        brightnessLabel = new Label("0%");
        brightnessLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #495057; -fx-min-width: 30;");
        brightnessBox.getChildren().addAll(brightnessTitle, brightnessBar, brightnessLabel);
        
        hsvBars.getChildren().addAll(hueBox, saturationBox, brightnessBox);
        
        // Valors HSV detallats
        Label hsvTitle = new Label("Valors HSV Detallats");
        hsvTitle.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #495057; -fx-padding: 5 0;");
        
        hsvValuesArea = new TextArea();
        hsvValuesArea.setEditable(false);
        hsvValuesArea.setPrefRowCount(4);
        hsvValuesArea.setMaxHeight(80);
        hsvValuesArea.getStyleClass().add("info-text-area");
        hsvValuesArea.setText("Seleccioneu una imatge per veure els valors HSV...");
        
        // Anàlisi cromàtic
        Label analysisTitle = new Label("Anàlisi Cromàtic");
        analysisTitle.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #495057; -fx-padding: 5 0;");
        
        colorAnalysisArea = new TextArea();
        colorAnalysisArea.setEditable(false);
        colorAnalysisArea.setPrefRowCount(3);
        colorAnalysisArea.setMaxHeight(60);
        colorAnalysisArea.getStyleClass().add("info-text-area");
        colorAnalysisArea.setText("Colors predominants apareixeran aquí...");
        
        imageInfoPanel.getChildren().addAll(
            infoTitle,
            new Separator(),
            basicInfo,
            colorTitle,
            hsvBars,
            hsvTitle,
            hsvValuesArea,
            analysisTitle,
            colorAnalysisArea
        );
    }
    
    private VBox createBottomPanel() {
        VBox bottomPanel = new VBox(5);
        bottomPanel.setPadding(new Insets(10));
        
        // Etiqueta d'estat
        statusLabel = new Label("Preparat");
        statusLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #28a745; -fx-font-weight: bold;");
        
        // Barra de progrés i etiqueta
        HBox progressBox = new HBox(10);
        progressBox.setAlignment(Pos.CENTER_LEFT);
        
        progressBar = new ProgressBar();
        progressBar.setPrefWidth(300);
        progressBar.setVisible(false);
        
        progressLabel = new Label();
        progressLabel.setStyle("-fx-font-size: 11px;");
        progressLabel.setVisible(false);
        
        progressBox.getChildren().addAll(progressBar, progressLabel);
        bottomPanel.getChildren().addAll(statusLabel, progressBox);
        
        return bottomPanel;
    }
    
    // Manejadors d'esdeveniments de botons
    
    /**
     * Gestiona l'acció de carregar imatges des del sistema de fitxers.
     * Obre un diàleg per seleccionar un directori i carrega totes les imatges
     * vàlides (JPG, PNG, WEBP) que contingui.
     */
    private void handleLoadImages() {
        DirectoryChooser directoryChooser = new DirectoryChooser();
        directoryChooser.setTitle("Seleccionar Directori d'Imatges");
        
        // Establir directori inicial per defecte (imatges processades si existeix)
        File initialDir = new File("src/model/images_processed/images_128");
        if (initialDir.exists()) {
            directoryChooser.setInitialDirectory(initialDir);
        }
        
        // Mostrar diàleg i processar la selecció
        File selectedDirectory = directoryChooser.showDialog(primaryStage);
        if (selectedDirectory != null && controller != null) {
            // Delegar al controlador per carregar les imatges del directori seleccionat
            controller.onUserLoadImages(selectedDirectory.getAbsolutePath());
        }
    }
    
    /**
     * Gestiona l'acció de processar les imatges carregades.
     * Extreu les característiques de les imatges segons el mètode seleccionat
     * (histograma HSV o 9 colors bàsics).
     */
    private void handleProcessImages() {
        if (controller != null) {
            // Determinar quin mètode d'extracció de característiques utilitzar
            boolean useHSV = hsvFeaturesRadio.isSelected();
            // Delegar al controlador per processar amb el mètode escollit
            controller.onUserProcessImages(useHSV);
        }
    }
    
    /**
     * Gestiona l'acció d'entrenar la xarxa neuronal.
     * Recull tots els paràmetres d'entrenament i configuracions d'optimització
     * de la interfície i inicia el procés d'entrenament.
     */
    private void handleTrainNetwork() {
        if (controller != null) {
            try {
                // Parsejar paràmetres bàsics d'entrenament des dels camps de text
                int epochs = Integer.parseInt(epochsField.getText());
                int batchSize = Integer.parseInt(batchSizeField.getText());
                double learningRate = Double.parseDouble(learningRateField.getText());
                
                // Crear configuració d'optimització recopilant tots els checkboxes i controls
                TrainingOptimizationConfig config = new TrainingOptimizationConfig();
                config.enableAllOptimizations = enableAllOptimizationsCheck.isSelected();
                config.enableDropout = enableDropoutCheck.isSelected();
                config.dropoutRate = dropoutRateSlider.getValue();  // Valor entre 0.0 i 0.3
                config.enableEarlyStopping = enableEarlyStoppingCheck.isSelected();
                config.enableValidationSplit = enableValidationSplitCheck.isSelected();
                config.enableDataAugmentation = enableDataAugmentationCheck.isSelected();
                config.enablePerHeadMonitoring = enablePerHeadMonitoringCheck.isSelected();
                config.enableLRScheduling = enableLRSchedulingCheck.isSelected();
                config.enableClassWeighting = enableClassWeightingCheck.isSelected();
                config.trainingStrategy = trainingStrategyCombo.getValue(); // bàsica, moderada, etc.
                config.learningRate = learningRate;
                
                // Delegar al controlador per iniciar l'entrenament amb la configuració
                controller.onUserTrainNetwork(epochs, batchSize, config);
                
            } catch (NumberFormatException e) {
                // Mostrar error si els valors introduits no són numèrics vàlids
                showError("Si us plau, introdueix valors numèrics vàlids per èpoques, mida de lot i taxa d'aprenentatge", "Paràmetres Invàlids");
            }
        }
    }
    
    private void updateOptimizationToggles() {
        boolean enableAll = enableAllOptimizationsCheck.isSelected();
        
        if (!enableAll) {
            // Desactivar totes les optimitzacions
            enableDropoutCheck.setSelected(false);
            enableEarlyStoppingCheck.setSelected(false);
            enableValidationSplitCheck.setSelected(false);
            enableDataAugmentationCheck.setSelected(false);
            enablePerHeadMonitoringCheck.setSelected(false);
            enableLRSchedulingCheck.setSelected(false);
            enableClassWeightingCheck.setSelected(false);
            
            // Establir paràmetres de referència
            epochsField.setText("500");
            batchSizeField.setText("32");
            learningRateField.setText("0.001");
            trainingStrategyCombo.setValue("bàsica");
        } else {
            // Activar optimitzacions recomanades
            enableDropoutCheck.setSelected(true);
            enableEarlyStoppingCheck.setSelected(true);
            enableValidationSplitCheck.setSelected(true);
            enableDataAugmentationCheck.setSelected(true);
            enablePerHeadMonitoringCheck.setSelected(true);
            enableLRSchedulingCheck.setSelected(false);
            enableClassWeightingCheck.setSelected(false);
            
            // Establir paràmetres optimitzats
            epochsField.setText("200");
            batchSizeField.setText("16");
            learningRateField.setText("0.003");
            trainingStrategyCombo.setValue("moderada");
        }
    }
    
    /**
     * Classe de configuració per a les opcions d'optimització de l'entrenament.
     * Encapsula tots els paràmetres que controlen les diferents tècniques
     * d'optimització aplicades durant l'entrenament de la xarxa neuronal.
     * 
     * Aquestes optimitzacions inclouen regularització, aturada anticipada,
     * augment de dades i altres tècniques per millorar la convergència
     * i evitar el sobreajustament (overfitting).
     */
    public static class TrainingOptimizationConfig {
        /** Activa/desactiva totes les optimitzacions de cop */
        public boolean enableAllOptimizations = true;
        
        /** Activa dropout per regularització (prevenir overfitting) */
        public boolean enableDropout = true;
        
        /** Taxa de dropout: percentatge de neurones desactivades (0.0-0.3) */
        public double dropoutRate = 0.1;
        
        /** Activa aturada anticipada quan la validació deixa de millorar */
        public boolean enableEarlyStopping = true;
        
        /** Activa divisió de dades per validació durant l'entrenament */
        public boolean enableValidationSplit = true;
        
        /** Activa augment artificial de dades per incrementar el dataset */
        public boolean enableDataAugmentation = true;
        
        /** Activa monitorització individual per cada cap de la xarxa multi-head */
        public boolean enablePerHeadMonitoring = true;
        
        /** Activa programació dinàmica de la taxa d'aprenentatge */
        public boolean enableLRScheduling = false;
        
        /** Activa ponderació de classes per datasets desequilibrats */
        public boolean enableClassWeighting = false;
        
        /** Estratègia d'entrenament: "bàsica", "moderada", "agressiva" */
        public String trainingStrategy = "moderate";
        
        /** Taxa d'aprenentatge inicial per l'optimitzador */
        public double learningRate = 0.003;
    }
    
    /**
     * Gestiona l'acció de classificar una imatge individual.
     * Obre un diàleg per seleccionar una imatge, la mostra al panell dret
     * i executa la classificació utilitzant el model entrenat.
     */
    private void handleClassifyImage() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Seleccionar Imatge per Classificar");
        // Configurar filtres per tipus d'imatge suportats
        fileChooser.getExtensionFilters().addAll(
            new FileChooser.ExtensionFilter("Fitxers d'Imatge", "*.png", "*.jpg", "*.jpeg", "*.webp"),
            new FileChooser.ExtensionFilter("Tots els Fitxers", "*.*")
        );
        
        File selectedFile = fileChooser.showOpenDialog(primaryStage);
        if (selectedFile != null && controller != null) {
            // Mostrar la imatge seleccionada al panell dret amb informació HSV
            displaySelectedImage(selectedFile);
            // Determinar el mètode d'extracció de característiques i classificar
            boolean useHSV = hsvFeaturesRadio.isSelected();
            controller.onUserClassifyImage(selectedFile.getAbsolutePath(), useHSV);
        }
    }
    
    /**
     * Gestiona l'acció de guardar el model entrenat al sistema de fitxers.
     * Permet a l'usuari especificar on guardar el model per utilitzar-lo posteriorment.
     */
    private void handleSaveModel() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Guardar Model");
        // Configurar filtre per fitxers de model
        fileChooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("Fitxers de Model", "*.model")
        );
        
        File selectedFile = fileChooser.showSaveDialog(primaryStage);
        if (selectedFile != null && controller != null) {
            // Delegar al controlador per guardar el model al path especificat
            controller.onUserSaveModel(selectedFile.getAbsolutePath());
        }
    }
    
    /**
     * Gestiona l'acció de carregar un model prèviament guardat.
     * Permet carregar un model entrenat per utilitzar-lo sense haver de re-entrenar.
     * NOTA: El sistema utilitza múltiples xarxes (8 en total) per la classificació.
     */
    private void handleLoadModel() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Carregar Model - Seleccionar Fitxer Base del Model");
        // Configurar filtre per fitxers de model
        fileChooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("Fitxers de Model", "*.model")
        );
        
        // Establir directori inicial a la carpeta de pesos si existeix
        File weightsDir = new File("src/model/weights");
        if (weightsDir.exists()) {
            fileChooser.setInitialDirectory(weightsDir);
        }
        
        File selectedFile = fileChooser.showOpenDialog(primaryStage);
        if (selectedFile != null && controller != null) {
            String basePath = selectedFile.getAbsolutePath();
            
            // Informar a l'usuari sobre el procés de càrrega (múltiples fitxers)
            showInfo("Carregant model: " + selectedFile.getName() + 
                    "\nAixò carregarà totes les 8 xarxes dels fitxers relacionats.", 
                    "Carregant Model");
            
            // Delegar al controlador per carregar el model complet
            controller.onUserLoadModel(basePath);
        }
    }
    
    /**
     * Mostra la imatge seleccionada al panell dret i actualitza la informació HSV.
     * Aquest mètode carrega la imatge, la mostra visualment i inicia l'anàlisi
     * de colors per proporcionar informació detallada a l'usuari.
     * 
     * @param imageFile Fitxer d'imatge a mostrar i analitzar
     */
    private void displaySelectedImage(File imageFile) {
        try {
            // Carregar i mostrar la imatge a la vista
            Image image = new Image(new FileInputStream(imageFile));
            selectedImageView.setImage(image);
            
            // Actualitzar tota la informació associada a la imatge
            updateImageInformation(imageFile);
        } catch (FileNotFoundException e) {
            showError("No s'ha pogut carregar la imatge: " + e.getMessage(), "Error de Càrrega d'Imatge");
        }
    }
    
    /**
     * Actualitza la informació bàsica i l'anàlisi de colors de la imatge seleccionada.
     * Extreu metadades de la imatge (nom, mida, format) i executa l'anàlisi HSV.
     * 
     * @param imageFile Fitxer d'imatge del qual extreure informació
     */
    private void updateImageInformation(File imageFile) {
        try {
            // Actualitzar informació bàsica de la imatge
            imageNameLabel.setText("Nom: " + imageFile.getName());
            
            // Carregar la imatge per a l'anàlisi (diferent de la vista JavaFX)
            BufferedImage bufferedImage = ImageIO.read(imageFile);
            if (bufferedImage != null) {
                // Mostrar dimensions de la imatge
                imageSizeLabel.setText(String.format("Mida: %dx%d px", bufferedImage.getWidth(), bufferedImage.getHeight()));
                
                // Extreure i mostrar el format del fitxer
                String format = imageFile.getName().substring(imageFile.getName().lastIndexOf('.') + 1).toUpperCase();
                imageFormatLabel.setText("Format: " + format);
                
                // Iniciar anàlisi detallada de colors HSV
                analyzeImageColors(bufferedImage);
            }
        } catch (Exception e) {
            // En cas d'error, mostrar informació bàsica i missatge d'error
            imageNameLabel.setText("Nom: " + imageFile.getName());
            imageSizeLabel.setText("Mida: Error");
            imageFormatLabel.setText("Format: Error");
            hsvValuesArea.setText("Error analitzant la imatge: " + e.getMessage());
        }
    }
    
    /**
     * Realitza una anàlisi detallada dels colors de la imatge utilitzant l'espai HSV.
     * Calcula valors mitjans de tonalitat, saturació i brillantor, i identifica
     * els colors predominants segons el sistema de 9 colors bàsics.
     * 
     * Aquest mètode és computacionalment intensiu ja que processa cada píxel.
     * 
     * @param image Imatge a analitzar (BufferedImage per accés directe als píxels)
     */
    private void analyzeImageColors(BufferedImage image) {
        try {
            int width = image.getWidth();
            int height = image.getHeight();
            
            // Variables per calcular valors HSV mitjans
            double totalHue = 0, totalSaturation = 0, totalBrightness = 0;
            int validPixels = 0;
            
            // Comptadors per l'anàlisi de 9 colors bàsics
            int[] colorCounts = new int[9];
            String[] colorNames = {"Blanc", "Negre", "Vermell", "Taronja", "Groc", "Verd", "Cian", "Blau", "Magenta"};
            
            // Iterar sobre tots els píxels de la imatge (algorisme O(n*m))
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    // Obtenir valor RGB del píxel actual
                    int rgb = image.getRGB(x, y);
                    java.awt.Color color = new java.awt.Color(rgb);
                    
                    // Convertir RGB a HSV per a l'anàlisi de color
                    float[] hsv = java.awt.Color.RGBtoHSB(color.getRed(), color.getGreen(), color.getBlue(), null);
                    
                    // Acumular valors HSV (convertint a unitats més llegibles)
                    totalHue += hsv[0] * 360;        // Convertir [0,1] a graus [0,360]
                    totalSaturation += hsv[1] * 100; // Convertir [0,1] a percentatge [0,100]
                    totalBrightness += hsv[2] * 100; // Convertir [0,1] a percentatge [0,100]
                    validPixels++;
                    
                    // Classificar píxel segons el sistema de 9 colors per l'anàlisi
                    int colorIndex = classifyPixelColor(color);
                    colorCounts[colorIndex]++;
                }
            }
            
            if (validPixels > 0) {
                double avgHue = totalHue / validPixels;
                double avgSaturation = totalSaturation / validPixels;
                double avgBrightness = totalBrightness / validPixels;
                
                // Actualitzar barres de progrés
                Platform.runLater(() -> {
                    hueBar.setProgress(avgHue / 360.0);
                    saturationBar.setProgress(avgSaturation / 100.0);
                    brightnessBar.setProgress(avgBrightness / 100.0);
                    
                    hueLabel.setText(String.format("%.0f°", avgHue));
                    saturationLabel.setText(String.format("%.0f%%", avgSaturation));
                    brightnessLabel.setText(String.format("%.0f%%", avgBrightness));
                });
                
                // Valors HSV detallats
                StringBuilder hsvDetails = new StringBuilder();
                hsvDetails.append(String.format("Tonalitat mitjana: %.1f°\n", avgHue));
                hsvDetails.append(String.format("Saturació mitjana: %.1f%%\n", avgSaturation));
                hsvDetails.append(String.format("Brillantor mitjana: %.1f%%\n", avgBrightness));
                hsvDetails.append(String.format("Total píxels: %,d", validPixels));
                
                // Anàlisi de color
                StringBuilder colorAnalysis = new StringBuilder();
                colorAnalysis.append("Colors predominants:\n");
                
                // Trobar els 3 colors principals
                Integer[] indices = new Integer[9];
                for (int i = 0; i < 9; i++) indices[i] = i;
                java.util.Arrays.sort(indices, (a, b) -> Integer.compare(colorCounts[b], colorCounts[a]));
                
                for (int i = 0; i < Math.min(3, 9); i++) {
                    int idx = indices[i];
                    double percentage = (double) colorCounts[idx] / validPixels * 100;
                    if (percentage > 1.0) { // Només mostrar colors que representen més de l'1%
                        colorAnalysis.append(String.format("%s: %.1f%%\n", colorNames[idx], percentage));
                    }
                }
                
                Platform.runLater(() -> {
                    hsvValuesArea.setText(hsvDetails.toString());
                    colorAnalysisArea.setText(colorAnalysis.toString());
                });
            }
        } catch (Exception e) {
            Platform.runLater(() -> {
                hsvValuesArea.setText("Error analitzant colors: " + e.getMessage());
                colorAnalysisArea.setText("Anàlisi no disponible");
            });
        }
    }
    
    private int classifyPixelColor(java.awt.Color color) {
        float[] hsv = java.awt.Color.RGBtoHSB(color.getRed(), color.getGreen(), color.getBlue(), null);
        float h = hsv[0];
        float s = hsv[1];
        float v = hsv[2];
        
        // Lògica de classificació de color basada en valors HSV
        if (v < 0.2) return 1; // Negre
        if (s < 0.2 && v > 0.8) return 0; // Blanc
        
        // Classificar basant-se en la tonalitat
        if (h >= 0.0 && h < 0.08) return 2; // Vermell
        if (h >= 0.08 && h < 0.17) return 3; // Taronja
        if (h >= 0.17 && h < 0.33) return 4; // Groc
        if (h >= 0.33 && h < 0.5) return 5; // Verd
        if (h >= 0.5 && h < 0.58) return 6; // Cian
        if (h >= 0.58 && h < 0.75) return 7; // Blau
        if (h >= 0.75 && h <= 1.0) return 8; // Magenta
        if (h >= 0.92) return 2; // Vermell (continuïtat circular)
        
        return 0; // Per defecte blanc
    }
    
    // Mètodes públics cridats pel controlador
    
    public void setController(ImageController controller) {
        this.controller = controller;
    }
    
    public void showStatus(String status) {
        Platform.runLater(() -> statusLabel.setText(status));
    }
    
    public void showError(String message, String title) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle(title);
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }
    
    public void showInfo(String message, String title) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle(title);
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }
    
    public void showProgressDialog(String title, String message) {
        Platform.runLater(() -> {
            progressBar.setVisible(true);
            progressLabel.setVisible(true);
            progressLabel.setText(message);
            progressBar.setProgress(0);
        });
    }
    
    public void hideProgressDialog() {
        Platform.runLater(() -> {
            progressBar.setVisible(false);
            progressLabel.setVisible(false);
        });
    }
    
    public void updateProgress(double percentage, String message) {
        Platform.runLater(() -> {
            progressBar.setProgress(percentage / 100.0);
            progressLabel.setText(message);
        });
    }
    
    public void showImageSummary(int imageCount, List<String> categories) {
        Platform.runLater(() -> {
            StringBuilder summary = new StringBuilder();
            summary.append(String.format("Total d'Imatges: %d\n\n", imageCount));
            summary.append("Categories trobades:\n");
            for (String category : categories) {
                summary.append("  • ").append(category).append("\n");
            }
            imagesSummaryArea.setText(summary.toString());
        });
    }
    
    public void showProcessingSummary(List<ImageData> processedImages) {
        Platform.runLater(() -> {
            StringBuilder summary = new StringBuilder();
            summary.append(String.format("Imatges Processades: %d\n\n", processedImages.size()));
            summary.append("Detalls del Processament:\n");
            for (ImageData image : processedImages.subList(0, Math.min(10, processedImages.size()))) {
                summary.append(String.format("  • %s [%s/%s] - Característiques: %d\n", 
                    image.getFileName(), 
                    image.getCoverType(),
                    image.getTimeOfDay(),
                    image.getFeatureVector() != null ? image.getFeatureVector().length : 0
                ));
            }
            if (processedImages.size() > 10) {
                summary.append(String.format("... i %d imatges més\n", processedImages.size() - 10));
            }
            processingSummaryArea.setText(summary.toString());
        });
    }
    
    public void showTrainingResults(double accuracy) {
        Platform.runLater(() -> {
            String results = String.format("Entrenament Completat!\n\n" +
                "Precisió Final: %.2f%%\n",
                accuracy * 100);
            trainingSummaryArea.setText(results);
        });
    }
    
    public void showClassificationResult(ClassificationResult result) {
        Platform.runLater(() -> {
            String resultText = String.format("%s → %s/%s (%.1f%%/%.1f%% confiança)", 
                result.getImageFileName(), 
                result.getPredictedCoverType(),
                result.getPredictedTimeOfDay(),
                result.getCoverTypeConfidence() * 100,
                result.getTimeOfDayConfidence() * 100);
            
            classificationResults.addFirst(resultText); // Afegir al principi de la llista
            
            // Limitar mida de la llista
            if (classificationResults.size() > 100) {
                classificationResults.removeLast();
            }
        });
    }
    
    public void enableProcessingFeatures(boolean enabled) {
        Platform.runLater(() -> processImagesBtn.setDisable(!enabled));
    }
    
    public void enableTrainingFeatures(boolean enabled) {
        Platform.runLater(() -> trainNetworkBtn.setDisable(!enabled));
    }
    
    public void enableTrainedModelFeatures(boolean enabled) {
        Platform.runLater(() -> {
            classifyImageBtn.setDisable(!enabled);
            saveModelBtn.setDisable(!enabled);
        });
    }
    
    public void updateImageLoadStatus(int count, String directory) {
        Platform.runLater(() -> showStatus(String.format("Carregades %d imatges de %s", count, directory)));
    }
    
    public void updateProcessingStatus(String status) {
        Platform.runLater(() -> showStatus(status));
    }
    
    public void updateTrainingStatus(String status) {
        Platform.runLater(() -> showStatus(status));
    }
    
    public void addClassificationResult(String imagePath, String predictedCategory, double confidence, boolean isCorrect) {
        Platform.runLater(() -> {
            String fileName = new File(imagePath).getName();
            String correctIcon = isCorrect ? "✓" : "✗";
            String resultText = String.format("%s %s → %s (%.1f%%)", 
                correctIcon, fileName, predictedCategory, confidence * 100);
            
            classificationResults.add(0, resultText);
            
            if (classificationResults.size() > 100) {
                classificationResults.remove(classificationResults.size() - 1);
            }
        });
    }
    
    public void show() {
        primaryStage.show();
    }
}