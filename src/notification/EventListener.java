package notification;

/**
 * Interfície per a objectes que volen rebre notificacions d'esdeveniments.
 * Implementa el patró Observer, permetent que diferents components del sistema
 * s'assabentin dels esdeveniments que ocorren sense acoblament directe.
 * 
 * Les classes que implementin aquesta interfície podran rebre qualsevol tipus
 * d'esdeveniment registrat al sistema de notificacions.
 * 
 * @author Dylan Luigi Canning Garcia
 * @version 2.0
 * @since 1.0
 */
public interface EventListener {
    
    /**
     * Mètode cridat quan ocorre un esdeveniment que aquest listener ha de processar.
     * Implementacions d'aquest mètode haurien de ser ràpides per no bloquejar
     * el sistema de notificacions.
     * 
     * @param event Esdeveniment que ha ocorregut
     */
    void onEvent(Event event);
}