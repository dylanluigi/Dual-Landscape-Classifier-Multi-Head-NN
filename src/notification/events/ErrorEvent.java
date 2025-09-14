package notification.events;

import notification.EventType;

/**
 * Esdeveniment per reportar errors que ocorren durant l'execució del sistema.
 * Proporciona informació detallada sobre l'error incloent missatge, excepció
 * original i context on es va produir l'error.
 * 
 * Aquest esdeveniment permet centralitzar la gestió d'errors i proporcionar
 * informació de debug útil tant per a desenvolupadors com per a usuaris finals.
 * 
 * @author Dylan Luigi Canning Garcia
 * @version 2.0
 * @since 1.0
 */
public class ErrorEvent extends BaseEvent {
    
    /** Missatge descriptiu de l'error */
    private final String errorMessage;
    
    /** Excepció original que va causar l'error (pot ser null) */
    private final Throwable throwable;
    
    /** Context o localització on es va produir l'error */
    private final String context;

    /**
     * Crea un nou esdeveniment d'error amb tota la informació disponible.
     * 
     * @param type Tipus específic d'error (PROCESSING_ERROR, TRAINING_ERROR, etc.)
     * @param errorMessage Missatge descriptiu de l'error
     * @param throwable Excepció original (pot ser null)
     * @param context Context on es va produir l'error
     */
    public ErrorEvent(EventType type, String errorMessage, Throwable throwable, String context) {
        super(type);
        this.errorMessage = errorMessage;
        this.throwable = throwable;
        this.context = context;
    }

    /**
     * Crea un nou esdeveniment d'error sense excepció associada.
     * 
     * @param type Tipus específic d'error
     * @param errorMessage Missatge descriptiu de l'error
     * @param context Context on es va produir l'error
     */
    public ErrorEvent(EventType type, String errorMessage, String context) {
        this(type, errorMessage, null, context);
    }

    /**
     * Obté el missatge descriptiu de l'error.
     * 
     * @return Missatge d'error llegible per l'usuari
     */
    public String getErrorMessage() {
        return errorMessage;
    }

    /**
     * Obté l'excepció original que va causar l'error.
     * 
     * @return Excepció original o null si no n'hi ha
     */
    public Throwable getThrowable() {
        return throwable;
    }

    /**
     * Obté el context on es va produir l'error.
     * 
     * @return Descripció del context (mètode, operació, etc.)
     */
    public String getContext() {
        return context;
    }
}