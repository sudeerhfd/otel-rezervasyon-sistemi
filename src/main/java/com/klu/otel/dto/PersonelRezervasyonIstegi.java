package com.klu.otel.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

public record PersonelRezervasyonIstegi(
        @NotNull(message = "Musteri secimi zorunludur.") Long musteriId,
        @NotNull(message = "Oda secimi zorunludur.") Long odaId,
        @NotNull(message = "Giris tarihi zorunludur.") LocalDate girisTarihi,
        @NotNull(message = "Cikis tarihi zorunludur.") LocalDate cikisTarihi,
        @Min(value = 1, message = "Kisi sayisi en az 1 olmalidir.") int kisiSayisi,
        List<String> ekHizmetler,
        String ozelNotlar
) {}
