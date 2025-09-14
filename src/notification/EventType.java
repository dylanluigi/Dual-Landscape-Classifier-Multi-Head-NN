package notification;

/**
 * Enumeració dels tipus d'esdeveniments del sistema.
 * Defineix totes les categories d'esdeveniments que poden ocórrer
 * durant l'execució de l'aplicació de classificació d'imatges.
 * 
 * Aquests tipus permeten categoritzar i filtrar esdeveniments
 * segons la seva naturalesa i origen al sistema.
 * 
 * @author Dylan Luigi Canning Garcia
 * @version 2.0
 * @since 1.0
 */
public enum EventType {
    
    // ========== ESDEVENIMENTS DE PROCESSAMENT D'IMATGES ==========
    
    /** Imatges carregades des del sistema de fitxers */
    IMAGES_LOADED,
    
    /** Progrés del processament d'imatges */
    IMAGE_PROCESSING_PROGRESS,
    
    /** Processament d'imatges completat */
    IMAGES_PROCESSED,
    
    // ========== ESDEVENIMENTS D'EXTRACCIÓ DE CARACTERÍSTIQUES ==========
    
    /** Inici de l'extracció de característiques */
    FEATURE_EXTRACTION_STARTED,
    
    /** Progrés de l'extracció de característiques */
    FEATURE_EXTRACTION_PROGRESS,
    
    /** Extracció de característiques completada */
    FEATURE_EXTRACTION_COMPLETED,
    
    // ========== ESDEVENIMENTS DE XARXA NEURONAL ==========
    
    /** Inici de l'entrenament de la xarxa neuronal */
    TRAINING_STARTED,
    
    /** Progrés de l'entrenament (èpoques, precisió) */
    TRAINING_PROGRESS,
    
    /** Entrenament de la xarxa neuronal completat */
    TRAINING_COMPLETED,
    
    // ========== ESDEVENIMENTS DE CLASSIFICACIÓ ==========
    
    /** Inici de la classificació d'una imatge */
    CLASSIFICATION_STARTED,
    
    /** Classificació d'imatge completada */
    CLASSIFICATION_COMPLETED,
    
    /** Resultat de classificació disponible */
    CLASSIFICATION_RESULT,
    
    // ========== ESDEVENIMENTS D'ERROR ==========
    
    /** Error durant el processament d'imatges */
    PROCESSING_ERROR,
    
    /** Error durant l'entrenament de la xarxa */
    TRAINING_ERROR,
    
    /** Error durant la classificació */
    CLASSIFICATION_ERROR,
    
    // ========== ESDEVENIMENTS D'INTERFÍCIE D'USUARI ==========
    
    /** Sol·licitud d'actualització de la interfície */
    UI_UPDATE_REQUEST,
    
    /** Sol·licitud de canvi de vista */
    VIEW_CHANGE_REQUEST
}