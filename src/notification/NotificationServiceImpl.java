package notification;

/**
 * Implementació del servei de notificacions utilitzant estructures de dades thread-safe.
 * Gestiona la comunicació asíncrona entre components del sistema mitjançant el patró Observer.
 * 
 * Característiques principals:
 * - Thread-safe: Utilitza ConcurrentHashMap i CopyOnWriteArrayList
 * - Gestió d'errors: Captura excepcions per evitar que un listener defectuós afecti altres
 * - Integració JavaFX: Assegura que les notificacions UI s'executen al thread correcte
 * - Baixa latència: Notificacions síncrones per listeners normals
 * 
 * @author Dylan Luigi Canning Garcia
 * @version 2.0
 * @since 1.0
 */

import javafx.application.Platform;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class NotificationServiceImpl implements NotificationService {
    
    /** Mapa thread-safe que manté els listeners registrats per cada tipus d'esdeveniment */
    private final ConcurrentHashMap<EventType, List<EventListener>> listeners = new ConcurrentHashMap<>();
    
    /** Manejador especial per a notificacions de la interfície d'usuari */
    private UINotificationHandler uiHandler;

    /**
     * Registra un listener per rebre esdeveniments d'un tipus específic.
     * Utilitza CopyOnWriteArrayList per permetre iteració concurrent segura.
     * 
     * @param eventType Tipus d'esdeveniment pel qual registrar-se
     * @param listener Objecte que rebrà les notificacions
     */
    @Override
    public void register(EventType eventType, EventListener listener) {
        // Crear llista thread-safe si no existeix i afegir listener
        listeners.computeIfAbsent(eventType, k -> new CopyOnWriteArrayList<>()).add(listener);
    }

    /**
     * Desregistra un listener d'un tipus d'esdeveniment específic.
     * 
     * @param eventType Tipus d'esdeveniment del qual desregistrar-se
     * @param listener Objecte que ja no vol rebre notificacions
     */
    @Override
    public void unregister(EventType eventType, EventListener listener) {
        List<EventListener> eventListeners = listeners.get(eventType);
        if (eventListeners != null) {
            eventListeners.remove(listener);
        }
    }

    /**
     * Publica un esdeveniment a tots els listeners registrats.
     * Gestiona la notificació tant per listeners normals com per la UI,
     * assegurant que les notificacions UI s'executen al thread JavaFX.
     * 
     * @param event Esdeveniment a publicar
     */
    @Override
    public void publish(Event event) {
        // Notificar listeners regulars (execució síncrona)
        List<EventListener> eventListeners = listeners.get(event.getType());
        if (eventListeners != null) {
            for (EventListener listener : eventListeners) {
                try {
                    listener.onEvent(event);
                } catch (Exception e) {
                    // Capturar errors per evitar que un listener trenqui els altres
                    System.err.println("Error notificant listener: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        }

        // Notificar manejador UI al thread JavaFX apropiat
        if (uiHandler != null) {
            if (Platform.isFxApplicationThread()) {
                // Ja estem al thread JavaFX, executar directament
                try {
                    uiHandler.onEvent(event);
                } catch (Exception e) {
                    System.err.println("Error al manejador de notificacions UI: " + e.getMessage());
                    e.printStackTrace();
                }
            } else {
                // Executar al thread JavaFX de forma asíncrona
                Platform.runLater(() -> {
                    try {
                        uiHandler.onEvent(event);
                    } catch (Exception e) {
                        System.err.println("Error al manejador de notificacions UI: " + e.getMessage());
                        e.printStackTrace();
                    }
                });
            }
        }
    }

    /**
     * Estableix el manejador especial per a notificacions de la interfície d'usuari.
     * 
     * @param handler Manejador que processarà notificacions específiques de UI
     */
    @Override
    public void setUINotificationHandler(UINotificationHandler handler) {
        this.uiHandler = handler;
    }
}