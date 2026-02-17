package com.sastra.tamperdetection.common.util;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

public class ImagePreprocessingUtil {

    private ImagePreprocessingUtil() {
        // Prevent instantiation
    }

    /**
     * STEP 1: Read image safely
     */
    public static BufferedImage readImage(InputStream inputStream) throws IOException {
        BufferedImage image = ImageIO.read(inputStream);

        if (image == null) {
            throw new IllegalArgumentException("Invalid image file");
        }

        return image;
    }

    /**
     * STEP 2: Convert RGB image to Grayscale
     */
    public static BufferedImage convertToGrayScale(BufferedImage image) {

        BufferedImage grayImage = new BufferedImage(
                image.getWidth(),
                image.getHeight(),
                BufferedImage.TYPE_BYTE_GRAY
        );

        Graphics2D g = grayImage.createGraphics();
        g.drawImage(image, 0, 0, null);
        g.dispose();

        return grayImage;
    }

    /**
     * STEP 3: Ensure width and height are divisible by 2
     */
    public static BufferedImage padImageToEven(BufferedImage image) {

        int width = image.getWidth();
        int height = image.getHeight();

        int newWidth = (width % 2 == 0) ? width : width + 1;
        int newHeight = (height % 2 == 0) ? height : height + 1;

        if (newWidth == width && newHeight == height) {
            return image; // Already even
        }

        BufferedImage paddedImage = new BufferedImage(
                newWidth,
                newHeight,
                BufferedImage.TYPE_BYTE_GRAY
        );

        Graphics2D g = paddedImage.createGraphics();
        g.drawImage(image, 0, 0, null);
        g.dispose();

        return paddedImage;
    }

    /**
     * COMPLETE PREPROCESSING PIPELINE
     */
    public static BufferedImage preprocess(InputStream inputStream)
            throws IOException {

        BufferedImage image = readImage(inputStream);
        BufferedImage gray = convertToGrayScale(image);
        return padImageToEven(gray);
    }
}
