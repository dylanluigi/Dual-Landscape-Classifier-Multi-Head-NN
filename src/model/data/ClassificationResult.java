package model.data;

/**
 * Resultat d'una operació de classificació d'imatge.
 * Encapsula tota la informació generada quan una imatge és classificada
 * per la xarxa neuronal, incloent prediccions, confiança i etiquetes reals.
 * 
 * Aquesta classe és immutable i conté:
 * - Prediccions de la xarxa neuronal per tipus de cobertura i moment del dia
 * - Nivells de confiança per cada predicció
 * - Etiquetes reals (si són conegudes) per avaluació
 * - Timestamp de quan es va realitzar la classificació
 * 
 * @author Dylan Canning Garcia
 * @version 2.0
 * @since 1.0
 */

public class ClassificationResult {
    
    // ========== IDENTIFICACIÓ DE LA IMATGE ==========
    
    /** Path a la imatge classificada */
    private final String imagePath;
    
    // ========== PREDICCIONS DE LA XARXA NEURONAL ==========
    
    /** Tipus de cobertura predit (forest, desert, urban, etc.) */
    private final String predictedCoverType;
    
    /** Moment del dia predit (day, night, etc.) */
    private final String predictedTimeOfDay;
    
    // ========== NIVELLS DE CONFIANÇA ==========
    
    /** Confiança de la predicció del tipus de cobertura [0.0, 1.0] */
    private final double coverTypeConfidence;
    
    /** Confiança de la predicció del moment del dia [0.0, 1.0] */
    private final double timeOfDayConfidence;
    
    // ========== ETIQUETES REALS (PER AVALUACIÓ) ==========
    
    /** Tipus de cobertura real (si és conegut) */
    private final String actualCoverType;
    
    /** Moment del dia real (si és conegut) */
    private final String actualTimeOfDay;
    
    // ========== METADADES ==========
    
    /** Timestamp de quan es va realitzar la classificació */
    private final long timestamp;

    /**
     * Constructor complet per un resultat de classificació.
     * 
     * @param imagePath Path a la imatge classificada
     * @param predictedCoverType Tipus de cobertura predit per la xarxa
     * @param predictedTimeOfDay Moment del dia predit per la xarxa
     * @param coverTypeConfidence Confiança de la predicció de cobertura [0.0, 1.0]
     * @param timeOfDayConfidence Confiança de la predicció de moment [0.0, 1.0]
     * @param actualCoverType Tipus de cobertura real (null si desconegut)
     * @param actualTimeOfDay Moment del dia real (null si desconegut)
     */
    public ClassificationResult(String imagePath, String predictedCoverType, String predictedTimeOfDay, 
                              double coverTypeConfidence, double timeOfDayConfidence, 
                              String actualCoverType, String actualTimeOfDay) {
        this.imagePath = imagePath;
        this.predictedCoverType = predictedCoverType;
        this.predictedTimeOfDay = predictedTimeOfDay;
        this.coverTypeConfidence = coverTypeConfidence;
        this.timeOfDayConfidence = timeOfDayConfidence;
        this.actualCoverType = actualCoverType;
        this.actualTimeOfDay = actualTimeOfDay;
        this.timestamp = System.currentTimeMillis(); // Enregistrar moment de la classificació
    }

    // ========== GETTERS ==========
    
    /**
     * @return Path a la imatge classificada
     */
    public String getImagePath() {
        return imagePath;
    }

    /**
     * @return Tipus de cobertura predit per la xarxa neuronal
     */
    public String getPredictedCoverType() {
        return predictedCoverType;
    }

    public String getPredictedTimeOfDay() {
        return predictedTimeOfDay;
    }

    public double getCoverTypeConfidence() {
        return coverTypeConfidence;
    }

    public double getTimeOfDayConfidence() {
        return timeOfDayConfidence;
    }

    public String getActualCoverType() {
        return actualCoverType;
    }

    public String getActualTimeOfDay() {
        return actualTimeOfDay;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public boolean isCorrectCoverTypePrediction() {
        return actualCoverType != null && actualCoverType.equals(predictedCoverType);
    }

    public boolean isCorrectTimeOfDayPrediction() {
        return actualTimeOfDay != null && actualTimeOfDay.equals(predictedTimeOfDay);
    }

    public boolean isCompletelyCorrect() {
        return isCorrectCoverTypePrediction() && isCorrectTimeOfDayPrediction();
    }

    public String getImageFileName() {
        return imagePath.substring(imagePath.lastIndexOf('/') + 1);
    }

    @Override
    public String toString() {
        return String.format("ClassificationResult{image='%s', coverType='%s'(%.2f%%), timeOfDay='%s'(%.2f%%), actual='%s/%s', correct=%s}",
                getImageFileName(), predictedCoverType, coverTypeConfidence * 100, 
                predictedTimeOfDay, timeOfDayConfidence * 100, 
                actualCoverType, actualTimeOfDay, isCompletelyCorrect());
    }
}