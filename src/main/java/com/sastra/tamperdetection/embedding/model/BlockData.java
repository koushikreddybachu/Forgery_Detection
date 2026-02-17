package com.sastra.tamperdetection.embedding.model;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class BlockData {

    // Block index
    private int blockIndex;

    // Spatial domain pixels (2x2)
    private int p1;
    private int p2;
    private int p3;
    private int p4;

    // Frequency domain coefficients
    private double LL;
    private double LH;
    private double HL;
    private double HH;

    // Watermark bits
    private int[] recoveryBits = new int[5];        // 5 bits
    private int[] authenticationBits = new int[3];  // 3 bits

    // Partner blocks (dual embedding)
    private int partnerBlock1;
    private int partnerBlock2;

    public BlockData(int blockIndex) {
        this.blockIndex = blockIndex;
    }
}
