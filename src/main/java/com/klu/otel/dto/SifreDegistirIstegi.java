package com.klu.otel.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SifreDegistirIstegi(
        @NotBlank(message = "Mevcut sifre zorunludur.") String mevcutSifre,
        @NotBlank(message = "Yeni sifre zorunludur.") @Size(min = 6, message = "Yeni sifre en az 6 karakter olmalidir.") String yeniSifre
) {}
