package notification;

/**
 * Servei central de notificacions per a la comunicació entre components.
 * Implementa el patró Observer/Publisher-Subscriber per desacoblar
 * els diferents mòduls del sistema.
 * 
 * Aquest servei permet:
 * - Registrar listeners per tipus específics d'esdeveniments
 * - Publicar esdeveniments a tots els listeners interessats
 * - Gestionar notificacions específiques per a la interfície d'usuari
 * 
 * @author Dylan Luigi Canning Garcia
 * @version 2.0
 * @since 1.0
 */
public interface NotificationService {
    
    /**
     * Registra un listener per rebre esdeveniments d'un tipus específic.
     * 
     * @param eventType Tipus d'esdeveniment pel qual registrar-se
     * @param listener Objecte que rebrà les notificacions
     */
    void register(EventType eventType, EventListener listener);
    
    /**
     * Desregistra un listener d'un tipus d'esdeveniment específic.
     * 
     * @param eventType Tipus d'esdeveniment del qual desregistrar-se
     * @param listener Objecte que ja no vol rebre notificacions
     */
    void unregister(EventType eventType, EventListener listener);
    
    /**
     * Publica un esdeveniment a tots els listeners registrats per aquest tipus.
     * 
     * @param event Esdeveniment a publicar
     */
    void publish(Event event);
    
    /**
     * Estableix un manejador especial per a notificacions de la interfície d'usuari.
     * 
     * @param handler Manejador que processarà notificacions específiques de UI
     */
    void setUINotificationHandler(UINotificationHandler handler);
}