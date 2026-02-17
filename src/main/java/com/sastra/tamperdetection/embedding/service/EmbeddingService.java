package com.sastra.tamperdetection.embedding.service;

import com.sastra.tamperdetection.embedding.model.BlockData;
import org.springframework.stereotype.Service;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

@Service
public class EmbeddingService {

    // ================================
    // MAIN EMBEDDING PIPELINE
    // ================================
    public BufferedImage embedImage(BufferedImage image) {

        List<BlockData> blocks = generateBlockData(image);

        assignPartnerBlocks(blocks);

        embedWatermarks(blocks);

        reconstructBlocks(blocks);

        return rebuildImage(blocks, image.getWidth(), image.getHeight());
    }

    // ================================
    // PASS 1: BLOCK EXTRACTION + DWT
    // ================================
    public List<BlockData> generateBlockData(BufferedImage image) {

        List<BlockData> blockList = new ArrayList<>();

        int width = image.getWidth();
        int height = image.getHeight();

        int blockIndex = 0;
        var raster = image.getRaster();

        for (int y = 0; y < height; y += 2) {
            for (int x = 0; x < width; x += 2) {

                int p1 = raster.getSample(x, y, 0);
                int p2 = raster.getSample(x + 1, y, 0);
                int p3 = raster.getSample(x, y + 1, 0);
                int p4 = raster.getSample(x + 1, y + 1, 0);

                BlockData block = new BlockData(blockIndex);

                block.setP1(p1);
                block.setP2(p2);
                block.setP3(p3);
                block.setP4(p4);

                // Haar DWT (2x2)
                double LL = (p1 + p2 + p3 + p4) / 4.0;
                double LH = (p1 - p2 + p3 - p4) / 4.0;
                double HL = (p1 + p2 - p3 - p4) / 4.0;
                double HH = (p1 - p2 - p3 + p4) / 4.0;

                block.setLL(LL);
                block.setLH(LH);
                block.setHL(HL);
                block.setHH(HH);

                // 🔥 STRICT: Generate watermark bits here
                generateWatermarkBits(block);

                blockList.add(block);
                blockIndex++;
            }
        }

        return blockList;
    }

    // ================================
    // WATERMARK GENERATION
    // ================================
    private void generateWatermarkBits(BlockData block) {

        int LL_int = (int) Math.round(block.getLL());
        LL_int = Math.max(0, Math.min(255, LL_int));

        int[] msb = new int[7];

        for (int i = 0; i < 7; i++) {
            msb[i] = (LL_int >> (7 - i)) & 1;
        }

        // ---- Recovery Bits ----
        int[] recovery = new int[5];

        recovery[0] = msb[0];
        recovery[1] = msb[1];
        recovery[2] = msb[2];
        recovery[3] = msb[3];

        int firstTriplet =
                (msb[0] << 2) |
                        (msb[1] << 1) |
                        msb[2];

        int lastTriplet =
                (msb[4] << 2) |
                        (msb[5] << 1) |
                        msb[6];

        int difference = Math.abs(firstTriplet - lastTriplet);

        recovery[4] = (difference > 3) ? 1 : 0;

        block.setRecoveryBits(recovery);

        // ---- Authentication Bits ----
        int firstFiveBits =
                (msb[0] << 4) |
                        (msb[1] << 3) |
                        (msb[2] << 2) |
                        (msb[3] << 1) |
                        msb[4];

        int authValue = firstFiveBits ^ block.getBlockIndex();

        int[] authBits = new int[3];

        authBits[0] = (authValue >> 2) & 1;
        authBits[1] = (authValue >> 1) & 1;
        authBits[2] = authValue & 1;

        block.setAuthenticationBits(authBits);
    }

    // ================================
    // PARTNER BLOCK MAPPING
    // ================================
    private void assignPartnerBlocks(List<BlockData> blocks) {

        int totalBlocks = blocks.size();
        int key = 7;

        for (BlockData block : blocks) {

            int index = block.getBlockIndex();

            int partner1 = (index + key) % totalBlocks;
            int partner2 = (index * key + 1) % totalBlocks;

            if (partner1 == index) {
                partner1 = (partner1 + 1) % totalBlocks;
            }

            if (partner2 == index) {
                partner2 = (partner2 + 2) % totalBlocks;
            }

            block.setPartnerBlock1(partner1);
            block.setPartnerBlock2(partner2);
        }
    }

    // ================================
    // DUAL WATERMARK EMBEDDING
    // ================================
    private void embedWatermarks(List<BlockData> blocks) {

        for (BlockData block : blocks) {

            // ---- Embed Authentication Bits (Self) ----
            int[] authBits = block.getAuthenticationBits();

            block.setLH(embedBitAtPosition(block.getLH(), authBits[0], 0));
            block.setHL(embedBitAtPosition(block.getHL(), authBits[1], 0));
            block.setHH(embedBitAtPosition(block.getHH(), authBits[2], 0));

            // ---- Embed Recovery Bits (Partners) ----
            int[] recoveryBits = block.getRecoveryBits();

            BlockData partner1 = blocks.get(block.getPartnerBlock1());
            BlockData partner2 = blocks.get(block.getPartnerBlock2());

            embedRecoveryBits(partner1, recoveryBits);
            embedRecoveryBits(partner2, recoveryBits);
        }
    }

    private void embedRecoveryBits(BlockData block, int[] recoveryBits) {

        block.setLH(embedBitAtPosition(block.getLH(), recoveryBits[0], 0));
        block.setHL(embedBitAtPosition(block.getHL(), recoveryBits[1], 0));
        block.setHH(embedBitAtPosition(block.getHH(), recoveryBits[2], 0));

        block.setLH(embedBitAtPosition(block.getLH(), recoveryBits[3], 1));
        block.setHL(embedBitAtPosition(block.getHL(), recoveryBits[4], 1));
    }

    private double embedBitAtPosition(double value, int bit, int position) {

        int intVal = (int) Math.round(value);

        intVal = (intVal & ~(1 << position)) | (bit << position);

        return intVal;
    }

    // ================================
    // INVERSE DWT
    // ================================
    private void reconstructBlocks(List<BlockData> blocks) {

        for (BlockData block : blocks) {
            applyInverseDWT(block);
        }
    }

    private void applyInverseDWT(BlockData block) {

        double LL = block.getLL();
        double LH = block.getLH();
        double HL = block.getHL();
        double HH = block.getHH();

        int p1 = clamp(LL + LH + HL + HH);
        int p2 = clamp(LL - LH + HL - HH);
        int p3 = clamp(LL + LH - HL - HH);
        int p4 = clamp(LL - LH - HL + HH);

        block.setP1(p1);
        block.setP2(p2);
        block.setP3(p3);
        block.setP4(p4);
    }

    private int clamp(double value) {
        int val = (int) Math.round(value);
        return Math.max(0, Math.min(255, val));
    }

    // ================================
    // REBUILD IMAGE
    // ================================
    private BufferedImage rebuildImage(List<BlockData> blocks, int width, int height) {

        BufferedImage image = new BufferedImage(
                width,
                height,
                BufferedImage.TYPE_BYTE_GRAY
        );

        var raster = image.getRaster();
        int blocksPerRow = width / 2;

        for (BlockData block : blocks) {

            int index = block.getBlockIndex();

            int row = index / blocksPerRow;
            int col = index % blocksPerRow;

            int x = col * 2;
            int y = row * 2;

            raster.setSample(x, y, 0, block.getP1());
            raster.setSample(x + 1, y, 0, block.getP2());
            raster.setSample(x, y + 1, 0, block.getP3());
            raster.setSample(x + 1, y + 1, 0, block.getP4());
        }

        return image;
    }
}
