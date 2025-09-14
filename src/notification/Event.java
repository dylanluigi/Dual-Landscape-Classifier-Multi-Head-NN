package notification;

/**
 * Interfície base per a tots els esdeveniments del sistema.
 * Defineix el contracte mínim que han de complir tots els esdeveniments
 * que es transmeten a través del sistema de notificacions.
 * 
 * Tots els esdeveniments han de tenir un tipus identificable i un timestamp
 * per facilitar el seguiment temporal i la categorització.
 * 
 * @author Dylan Luigi Canning Garcia
 * @version 2.0
 * @since 1.0
 */
public interface Event {
    
    /**
     * Obté el tipus d'esdeveniment.
     * 
     * @return Tipus de l'esdeveniment per categorització i filtratge
     */
    EventType getType();
    
    /**
     * Obté el timestamp de quan es va crear l'esdeveniment.
     * 
     * @return Timestamp en mil·lisegons des de l'època Unix
     */
    long getTimestamp();
}