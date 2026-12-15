package com.klu.otel.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record OdaGuncelleIstegi(
        @Min(value = 1, message = "Kapasite en az 1 olmalidir.") int kapasite,
        @NotNull(message = "Gecelik fiyat zorunludur.") @DecimalMin(value = "1.0", message = "Gecelik fiyat 0'dan buyuk olmalidir.") BigDecimal gecelikFiyat,
        String ozellikler,
        @Min(value = 1, message = "Kat en az 1 olmalidir.") int kat,
        String resimUrl
) {}
