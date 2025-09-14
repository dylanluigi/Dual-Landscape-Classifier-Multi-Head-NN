package model.NeuralNetwork;

import java.io.Serializable;
import java.util.Random;

/**
 * Xarxa neuronal multi-head per a classificació multi-sortida.
 * 
 * Aquesta implementació utilitza una arquitectura de xarxa neuronal amb:
 * - Un backbone compartit (dues capes ocultes amb activació ReLU)
 * - Dos caps especialitzats per a diferents tasques de classificació:
 *   • Cap 1: Classificació de tipus de cobertura (5 classes)
 *   • Cap 2: Classificació de moment del dia (3 classes)
 * 
 * Arquitectura detallada:
 * - Entrada: Vector de característiques (HSV o 9 colors)
 * - Capa oculta 1: ReLU + Dropout opcional
 * - Capa oculta 2: ReLU + Dropout opcional  
 * - Cap cobertura: Softmax per 5 tipus (bosc nòrdic, selva tropical, savanna, costa, ciutat)
 * - Cap moment: Softmax per 3 períodes (dia, nit, crepuscle)
 * 
 * Tècniques implementades:
 * - Inicialització Xavier per a millor convergència
 * - Dropout per evitar overfitting
 * - Backpropagation amb gradient descent
 * - Cross-entropy loss per a cada cap
 * 
 * @author Dylan Canning Garcia
 * @version 2.0
 * @since 1.0
 */
public class MultiHeadNetwork implements Serializable {
    
    // ========== ARQUITECTURA DE LA XARXA ==========
    
    /** Mida del vector d'entrada (característiques d'imatge) */
    private final int inputSize;
    
    /** Mida de la primera capa oculta del backbone compartit */
    private final int hiddenSize1;
    
    /** Mida de la segona capa oculta del backbone compartit */
    private final int hiddenSize2;
    
    /** Nombre de sortides del cap de cobertura (5 tipus) */
    private final int coverTypeOutputs = 5;
    
    /** Nombre de sortides del cap de moment del dia (3 períodes) */
    private final int timeOfDayOutputs = 3;
    
    // ========== PESOS DEL BACKBONE COMPARTIT ==========
    
    /** Matriu de pesos entre entrada i primera capa oculta [hiddenSize1][inputSize] */
    private double[][] weightsInputToHidden1;
    
    /** Vector de bias per la primera capa oculta */
    private double[] biasHidden1;
    
    /** Matriu de pesos entre primera i segona capa oculta [hiddenSize2][hiddenSize1] */
    private double[][] weightsHidden1ToHidden2;
    
    /** Vector de bias per la segona capa oculta */
    private double[] biasHidden2;
    
    // ========== CAP 1: CLASSIFICACIÓ TIPUS DE COBERTURA ==========
    
    /** Matriu de pesos del cap de cobertura [coverTypeOutputs][hiddenSize2] */
    private double[][] weightsCoverHead;
    
    /** Vector de bias del cap de cobertura */
    private double[] biasCoverHead;
    
    // ========== CAP 2: CLASSIFICACIÓ MOMENT DEL DIA ==========
    
    /** Matriu de pesos del cap de moment del dia [timeOfDayOutputs][hiddenSize2] */
    private double[][] weightsTimeHead;
    
    /** Vector de bias del cap de moment del dia */
    private double[] biasTimeHead;
    
    // ========== ACTIVACIONS (EMMAGATZEMADES PER BACKPROPAGATION) ==========
    
    /** Activacions de la primera capa oculta */
    private double[] hidden1;
    
    /** Activacions de la segona capa oculta */
    private double[] hidden2;
    
    /** Sortida del cap de cobertura (probabilitats softmax) */
    private double[] coverOutput;
    
    /** Sortida del cap de moment del dia (probabilitats softmax) */
    private double[] timeOutput;
    
    // ========== PARÀMETRES D'ENTRENAMENT ==========
    
    /** Taxa d'aprenentatge per l'optimitzador gradient descent */
    private double learningRate = 0.001;
    
    /** Taxa de dropout per regularització (10% inicial per datasets petits) */
    private double dropoutRate = 0.1;
    
    /** Generador de nombres aleatoris per inicialització i dropout */
    private Random random;
    
    // ========== MÀSCARES DE DROPOUT ==========
    
    /** Màscara de dropout per la primera capa oculta */
    private boolean[] dropoutMask1;
    
    /** Màscara de dropout per la segona capa oculta */
    private boolean[] dropoutMask2;
    
    /**
     * Constructor amb seed aleatòria basada en el temps actual.
     * 
     * @param inputSize Mida del vector d'entrada
     * @param hiddenSize1 Mida de la primera capa oculta
     * @param hiddenSize2 Mida de la segona capa oculta
     */
    public MultiHeadNetwork(int inputSize, int hiddenSize1, int hiddenSize2) {
        this(inputSize, hiddenSize1, hiddenSize2, System.currentTimeMillis());
    }
    
    /**
     * Constructor complet amb seed específica per reproductibilitat.
     * 
     * @param inputSize Mida del vector d'entrada (nombre de característiques)
     * @param hiddenSize1 Mida de la primera capa oculta del backbone
     * @param hiddenSize2 Mida de la segona capa oculta del backbone
     * @param seed Seed per al generador de nombres aleatoris (reproductibilitat)
     */
    public MultiHeadNetwork(int inputSize, int hiddenSize1, int hiddenSize2, long seed) {
        this.inputSize = inputSize;
        this.hiddenSize1 = hiddenSize1;
        this.hiddenSize2 = hiddenSize2;
        this.random = new Random(seed);
        
        // Inicialitzar pesos amb Xavier i activacions
        initializeWeights();
        initializeActivations();
    }
    
    /**
     * Inicialitza tots els pesos de la xarxa utilitzant inicialització Xavier.
     * Aquesta tècnica ajuda a mantenir la variància dels gradients durant
     * l'entrenament, millorant la convergència.
     * 
     * Formula Xavier: W ~ N(0, sqrt(2/n_in))
     * on n_in és el nombre de neurones de la capa anterior.
     */
    private void initializeWeights() {
        // Calcular factors d'escala Xavier per cada capa
        double scale1 = Math.sqrt(2.0 / inputSize);        // Entrada -> Hidden1
        double scale2 = Math.sqrt(2.0 / hiddenSize1);      // Hidden1 -> Hidden2
        double scaleCover = Math.sqrt(2.0 / hiddenSize2);  // Hidden2 -> Cap cobertura
        double scaleTime = Math.sqrt(2.0 / hiddenSize2);   // Hidden2 -> Cap moment
        
        // Inicialitzar pesos entrada -> primera capa oculta
        weightsInputToHidden1 = new double[hiddenSize1][inputSize];
        biasHidden1 = new double[hiddenSize1];
        for (int i = 0; i < hiddenSize1; i++) {
            for (int j = 0; j < inputSize; j++) {
                // Distribució gaussiana escalada per Xavier
                weightsInputToHidden1[i][j] = (random.nextGaussian()) * scale1;
            }
            // Bias inicialitzats a zero (pràctica estàndard)
            biasHidden1[i] = 0.0;
        }
        
        // Inicialitzar pesos primera -> segona capa oculta
        weightsHidden1ToHidden2 = new double[hiddenSize2][hiddenSize1];
        biasHidden2 = new double[hiddenSize2];
        for (int i = 0; i < hiddenSize2; i++) {
            for (int j = 0; j < hiddenSize1; j++) {
                weightsHidden1ToHidden2[i][j] = (random.nextGaussian()) * scale2;
            }
            biasHidden2[i] = 0.0;
        }
        
        // Inicialitzar pesos del cap de classificació de cobertura
        weightsCoverHead = new double[coverTypeOutputs][hiddenSize2];
        biasCoverHead = new double[coverTypeOutputs];
        for (int i = 0; i < coverTypeOutputs; i++) {
            for (int j = 0; j < hiddenSize2; j++) {
                weightsCoverHead[i][j] = (random.nextGaussian()) * scaleCover;
            }
            biasCoverHead[i] = 0.0;
        }
        
        // Inicialitzar pesos del cap de classificació de moment del dia
        weightsTimeHead = new double[timeOfDayOutputs][hiddenSize2];
        biasTimeHead = new double[timeOfDayOutputs];
        for (int i = 0; i < timeOfDayOutputs; i++) {
            for (int j = 0; j < hiddenSize2; j++) {
                weightsTimeHead[i][j] = (random.nextGaussian()) * scaleTime;
            }
            biasTimeHead[i] = 0.0;
        }
    }
    
    /**
     * Inicialitza els arrays d'activacions i màscares de dropout.
     * Aquests arrays s'utilitzen per emmagatzemar els valors intermitjos
     * durant el forward pass i són necessaris per la backpropagation.
     */
    private void initializeActivations() {
        // Arrays per emmagatzemar activacions de cada capa
        hidden1 = new double[hiddenSize1];
        hidden2 = new double[hiddenSize2];
        coverOutput = new double[coverTypeOutputs];
        timeOutput = new double[timeOfDayOutputs];
        
        // Inicialitzar màscares de dropout per regularització
        dropoutMask1 = new boolean[hiddenSize1];
        dropoutMask2 = new boolean[hiddenSize2];
    }
    
    /**
     * Realitza una predicció passant l'entrada per tota la xarxa.
     * 
     * Procés del forward pass:
     * 1. Propagació per les capes ocultes amb ReLU
     * 2. Divisió en dos caps especialitzats
     * 3. Aplicació de softmax per obtenir probabilitats
     * 
     * @param input Vector de característiques d'entrada
     * @return Array combinat amb probabilitats:
     *         - Índexs 0-4: Probabilitats tipus de cobertura
     *         - Índexs 5-7: Probabilitats moment del dia
     */
    public double[] predict(double[] input) {
        // Forward pass pel backbone compartit (sense dropout)
        forwardPass(input);
        
        // Combinar sortides dels dos caps en un sol array
        double[] combined = new double[8];
        System.arraycopy(coverOutput, 0, combined, 0, coverTypeOutputs);        // Índexs 0-4
        System.arraycopy(timeOutput, 0, combined, coverTypeOutputs, timeOfDayOutputs); // Índexs 5-7
        
        return combined;
    }
    
    /**
     * Forward pass per predicció (sense dropout).
     * 
     * @param input Vector d'entrada
     */
    private void forwardPass(double[] input) {
        forwardPass(input, false); // Sense dropout per predicció
    }
    
    /**
     * Forward pass complet amb opció de dropout per entrenament.
     * 
     * @param input Vector d'entrada
     * @param training Si true, aplica dropout per regularització
     */
    private void forwardPass(double[] input, boolean training) {
        // Primera capa oculta: z = W*x + b, a = ReLU(z)
        for (int i = 0; i < hiddenSize1; i++) {
            double sum = biasHidden1[i];  // Començar amb bias
            for (int j = 0; j < inputSize; j++) {
                sum += weightsInputToHidden1[i][j] * input[j];  // Producte matricial
            }
            hidden1[i] = Math.max(0, sum); // Activació ReLU: max(0, x)
        }
        
        // Aplicar dropout a la primera capa oculta durant entrenament
        if (training) {
            applyDropout(hidden1, dropoutMask1);
        }
        
        // Segona capa oculta: z = W*h1 + b, a = ReLU(z)
        for (int i = 0; i < hiddenSize2; i++) {
            double sum = biasHidden2[i];
            for (int j = 0; j < hiddenSize1; j++) {
                sum += weightsHidden1ToHidden2[i][j] * hidden1[j];
            }
            hidden2[i] = Math.max(0, sum); // Activació ReLU
        }
        
        // Aplicar dropout a la segona capa oculta durant entrenament
        if (training) {
            applyDropout(hidden2, dropoutMask2);
        }
        
        // Cap de classificació de cobertura: logits = W*h2 + b, output = softmax(logits)
        double[] coverLogits = new double[coverTypeOutputs];
        for (int i = 0; i < coverTypeOutputs; i++) {
            double sum = biasCoverHead[i];
            for (int j = 0; j < hiddenSize2; j++) {
                sum += weightsCoverHead[i][j] * hidden2[j];
            }
            coverLogits[i] = sum;
        }
        softmax(coverLogits, coverOutput); // Convertir logits a probabilitats
        
        // Cap de classificació de moment del dia: logits = W*h2 + b, output = softmax(logits)
        double[] timeLogits = new double[timeOfDayOutputs];
        for (int i = 0; i < timeOfDayOutputs; i++) {
            double sum = biasTimeHead[i];
            for (int j = 0; j < hiddenSize2; j++) {
                sum += weightsTimeHead[i][j] * hidden2[j];
            }
            timeLogits[i] = sum;
        }
        softmax(timeLogits, timeOutput); // Convertir logits a probabilitats
    }
    
    /**
     * Aplica dropout a una capa per regularització durant l'entrenament.
     * El dropout "apaga" aleatòriament alguns neurones per evitar overfitting.
     * 
     * Implementació estàndard de dropout:
     * - Genera màscara aleatòria per cada neurona
     * - Neurones "apagades" es posen a 0
     * - Neurones "actives" s'escalen per compensar la pèrdua
     * 
     * @param layer Capa a la qual aplicar dropout
     * @param mask Màscara booleana per aquesta capa
     */
    private void applyDropout(double[] layer, boolean[] mask) {
        // Generar nova màscara de dropout per aquesta capa
        for (int i = 0; i < layer.length; i++) {
            mask[i] = random.nextDouble() > dropoutRate; // true = mantenir neurona
            if (!mask[i]) {
                layer[i] = 0; // "Apagar" aquest neurona
            } else {
                // Escalar neurones restants per mantenir l'esperança matemàtica
                layer[i] /= (1.0 - dropoutRate);
            }
        }
    }
    
    /**
     * Implementa la funció softmax per convertir logits en probabilitats.
     * 
     * Softmax: p_i = exp(x_i - max) / sum(exp(x_j - max))
     * 
     * La substracció del màxim (numerical stability trick) evita overflow
     * quan els logits són molt grans, mantenint la precisió numèrica.
     * 
     * @param logits Array de logits d'entrada
     * @param output Array de sortida per les probabilitats
     */
    private void softmax(double[] logits, double[] output) {
        // Trobar el màxim per estabilitat numèrica
        double max = Double.NEGATIVE_INFINITY;
        for (double logit : logits) {
            if (logit > max) max = logit;
        }
        
        // Calcular exponencials i suma total
        double sum = 0;
        for (int i = 0; i < logits.length; i++) {
            output[i] = Math.exp(logits[i] - max); // exp(x_i - max)
            sum += output[i];
        }
        
        // Normalitzar per obtenir probabilitats (sumen 1)
        for (int i = 0; i < output.length; i++) {
            output[i] /= sum;
        }
    }
    
    
    /**
     * Entrena la xarxa amb una sola mostra i retorna la pèrdua.
     * 
     * Procés d'entrenament:
     * 1. Forward pass amb dropout activat
     * 2. Càlcul de la pèrdua (cross-entropy) per cada cap
     * 3. Backward pass per actualitzar pesos
     * 
     * @param input Vector de característiques d'entrada
     * @param coverTarget Etiqueta one-hot per tipus de cobertura
     * @param timeTarget Etiqueta one-hot per moment del dia
     * @return Pèrdua total (suma de pèrdues dels dos caps)
     */
    public double trainOneSample(double[] input, double[] coverTarget, double[] timeTarget) {
        // Forward pass amb dropout per entrenament
        forwardPass(input, true);
        
        // Calcular pèrdua per cada cap (cross-entropy)
        double coverLoss = categoricalCrossEntropy(coverOutput, coverTarget);
        double timeLoss = categoricalCrossEntropy(timeOutput, timeTarget);
        double totalLoss = coverLoss + timeLoss; // Pèrdua combinada
        
        // Backward pass per actualitzar tots els pesos
        backwardPass(input, coverTarget, timeTarget);
        
        return totalLoss;
    }
    
    /**
     * Calcula la pèrdua categorical cross-entropy entre prediccions i etiquetes.
     * 
     * Cross-entropy: L = -sum(y_true * log(y_pred))
     * 
     * Aquesta funció de pèrdua és òptima per classificació multi-classe amb
     * softmax, ja que el seu gradient és simplement (y_pred - y_true).
     * 
     * @param predicted Probabilitats predites per la xarxa
     * @param target Etiquetes one-hot reals
     * @return Valor de la pèrdua
     */
    private double categoricalCrossEntropy(double[] predicted, double[] target) {
        double loss = 0;
        for (int i = 0; i < predicted.length; i++) {
            if (target[i] > 0) { // Només calcular pèrdua per la classe correcta
                // Utilitzar epsilon per evitar log(0) i mantenir estabilitat numèrica
                loss -= target[i] * Math.log(Math.max(predicted[i], 1e-15));
            }
        }
        return loss;
    }
    
    /**
     * Implementa l'algoritme de backpropagation per actualitzar tots els pesos.
     * 
     * Backpropagation utilitza la regla de la cadena per calcular gradients:
     * 1. Gradients de sortida: dL/dOutput
     * 2. Gradients de capes ocultes: dL/dHidden via regla de la cadena
     * 3. Gradients de pesos: dL/dWeight = gradient_layer * activació_anterior
     * 4. Actualització: W = W - α * dL/dW
     * 
     * @param input Vector d'entrada original
     * @param coverTarget Etiqueta one-hot per cobertura
     * @param timeTarget Etiqueta one-hot per moment del dia
     */
    private void backwardPass(double[] input, double[] coverTarget, double[] timeTarget) {
        // Gradients de les capes de sortida
        double[] coverGrad = new double[coverTypeOutputs];
        double[] timeGrad = new double[timeOfDayOutputs];
        
        // Per softmax + cross-entropy, el gradient és simplement: prediction - target
        for (int i = 0; i < coverTypeOutputs; i++) {
            coverGrad[i] = coverOutput[i] - coverTarget[i];
        }
        
        for (int i = 0; i < timeOfDayOutputs; i++) {
            timeGrad[i] = timeOutput[i] - timeTarget[i];
        }
        
        // Gradients de la segona capa oculta (propagació des dels dos caps)
        double[] hidden2Grad = new double[hiddenSize2];
        
        // Acumular gradients del cap de cobertura: dL/dh2 += dL/dCover * dCover/dh2
        for (int i = 0; i < hiddenSize2; i++) {
            for (int j = 0; j < coverTypeOutputs; j++) {
                hidden2Grad[i] += coverGrad[j] * weightsCoverHead[j][i];
            }
        }
        
        // Acumular gradients del cap de moment del dia: dL/dh2 += dL/dTime * dTime/dh2
        for (int i = 0; i < hiddenSize2; i++) {
            for (int j = 0; j < timeOfDayOutputs; j++) {
                hidden2Grad[i] += timeGrad[j] * weightsTimeHead[j][i];
            }
        }
        
        // Aplicar derivada de ReLU: f'(x) = 1 si x > 0, sinó 0
        for (int i = 0; i < hiddenSize2; i++) {
            if (hidden2[i] <= 0) hidden2Grad[i] = 0;
        }
        
        // Gradients de la primera capa oculta: dL/dh1 = dL/dh2 * dh2/dh1
        double[] hidden1Grad = new double[hiddenSize1];
        for (int i = 0; i < hiddenSize1; i++) {
            for (int j = 0; j < hiddenSize2; j++) {
                hidden1Grad[i] += hidden2Grad[j] * weightsHidden1ToHidden2[j][i];
            }
            // Aplicar derivada de ReLU
            if (hidden1[i] <= 0) hidden1Grad[i] = 0;
        }
        
        // ========== ACTUALITZACIÓ DE PESOS I BIAS ==========
        
        // Actualitzar cap de cobertura: W = W - α * dL/dW
        for (int i = 0; i < coverTypeOutputs; i++) {
            for (int j = 0; j < hiddenSize2; j++) {
                // dL/dW = gradient_sortida * activació_anterior
                weightsCoverHead[i][j] -= learningRate * coverGrad[i] * hidden2[j];
            }
            // dL/db = gradient_sortida
            biasCoverHead[i] -= learningRate * coverGrad[i];
        }
        
        // Actualitzar cap de moment del dia
        for (int i = 0; i < timeOfDayOutputs; i++) {
            for (int j = 0; j < hiddenSize2; j++) {
                weightsTimeHead[i][j] -= learningRate * timeGrad[i] * hidden2[j];
            }
            biasTimeHead[i] -= learningRate * timeGrad[i];
        }
        
        // Actualitzar segona capa oculta
        for (int i = 0; i < hiddenSize2; i++) {
            for (int j = 0; j < hiddenSize1; j++) {
                weightsHidden1ToHidden2[i][j] -= learningRate * hidden2Grad[i] * hidden1[j];
            }
            biasHidden2[i] -= learningRate * hidden2Grad[i];
        }
        
        // Actualitzar primera capa oculta
        for (int i = 0; i < hiddenSize1; i++) {
            for (int j = 0; j < inputSize; j++) {
                weightsInputToHidden1[i][j] -= learningRate * hidden1Grad[i] * input[j];
            }
            biasHidden1[i] -= learningRate * hidden1Grad[i];
        }
    }
    
    // ========== GETTERS I SETTERS ==========
    
    /**
     * Estableix la taxa d'aprenentatge per l'optimitzador.
     * 
     * @param learningRate Nova taxa d'aprenentatge (recomanat: 0.001-0.01)
     */
    public void setLearningRate(double learningRate) {
        this.learningRate = learningRate;
    }
    
    /**
     * Estableix la taxa de dropout per regularització.
     * 
     * @param dropoutRate Nova taxa de dropout (0.0-0.5 recomanat)
     */
    public void setDropoutRate(double dropoutRate) {
        this.dropoutRate = dropoutRate;
    }
    
    /**
     * @return Mida del vector d'entrada
     */
    public int getInputSize() {
        return inputSize;
    }
    
    /**
     * @return Mida total de sortida (suma dels dos caps)
     */
    public int getTotalOutputSize() {
        return coverTypeOutputs + timeOfDayOutputs;
    }
}