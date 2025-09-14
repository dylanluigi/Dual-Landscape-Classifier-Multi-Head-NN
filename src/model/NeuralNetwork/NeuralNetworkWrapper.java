package model.NeuralNetwork;

/**
 * Wrapper avançat per la xarxa neuronal multi-head amb funcionalitats d'entrenament.
 * 
 * Aquesta classe encapsula la complexitat de l'entrenament i configuració de la xarxa neuronal,
 * proporcionant una interfície simplificada amb múltiples estratègies d'optimització:
 * 
 * Característiques principals:
 * - Gestió de xarxa multi-head (classificació tipus cobertura + moment del dia)
 * - Estratègies d'entrenament configurables (baseline, light, moderate, aggressive)
 * - Tècniques d'optimització: dropout, early stopping, validation split
 * - Data augmentation amb múltiples tècniques
 * - Monitoreig per separat de cada cap de classificació
 * - Entrenament amb regularització gradual
 * - Gestió de models (save/load) amb serialització
 * 
 * Arquitectura suportada:
 * - Entrada: HSV (256 features) o 9-color (9 features)
 * - Backbone compartit: 2 capes ocultes (128→64 neurones)
 * - Cap 1: 5 classes tipus cobertura
 * - Cap 2: 3 classes moment del dia
 * 
 * @author Dylan Canning Garcia
 * @version 2.0
 * @since 1.0
 */
public class NeuralNetworkWrapper {
    
    /**
     * Interfície funcional per rebre notificacions de progrés durant l'entrenament.
     * Permet la implementació de barres de progrés i monitoratge en temps real.
     */
    @FunctionalInterface
    public interface TrainingProgressCallback {
        /**
         * Cridat periòdicament durant l'entrenament per reportar progrés.
         * 
         * @param epoch Època actual d'entrenament
         * @param totalEpochs Nombre total d'èpoques configurades
         * @param accuracy Precisió actual de validació (0.0-1.0)
         */
        void onProgress(int epoch, int totalEpochs, double accuracy);
    }
    
    // ========== XARXA NEURONAL PRINCIPAL ==========
    
    /** Instància de la xarxa neuronal multi-head */
    private MultiHeadNetwork network;
    
    // ========== CONSTANTS D'ARQUITECTURA ==========
    
    /** Mida d'entrada per característiques 9-color bàsiques */
    private static final int COLOR_INPUT_SIZE = 9;
    
    /** Mida d'entrada per histograma HSV complet (16x16 bins) */
    private static final int HSV_INPUT_SIZE = 256;
    
    /** Neurones de la primera capa oculta del backbone */
    public static final int HIDDEN_SIZE_1 = 128;
    
    /** Neurones de la segona capa oculta del backbone */
    public static final int HIDDEN_SIZE_2 = 64;
    
    /** Classes de sortida del cap de cobertura (bosc nòrdic, selva tropical, savanna, costa, ciutat) */
    public static final int COVER_TYPE_OUTPUTS = 5;
    
    /** Classes de sortida del cap de moment del dia (dia, nit, crepuscle) */
    public static final int TIME_OF_DAY_OUTPUTS = 3;
    
    /** Mida total de sortida combinada (5 + 3 = 8) */
    public static final int TOTAL_OUTPUT_SIZE = COVER_TYPE_OUTPUTS + TIME_OF_DAY_OUTPUTS;
    // ========== PARÀMETRES D'ENTRENAMENT BÀSICS ==========
    
    /** Nombre màxim d'èpoques d'entrenament (incrementat per regularització) */
    private int maxEpochs = 200;
    
    /** Mida del batch per mini-batch gradient descent */
    private int batchSize = 16;
    
    /** Mode d'extracció de característiques (true=HSV, false=9-color) */
    private boolean isHSVMode = false;
    
    /** Proporció de dades per validació (20% estàndard) */
    private double validationSplit = 0.2;
    
    /** Multiplicador per augmentació de dades (0=sense, 1=lleu, 2=moderat, 3=agressiu) */
    private int augmentationMultiplier = 0;
    
    // ========== INTERRUPTORS D'OPTIMITZACIÓ ==========
    
    /** Activar totes les optimitzacions per defecte */
    private boolean enableOptimizations = true;
    
    /** Activar dropout per regularització */
    private boolean enableDropout = true;
    
    /** Activar early stopping basat en validació */
    private boolean enableEarlyStopping = true;
    
    /** Activar divisió de dades train/validation */
    private boolean enableValidationSplit = true;
    
    /** Activar augmentació de dades per robustesa */
    private boolean enableDataAugmentation = true;
    
    /** Activar monitoreig separat per cada cap */
    private boolean enablePerHeadMonitoring = true;
    
    /** Activar programació de learning rate */
    private boolean enableLRScheduling = false;
    
    /** Activar pesatge de classes per desequilibri */
    private boolean enableClassWeighting = false;
    
    /** Taxa d'aprenentatge inicial */
    private double learningRate = 0.003;
    
    /** Seed per reproductibilitat d'experiments */
    private long randomSeed = System.currentTimeMillis();
    
    // ========== CONFIGURACIÓ EARLY STOPPING GRANULAR ==========
    
    /** Paciència per al cap de cobertura (permet aprenentatge més lent) */
    private int coverHeadPatience = 30;
    
    /** Paciència per al cap de moment del dia (pot necessitar més temps) */
    private int timeHeadPatience = 50;
    
    /** Paciència conjunta (atura quan ambdós caps deixen de millorar) */
    private int jointPatience = 50;
    
    /**
     * Constructor per defecte amb característiques 9-color.
     */
    public NeuralNetworkWrapper() {
        initializeNetworks(false); // Per defecte: característiques 9-color
    }
    
    /**
     * Constructor amb selecció de tipus de característiques.
     * 
     * @param useHSV true per HSV histograma (256 features), false per 9-color (9 features)
     */
    public NeuralNetworkWrapper(boolean useHSV) {
        initializeNetworks(useHSV);
    }
    
    /**
     * Constructor amb configuració personalitzada d'entrenament.
     * 
     * @param useHSV Tipus de característiques a utilitzar
     * @param epochs Nombre màxim d'èpoques d'entrenament
     * @param batchSize Mida del batch per mini-batch SGD
     */
    public NeuralNetworkWrapper(boolean useHSV, int epochs, int batchSize) {
        this.maxEpochs = epochs;
        this.batchSize = batchSize;
        initializeNetworks(useHSV);
    }
    
    /**
     * Constructor per comparació amb/sense optimitzacions.
     * Útil per experimentació i ablation studies.
     * 
     * @param useHSV Tipus de característiques
     * @param enableOptimizations true per activar totes les optimitzacions, false per baseline
     */
    public NeuralNetworkWrapper(boolean useHSV, boolean enableOptimizations) {
        this.enableOptimizations = enableOptimizations;
        if (!enableOptimizations) {
            // Desactivar totes les optimitzacions per comparació baseline
            this.enableDropout = false;
            this.enableEarlyStopping = false;
            this.enableValidationSplit = false;
            this.enableDataAugmentation = false;
            this.enablePerHeadMonitoring = false;
            this.maxEpochs = 5000; // Nombre original alt d'èpoques
            this.batchSize = 32;   // Mida de batch original
        }
        initializeNetworks(useHSV);
    }
    
    /**
     * Configura individualment les optimitzacions d'entrenament.
     * Permet control granular sobre cada tècnica d'optimització.
     * 
     * @param dropout Activar regularització dropout
     * @param earlyStopping Activar aturada primerenca
     * @param validationSplit Activar divisió train/validation
     * @param dataAugmentation Activar augmentació de dades
     * @param perHeadMonitoring Activar monitoreig per caps
     * @param seed Seed per reproductibilitat
     */
    public void setOptimizationSettings(boolean dropout, boolean earlyStopping, 
                                       boolean validationSplit, boolean dataAugmentation,
                                       boolean perHeadMonitoring, long seed) {
        this.enableDropout = dropout;
        this.enableEarlyStopping = earlyStopping;
        this.enableValidationSplit = validationSplit;
        this.enableDataAugmentation = dataAugmentation;
        this.enablePerHeadMonitoring = perHeadMonitoring;
        this.randomSeed = seed;
    }
    
    /**
     * Configura optimitzacions avançades experimentals.
     * 
     * @param lrScheduling Activar programació de learning rate
     * @param classWeighting Activar pesatge de classes
     * @param learningRate Taxa d'aprenentatge inicial
     */
    public void setAdvancedOptimizationSettings(boolean lrScheduling, boolean classWeighting, double learningRate) {
        this.enableLRScheduling = lrScheduling;
        this.enableClassWeighting = classWeighting;
        this.learningRate = learningRate;
    }
    
    /**
     * Estableix la taxa de dropout per regularització.
     * 
     * @param rate Taxa de dropout (0.0-0.5 recomanat)
     */
    public void setDropoutRate(double rate) {
        if (network != null) {
            network.setDropoutRate(rate);
        }
    }
    
    /**
     * Estableix la taxa d'aprenentatge.
     * 
     * @param rate Taxa d'aprenentatge (0.001-0.01 recomanat)
     */
    public void setLearningRate(double rate) {
        this.learningRate = rate;
        if (network != null) {
            network.setLearningRate(rate);
        }
    }
    
    /**
     * Obté la instància de la xarxa neuronal interna.
     * 
     * @return Xarxa neuronal multi-head
     */
    public MultiHeadNetwork getNetwork() {
        return network;
    }
    
    /**
     * Configura una estratègia d'entrenament predefinida.
     * 
     * Estratègies disponibles:
     * - "baseline": Sense optimitzacions (comparació)
     * - "light": Optimitzacions lleugeres (datasets petits)
     * - "moderate": Optimitzacions moderades (recomanat per defecte)
     * - "aggressive": Optimitzacions agressives (datasets grans/overfitting)
     * 
     * @param strategy Nom de l'estratègia a aplicar
     */
    public void setTrainingStrategy(String strategy) {
        switch (strategy.toLowerCase()) {
            case "baseline":
                // Configuració baseline sense optimitzacions
                enableDropout = false;
                enableEarlyStopping = false;
                enableValidationSplit = false;
                enableDataAugmentation = false;
                enablePerHeadMonitoring = false;
                maxEpochs = 500;
                batchSize = 32;
                network.setDropoutRate(0.0);
                break;
                
            case "light":
                // Configuració lleugera per datasets petits
                enableDropout = true;
                enableEarlyStopping = true;
                enableValidationSplit = true;
                enableDataAugmentation = true;
                enablePerHeadMonitoring = true;
                maxEpochs = 200;
                batchSize = 16;
                augmentationMultiplier = 1; // Augmentació lleugera
                network.setDropoutRate(0.05); // Dropout molt lleu
                break;
                
            case "moderate":
                // Configuració moderada (recomanada per defecte)
                enableDropout = true;
                enableEarlyStopping = true;
                enableValidationSplit = true;
                enableDataAugmentation = true;
                enablePerHeadMonitoring = true;
                maxEpochs = 200;
                batchSize = 16;
                augmentationMultiplier = 2; // Augmentació moderada amb múltiples tècniques
                network.setDropoutRate(0.1);
                break;
                
            case "aggressive":
                // Configuració agressiva per combatre overfitting
                enableDropout = true;
                enableEarlyStopping = true;
                enableValidationSplit = true;
                enableDataAugmentation = true;
                enablePerHeadMonitoring = true;
                maxEpochs = 300;
                batchSize = 8;
                augmentationMultiplier = 3; // Augmentació agressiva amb totes les tècniques
                network.setDropoutRate(0.2);
                break;
                
            default:
                System.out.println("Estratègia desconeguda: " + strategy + ". Disponibles: baseline, light, moderate, aggressive");
        }
        
        System.out.println("Estratègia d'entrenament configurada: " + strategy);
    }
    
    /**
     * Inicialitza la xarxa neuronal multi-head amb la configuració especificada.
     * 
     * @param useHSV Tipus de característiques a utilitzar
     */
    private void initializeNetworks(boolean useHSV) {
        this.isHSVMode = useHSV;
        int inputSize = useHSV ? HSV_INPUT_SIZE : COLOR_INPUT_SIZE;
        
        // Crear xarxa multi-head amb backbone compartit
        this.network = new MultiHeadNetwork(inputSize, HIDDEN_SIZE_1, HIDDEN_SIZE_2, randomSeed);
        
        // Configurar xarxa segons les optimitzacions habilitades
        if (!enableDropout) {
            this.network.setDropoutRate(0.0); // Desactivar dropout
        } else {
            this.network.setDropoutRate(0.1); // Comenzar amb dropout lleuger
        }
        
        // Mostrar informació de configuració
        System.out.println("Xarxa multi-head inicialitzada" + (enableOptimizations ? " amb optimitzacions:" : " (baseline):"));
        System.out.println("- Mida entrada: " + inputSize + " (" + (useHSV ? "HSV" : "9-color") + " característiques)");
        System.out.println("- Capa oculta 1: " + HIDDEN_SIZE_1 + " neurones" + (enableDropout ? " (amb dropout)" : ""));
        System.out.println("- Capa oculta 2: " + HIDDEN_SIZE_2 + " neurones" + (enableDropout ? " (amb dropout)" : ""));
        System.out.println("- Sortida cobertura: " + COVER_TYPE_OUTPUTS + " classes");
        System.out.println("- Sortida moment dia: " + TIME_OF_DAY_OUTPUTS + " classes");
        System.out.println("- Optimitzacions: " + 
            (enableDropout ? "Dropout " : "") +
            (enableEarlyStopping ? "EarlyStopping " : "") +
            (enableValidationSplit ? "ValidationSplit " : "") +
            (enableDataAugmentation ? "Augmentation " : "") +
            (enablePerHeadMonitoring ? "PerHeadMonitoring " : "") +
            "Seed=" + randomSeed);
        System.out.println("- Èpoques màximes: " + maxEpochs + ", Mida batch: " + batchSize);
    }
    
    /**
     * Mètode principal d'entrenament de la xarxa multi-head.
     * 
     * Implementa un procés complet d'entrenament amb:
     * - Divisió train/validation automàtica
     * - Mini-batch SGD amb augmentació de dades
     * - Early stopping amb paciència configurable
     * - Monitoreig separat per cada cap
     * - Informes de progrés en temps real
     * 
     * @param inputs Matriu d'entrades [numSamples][inputSize]
     * @param expectedOutputs Matriu de sortides esperades [numSamples][8] (5+3)
     * @param progressCallback Callback per progrés (pot ser null)
     * @return Precisió final en test (0.0-1.0)
     * @throws IllegalArgumentException Si les mides d'entrada no coincideixen
     */
    public double train(double[][] inputs, double[][] expectedOutputs, TrainingProgressCallback progressCallback) {
        if (inputs.length != expectedOutputs.length) {
            throw new IllegalArgumentException("Les matrius d'entrada i sortida han de tenir la mateixa longitud");
        }
        
        int numSamples = inputs.length;
        System.out.println("Entrenant xarxa multi-head amb " + numSamples + " mostres...");
        
        // Dividir dades en conjunts train/validation (o utilitzar tot per entrenament si validació desactivada)
        int valSize = enableValidationSplit ? (int) (numSamples * validationSplit) : 0;
        int trainSize = numSamples - valSize;
        
        if (enableValidationSplit) {
            System.out.println("Mostres entrenament: " + trainSize + ", Mostres validació: " + valSize);
        } else {
            System.out.println("Entrenant amb totes les " + numSamples + " mostres (divisió validació desactivada)");
        }
        
        // Barrejar índexs per divisió aleatòria
        int[] indices = shuffleIndices(numSamples);
        
        // Crear divisions train/validation
        double[][] trainInputs = new double[trainSize][];
        double[][] trainOutputs = new double[trainSize][];
        double[][] valInputs = new double[valSize][];
        double[][] valOutputs = new double[valSize][];
        
        for (int i = 0; i < trainSize; i++) {
            trainInputs[i] = inputs[indices[i]];
            trainOutputs[i] = expectedOutputs[indices[i]];
        }
        
        for (int i = 0; i < valSize; i++) {
            valInputs[i] = inputs[indices[trainSize + i]];
            valOutputs[i] = expectedOutputs[indices[trainSize + i]];
        }
        
        // Convertir sortides one-hot a targets separats per cobertura i moment del dia
        double[][] coverTrainTargets = new double[trainSize][COVER_TYPE_OUTPUTS];
        double[][] timeTrainTargets = new double[trainSize][TIME_OF_DAY_OUTPUTS];
        
        for (int i = 0; i < trainSize; i++) {
            System.arraycopy(trainOutputs[i], 0, coverTrainTargets[i], 0, COVER_TYPE_OUTPUTS);
            System.arraycopy(trainOutputs[i], COVER_TYPE_OUTPUTS, timeTrainTargets[i], 0, TIME_OF_DAY_OUTPUTS);
        }
        
        // Establir learning rate per superar soroll de regularització
        double effectiveLearningRate = enableOptimizations ? this.learningRate : 0.001;
        network.setLearningRate(effectiveLearningRate);
        
        // Entrenar amb early stopping
        double bestValAccuracy = 0.0;
        double bestCoverAccuracy = 0.0;
        double bestTimeAccuracy = 0.0;
        
        // MÈTRIQUES EARLY-STOPPING CONFIGURABLES:
        // Valors de paciència diferents per diferents criteris d'aturada
        int patience = enableEarlyStopping ? jointPatience : Integer.MAX_VALUE;
        int patienceCounter = 0;
        int coverPatienceCounter = 0;
        int timePatienceCounter = 0;
        
        for (int epoch = 0; epoch < maxEpochs; epoch++) {
            // Pas d'entrenament
            double trainLoss = trainOneEpoch(trainInputs, coverTrainTargets, timeTrainTargets);
            
            // Pas de validació cada 10 èpoques (o cada època si no hi ha divisió validació)
            int validationFreq = enableValidationSplit ? 10 : 100;
            if (epoch % validationFreq == 0) {
                double[] accuracies;
                
                if (enableValidationSplit && valSize > 0) {
                    accuracies = evaluateAccuracy(valInputs, valOutputs, enablePerHeadMonitoring);
                } else {
                    // Utilitzar conjunt entrenament complet per monitoratge si no hi ha divisió validació
                    accuracies = evaluateAccuracy(inputs, expectedOutputs, enablePerHeadMonitoring);
                }
                
                double coverAccuracy = accuracies[0];
                double timeAccuracy = accuracies[1];
                double jointAccuracy = accuracies[2];
                
                if (enablePerHeadMonitoring) {
                    System.out.println("Època " + epoch + " - Pèrdua Entrenament: " + String.format("%.4f", trainLoss));
                    System.out.println("  Cobertura: " + String.format("%.2f%%", coverAccuracy * 100) + 
                                     ", Moment: " + String.format("%.2f%%", timeAccuracy * 100) + 
                                     ", Conjunta: " + String.format("%.2f%%", jointAccuracy * 100));
                } else {
                    System.out.println("Època " + epoch + " - Pèrdua Entrenament: " + String.format("%.4f", trainLoss) + 
                                     ", Precisió Val: " + String.format("%.2f%%", jointAccuracy * 100));
                }
                
                // Comprovació early stopping - utilitzar el cap més lent o precisió conjunta
                double currentBestMetric;
                if (enablePerHeadMonitoring) {
                    // Aturar basat en el cap d'aprenentatge més lent per assegurar convergència d'ambos
                    currentBestMetric = Math.min(coverAccuracy, timeAccuracy);
                } else {
                    currentBestMetric = jointAccuracy;
                }
                
                if (currentBestMetric > bestValAccuracy) {
                    bestValAccuracy = currentBestMetric;
                    bestCoverAccuracy = coverAccuracy;
                    bestTimeAccuracy = timeAccuracy;
                    patienceCounter = 0;
                } else if (enableEarlyStopping) {
                    patienceCounter++;
                    if (patienceCounter >= patience) {
                        System.out.println("Aturada primerenca a l'època " + epoch);
                        if (enablePerHeadMonitoring) {
                            System.out.println("Millor Cobertura: " + String.format("%.2f%%", bestCoverAccuracy * 100) + 
                                             ", Millor Moment: " + String.format("%.2f%%", bestTimeAccuracy * 100));
                        } else {
                            System.out.println("Millor precisió val: " + String.format("%.2f%%", bestValAccuracy * 100));
                        }
                        break;
                    }
                }
                
                if (progressCallback != null) {
                    progressCallback.onProgress(epoch, maxEpochs, jointAccuracy);
                }
            }
        }
        
        // Avaluació final sobre totes les dades
        double[] finalAccuracies = evaluateAccuracy(inputs, expectedOutputs, true);
        double finalAccuracy = finalAccuracies[2]; // Precisió conjunta
        
        System.out.println("Entrenament completat!");
        if (enablePerHeadMonitoring) {
            System.out.println("Millor Precisió Cobertura: " + String.format("%.2f%%", bestCoverAccuracy * 100));
            System.out.println("Millor Precisió Moment: " + String.format("%.2f%%", bestTimeAccuracy * 100));
        }
        System.out.println("Millor Precisió Validació: " + String.format("%.2f%%", bestValAccuracy * 100));
        System.out.println("Precisió Final Test: " + String.format("%.2f%%", finalAccuracy * 100));
        
        return finalAccuracy;
    }
    
    /**
     * Entrena una època completa amb mini-batch SGD i augmentació de dades.
     * 
     * Implementa:
     * - Barrejat d'índexs per millor convergència SGD
     * - Mini-batch training amb mida configurable
     * - Augmentació de dades amb múltiples tècniques
     * - Acumulació de pèrdua per època
     * 
     * @param inputs Entrades d'entrenament
     * @param coverTargets Targets per classificació de cobertura
     * @param timeTargets Targets per classificació de moment
     * @return Pèrdua mitjana de l'època
     */
    private double trainOneEpoch(double[][] inputs, double[][] coverTargets, double[][] timeTargets) {
        double epochLoss = 0;
        int totalSamples = 0;
        
        // Barrejar ordre d'entrenament cada època per millor convergència SGD
        int[] shuffledIndices = shuffleIndices(inputs.length);
        
        // Crear batches per entrenament mini-batch
        int effectiveBatchSize = Math.min(batchSize, inputs.length);
        int numBatches = (int) Math.ceil((double) inputs.length / effectiveBatchSize);
        
        for (int batchIdx = 0; batchIdx < numBatches; batchIdx++) {
            int batchStart = batchIdx * effectiveBatchSize;
            int batchEnd = Math.min(batchStart + effectiveBatchSize, inputs.length);
            double batchLoss = 0;
            int batchSamples = 0;
            
            // Acumular gradients sobre el batch
            for (int i = batchStart; i < batchEnd; i++) {
                int sample = shuffledIndices[i];
                
                // Entrenar amb mostra original
                batchLoss += network.trainOneSample(inputs[sample], coverTargets[sample], timeTargets[sample]);
                batchSamples++;
                
                // Aplicar augmentació comprensiva a nivell de característiques si està habilitada
                if (enableDataAugmentation) {
                    for (int aug = 0; aug < augmentationMultiplier; aug++) {
                        // Múltiples tècniques d'augmentació per robustesa
                        double[] augmentedInput;
                        
                        switch (aug % 3) {
                            case 0:
                                // Augmentació soroll gaussià (0.1% soroll)
                                augmentedInput = addGaussianNoise(inputs[sample], 0.001);
                                break;
                            case 1:
                                // Augmentació dropout de característiques (eliminar aleatòriament 5%)
                                augmentedInput = addFeatureDropout(inputs[sample], 0.05);
                                break;
                            case 2:
                                // Augmentació escalat (±2% escalat)
                                augmentedInput = addScaling(inputs[sample], 0.02);
                                break;
                            default:
                                augmentedInput = addGaussianNoise(inputs[sample], 0.001);
                        }
                        
                        batchLoss += network.trainOneSample(augmentedInput, coverTargets[sample], timeTargets[sample]);
                        batchSamples++;
                    }
                }
            }
            
            epochLoss += batchLoss;
            totalSamples += batchSamples;
        }
        
        return epochLoss / totalSamples;
    }
    
    /**
     * DETALLS D'AUGMENTACIÓ DE DADES:
     * 
     * 1. Soroll Gaussià: Afegeix petites variacions aleatòries (0.1% del rang de característiques)
     *    - Simula soroll de mesurament i variacions lluminoses menors
     *    - Aplicat a totes les característiques uniformement
     * 
     * 2. Dropout de Característiques: Elimina aleatòriament 5% de característiques
     *    - Simula dades perdudes o corrompudes
     *    - Força la xarxa a no dependre de característiques específiques
     * 
     * 3. Augmentació d'Escalat: Aplica escalat de ±2% a totes les característiques
     *    - Simula variacions menors d'exposició/brillantor
     *    - Manté relacions entre característiques afegint variabilitat
     * 
     * Totes les augmentacions preserven el rang normalitzat [0,1]
     * i s'apliquen per època amb controls de multiplicador.
     */
    
    /**
     * Afegeix soroll gaussià a les característiques per augmentació.
     * Simula variacions naturals en mesurament i condicions d'il·luminació.
     * 
     * @param original Vector de característiques original
     * @param noiseLevel Nivell de soroll (desviació estàndard)
     * @return Vector amb soroll afegit, mantenit en rang [0,1]
     */
    private double[] addGaussianNoise(double[] original, double noiseLevel) {
        double[] noisy = new double[original.length];
        java.util.Random random = new java.util.Random();
        
        for (int i = 0; i < original.length; i++) {
            double noise = random.nextGaussian() * noiseLevel;
            noisy[i] = Math.max(0.0, Math.min(1.0, original[i] + noise)); // Mantenir rang [0,1]
        }
        
        return noisy;
    }
    
    /**
     * Aplica dropout a característiques individuals per augmentació.
     * Força la xarxa a ser robust davant característiques perdudes.
     * 
     * @param original Vector de característiques original
     * @param dropoutRate Proporció de característiques a eliminar (0.0-1.0)
     * @return Vector amb algunes característiques posades a zero
     */
    private double[] addFeatureDropout(double[] original, double dropoutRate) {
        double[] dropped = new double[original.length];
        java.util.Random random = new java.util.Random();
        
        for (int i = 0; i < original.length; i++) {
            if (random.nextDouble() < dropoutRate) {
                dropped[i] = 0.0; // Eliminar característica
            } else {
                dropped[i] = original[i];
            }
        }
        
        return dropped;
    }
    
    /**
     * Aplica escalat uniforme a totes les característiques per augmentació.
     * Simula variacions globals de brillantor o exposició.
     * 
     * @param original Vector de característiques original
     * @param scaleVariance Variància del factor d'escalat
     * @return Vector escalat, mantenit en rang [0,1]
     */
    private double[] addScaling(double[] original, double scaleVariance) {
        double[] scaled = new double[original.length];
        java.util.Random random = new java.util.Random();
        
        // Generar factor d'escalat: 1.0 ± scaleVariance
        double scaleFactor = 1.0 + (random.nextGaussian() * scaleVariance);
        scaleFactor = Math.max(0.8, Math.min(1.2, scaleFactor)); // Limitar a ±20%
        
        for (int i = 0; i < original.length; i++) {
            scaled[i] = Math.max(0.0, Math.min(1.0, original[i] * scaleFactor)); // Mantenir rang [0,1]
        }
        
        return scaled;
    }
    
    /**
     * Avalua precisió per compatibilitat amb mètodes antics.
     * 
     * @param inputs Entrades de test
     * @param expectedOutputs Sortides esperades
     * @return Precisió conjunta (ambdos caps correctes)
     */
    private double evaluateAccuracy(double[][] inputs, double[][] expectedOutputs) {
        return evaluateAccuracy(inputs, expectedOutputs, false)[2]; // Retornar precisió conjunta per compatibilitat
    }
    
    /**
     * Avalua precisió per ambdos caps per separat i conjuntament.
     * 
     * @param inputs Entrades de test
     * @param expectedOutputs Sortides esperades one-hot
     * @param verbose Si true, imprimeix detalls de precisió
     * @return Array: [precisióCobertura, precisióMoment, precisióConjunta]
     */
    private double[] evaluateAccuracy(double[][] inputs, double[][] expectedOutputs, boolean verbose) {
        int correctCoverType = 0;
        int correctTimeOfDay = 0;
        int correctBoth = 0;
        
        // Evaluar cada mostra individualment
        for (int i = 0; i < inputs.length; i++) {
            double[] predicted = predict(inputs[i]);
            String[] predictedLabels = convertOutputToLabels(predicted);
            String[] expectedLabels = convertOutputToLabels(expectedOutputs[i]);
            
            boolean coverTypeCorrect = predictedLabels[0].equals(expectedLabels[0]);
            boolean timeOfDayCorrect = predictedLabels[1].equals(expectedLabels[1]);
            
            if (coverTypeCorrect) correctCoverType++;
            if (timeOfDayCorrect) correctTimeOfDay++;
            if (coverTypeCorrect && timeOfDayCorrect) correctBoth++;
        }
        
        double coverAccuracy = (double) correctCoverType / inputs.length;
        double timeAccuracy = (double) correctTimeOfDay / inputs.length;
        double jointAccuracy = (double) correctBoth / inputs.length;
        
        if (verbose) {
            System.out.println("  Precisió Tipus Cobertura: " + String.format("%.2f%%", coverAccuracy * 100));
            System.out.println("  Precisió Moment del Dia: " + String.format("%.2f%%", timeAccuracy * 100));
            System.out.println("  Precisió Conjunta: " + String.format("%.2f%%", jointAccuracy * 100));
        }
        
        return new double[]{coverAccuracy, timeAccuracy, jointAccuracy};
    }
    
    private java.util.Random shuffleRandom = null;
    
    /**
     * Barreja índexs utilitzant algoritme Fisher-Yates amb seed reproductible.
     * 
     * @param size Nombre d'índexs a barrejar
     * @return Array d'índexs barrejats
     */
    private int[] shuffleIndices(int size) {
        int[] indices = new int[size];
        for (int i = 0; i < size; i++) {
            indices[i] = i;
        }
        
        // Utilitzar random amb seed per reproductibilitat
        if (shuffleRandom == null) {
            shuffleRandom = new java.util.Random(randomSeed);
        }
        
        // Algoritme Fisher-Yates per barrejat uniforme
        for (int i = size - 1; i > 0; i--) {
            int j = shuffleRandom.nextInt(i + 1);
            int temp = indices[i];
            indices[i] = indices[j];
            indices[j] = temp;
        }
        
        return indices;
    }
    
    /**
     * Prova si la xarxa pot fer overfitting sobre un petit subconjunt de dades.
     * Això verifica que l'arquitectura de la xarxa pot aprendre abans d'afegir regularització.
     * 
     * Test d'overfitting:
     * - Desactiva totes les regularitzacions temporalment
     * - Entrena sobre un subconjunt petit de dades
     * - Hauria d'assolir >95% precisió si l'arquitectura és correcta
     * 
     * @param inputs Dades d'entrada completes
     * @param expectedOutputs Sortides esperades completes
     * @param subsetSize Mida del subconjunt per provar overfitting
     * @return Precisió final del test d'overfitting
     */
    public double testOverfittingCapability(double[][] inputs, double[][] expectedOutputs, int subsetSize) {
        System.out.println("Provant capacitat d'overfitting amb " + subsetSize + " mostres...");
        
        // Desactivar temporalment tota la regularització
        boolean origDropout = enableDropout;
        boolean origEarlyStopping = enableEarlyStopping;
        boolean origValidationSplit = enableValidationSplit;
        boolean origDataAugmentation = enableDataAugmentation;
        
        enableDropout = false;
        enableEarlyStopping = false;
        enableValidationSplit = false;
        enableDataAugmentation = false;
        network.setDropoutRate(0.0);
        
        // Utilitzar un subconjunt petit
        int actualSubsetSize = Math.min(subsetSize, inputs.length);
        double[][] subsetInputs = new double[actualSubsetSize][];
        double[][] subsetOutputs = new double[actualSubsetSize][];
        
        for (int i = 0; i < actualSubsetSize; i++) {
            subsetInputs[i] = inputs[i];
            subsetOutputs[i] = expectedOutputs[i];
        }
        
        // Entrenar durant moltes èpoques per veure si pot fer overfitting
        int originalEpochs = maxEpochs;
        maxEpochs = 500; // Moltes èpoques per test d'overfitting
        
        double finalAccuracy = train(subsetInputs, subsetOutputs, null);
        
        // Restaurar configuració original
        enableDropout = origDropout;
        enableEarlyStopping = origEarlyStopping;
        enableValidationSplit = origValidationSplit;
        enableDataAugmentation = origDataAugmentation;
        maxEpochs = originalEpochs;
        
        if (origDropout) {
            network.setDropoutRate(0.1);
        }
        
        System.out.println("Test d'overfitting completat. Precisió final: " + String.format("%.2f%%", finalAccuracy * 100));
        System.out.println("Si precisió < 95%, pot haver-hi un problema arquitectònic.");
        
        return finalAccuracy;
    }
    
    /**
     * PROGRAMACIÓ DE LEARNING RATE:
     * Entrenar amb introducció gradual de regularització i decay de learning rate.
     * 
     * Aquesta estratègia d'entrenament multifase permet:
     * - Aprenentatge inicial ràpid sense regularització
     * - Introducció gradual d'optimitzacions
     * - Refinament final amb regularització completa
     * 
     * Fase 1: Sense regularització, LR alt (50 èpoques)
     * Fase 2: Dropout lleuger, LR mig (50 èpoques)
     * Fase 3: Afegir augmentació, LR baix (50 èpoques)
     * Fase 4: Regularització completa, LR més baix (èpoques restants)
     * 
     * @param inputs Dades d'entrada d'entrenament
     * @param expectedOutputs Sortides esperades
     * @param progressCallback Callback de progrés
     * @return Precisió final després de totes les fases
     */
    public double trainWithGradualRegularization(double[][] inputs, double[][] expectedOutputs, TrainingProgressCallback progressCallback) {
        System.out.println("Entrenant amb introducció gradual de regularització...");
        
        // Fase 1: Entrenar sense regularització per aprenentatge inicial
        System.out.println("Fase 1: Sense regularització (50 èpoques)");
        enableDropout = false;
        enableDataAugmentation = false;
        network.setDropoutRate(0.0);
        maxEpochs = 50;
        train(inputs, expectedOutputs, progressCallback);
        
        // Fase 2: Afegir dropout lleuger
        System.out.println("Fase 2: Dropout lleuger (50 èpoques)");
        enableDropout = true;
        network.setDropoutRate(0.1);
        maxEpochs = 50;
        train(inputs, expectedOutputs, progressCallback);
        
        // Fase 3: Afegir augmentació de dades
        System.out.println("Fase 3: Afegir augmentació (50 èpoques)");
        enableDataAugmentation = true;
        maxEpochs = 50;
        train(inputs, expectedOutputs, progressCallback);
        
        // Fase 4: Regularització completa
        System.out.println("Fase 4: Regularització completa (èpoques restants)");
        network.setDropoutRate(0.2);
        maxEpochs = 200;
        double finalAccuracy = train(inputs, expectedOutputs, progressCallback);
        
        System.out.println("Entrenament amb regularització gradual completat.");
        return finalAccuracy;
    }
    
    /**
     * Realitza una predicció amb la xarxa neuronal multi-head.
     * 
     * @param input Vector de característiques d'entrada
     * @return Array de probabilitats [cobertura(5) + moment(3) = 8 total]
     * @throws IllegalArgumentException Si la mida d'entrada no coincideix
     */
    public double[] predict(double[] input) {
        int expectedSize = isHSVMode ? HSV_INPUT_SIZE : COLOR_INPUT_SIZE;
        if (input.length != expectedSize) {
            throw new IllegalArgumentException("La mida d'entrada ha de ser " + expectedSize + " per característiques " + (isHSVMode ? "HSV" : "9-color"));
        }
        
        // Utilitzar la xarxa multi-head per predicció
        return network.predict(input);
    }
    
    /**
     * Converteix sortida numèrica de la xarxa a etiquetes de text.
     * Troba l'índex de màxima probabilitat per cada cap i el mapeja a etiqueta.
     * 
     * @param output Vector de probabilitats de sortida [8 elements]
     * @return Array amb [etiquetaCobertura, etiquetaMoment]
     */
    private String[] convertOutputToLabels(double[] output) {
        // Trobar índex màxim per tipus de cobertura (primeres 5 posicions)
        int maxCoverTypeIndex = 0;
        for (int i = 1; i < COVER_TYPE_OUTPUTS; i++) {
            if (output[i] > output[maxCoverTypeIndex]) {
                maxCoverTypeIndex = i;
            }
        }
        
        // Trobar índex màxim per moment del dia (últimes 3 posicions)
        int maxTimeOfDayIndex = 0;
        for (int i = 1; i < TIME_OF_DAY_OUTPUTS; i++) {
            if (output[COVER_TYPE_OUTPUTS + i] > output[COVER_TYPE_OUTPUTS + maxTimeOfDayIndex]) {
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
    
    
    /**
     * Desa el model entrenat al sistema de fitxers.
     * 
     * Crea múltiples fitxers per un model complet:
     * - fitxer_network.ltim: Xarxa neuronal serialitzada
     * - fitxer_config.txt: Configuració del model
     * - fitxer (base): Fitxer índex del model
     * 
     * @param filePath Path base per desar el model (sense extensió)
     * @throws IOException Si hi ha errors d'E/S durant el desat
     */
    public void saveModel(String filePath) throws java.io.IOException {
        // Crear directori si no existeix
        java.io.File file = new java.io.File(filePath);
        java.io.File parentDir = file.getParentFile();
        if (parentDir != null && !parentDir.exists()) {
            parentDir.mkdirs();
        }
        
        try {
            // Desar la xarxa multi-head
            String networkPath = filePath + "_network.ltim";
            try (java.io.ObjectOutputStream oos = new java.io.ObjectOutputStream(new java.io.FileOutputStream(networkPath))) {
                oos.writeObject(network);
            }
            
            // Desar configuració
            try (java.io.PrintWriter writer = new java.io.PrintWriter(filePath + "_config.txt")) {
                writer.println("# Configuració Xarxa Neuronal Multi-Head");
                writer.println("hsv_mode=" + isHSVMode);
                writer.println("max_epochs=" + maxEpochs);
                writer.println("batch_size=" + batchSize);
                writer.println("input_size=" + getInputSize());
                writer.println("hidden_size_1=" + HIDDEN_SIZE_1);
                writer.println("hidden_size_2=" + HIDDEN_SIZE_2);
                writer.println("cover_type_outputs=" + COVER_TYPE_OUTPUTS);
                writer.println("time_of_day_outputs=" + TIME_OF_DAY_OUTPUTS);
                writer.println("architecture=multi_head");
            }
            
            // Crear fitxer base del model com a punter/índex
            try (java.io.PrintWriter writer = new java.io.PrintWriter(filePath)) {
                writer.println("# Fitxer Índex Model Xarxa Neuronal Multi-Head");
                writer.println("# Aquest fitxer serveix com a base per carregar el model complet");
                writer.println("# Fitxer xarxa: " + new java.io.File(filePath).getName() + "_network.ltim");
                writer.println("created=" + System.currentTimeMillis());
                writer.println("networks=1");
                writer.println("architecture=multi_head");
                writer.println("feature_type=" + (isHSVMode ? "HSV" : "9COLOR"));
            }
            
            System.out.println("Xarxa multi-head desada exitosament a: " + filePath);
            System.out.println("Arquitectura: Backbone compartit amb 2 caps específics de tasca");
            
        } catch (Exception e) {
            throw new java.io.IOException("Error desant model: " + e.getMessage(), e);
        }
    }
    
    /**
     * Carrega un model previament desat des del sistema de fitxers.
     * 
     * Carrega tots els components del model:
     * - Configuració des del fitxer _config.txt
     * - Xarxa neuronal des del fitxer _network.ltim
     * - Validació d'integritat del model
     * 
     * @param filePath Path base del model a carregar (sense extensió)
     * @throws IOException Si hi ha errors de lectura o fitxers perduts
     */
    public void loadModel(String filePath) throws java.io.IOException {
        try {
            System.out.println("Carregant model multi-head des del path base: " + filePath);
            
            // Carregar configuració primer
            java.io.File configFile = new java.io.File(filePath + "_config.txt");
            if (!configFile.exists()) {
                throw new java.io.IOException("Fitxer de configuració del model no trobat: " + configFile.getAbsolutePath() + 
                    "\nAssegura't de seleccionar el fitxer base del model (p.ex., 'mymodel.model') sense cap sufix.");
            }
            
            try (java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(configFile))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("hsv_mode=")) {
                        isHSVMode = Boolean.parseBoolean(line.substring("hsv_mode=".length()));
                    } else if (line.startsWith("max_epochs=")) {
                        maxEpochs = Integer.parseInt(line.substring("max_epochs=".length()));
                    } else if (line.startsWith("batch_size=")) {
                        batchSize = Integer.parseInt(line.substring("batch_size=".length()));
                    }
                }
            }
            
            // Carregar la xarxa multi-head
            String networkPath = filePath + "_network.ltim";
            java.io.File networkFile = new java.io.File(networkPath);
            if (!networkFile.exists()) {
                throw new java.io.IOException("Fitxer xarxa multi-head perdut: " + networkPath);
            }
            
            try (java.io.ObjectInputStream ois = new java.io.ObjectInputStream(new java.io.FileInputStream(networkFile))) {
                network = (MultiHeadNetwork) ois.readObject();
            }
            
            System.out.println("Xarxa multi-head carregada exitosament des de: " + filePath);
            System.out.println("Configuració model: HSV=" + isHSVMode + ", Èpoques=" + maxEpochs + ", BatchSize=" + batchSize);
            System.out.println("Arquitectura: Backbone compartit amb 2 caps específics de tasca");
            
        } catch (Exception e) {
            throw new java.io.IOException("Error carregant model: " + e.getMessage(), e);
        }
    }
    
    /**
     * Valida si un path correspon a un model vàlid.
     * Comprova l'existència de tots els fitxers requerits.
     * 
     * @param filePath Path base del model a validar
     * @return true si tots els fitxers del model existeixen
     */
    public static boolean isValidModelPath(String filePath) {
        // Comprovar si tots els fitxers requerits existeixen per aquest model (versió multi-head)
        java.io.File configFile = new java.io.File(filePath + "_config.txt");
        if (!configFile.exists()) return false;
        
        java.io.File networkFile = new java.io.File(filePath + "_network.ltim");
        return networkFile.exists();
    }
    
    // ========== GETTERS D'INFORMACIÓ DEL MODEL ==========
    
    /**
     * @return Mida del vector d'entrada segons el mode actual
     */
    public int getInputSize() {
        return isHSVMode ? HSV_INPUT_SIZE : COLOR_INPUT_SIZE;
    }
    
    /**
     * @return Mida total del vector de sortida (suma dels dos caps)
     */
    public int getOutputSize() {
        return COVER_TYPE_OUTPUTS + TIME_OF_DAY_OUTPUTS;
    }
    
    /**
     * @return Nombre de classes del cap de cobertura
     */
    public int getCoverTypeOutputs() {
        return COVER_TYPE_OUTPUTS;
    }
    
    /**
     * @return Nombre de classes del cap de moment del dia
     */
    public int getTimeOfDayOutputs() {
        return TIME_OF_DAY_OUTPUTS;
    }
}