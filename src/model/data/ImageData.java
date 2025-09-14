package model.data;

/**
 * Classe de dades que encapsula tota la informació d'una imatge per a la classificació.
 * Conté tant les imatges (original i processada) com les metadades associades
 * incloent etiquetes de classificació i vector de característiques extret.
 * 
 * Aquesta classe actua com a contenidor principal per a totes les dades
 * relacionades amb una imatge durant tot el pipeline de processament:
 * - Càrrega inicial
 * - Processament i redimensionament
 * - Extracció de característiques
 * - Entrenament i classificació
 * 
 * @author Dylan Canning Garcia
 * @version 2.0
 * @since 1.0
 */

import java.awt.image.BufferedImage;

public class ImageData {
    
    // ========== IDENTIFICACIÓ I METADADES ==========
    
    /** Path complet al fitxer d'imatge al sistema de fitxers */
    private final String filePath;
    
    /** Nom del fitxer d'imatge (sense path) */
    private final String fileName;
    
    /** Tipus de cobertura (etiqueta de classificació): "forest", "desert", etc. */
    private String coverType;
    
    /** Moment del dia (etiqueta de classificació): "day", "night", etc. */
    private String timeOfDay;
    
    // ========== IMATGES ==========
    
    /** Imatge original carregada del fitxer */
    private BufferedImage originalImage;
    
    /** Imatge processada (redimensionada, normalitzada) per a l'anàlisi */
    private BufferedImage processedImage;
    
    // ========== CARACTERÍSTIQUES EXTRETES ==========
    
    /** Vector de característiques extret de la imatge (HSV o 9 colors) */
    private double[] featureVector;
    
    // ========== DIMENSIONS ==========
    
    /** Amplada de la imatge processada */
    private int width;
    
    /** Alçada de la imatge processada */
    private int height;

    /**
     * Constructor bàsic per imatges sense etiquetes conegudes.
     * Estableix les etiquetes com "unknown" fins que siguin assignades.
     * 
     * @param filePath Path complet al fitxer d'imatge
     * @param fileName Nom del fitxer d'imatge
     */
    public ImageData(String filePath, String fileName) {
        this.filePath = filePath;
        this.fileName = fileName;
        this.coverType = "unknown";  // Etiqueta per defecte fins assignar
        this.timeOfDay = "unknown";  // Etiqueta per defecte fins assignar
    }

    /**
     * Constructor complet amb etiquetes de classificació conegudes.
     * Utilitzat quan es carreguen imatges ja etiquetades per entrenament.
     * 
     * @param filePath Path complet al fitxer d'imatge
     * @param fileName Nom del fitxer d'imatge
     * @param coverType Tipus de cobertura (forest, desert, urban, etc.)
     * @param timeOfDay Moment del dia (day, night, etc.)
     */
    public ImageData(String filePath, String fileName, String coverType, String timeOfDay) {
        this.filePath = filePath;
        this.fileName = fileName;
        this.coverType = coverType;
        this.timeOfDay = timeOfDay;
    }


    // Getters and setters
    public String getFilePath() {
        return filePath;
    }

    public String getFileName() {
        return fileName;
    }

    public String getCoverType() {
        return coverType;
    }

    public void setCoverType(String coverType) {
        this.coverType = coverType;
    }

    public String getTimeOfDay() {
        return timeOfDay;
    }

    public void setTimeOfDay(String timeOfDay) {
        this.timeOfDay = timeOfDay;
    }

    public BufferedImage getOriginalImage() {
        return originalImage;
    }

    public void setOriginalImage(BufferedImage originalImage) {
        this.originalImage = originalImage;
        if (originalImage != null) {
            this.width = originalImage.getWidth();
            this.height = originalImage.getHeight();
        }
    }

    public BufferedImage getProcessedImage() {
        return processedImage;
    }

    public void setProcessedImage(BufferedImage processedImage) {
        this.processedImage = processedImage;
    }

    public double[] getFeatureVector() {
        return featureVector;
    }

    public void setFeatureVector(double[] featureVector) {
        this.featureVector = featureVector;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    @Override
    public String toString() {
        return String.format("ImageData{fileName='%s', coverType='%s', timeOfDay='%s', dimensions=%dx%d, hasFeatures=%s}",
                fileName, coverType, timeOfDay, width, height, featureVector != null);
    }
}