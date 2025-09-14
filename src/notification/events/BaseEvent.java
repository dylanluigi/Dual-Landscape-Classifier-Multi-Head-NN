package notification.events;

import notification.Event;
import notification.EventType;

/**
 * Classe base per a tots els esdeveniments del sistema.
 * Proporciona la implementació base de l'interfície Event amb gestió
 * automàtica del timestamp i tipus d'esdeveniment.
 * 
 * Aquesta classe abstracta segueix el patró Template Method, proporcionant
 * la funcionalitat comuna mentre permet que les subclasses implementin
 * la lògica específica de cada tipus d'esdeveniment.
 * 
 * @author Dylan Luigi Canning Garcia
 * @version 2.0
 * @since 1.0
 */
public abstract class BaseEvent implements Event {
    
    /** Tipus de l'esdeveniment, establert durant la construcció */
    private final EventType type;
    
    /** Timestamp de creació de l'esdeveniment en mil·lisegons des de l'època Unix */
    private final long timestamp;

    /**
     * Constructor protegit per a les subclasses.
     * Estableix el tipus d'esdeveniment i captura el timestamp actual.
     * 
     * @param type Tipus de l'esdeveniment que es crea
     */
    protected BaseEvent(EventType type) {
        this.type = type;
        this.timestamp = System.currentTimeMillis();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public EventType getType() {
        return type;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public long getTimestamp() {
        return timestamp;
    }
}