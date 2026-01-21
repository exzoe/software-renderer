package ru.vsu.cs.texture;

import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;

import java.io.File;

public class Texture {
    private Image image;
    private String filePath;

    public Texture(String filePath) {
        this.filePath = filePath;
        try {
            File file = new File(filePath);
            if (file.exists()) {
                this.image = new Image(file.toURI().toString());
            } else {
                System.err.println("Texture file not found: " + filePath);
                this.image = null;
            }
        } catch (Exception e) {
            System.err.println("Error loading texture: " + e.getMessage());
            this.image = null;
        }
    }

    public Texture(Image image) {
        this.image = image;
        this.filePath = null;
    }

    public Image getImage() {
        return image;
    }

    public void setImage(Image image) {
        this.image = image;
    }

    public String getFilePath() {
        return filePath;
    }

    public boolean isValid() {
        return image != null;
    }

    public int getWidth() {
        return image != null ? (int) image.getWidth() : 0;
    }

    public int getHeight() {
        return image != null ? (int) image.getHeight() : 0;
    }

    // ✅ удобно для рендера
    public PixelReader getPixelReader() {
        return image != null ? image.getPixelReader() : null;
    }
}
