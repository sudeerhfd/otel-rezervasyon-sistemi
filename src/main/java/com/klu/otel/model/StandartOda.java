package com.klu.otel.model;

import com.klu.otel.model.enums.OdaTipi;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import java.math.BigDecimal;
import java.util.List;

/**
 * Standart otel odasi alt sinifi.
 */
@Entity
@DiscriminatorValue("STANDART")
public class StandartOda extends BaseRoom {

    public StandartOda() {
        super();
        setOdaTipi(OdaTipi.STANDART);
    }

    public StandartOda(String odaNumarasi, int kapasite, BigDecimal gecelikFiyat,
                       String ozellikler, int kat) {
        super(odaNumarasi, OdaTipi.STANDART, kapasite, gecelikFiyat, ozellikler, kat);
    }

    @Override
    public OdaTipi getSinifOdaTipi() {
        return OdaTipi.STANDART;
    }

    @Override
    public double getTipKonforCarpani() {
        return 1.0;
    }

    @Override
    public List<String> getVarsayilanDonanimlar() {
        return List.of("Ucretsiz Wi-Fi", "Klima", "LED TV", "Calisma Masasi", "Sac Kurutma Makinesi");
    }
}
