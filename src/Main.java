/**
 * Classe principal de l'aplicació de classificació d'imatges amb xarxa neuronal.
 * 
 * Aquesta aplicació JavaFX implementa un sistema complet de classificació d'imatges que:
 * - Carrega i processa imatges
 * - Extreu característiques de color (HSV o 9 colors bàsics)
 * - Entrena una xarxa neuronal multi-head per classificació
 * - Classifica imatges en tipus de cobertura i moment del dia
 * - Proporciona anàlisi detallada de colors HSV
 * 
 * Arquitectura:
 * - Model-View-Controller (MVC) per separació de responsabilitats
 * - Sistema de notificacions per comunicació asíncrona
 * - Processament paral·lel per optimitzar rendiment
 * - Interfície moderna i responsiva en català
 * 
 * @author Sistema de Classificació d'Imatges
 * @version 2.0
 * @since 1.0
 */

import javafx.application.Application;
import javafx.stage.Stage;

import controller.ImageController;
import model.ImageModel;
import view.ImageView;
import notification.NotificationService;
import notification.NotificationServiceImpl;

public class Main extends Application {

    // ========== COMPONENTS PRINCIPALS MVC ==========
    
    /** Controlador que coordina Model i Vista */
    private ImageController controller;
    
    /** Model que conté la lògica  i dades */
    private ImageModel model;
    
    /** Vista que gestiona la interfície d'usuari JavaFX */
    private ImageView view;
    
    /** Servei de notificacions per comunicació asíncrona */
    private NotificationService notificationService;

    /**
     * Mètode principal de JavaFX per iniciar l'aplicació.
     * Configura l'arquitectura MVC i mostra la finestra principal.
     * 
     * @param primaryStage Finestra principal de JavaFX
     */
    @Override
    public void start(Stage primaryStage) {
        try {
            // Inicialitzar components de l'arquitectura MVC
            initializeMVCArchitecture(primaryStage);

            // Mostrar l'aplicació a l'usuari
            view.show();

        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("Error iniciant l'aplicació: " + e.getMessage());
        }
    }

    private void initializeMVCArchitecture(Stage primaryStage) {

        notificationService = new NotificationServiceImpl();


        model = new ImageModel(notificationService);


        view = new ImageView(primaryStage);


        controller = new ImageController();


        controller.init(model, view, notificationService);

        System.out.println("MVC Architecture initialized successfully");
        System.out.println("- Notification Service: " + notificationService.getClass().getSimpleName());
        System.out.println("- Model: " + model.getClass().getSimpleName());
        System.out.println("- View: " + view.getClass().getSimpleName());
        System.out.println("- Controller: " + controller.getClass().getSimpleName());
    }

    @Override
    public void stop() {

        if (controller != null) {
            controller.shutdown();
        }
        System.out.println("Application shut down gracefully");
    }

    public static void main(String[] args) {

        System.setProperty("javafx.preloader", "");
        System.setProperty("prism.lcdtext", "false");

        System.out.println("=== Neural Network Image Classifier ===");
        System.out.println("Starting JavaFX application...");


        launch(args);

    }
}