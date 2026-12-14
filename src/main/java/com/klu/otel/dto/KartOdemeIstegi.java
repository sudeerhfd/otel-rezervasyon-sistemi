package com.klu.otel.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

// Simulasyon: kart bilgileri yalnizca bicim kontrolu icin alinir, kaydedilmez.
public record KartOdemeIstegi(
        @NotNull(message = "Rezervasyon ID zorunludur.") Long rezervasyonId,
        @NotBlank(message = "Kart sahibi zorunludur.") String kartSahibi,
        @NotNull @Pattern(regexp = "\\d{16}", message = "Kart numarasi 16 haneli olmalidir.") String kartNumarasi,
        @NotNull @Pattern(regexp = "(0[1-9]|1[0-2])/\\d{2}", message = "Son kullanma AA/YY biciminde olmalidir.") String sonKullanma,
        @NotNull @Pattern(regexp = "\\d{3}", message = "CVV 3 haneli olmalidir.") String cvv
) {}
