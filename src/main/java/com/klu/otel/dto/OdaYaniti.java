package com.klu.otel.dto;

import com.klu.otel.model.enums.OdaDurum;
import com.klu.otel.model.enums.OdaTipi;
import java.math.BigDecimal;
import java.util.List;

public record OdaYaniti(
        Long id,
        String odaNumarasi,
        OdaTipi odaTipi,
        int kapasite,
        BigDecimal gecelikFiyat,
        OdaDurum durum,
        String ozellikler,
        int kat,
        double konforCarpani,
        List<String> varsayilanDonanimlar,
        boolean aramaIcinMusait,
        BigDecimal tahminiKonaklamaTutari,
        String resimUrl
) {}
