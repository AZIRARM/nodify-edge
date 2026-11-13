package com.nodify.edge.models;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GlobalStatsDto {
    private long totalRequests;
    private long totalBytesTransferred;
    private long activeVersionsCount;

    // Formate la bande passante en Ko, Mo ou Go pour l'affichage Thymeleaf
    public String getTotalBandwidthFormatted() {
        if (totalBytesTransferred < 1024 * 1024) {
            return (totalBytesTransferred / 1024) + " KB";
        } else if (totalBytesTransferred < 1024 * 1024 * 1024) {
            return String.format("%.2f MB", totalBytesTransferred / (1024.0 * 1024.0));
        } else {
            return String.format("%.2f GB", totalBytesTransferred / (1024.0 * 1024.0 * 1024.0));
        }
    }
}