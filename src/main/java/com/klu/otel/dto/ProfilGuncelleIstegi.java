package com.klu.otel.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record ProfilGuncelleIstegi(
        @NotBlank(message = "Ad bos olamaz.") String ad,
        @NotBlank(message = "Soyad bos olamaz.") String soyad,
        @NotBlank(message = "E-posta bos olamaz.") @Email(message = "Gecerli bir e-posta giriniz.") String eposta,
        @NotBlank(message = "Telefon bos olamaz.") String telefon,
        String adres
) {}
