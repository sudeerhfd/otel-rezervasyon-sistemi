package com.klu.otel.dto;

import java.time.LocalDateTime;

public record BildirimYaniti(
        Long id,
        String baslik,
        String mesaj,
        boolean okundu,
        LocalDateTime tarih
) {}
