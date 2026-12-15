package com.klu.otel.dto;

import java.math.BigDecimal;

public record SistemKurallariYaniti(
        String otelAdi,
        BigDecimal kdvOrani,
        String checkInSaati,
        String checkOutSaati,
        String paraBirimi,
        int uzunKonaklamaEsigi,
        int iptalSuresiSaat
) {}
