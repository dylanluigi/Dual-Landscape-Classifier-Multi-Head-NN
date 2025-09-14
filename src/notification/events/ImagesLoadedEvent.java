package notification.events;

import notification.EventType;

/**
 * Esdeveniment que indica que s'han carregat imatges des del sistema de fitxers.
 * Proporciona informació sobre el nombre d'imatges trobades i el directori origen.
 * 
 * Aquest esdeveniment s'utilitza per actualitzar la interfinie d'usuari amb
 * informació sobre les imatges carregades i preparar el sistema per al
 * processament posterior.
 * 
 * @author Dylan Luigi Canning Garcia
 * @version 2.0
 * @since 1.0
 */
public class ImagesLoadedEvent extends BaseEvent {
    
    /** Nombre d'imatges vàlides carregades */
    private final int imageCount;
    
    /** Directori origen des d'on s'han carregat les imatges */
    private final String sourceDirectory;

    /**
     * Crea un nou esdeveniment d'imatges carregades.
     * 
     * @param imageCount Nombre d'imatges vàlides trobades i carregades
     * @param sourceDirectory Camí del directori origen
     */
    public ImagesLoadedEvent(int imageCount, String sourceDirectory) {
        super(EventType.IMAGES_LOADED);
        this.imageCount = imageCount;
        this.sourceDirectory = sourceDirectory;
    }

    /**
     * Obté el nombre d'imatges carregades.
     * 
     * @return Nombre d'imatges vàlides processades
     */
    public int getImageCount() {
        return imageCount;
    }

    /**
     * Obté el directori origen de les imatges.
     * 
     * @return Camí del directori des d'on s'han carregat les imatges
     */
    public String getSourceDirectory() {
        return sourceDirectory;
    }
}