package com.sastra.tamperdetection.common.util;

import java.awt.image.BufferedImage;

public class ImageQualityUtil {

    // ================================
    // MSE Calculation
    // ================================
    public static double calculateMSE(BufferedImage original,
                                      BufferedImage watermarked) {

        int width = original.getWidth();
        int height = original.getHeight();

        double mse = 0.0;

        var r1 = original.getRaster();
        var r2 = watermarked.getRaster();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {

                int p1 = r1.getSample(x, y, 0);
                int p2 = r2.getSample(x, y, 0);

                double diff = p1 - p2;
                mse += diff * diff;
            }
        }

        return mse / (width * height);
    }

    // ================================
    // PSNR Calculation
    // ================================
    public static double calculatePSNR(double mse) {

        if (mse == 0) {
            return Double.POSITIVE_INFINITY;
        }

        double maxPixelValue = 255.0;

        return 10 * Math.log10((maxPixelValue * maxPixelValue) / mse);
    }

    // ================================
    // SSIM Calculation (Global SSIM)
    // ================================
    public static double calculateSSIM(BufferedImage original,
                                       BufferedImage watermarked) {

        int width = original.getWidth();
        int height = original.getHeight();

        var r1 = original.getRaster();
        var r2 = watermarked.getRaster();

        double mean1 = 0;
        double mean2 = 0;

        int totalPixels = width * height;

        // ---- Step 1: Compute Means ----
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                mean1 += r1.getSample(x, y, 0);
                mean2 += r2.getSample(x, y, 0);
            }
        }

        mean1 /= totalPixels;
        mean2 /= totalPixels;

        double variance1 = 0;
        double variance2 = 0;
        double covariance = 0;

        // ---- Step 2: Compute Variance & Covariance ----
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {

                double p1 = r1.getSample(x, y, 0);
                double p2 = r2.getSample(x, y, 0);

                variance1 += (p1 - mean1) * (p1 - mean1);
                variance2 += (p2 - mean2) * (p2 - mean2);
                covariance += (p1 - mean1) * (p2 - mean2);
            }
        }

        variance1 /= totalPixels;
        variance2 /= totalPixels;
        covariance /= totalPixels;

        // ---- SSIM Constants (standard values) ----
        double C1 = 6.5025;
        double C2 = 58.5225;

        return ((2 * mean1 * mean2 + C1) *
                (2 * covariance + C2)) /
                ((mean1 * mean1 + mean2 * mean2 + C1) *
                        (variance1 + variance2 + C2));
    }
}
