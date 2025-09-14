package notification.events;

import notification.EventType;

/**
 * Esdeveniment per informar del progrés d'operacions de llarga durada.
 * Proporciona informació detallada sobre l'estat actual d'un procés,
 * incloent passos completats, total d'operacions i percentatge de progrés.
 * 
 * Aquest esdeveniment permet actualitzar barres de progrés i mostrar
 * informació d'estat en temps real durant operacions com entrenament,
 * processament d'imatges o extracció de característiques.
 * 
 * @author Dylan Luigi Canning Garcia
 * @version 2.0
 * @since 1.0
 */
public class ProgressEvent extends BaseEvent {
    
    /** Pas actual de l'operació en curs */
    private final int currentStep;
    
    /** Nombre total de passos de l'operació */
    private final int totalSteps;
    
    /** Missatge descriptiu de l'estat actual */
    private final String statusMessage;
    
    /** Percentatge de progrés calculat (0.0-100.0) */
    private final double percentage;

    /**
     * Crea un nou esdeveniment de progrés.
     * El percentatge es calcula automàticament basant-se en currentStep/totalSteps.
     * 
     * @param type Tipus d'operació (TRAINING_PROGRESS, IMAGE_PROCESSING_PROGRESS, etc.)
     * @param currentStep Pas actual completat (base 0 o 1)
     * @param totalSteps Nombre total de passos necessaris
     * @param statusMessage Missatge descriptiu de l'operació actual
     */
    public ProgressEvent(EventType type, int currentStep, int totalSteps, String statusMessage) {
        super(type);
        this.currentStep = currentStep;
        this.totalSteps = totalSteps;
        this.statusMessage = statusMessage;
        this.percentage = totalSteps > 0 ? (double) currentStep / totalSteps * 100.0 : 0.0;
    }

    /**
     * Obté el pas actual de l'operació.
     * 
     * @return Número del pas actual
     */
    public int getCurrentStep() {
        return currentStep;
    }

    /**
     * Obté el nombre total de passos de l'operació.
     * 
     * @return Total de passos necessaris per completar l'operació
     */
    public int getTotalSteps() {
        return totalSteps;
    }

    /**
     * Obté el missatge d'estat actual.
     * 
     * @return Descripció de l'operació que s'està realitzant
     */
    public String getStatusMessage() {
        return statusMessage;
    }

    /**
     * Obté el percentatge de progrés calculat.
     * 
     * @return Percentatge entre 0.0 i 100.0
     */
    public double getPercentage() {
        return percentage;
    }
}