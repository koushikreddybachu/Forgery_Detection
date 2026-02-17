package com.sastra.tamperdetection.embedding.controller;

import com.sastra.tamperdetection.common.util.ImagePreprocessingUtil;
import com.sastra.tamperdetection.common.util.ImageQualityUtil;
import com.sastra.tamperdetection.embedding.service.EmbeddingService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;

@RestController
@RequestMapping("/embedding")
public class EmbeddingController {

    private final EmbeddingService embeddingService;

    public EmbeddingController(EmbeddingService embeddingService) {
        this.embeddingService = embeddingService;
    }

    @PostMapping("/embed")
    public ResponseEntity<byte[]> embedImage(
            @RequestParam("image") MultipartFile file) throws Exception {

        if (file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file is empty");
        }

        // Step 1: Preprocess
        BufferedImage original =
                ImagePreprocessingUtil.preprocess(file.getInputStream());

        // Step 2: Embed watermark
        BufferedImage watermarked =
                embeddingService.embedImage(original);

        // Step 3: Compute Quality Metrics
        double mse = ImageQualityUtil.calculateMSE(original, watermarked);
        double psnr = ImageQualityUtil.calculatePSNR(mse);
        double ssim = ImageQualityUtil.calculateSSIM(original, watermarked);

        System.out.println("========================================");
        System.out.println("Image Quality Evaluation Results:");
        System.out.println("MSE  : " + mse);
        System.out.println("PSNR : " + psnr + " dB");
        System.out.println("SSIM : " + ssim);
        System.out.println("========================================");

        // Step 4: Convert to byte[]
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        ImageIO.write(watermarked, "png", outputStream);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=watermarked.png")
                .contentType(MediaType.IMAGE_PNG)
                .body(outputStream.toByteArray());
    }
}
