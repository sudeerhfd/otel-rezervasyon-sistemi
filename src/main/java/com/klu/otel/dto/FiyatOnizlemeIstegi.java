package com.klu.otel.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

public record FiyatOnizlemeIstegi(
        @NotNull Long odaId,
        @NotNull LocalDate girisTarihi,
        @NotNull LocalDate cikisTarihi,
        @Min(1) int kisiSayisi,
        List<String> ekHizmetler
) {}
