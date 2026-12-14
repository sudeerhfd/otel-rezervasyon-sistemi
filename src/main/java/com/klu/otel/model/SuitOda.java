package com.klu.otel.model;

import com.klu.otel.model.enums.OdaTipi;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import java.math.BigDecimal;
import java.util.List;

/**
 * Ozel oturma odasi ve jakuzi sunan Suit oda alt sinifi.
 */
@Entity
@DiscriminatorValue("SUIT")
public class SuitOda extends BaseRoom {

    @Column(name = "jakuzi_mevcut")
    private boolean jakuziMevcut = true;

    @Column(name = "oturma_odasi_mevcut")
    private boolean oturmaOdasiMevcut = true;

    public SuitOda() {
        super();
        setOdaTipi(OdaTipi.SUIT);
    }

    public SuitOda(String odaNumarasi, int kapasite, BigDecimal gecelikFiyat,
                   String ozellikler, int kat, boolean jakuziMevcut, boolean oturmaOdasiMevcut) {
        super(odaNumarasi, OdaTipi.SUIT, kapasite, gecelikFiyat, ozellikler, kat);
        this.jakuziMevcut = jakuziMevcut;
        this.oturmaOdasiMevcut = oturmaOdasiMevcut;
    }

    @Override
    public OdaTipi getSinifOdaTipi() {
        return OdaTipi.SUIT;
    }

    @Override
    public double getTipKonforCarpani() {
        return 1.60;
    }

    @Override
    public List<String> getVarsayilanDonanimlar() {
        return List.of("Ucretsiz Wi-Fi", "Klima", "Smart TV", "Jakuzi", "Ayri Oturma Odasi", "VIP Ikram", "Panoramik Manzara");
    }

    public boolean isJakuziMevcut() {
        return jakuziMevcut;
    }

    public void setJakuziMevcut(boolean jakuziMevcut) {
        this.jakuziMevcut = jakuziMevcut;
    }

    public boolean isOturmaOdasiMevcut() {
        return oturmaOdasiMevcut;
    }

    public void setOturmaOdasiMevcut(boolean oturmaOdasiMevcut) {
        this.oturmaOdasiMevcut = oturmaOdasiMevcut;
    }
}
