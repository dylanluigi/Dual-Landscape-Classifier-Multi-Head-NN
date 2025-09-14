package model;

/**
 * Model principal de l'aplicació de classificació d'imatges.
 * Aquesta classe gestiona tota la lògica:
 * - Càrrega i processament d'imatges
 * - Extracció de característiques (HSV o 9 colors)
 * - Entrenament de la xarxa neuronal multi-head
 * - Classificació d'imatges individuals
 * - Gestió de models (guardar/carregar)
 * 
 * Utilitza processament paral·lel per optimitzar el rendiment i
 * implementa el patró Observer per comunicar-se amb la vista.
 * 
 * @author Dylan Canning Garcia
 * @version 2.0
 * @since 1.0
 */

import model.data.ImageData;
import model.data.ClassificationResult;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import model.NeuralNetwork.NeuralNetworkWrapper;
import model.utils.ImageProcessor;
import model.utils.FeatureExtractor;
import notification.NotificationService;
import notification.EventType;
import notification.events.*;

import java.io.File;
import java.util.List;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.CompletableFuture;

public class ImageModel {
    
    /**
     * Interfície Observer per comunicar esdeveniments del model a la vista.
     * Permet desacoblar el model de la vista seguint el patró Observer.
     * La vista implementa aquesta interfície per rebre notificacions
     * sobre canvis d'estat i resultats d'operacions.
     */
    public interface ModelObserver {
        /** Notifica que s'han carregat imatges del sistema de fitxers */
        void onImagesLoaded(List<ImageData> images);
        
        /** Notifica que s'ha completat el processament d'imatges */
        void onProcessingCompleted(List<ImageData> processedImages);
        
        /** Notifica que s'ha completat l'entrenament amb la precisió final */
        void onTrainingCompleted(double accuracy);
        
        /** Notifica que s'ha completat la classificació d'una imatge */
        void onClassificationCompleted(ClassificationResult result);
        
        /** Notifica errors amb missatge i context */
        void onError(String errorMessage, String context);
    }
    
    // ========== SERVEIS I PROCESSADORS ==========
    
    /** Servei de notificacions per events del sistema */
    private final NotificationService notificationService;
    
    /** Processador d'imatges per redimensionament i transformacions */
    private final ImageProcessor imageProcessor;
    
    /** Wrapper de la xarxa neuronal multi-head per classificació */
    private NeuralNetworkWrapper neuralNetwork;
    
    /** Pool de threads per processament paral·lel d'imatges */
    private final ExecutorService executorService;
    
    // ========== DADES I ESTAT ==========
    
    /** Llista d'imatges carregades des del sistema de fitxers */
    private List<ImageData> loadedImages;
    
    /** Llista d'imatges processades amb característiques extretes */
    private List<ImageData> processedImages;
    
    /** Indica si el model ha estat entrenat i està llest per classificar */
    private boolean isModelTrained = false;
    
    /** Indica si s'utilitzen característiques HSV (true) o 9 colors (false) */
    private boolean useHSVFeatures = false;
    
    /** Observer per comunicar esdeveniments a la vista */
    private ModelObserver observer;
    
    /**
     * Constructor del model d'imatges.
     * Inicialitza tots els components necessaris i configura el processament paral·lel
     * segons el nombre de nuclis disponibles del sistema.
     * 
     * @param notificationService Servei per gestionar notificacions d'esdeveniments
     */
    public ImageModel(NotificationService notificationService) {
        this.notificationService = notificationService;
        this.imageProcessor = new ImageProcessor();
        this.neuralNetwork = new NeuralNetworkWrapper();
        
        // Configurar pool de threads utilitzant tots els nuclis disponibles
        // Utilitzem 2x nuclis per tasques I/O bound (lectura/escriptura d'imatges)
        int availableCores = Runtime.getRuntime().availableProcessors();
        System.out.println("Utilitzant " + availableCores + " nuclis de CPU per processament paral·lel");
        this.executorService = Executors.newFixedThreadPool(availableCores * 2);
        
        // Inicialitzar col·leccions de dades
        this.loadedImages = new ArrayList<>();
        this.processedImages = new ArrayList<>();
    }
    
    /**
     * Estableix l'observer per rebre notificacions d'esdeveniments del model.
     * 
     * @param observer Implementació de ModelObserver (normalment la vista)
     */
    public void setObserver(ModelObserver observer) {
        this.observer = observer;
    }
    
    /**
     * Carrega imatges prèviament processades i les seves etiquetes des de fitxers.
     * Aquesta operació es realitza de forma asíncrona per no bloquejar la UI.
     * 
     * @param processedImagesPath Path al directori amb imatges processades
     * @param labelsPath Path al fitxer CSV amb les etiquetes corresponents
     */
    public void loadPreprocessedImages(String processedImagesPath, String labelsPath) {
        CompletableFuture.runAsync(() -> {
            try {
                // Carregar etiquetes des del fitxer CSV
                Map<String, String[]> labels = loadLabelsFromCSV(labelsPath);
                
                File directory = new File(processedImagesPath);
                if (!directory.exists() || !directory.isDirectory()) {
                    handleError("El directori d'imatges processades no existeix: " + processedImagesPath, "loadPreprocessedImages");
                    return;
                }
                
                File[] imageFiles = directory.listFiles((dir, name) -> {
                    String lower = name.toLowerCase();
                    return lower.endsWith(".jpg") || lower.endsWith(".jpeg") || 
                           lower.endsWith(".png") || lower.endsWith(".webp");
                });
                
                if (imageFiles == null || imageFiles.length == 0) {
                    handleError("No s'han trobat fitxers d'imatge vàlids preprocessats al directori", "loadPreprocessedImages");
                    return;
                }
                
                List<ImageData> images = new ArrayList<>();
                for (File file : imageFiles) {
                    try {
                        String fileName = file.getName();
                        String imageId = fileName.substring(0, fileName.lastIndexOf('.'));
                        
                        String[] labelData = labels.get(imageId);
                        if (labelData != null && labelData.length == 2) {
                            ImageData imageData = new ImageData(file.getAbsolutePath(), fileName, labelData[0], labelData[1]);
                            images.add(imageData);
                        } else {
                            System.err.println("No s'han trobat etiquetes per la imatge: " + fileName);
                        }
                    } catch (Exception e) {
                        System.err.println("Error carregant imatge preprocessada: " + file.getName() + " - " + e.getMessage());
                    }
                }
                
                loadedImages = images;
                
                // Notificar mitjançant servei de notificacions
                notificationService.publish(new ImagesLoadedEvent(images.size(), processedImagesPath));
                
                // Notificar observer
                if (observer != null) {
                    observer.onImagesLoaded(images);
                }
                
            } catch (Exception e) {
                handleError("Error carregant imatges preprocessades: " + e.getMessage(), "loadPreprocessedImages");
            }
        }, executorService);
    }
    
    private Map<String, String[]> loadLabelsFromCSV(String csvPath) throws IOException {
        Map<String, String[]> labels = new HashMap<>();
        
        try (BufferedReader reader = new BufferedReader(new FileReader(csvPath))) {
            String line = reader.readLine();
            
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(",");
                if (parts.length >= 4) {
                    String id = parts[0].trim();
                    String coverType = parts[2].trim();
                    String timeOfDay = parts[3].trim();
                    labels.put(id, new String[]{coverType, timeOfDay});
                }
            }
        }
        
        return labels;
    }
    
    /**
     * Processa totes les imatges carregades extraient-ne les característiques.
     * Aquesta operació és computacionalment intensiva i es realitza de forma asíncrona.
     * 
     * El processament inclou:
     * 1. Càrrega de la imatge preprocessada
     * 2. Extracció de característiques (HSV o 9 colors)
     * 3. Assignació del vector de característiques a l'objecte ImageData
     * 
     * @param useHSV true per utilitzar histograma HSV (256 features),
     *               false per utilitzar 9 colors bàsics (9 features)
     */
    public void processImages(boolean useHSV) {
        if (loadedImages.isEmpty()) {
            handleError("No hi ha imatges carregades. Carrega imatges primer.", "processImages");
            return;
        }
        
        // Emmagatzemar el tipus de característiques per a l'entrenament posterior
        this.useHSVFeatures = useHSV;
        
        // Executar processament de forma asíncrona per no bloquejar la UI
        CompletableFuture.runAsync(() -> {
            try {
                List<ImageData> processed = new ArrayList<>();
                int totalImages = loadedImages.size();
                
                // Processar cada imatge individualment amb progrés
                for (int i = 0; i < totalImages; i++) {
                    ImageData imageData = loadedImages.get(i);
                    
                    // Publicar progrés per actualitzar la UI
                    notificationService.publish(new ProgressEvent(
                        EventType.IMAGE_PROCESSING_PROGRESS, 
                        i + 1, totalImages, 
                        "Processant imatge: " + imageData.getFileName()
                    ));
                    
                    // Processar imatge: carregar imatge preprocessada i extreure característiques
                    ImageData processedImage = imageProcessor.processImage(imageData);
                    
                    // Extreure característiques segons el mètode seleccionat
                    double[] features;
                    if (useHSV) {
                        // Mètode HSV: histograma de 256 dimensions (32H x 4S x 2V)
                        features = FeatureExtractor.extractHSVFeatures(processedImage);
                    } else {
                        // Mètode 9 colors: vector de 9 dimensions per colors bàsics
                        features = FeatureExtractor.extract9ColorFeatures(processedImage.getProcessedImage());
                    }
                    processedImage.setFeatureVector(features);
                    
                    processed.add(processedImage);
                }
                
                processedImages = processed;
                
                // Notificar compleció
                notificationService.publish(new BaseEvent(EventType.IMAGES_PROCESSED) {});
                
                if (observer != null) {
                    observer.onProcessingCompleted(processed);
                }
                
            } catch (Exception e) {
                handleError("Error processant imatges: " + e.getMessage(), "processImages");
            }
        }, executorService);
    }

    
    public void trainNeuralNetwork(int epochs, int batchSize) {
        if (processedImages.isEmpty()) {
            handleError("No hi ha imatges processades disponibles. Processa les imatges primer.", "trainNeuralNetwork");
            return;
        }
        
        CompletableFuture.runAsync(() -> {
            try {
                notificationService.publish(new BaseEvent(EventType.TRAINING_STARTED) {});

                // Recrear la xarxa neuronal amb els paràmetres especificats
                this.neuralNetwork = new NeuralNetworkWrapper(useHSVFeatures, epochs, batchSize);

                // Preparar dades d'entrenament
                double[][] inputs = new double[processedImages.size()][];
                double[][] expectedOutputs = new double[processedImages.size()][];
                
                for (int i = 0; i < processedImages.size(); i++) {
                    ImageData image = processedImages.get(i);
                    inputs[i] = image.getFeatureVector();
                    expectedOutputs[i] = convertLabelsToOutput(image.getCoverType(), image.getTimeOfDay());
                }
                

                double accuracy = neuralNetwork.train(inputs, expectedOutputs, (epoch, totalEpochs, currentAccuracy) -> {
                    notificationService.publish(new ProgressEvent(
                        EventType.TRAINING_PROGRESS,
                        epoch, totalEpochs,
                        String.format("Entrenament època %d/%d - Precisió: %.2f%%", epoch, totalEpochs, currentAccuracy * 100)
                    ));
                });
                
                isModelTrained = true;
                
                notificationService.publish(new BaseEvent(EventType.TRAINING_COMPLETED) {});
                
                if (observer != null) {
                    observer.onTrainingCompleted(accuracy);
                }
                
            } catch (Exception e) {
                handleError("Error entrenant xarxa neuronal: " + e.getMessage(), "trainNeuralNetwork");
            }
        }, executorService);
    }
    
    /**
     * Entrena la xarxa neuronal amb configuració d'optimització avançada.
     * Aquest és el mètode principal d'entrenament que aplica totes les tècniques
     * d'optimització seleccionades per l'usuari.
     * 
     * L'entrenament inclou:
     * - Configuració de la xarxa multi-head
     * - Aplicació d'optimitzacions (dropout, early stopping, etc.)
     * - Preparació de dades d'entrenament
     * - Entrenament amb seguiment de progrés
     * 
     * @param epochs Nombre d'èpoques d'entrenament
     * @param batchSize Mida del lot per l'entrenament
     * @param config Configuració d'optimitzacions a aplicar
     */
    public void trainNeuralNetwork(int epochs, int batchSize, view.ImageView.TrainingOptimizationConfig config) {
        if (processedImages.isEmpty()) {
            handleError("No hi ha imatges processades disponibles. Processa les imatges primer.", "trainNeuralNetwork");
            return;
        }
        
        // Executar entrenament de forma asíncrona per no bloquejar la UI
        CompletableFuture.runAsync(() -> {
            try {
                // Notificar inici d'entrenament
                notificationService.publish(new BaseEvent(EventType.TRAINING_STARTED) {});
                
                // Crear xarxa neuronal amb configuració d'optimització
                this.neuralNetwork = new NeuralNetworkWrapper(useHSVFeatures, epochs, batchSize);
                
                // Aplicar configuracions d'optimització
                neuralNetwork.setOptimizationSettings(
                    config.enableDropout,           // Regularització dropout
                    config.enableEarlyStopping,     // Aturada anticipada
                    config.enableValidationSplit,   // Divisió validació
                    config.enableDataAugmentation,  // Augment de dades
                    config.enablePerHeadMonitoring, // Monitorització per cap
                    System.currentTimeMillis()      // Seed temporal
                );
                
                // Establir estratègia d'entrenament (bàsica/moderada/agressiva)
                neuralNetwork.setTrainingStrategy(config.trainingStrategy);
                
                // Configurar taxa de dropout personalitzada si s'especifica
                if (config.enableDropout && config.dropoutRate != 0.1) {
                    // La taxa de dropout es configura a través de l'estratègia
                    // No podem accedir directament a getNetwork() ja que no és públic
                }
                
                // Preparar dades d'entrenament: convertir imatges a vectors
                double[][] inputs = new double[processedImages.size()][];
                double[][] expectedOutputs = new double[processedImages.size()][];
                
                for (int i = 0; i < processedImages.size(); i++) {
                    ImageData image = processedImages.get(i);
                    inputs[i] = image.getFeatureVector();  // Vector de característiques
                    expectedOutputs[i] = convertLabelsToOutput(image.getCoverType(), image.getTimeOfDay()); // Etiquetes codificades
                }
                
                // Aplicar ponderació de classes si està habilitada (per datasets desequilibrats)
                if (config.enableClassWeighting) {
                    inputs = applyClassWeighting(inputs, expectedOutputs);
                }
                
                // Entrenar la xarxa amb actualitzacions de progrés
                double accuracy;
                if (config.enableLRScheduling) {
                    accuracy = neuralNetwork.trainWithGradualRegularization(inputs, expectedOutputs, 
                        (epoch, totalEpochs, currentAccuracy) -> {
                            notificationService.publish(new ProgressEvent(
                                EventType.TRAINING_PROGRESS,
                                epoch, totalEpochs,
                                String.format("Entrenament època %d/%d - Precisió: %.2f%%", epoch, totalEpochs, currentAccuracy * 100)
                            ));
                        });
                } else {
                    accuracy = neuralNetwork.train(inputs, expectedOutputs, 
                        (epoch, totalEpochs, currentAccuracy) -> {
                            notificationService.publish(new ProgressEvent(
                                EventType.TRAINING_PROGRESS,
                                epoch, totalEpochs,
                                String.format("Entrenament època %d/%d - Precisió: %.2f%%", epoch, totalEpochs, currentAccuracy * 100)
                            ));
                        });
                }
                
                isModelTrained = true;
                
                notificationService.publish(new BaseEvent(EventType.TRAINING_COMPLETED) {});
                
                if (observer != null) {
                    observer.onTrainingCompleted(accuracy);
                }
                
            } catch (Exception e) {
                handleError("Error entrenant xarxa neuronal: " + e.getMessage(), "trainNeuralNetwork");
            }
        }, executorService);
    }

    
    public void classifyImage(String imagePath, boolean useHSV) {
        if (!isModelTrained) {
            handleError("Model no entrenat. Entrena el model primer.", "classifyImage");
            return;
        }
        
        CompletableFuture.runAsync(() -> {
            try {
                notificationService.publish(new BaseEvent(EventType.CLASSIFICATION_STARTED) {});
                
                // Carregar i processar imatge individual
                ImageData imageData = new ImageData(imagePath, new File(imagePath).getName());
                ImageData processedImage = imageProcessor.processImage(imageData);
                
                double[] features;
                if (useHSV) {
                    features = FeatureExtractor.extractHSVFeatures(processedImage);
                } else {
                    features = FeatureExtractor.extract9ColorFeatures(processedImage.getProcessedImage());
                }
                
                // Classificar utilitzant la xarxa neuronal
                double[] output = neuralNetwork.predict(features);
                String[] predictedLabels = convertOutputToLabels(output);
                double[] confidences = getConfidences(output);
                
                ClassificationResult result = new ClassificationResult(
                    imagePath, predictedLabels[0], predictedLabels[1], 
                    confidences[0], confidences[1], 
                    imageData.getCoverType(), imageData.getTimeOfDay()
                );
                
                notificationService.publish(new ClassificationResultEvent(
                    imagePath, predictedLabels[0] + "/" + predictedLabels[1], 
                    (confidences[0] + confidences[1]) / 2.0, 
                    imageData.getCoverType() + "/" + imageData.getTimeOfDay()
                ));
                
                notificationService.publish(new BaseEvent(EventType.CLASSIFICATION_COMPLETED) {});
                
                if (observer != null) {
                    observer.onClassificationCompleted(result);
                }
                
            } catch (Exception e) {
                handleError("Error classificant imatge: " + e.getMessage(), "classifyImage");
            }
        }, executorService);
    }

    
    private void handleError(String message, String context) {
        System.err.println("Error in " + context + ": " + message);
        
        EventType errorType = switch (context) {
            case "loadImagesFromDirectory", "processImages" -> EventType.PROCESSING_ERROR;
            case "trainNeuralNetwork" -> EventType.TRAINING_ERROR;
            case "classifyImage" -> EventType.CLASSIFICATION_ERROR;
            default -> EventType.PROCESSING_ERROR;
        };
        
        notificationService.publish(new ErrorEvent(errorType, message, context));
        
        if (observer != null) {
            observer.onError(message, context);
        }
    }
    
    private double[] convertLabelsToOutput(String coverType, String timeOfDay) {
        // Crear array de sortida per tipus de cobertura i moment del dia
        // Primeres 5 posicions: bosc nordic, selva tropical, savanna, costa, ciutat
        // Últimes 3 posicions: dia, nit, crepuscle
        double[] output = new double[8];
        
        // Establir tipus de cobertura
        switch (coverType.toLowerCase()) {
            case "bosc nordic" -> output[0] = 1.0;
            case "selva tropical" -> output[1] = 1.0;
            case "savanna" -> output[2] = 1.0;
            case "costa" -> output[3] = 1.0;
            case "ciutat" -> output[4] = 1.0;
        }
        
        // Establir moment del dia
        switch (timeOfDay.toLowerCase()) {
            case "dia" -> output[5] = 1.0;
            case "nit" -> output[6] = 1.0;
            case "crepuscle" -> output[7] = 1.0;
        }
        
        return output;
    }
    
    private String[] convertOutputToLabels(double[] output) {
        // Trobar índex màxim per tipus de cobertura (primeres 5 posicions)
        int maxCoverTypeIndex = 0;
        for (int i = 1; i < 5; i++) {
            if (output[i] > output[maxCoverTypeIndex]) {
                maxCoverTypeIndex = i;
            }
        }
        
        // Trobar índex màxim per moment del dia (últimes 3 posicions)
        int maxTimeOfDayIndex = 0;
        for (int i = 1; i < 3; i++) {
            if (output[5 + i] > output[5 + maxTimeOfDayIndex]) {
                maxTimeOfDayIndex = i;
            }
        }
        
        String coverType = switch (maxCoverTypeIndex) {
            case 0 -> "bosc nordic";
            case 1 -> "selva tropical";
            case 2 -> "savanna";
            case 3 -> "costa";
            case 4 -> "ciutat";
            default -> "unknown";
        };
        
        String timeOfDay = switch (maxTimeOfDayIndex) {
            case 0 -> "dia";
            case 1 -> "nit";
            case 2 -> "crepuscle";
            default -> "unknown";
        };
        
        return new String[]{coverType, timeOfDay};
    }
    
    private double[] getConfidences(double[] output) {
        // Obtenir confiança per tipus de cobertura (màxim de primeres 5 posicions)
        double maxCoverType = output[0];
        for (int i = 1; i < 5; i++) {
            if (output[i] > maxCoverType) {
                maxCoverType = output[i];
            }
        }
        
        // Obtenir confiança per moment del dia (màxim d'últimes 3 posicions)
        double maxTimeOfDay = output[5];
        for (int i = 6; i < 8; i++) {
            if (output[i] > maxTimeOfDay) {
                maxTimeOfDay = output[i];
            }
        }
        
        return new double[]{maxCoverType, maxTimeOfDay};
    }
    
    private double[][] applyClassWeighting(double[][] inputs, double[][] expectedOutputs) {
        // Calcular freqüències de classes per ponderació
        Map<String, Integer> coverTypeCounts = new HashMap<>();
        Map<String, Integer> timeCounts = new HashMap<>();
        
        for (double[] output : expectedOutputs) {
            // Comptar tipus de cobertura
            for (int i = 0; i < 5; i++) {
                if (output[i] == 1.0) {
                    String coverType = getCoverTypeName(i);
                    coverTypeCounts.put(coverType, coverTypeCounts.getOrDefault(coverType, 0) + 1);
                    break;
                }
            }
            
            // Comptar períodes de temps
            for (int i = 5; i < 8; i++) {
                if (output[i] == 1.0) {
                    String timeType = getTimeName(i - 5);
                    timeCounts.put(timeType, timeCounts.getOrDefault(timeType, 0) + 1);
                    break;
                }
            }
        }
        
        // Per ara, retornar dades originals (ponderació de classes requeriria modificar funció de pèrdua)
        // Això és un placeholder per implementació futura
        System.out.println("Distribució classes - Tipus cobertura: " + coverTypeCounts);
        System.out.println("Distribució classes - Períodes temps: " + timeCounts);
        
        return inputs;
    }
    
    private String getCoverTypeName(int index) {
        return switch (index) {
            case 0 -> "bosc nordic";
            case 1 -> "selva tropical";
            case 2 -> "savanna";
            case 3 -> "costa";
            case 4 -> "ciutat";
            default -> "unknown";
        };
    }
    
    private String getTimeName(int index) {
        return switch (index) {
            case 0 -> "dia";
            case 1 -> "nit";
            case 2 -> "crepuscle";
            default -> "unknown";
        };
    }
    
    public List<ImageData> getLoadedImages() {
        return new ArrayList<>(loadedImages);
    }
    
    public List<ImageData> getProcessedImages() {
        return new ArrayList<>(processedImages);
    }
    
    public boolean isModelTrained() {
        return isModelTrained;
    }
    
    public void saveModel(String filePath) throws IOException {
        if (!isModelTrained) {
            throw new IllegalStateException("No hi ha model entrenat per desar");
        }
        
        // Desar la xarxa neuronal
        neuralNetwork.saveModel(filePath);
        
        // Desar metadades addicionals del model
        try (java.io.PrintWriter writer = new java.io.PrintWriter(filePath + ".meta")) {
            writer.println("# Metadades Model Xarxa Neuronal");
            writer.println("feature_type=" + (useHSVFeatures ? "HSV" : "9COLOR"));
            writer.println("input_size=" + neuralNetwork.getInputSize());
            writer.println("training_samples=" + processedImages.size());
            writer.println("cover_types=" + NeuralNetworkWrapper.COVER_TYPE_OUTPUTS);
            writer.println("time_periods=" + NeuralNetworkWrapper.TIME_OF_DAY_OUTPUTS);
            writer.println("timestamp=" + System.currentTimeMillis());
        }
        
        System.out.println("Model desat a: " + filePath);
    }
    
    public void loadModel(String filePath) throws IOException {
        // Carregar la xarxa neuronal
        neuralNetwork.loadModel(filePath);
        
        // Carregar metadades del model si estan disponibles
        java.io.File metaFile = new java.io.File(filePath + ".meta");
        if (metaFile.exists()) {
            try (java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(metaFile))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("feature_type=")) {
                        String featureType = line.substring("feature_type=".length());
                        this.useHSVFeatures = "HSV".equals(featureType);
                    }
                }
            }
        }
        
        isModelTrained = true;
        System.out.println("Model carregat des de: " + filePath);
    }
    
    
    public void shutdown() {
        executorService.shutdown();
    }
}