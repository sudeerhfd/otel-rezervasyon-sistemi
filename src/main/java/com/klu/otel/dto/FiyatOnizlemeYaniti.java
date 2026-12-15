package com.klu.otel.dto;

import com.klu.otel.model.enums.FiyatStratejiTipi;
import java.math.BigDecimal;
import java.util.List;

public record FiyatOnizlemeYaniti(
        long geceSayisi,
        FiyatStratejiTipi uygulananStrateji,
        String stratejiAciklamasi,
        BigDecimal temelTutar,
        BigDecimal ekHizmetTutari,
        BigDecimal toplamTutar,
        List<String> seciliHizmetler
) {}
