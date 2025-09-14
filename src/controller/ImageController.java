package controller;

/**
 * Controlador principal de l'aplicació de classificació d'imatges.
 * Implementa el patró MVC actuant com a intermediari entre la vista i el model.
 * 
 * Responsabilitats:
 * - Gestionar accions de l'usuari des de la vista
 * - Coordinar operacions del model
 * - Actualitzar la vista amb resultats i progrés
 * - Gestionar notificacions i errors del sistema
 * 
 * Implementa:
 * - ModelObserver: per rebre esdeveniments del model
 * - UINotificationHandler: per gestionar notificacions del sistema
 * 
 * @author Dylan Canning Garcia
 * @version 2.0
 * @since 1.0
 */

import model.ImageModel;
import model.data.ImageData;
import model.data.ClassificationResult;
import view.ImageView;
import notification.*;
import notification.events.*;

import java.util.List;

public class ImageController implements ImageModel.ModelObserver, UINotificationHandler {
    
    // ========== COMPONENTS PRINCIPALS ==========
    
    /** Model que conté la lògica i les dades */
    private ImageModel model;
    
    /** Vista que gestiona la interfície d'usuari */
    private ImageView view;
    
    /** Servei de notificacions per comunicació entre components */
    private NotificationService notificationService;
    
    /**
     * Inicialitza el controlador amb les referències als components principals.
     * Estableix les relacions bidireccionals entre model, vista i notificacions.
     * 
     * @param model Model de dades i lògica
     * @param view Vista de la interfície d'usuari
     * @param notificationService Servei de notificacions del sistema
     */
    public void init(ImageModel model, ImageView view, NotificationService notificationService) {
        this.model = model;
        this.view = view;
        this.notificationService = notificationService;
        
        // Configurar relacions bidireccionals entre components
        model.setObserver(this);                              // Model → Controller (Observer)
        notificationService.setUINotificationHandler(this);   // Notifications → Controller
        view.setController(this);                             // View → Controller
        
        // Registrar esdeveniments específics addicionals
        registerForEvents();
    }
    
    /**
     * Registra el controlador per escoltar esdeveniments específics del sistema.
     * Això complementa el UINotificationHandler per gestionar errors crítics.
     */
    private void registerForEvents() {
        // Registrar per esdeveniments d'error crítics que necessiten gestió especial
        notificationService.register(EventType.PROCESSING_ERROR, this::handleError);
        notificationService.register(EventType.TRAINING_ERROR, this::handleError);
        notificationService.register(EventType.CLASSIFICATION_ERROR, this::handleError);
    }
    
    // ========== GESTORS D'ACCIONS DE L'USUARI (CRIDADES DES DE LA VISTA) ==========
    
    /**
     * Gestiona l'acció de carregar imatges des d'un directori.
     * Valida el directori i inicia la càrrega d'imatges preprocessades amb les seves etiquetes.
     * 
     * @param directoryPath Path al directori que conté les imatges preprocessades
     */
    public void onUserLoadImages(String directoryPath) {
        if (directoryPath == null || directoryPath.trim().isEmpty()) {
            view.showError("Si us plau, selecciona un directori vàlid", "Directori Invàlid");
            return;
        }
        
        view.showStatus("Carregant imatges preprocessades de: " + directoryPath);
        
        // Construir path al fitxer d'etiquetes assumint estructura estàndard
        String labelsPath = directoryPath.replace("images_128", "labels.csv").replace("images_32", "labels.csv");
        
        // Delegar la càrrega al model
        model.loadPreprocessedImages(directoryPath, labelsPath);
    }
    
    public void onUserProcessImages(boolean useHSV) {
        if (model.getLoadedImages().isEmpty()) {
            view.showError("No images loaded. Please load images first.", "No Images");
            return;
        }
        
        view.showStatus("Starting image processing with " + (useHSV ? "HSV" : "9-color") + " features...");
        view.showProgressDialog("Processing Images", "Preparing images for feature extraction...");
        model.processImages(useHSV);
    }

    
    public void onUserTrainNetwork(int epochs, int batchSize, ImageView.TrainingOptimizationConfig config) {
        if (model.getProcessedImages().isEmpty()) {
            view.showError("No processed images available. Please process images first.", "No Processed Images");
            return;
        }
        
        String optimizationStatus = config.enableAllOptimizations ? " with optimizations" : " (baseline)";
        view.showStatus("Starting neural network training with " + epochs + " epochs, batch size " + batchSize + optimizationStatus + "...");
        view.showProgressDialog("Training Network", "Training neural network with " + config.trainingStrategy + " strategy...");
        model.trainNeuralNetwork(epochs, batchSize, config);
    }
    
    public void onUserClassifyImage(String imagePath, boolean useHSV) {
        if (!model.isModelTrained()) {
            view.showError("Model not trained. Please train the model first.", "Model Not Trained");
            return;
        }
        
        if (imagePath == null || imagePath.trim().isEmpty()) {
            view.showError("Please select a valid image file.", "Invalid Image");
            return;
        }
        
        view.showStatus("Classifying image: " + imagePath);
        model.classifyImage(imagePath, useHSV);
    }

    
    public void onUserSaveModel(String filePath) {
        if (!model.isModelTrained()) {
            view.showError("No trained model to save.", "No Model");
            return;
        }
        
        try {
            model.saveModel(filePath);
            view.showStatus("Model saved successfully to: " + filePath);
            view.showInfo("Model saved successfully!", "Save Complete");
        } catch (Exception e) {
            view.showError("Failed to save model: " + e.getMessage(), "Save Error");
        }
    }
    
    public void onUserLoadModel(String filePath) {
        try {
            model.loadModel(filePath);
            view.showStatus("Model loaded successfully from: " + filePath);
            view.showInfo("Model loaded successfully!", "Load Complete");
            view.enableTrainedModelFeatures(true);
        } catch (Exception e) {
            view.showError("Failed to load model: " + e.getMessage(), "Load Error");
        }
    }
    
    @Override
    public void onImagesLoaded(List<ImageData> images) {
        view.showImageSummary(images.size(), extractCategories(images));
        view.showStatus(String.format("Loaded %d images successfully", images.size()));
        view.enableProcessingFeatures(true);
    }
    
    @Override
    public void onProcessingCompleted(List<ImageData> processedImages) {
        view.hideProgressDialog();
        view.showStatus(String.format("Processing completed. %d images processed", processedImages.size()));
        view.enableTrainingFeatures(true);
        view.showProcessingSummary(processedImages);
    }
    
    @Override
    public void onTrainingCompleted(double accuracy) {
        view.hideProgressDialog();
        view.showStatus(String.format("Training completed with %.2f%% accuracy", accuracy * 100));
        view.showTrainingResults(accuracy);
        view.enableTrainedModelFeatures(true);
    }
    
    @Override
    public void onClassificationCompleted(ClassificationResult result) {
        view.showStatus("Classification completed");
        view.showClassificationResult(result);
    }
    
    @Override
    public void onError(String errorMessage, String context) {
        view.hideProgressDialog();
        view.showError(errorMessage, "Error in " + context);
        view.showStatus("Error: " + errorMessage);
    }
    

    
    @Override
    public void onEvent(Event event) {
        switch (event.getType()) {
            case IMAGES_LOADED:
                if (event instanceof ImagesLoadedEvent loadedEvent) {
                    view.updateImageLoadStatus(loadedEvent.getImageCount(), loadedEvent.getSourceDirectory());
                }
                break;
                
            case IMAGE_PROCESSING_PROGRESS:
            case FEATURE_EXTRACTION_PROGRESS:
            case TRAINING_PROGRESS:
                if (event instanceof ProgressEvent progressEvent) {
                    view.updateProgress(
                        progressEvent.getPercentage(),
                        progressEvent.getStatusMessage()
                    );
                }
                break;
                
            case IMAGES_PROCESSED:
                view.updateProcessingStatus("Image processing completed");
                break;
                
            case TRAINING_COMPLETED:
                view.updateTrainingStatus("Neural network training completed");
                break;
                
            case CLASSIFICATION_RESULT:
                if (event instanceof ClassificationResultEvent resultEvent) {
                    view.addClassificationResult(
                        resultEvent.getImagePath(),
                        resultEvent.getPredictedCategory(),
                        resultEvent.getConfidence(),
                        resultEvent.isCorrectPrediction()
                    );
                }
                break;
                
            case PROCESSING_ERROR:
            case TRAINING_ERROR:
            case CLASSIFICATION_ERROR:
                if (event instanceof ErrorEvent errorEvent) {
                    view.showError(errorEvent.getErrorMessage(), "Error in " + errorEvent.getContext());
                }
                break;
                
            default:

                break;
        }
    }
    

    
    private void handleError(Event event) {
        if (event instanceof ErrorEvent errorEvent) {
            System.err.println("Controller handling error: " + errorEvent.getErrorMessage());

        }
    }
    
    private List<String> extractCategories(List<ImageData> images) {
        return images.stream()
                .map(image -> image.getCoverType() + "/" + image.getTimeOfDay())
                .distinct()
                .sorted()
                .toList();
    }
    
    public ImageModel getModel() {
        return model;
    }
    
    public ImageView getView() {
        return view;
    }
    
    public void shutdown() {
        if (model != null) {
            model.shutdown();
        }
    }
}