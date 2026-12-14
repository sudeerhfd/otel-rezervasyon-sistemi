package com.klu.otel.dto;

import com.klu.otel.model.enums.OdaDurum;
import jakarta.validation.constraints.NotNull;

public record OdaDurumGuncelleIstegi(
        @NotNull(message = "Yeni oda durumu zorunludur.") OdaDurum durum
) {}
