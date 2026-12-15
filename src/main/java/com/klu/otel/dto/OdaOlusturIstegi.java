package com.klu.otel.dto;

import com.klu.otel.model.enums.OdaTipi;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record OdaOlusturIstegi(
        @NotBlank(message = "Oda numarasi zorunludur.") String odaNumarasi,
        @NotNull(message = "Oda tipi zorunludur.") OdaTipi odaTipi,
        @Min(value = 1, message = "Kapasite en az 1 olmalidir.") int kapasite,
        @NotNull(message = "Gecelik fiyat zorunludur.") @DecimalMin(value = "1.0", message = "Gecelik fiyat 0'dan buyuk olmalidir.") BigDecimal gecelikFiyat,
        String ozellikler,
        @Min(value = 1, message = "Kat en az 1 olmalidir.") int kat,
        String resimUrl
) {}
