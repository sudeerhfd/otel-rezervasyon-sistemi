package com.klu.otel.dto;

import com.klu.otel.model.enums.OdemeYontemi;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record OdemeOlusturIstegi(
        @NotNull(message = "Rezervasyon ID zorunludur.") Long rezervasyonId,
        @NotNull(message = "Odeme tutari zorunludur.") @DecimalMin(value = "0.01", message = "Odeme tutari 0'dan buyuk olmalidir.") BigDecimal tutar,
        @NotNull(message = "Odeme yontemi zorunludur.") OdemeYontemi odemeYontemi,
        String aciklama
) {}
