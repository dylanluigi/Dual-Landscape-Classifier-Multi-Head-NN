package model.utils;

/**
 * Processador d'imatges per a la preparació i transformació d'imatges.
 * Aquesta classe s'encarrega de carregar, redimensionar i preparar les imatges
 * per a l'extracció de característiques i l'entrenament de la xarxa neuronal.
 * 
 * Funcionalitats principals:
 * - Càrrega d'imatges preprocessades
 * - Redimensionament amb letterbox per mantenir proporcions
 * - Gestió de format d'imatge estàndard
 * 
 * @author Dylan Canning Garcia
 * @version 2.0
 * @since 1.0
 */

import model.data.ImageData;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

public class ImageProcessor {
    
    /** Mida objectiu per a les imatges processades (128x128 píxels) */
    private static final int TARGET_SIZE = 128;
    
    /**
     * Processa una imatge carregant-la del sistema de fitxers.
     * Aquesta implementació assumeix que les imatges ja han estat preprocessades
     * a la mida correcta (128x128) i les carrega directament.
     * 
     * @param imageData Dades de la imatge amb el path al fitxer
     * @return ImageData actualitzada amb la imatge carregada
     * @throws IOException Si hi ha problemes llegint el fitxer d'imatge
     */
    public ImageData processImage(ImageData imageData) throws IOException {
        // Carregar la imatge ja preprocessada directament des del fitxer
        BufferedImage processedImage = ImageIO.read(new File(imageData.getFilePath()));
        
        // Emmagatzemar com a original ja que ja està processada
        imageData.setOriginalImage(processedImage);
        
        // Utilitzar la imatge preprocessada directament
        imageData.setProcessedImage(processedImage);
        
        return imageData;
    }
    
    /**
     * Redimensiona una imatge mantenint les proporcions utilitzant letterbox.
     * Aquesta tècnica afegeix marges negres per mantenir la relació d'aspecte original.
     * 
     * @param original Imatge original a redimensionar
     * @param targetWidth Amplada objectiu
     * @param targetHeight Alçada objectiu
     * @return Imatge redimensionada amb letterbox si és necessari
     */
    private BufferedImage resizeWithLetterbox(BufferedImage original, int targetWidth, int targetHeight) {
        int originalWidth = original.getWidth();
        int originalHeight = original.getHeight();
        
        // Calcular factor d'escala mantenint la relació d'aspecte
        double scaleX = (double) targetWidth / originalWidth;
        double scaleY = (double) targetHeight / originalHeight;
        double scale = Math.min(scaleX, scaleY);
        
        int scaledWidth = (int) (originalWidth * scale);
        int scaledHeight = (int) (originalHeight * scale);
        
        // Create target image with white background
        BufferedImage result = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = result.createGraphics();
        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, targetWidth, targetHeight);
        
        // Set rendering hints for better quality
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
        // Calculate position to center the scaled image
        int x = (targetWidth - scaledWidth) / 2;
        int y = (targetHeight - scaledHeight) / 2;
        
        // Draw the scaled image
        g2d.drawImage(original, x, y, scaledWidth, scaledHeight, null);
        g2d.dispose();
        
        return result;
    }
    
    public BufferedImage convertToGrayscale(BufferedImage colorImage) {
        BufferedImage grayscaleImage = new BufferedImage(
            colorImage.getWidth(), colorImage.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
        
        Graphics2D g2d = grayscaleImage.createGraphics();
        g2d.drawImage(colorImage, 0, 0, null);
        g2d.dispose();
        
        return grayscaleImage;
    }
    
    public double[] imageToGrayscaleArray(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        double[] pixels = new double[width * height];
        
        BufferedImage grayImage = convertToGrayscale(image);
        
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int rgb = grayImage.getRGB(x, y);
                int gray = (rgb >> 16) & 0xFF; // Extract red component (all are equal in grayscale)
                pixels[y * width + x] = gray / 255.0; // Normalize to [0,1]
            }
        }
        
        return pixels;
    }
}