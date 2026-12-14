package com.klu.otel.dto;

import com.klu.otel.model.enums.OdemeDurum;
import com.klu.otel.model.enums.OdemeYontemi;
import com.klu.otel.model.enums.RezervasyonDurum;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OdemeYaniti(
        Long id,
        Long rezervasyonId,
        String rezervasyonKodu,
        BigDecimal tutar,
        OdemeYontemi odemeYontemi,
        OdemeDurum odemeDurumu,
        String referansKodu,
        String aciklama,
        LocalDateTime islemTarihi,
        RezervasyonDurum rezervasyonDurumu,
        boolean iadeEdilebilir,
        String iadeEngelNedeni
) {}
