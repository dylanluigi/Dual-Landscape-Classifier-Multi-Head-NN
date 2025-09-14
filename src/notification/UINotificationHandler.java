package notification;

/**
 * Manejador especialitzat per a notificacions de la interfície d'usuari.
 * Aquesta interfície defineix el contracte per processar esdeveniments
 * que requereixen actualitzacions específiques de la UI.
 * 
 * A diferència dels EventListener normals, aquest manejador està dissenyat
 * per ser executat sempre al thread principal de JavaFX mitjançant Platform.runLater(),
 * garantint la seguretat de les operacions de UI.
 * 
 * @author Dylan Luigi Canning Garcia
 * @version 2.0
 * @since 1.0
 */
public interface UINotificationHandler {
    
    /**
     * Processa un esdeveniment destinat a actualitzar la interfície d'usuari.
     * Aquest mètode sempre s'executarà al thread principal de JavaFX per
     * garantir la seguretat de les operacions de UI.
     * 
     * @param event Esdeveniment a processar per actualitzar la UI
     */
    void onEvent(Event event);
}