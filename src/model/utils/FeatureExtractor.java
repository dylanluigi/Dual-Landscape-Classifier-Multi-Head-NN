package model.utils;

import model.data.ImageData;

import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * Extractor de característiques de color per a la classificació d'imatges.
 * 
 * Aquesta classe implementa dos mètodes principals d'extracció de característiques:
 * 1. Histograma HSV (256 característiques): Anàlisi detallada del color
 * 2. 9 Colors Bàsics (9 característiques): Classificació simplificada
 * 
 * PIPELINE DE NORMALITZACIÓ:
 * 1. Els valors RGB es normalitzen al rang [0,1] durant la conversió Color
 * 2. Els histogrames HSV es normalitzen a suma=1 (distribució de probabilitat)
 * 3. Les característiques de 9 colors es normalitzen a suma=1 (distribució percentual)
 * 
 * DETALLS DE NORMALITZACIÓ:
 * - RGB: Valors crus de píxel [0-255] → normalitzats [0-1] via Color.getRGB()
 * - Histograma HSV: Comptatges crus → normalitzats pel total de píxels (suma=1)
 * - 9 Colors: Comptatges crus → normalitzats pel total de píxels (suma=1)
 * 
 * Això assegura que totes les característiques estiguin en rangs comparables
 * i evita que un sol canal de color domini l'entrenament de la xarxa neuronal.
 * 
 * @author Dylan Canning Garcia
 * @version 2.0
 * @since 1.0
 */
public class FeatureExtractor {
    
    // ========== CONSTANTS PER HISTOGRAMA HSV ==========
    
    /** Nombre de bins per la component Hue (Tonalitat): 32 bins cobreixen 360° */
    private static final int HUE_BINS = 32;
    
    /** Nombre de bins per la component Saturation (Saturació): 4 bins per granularitat òptima */
    private static final int SATURATION_BINS = 4;
    
    /** Nombre de bins per la component Value (Brillantor): 2 bins (fosc/clar) */
    private static final int VALUE_BINS = 2;
    
    /** Total de característiques HSV: 32H x 4S x 2V = 256 característiques */
    private static final int TOTAL_BINS = HUE_BINS * SATURATION_BINS * VALUE_BINS;
    
    /**
     * Extreu característiques HSV d'una imatge processada.
     * Aquest mètode és un wrapper que valida la imatge i crida extractHSVHistogram.
     * 
     * @param imageData Dades de la imatge que conté la imatge processada
     * @return Vector de 256 característiques HSV normalitzades [0,1]
     * @throws IllegalArgumentException si la imatge processada és null
     */
    public static double[] extractHSVFeatures(ImageData imageData) {
        BufferedImage image = imageData.getProcessedImage();
        if (image == null) {
            throw new IllegalArgumentException("No hi ha imatge processada disponible per extracció de característiques");
        }
        
        return extractHSVHistogram(image);
    }
    
    /**
     * Extreu histograma HSV d'una imatge BufferedImage.
     * 
     * Algoritme:
     * 1. Itera sobre tots els píxels de la imatge
     * 2. Converteix cada píxel de RGB a HSV
     * 3. Discretitza els valors HSV en bins
     * 4. Incrementa el comptador del bin corresponent
     * 5. Normalitza el histograma pel total de píxels
     * 
     * La discretització HSV funciona així:
     * - Hue [0,1] → [0,31] (32 bins)
     * - Saturation [0,1] → [0,3] (4 bins) 
     * - Value [0,1] → [0,1] (2 bins)
     * 
     * @param image Imatge a processar (BufferedImage per accés directe als píxels)
     * @return Vector de 256 característiques normalitzades que sumen 1.0
     */
    public static double[] extractHSVHistogram(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        int totalPixels = width * height;
        
        // Histograma amb 256 bins (32H x 4S x 2V)
        int[] histogram = new int[TOTAL_BINS];
        
        // Processar cada píxel de la imatge (algorisme O(width * height))
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int rgb = image.getRGB(x, y);
                Color color = new Color(rgb);
                
                // Convertir RGB a HSV per a l'anàlisi de color
                float[] hsv = Color.RGBtoHSB(color.getRed(), color.getGreen(), color.getBlue(), null);
                
                // Discretitzar valors HSV en bins utilitzant Math.min per evitar desbordaments
                int hBin = Math.min((int) (hsv[0] * HUE_BINS), HUE_BINS - 1);           // [0,31]
                int sBin = Math.min((int) (hsv[1] * SATURATION_BINS), SATURATION_BINS - 1); // [0,3]
                int vBin = Math.min((int) (hsv[2] * VALUE_BINS), VALUE_BINS - 1);           // [0,1]
                
                // Calcular índex del histograma utilitzant fórmula 3D: H*S*V + S*V + V
                int histIndex = hBin * SATURATION_BINS * VALUE_BINS + sBin * VALUE_BINS + vBin;
                histogram[histIndex]++; // Incrementar comptador del bin corresponent
            }
        }
        
        // NORMALITZACIÓ EXPLÍCITA: Convertir comptatges crus a distribució de probabilitat
        // Això assegura que l'histograma sumi 1.0 i totes les característiques estiguin en rang [0,1]
        double[] features = new double[TOTAL_BINS];
        for (int i = 0; i < TOTAL_BINS; i++) {
            features[i] = (double) histogram[i] / totalPixels; // Normalitzar pel total de píxels
        }
        
        // VERIFICACIÓ: Assegurar que la normalització ha funcionat correctament
        double sum = 0.0;
        for (double feature : features) {
            sum += feature;
        }
        if (Math.abs(sum - 1.0) > 0.001) {
            System.err.println("Avís: La normalització de l'histograma HSV ha fallat, suma=" + sum);
        }
        
        return features;
    }
    
    /**
     * Extracció de característiques basada en 9 colors bàsics.
     * Aquest mètode simplificat classifica cada píxel en un dels 9 colors fonamentals
     * i calcula el percentatge de cada color a la imatge.
     * 
     * Els 9 colors són: Blanc, Negre, Vermell, Taronja, Groc, Verd, Cian, Blau, Magenta
     * 
     * Algoritme:
     * 1. Per cada píxel, convertir RGB a HSV
     * 2. Classificar el píxel segons les regles de color HSV
     * 3. Incrementar el comptador del color corresponent
     * 4. Normalitzar els comptatges pel total de píxels
     * 
     * @param image Imatge a processar
     * @return Vector de 9 característiques (percentatges de cada color) que sumen 1.0
     */
    public static double[] extract9ColorFeatures(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        int totalPixels = width * height;
        
        // Comptadors per als 9 colors: [Blanc, Negre, Vermell, Taronja, Groc, Verd, Cian, Blau, Magenta]
        int[] colorCounts = new int[9];
        
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int rgb = image.getRGB(x, y);
                Color color = new Color(rgb);
                
                int colorIndex = classifyPixelColor(color);
                colorCounts[colorIndex]++;
            }
        }
        
        // NORMALITZACIÓ EXPLÍCITA: Convertir comptatges crus a distribució percentual
        // Cada característica representa el percentatge de píxels d'aquell color
        double[] features = new double[9];
        for (int i = 0; i < 9; i++) {
            features[i] = (double) colorCounts[i] / totalPixels; // Normalitzar pel total de píxels
        }
        
        // VERIFICACIÓ: Assegurar que la normalització ha funcionat correctament
        double sum = 0.0;
        for (double feature : features) {
            sum += feature;
        }
        if (Math.abs(sum - 1.0) > 0.001) {
            System.err.println("Avís: La normalització de 9 colors ha fallat, suma=" + sum);
        }
        
        return features;
    }
    
    /**
     * Classifica un píxel individual en un dels 9 colors bàsics.
     * Utilitza l'espai de color HSV per determinar a quin color bàsic correspon el píxel.
     * 
     * Lògica de classificació:
     * 1. Primer verifica colors acromàtics (blanc/negre) based en saturació i brillantor
     * 2. Després classifica per tonalitat (hue) en rangs específics
     * 
     * Rangs de tonalitat (hue en [0,1]):
     * - Vermell: [0.0, 0.08) i [0.92, 1.0] (wrap-around del cercle cromàtic)
     * - Taronja: [0.08, 0.17)
     * - Groc: [0.17, 0.33)
     * - Verd: [0.33, 0.5)
     * - Cian: [0.5, 0.58)
     * - Blau: [0.58, 0.75)
     * - Magenta: [0.75, 1.0)
     * 
     * @param color Color del píxel a classificar
     * @return Índex del color (0=Blanc, 1=Negre, 2=Vermell, 3=Taronja, 4=Groc, 5=Verd, 6=Cian, 7=Blau, 8=Magenta)
     */
    private static int classifyPixelColor(Color color) {
        float[] hsv = Color.RGBtoHSB(color.getRed(), color.getGreen(), color.getBlue(), null);
        float h = hsv[0]; // Tonalitat [0,1]
        float s = hsv[1]; // Saturació [0,1]
        float v = hsv[2]; // Brillantor [0,1]
        
        // Lògica de classificació basada en valors HSV
        
        // Colors acromàtics: prioritzar sobre la tonalitat
        if (v < 0.2) return 1; // Negre: brillantor molt baixa
        if (s < 0.2 && v > 0.8) return 0; // Blanc: baixa saturació i alta brillantor
        
        // Classificació basada en tonalitat per colors cromàtics
        if (h >= 0.0 && h < 0.08) return 2;   // Vermell (inici del cercle)
        if (h >= 0.08 && h < 0.17) return 3;  // Taronja
        if (h >= 0.17 && h < 0.33) return 4;  // Groc
        if (h >= 0.33 && h < 0.5) return 5;   // Verd
        if (h >= 0.5 && h < 0.58) return 6;   // Cian
        if (h >= 0.58 && h < 0.75) return 7;  // Blau
        if (h >= 0.75 && h <= 1.0) return 8; // Magenta
        if (h >= 0.92) return 2; // Vermell (wrap-around del cercle cromàtic)
        
        return 0; // Per defecte: blanc
    }
    
    /**
     * Retorna la mida del vector de característiques HSV.
     * Utilitzat per configurar la xarxa neuronal amb el nombre correcte d'entrades.
     * 
     * @return Nombre total de característiques HSV (256)
     */
    public static int getFeatureVectorSize() {
        return TOTAL_BINS;
    }
}