package notification.events;

import notification.EventType;

/**
 * Esdeveniment que transporta els resultats d'una classificació d'imatge.
 * Conté tota la informació necessaria per avaluar la qualitat de la predicció:
 * camins dels fitxers, categories predites i reals, i nivèlls de confiança.
 * 
 * Aquest esdeveniment permet al sistema realitzar un seguiment de l'accuracy
 * i proporcionar retroalimentació visual sobre la qualitat de les prediccions.
 * 
 * @author Dylan Luigi Canning Garcia
 * @version 2.0
 * @since 1.0
 */
public class ClassificationResultEvent extends BaseEvent {
    
    /** Camí absolut del fitxer d'imatge classificat */
    private final String imagePath;
    
    /** Categoria predita pel model de classificació */
    private final String predictedCategory;
    
    /** Nivell de confiança de la predicció (0.0 a 1.0) */
    private final double confidence;
    
    /** Categoria real de la imatge (pot ser null si no es coneix) */
    private final String actualCategory;

    /**
     * Crea un nou esdeveniment de resultat de classificació.
     * 
     * @param imagePath Camí del fitxer d'imatge classificat
     * @param predictedCategory Categoria predita pel model
     * @param confidence Nivell de confiança (0.0-1.0)
     * @param actualCategory Categoria real coneguda (pot ser null)
     */
    public ClassificationResultEvent(String imagePath, String predictedCategory, double confidence, String actualCategory) {
        super(EventType.CLASSIFICATION_RESULT);
        this.imagePath = imagePath;
        this.predictedCategory = predictedCategory;
        this.confidence = confidence;
        this.actualCategory = actualCategory;
    }

    /**
     * Obté el camí del fitxer d'imatge classificat.
     * 
     * @return Camí absolut del fitxer d'imatge
     */
    public String getImagePath() {
        return imagePath;
    }

    /**
     * Obté la categoria predita pel model.
     * 
     * @return Categoria predita
     */
    public String getPredictedCategory() {
        return predictedCategory;
    }

    /**
     * Obté el nivell de confiança de la predicció.
     * 
     * @return Confiança entre 0.0 (baixa) i 1.0 (alta)
     */
    public double getConfidence() {
        return confidence;
    }

    /**
     * Obté la categoria real de la imatge si es coneix.
     * 
     * @return Categoria real o null si no es coneix
     */
    public String getActualCategory() {
        return actualCategory;
    }

    /**
     * Determina si la predicció és correcta comparant amb la categoria real.
     * 
     * @return true si la predicció coincideix amb la categoria real
     */
    public boolean isCorrectPrediction() {
        return actualCategory != null && actualCategory.equals(predictedCategory);
    }
}