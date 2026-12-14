package com.klu.otel.model;

import com.klu.otel.model.enums.OdaTipi;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import java.math.BigDecimal;
import java.util.List;

/**
 * Genis yasam alani ve manzara sunan Deluxe oda alt sinifi.
 */
@Entity
@DiscriminatorValue("DELUXE")
public class DeluxeOda extends BaseRoom {

    @Column(name = "balkon_mevcut")
    private boolean balkonMevcut = true;

    @Column(name = "manzara_tipi", length = 60)
    private String manzaraTipi = "Deniz / Sehir Manzarasi";

    public DeluxeOda() {
        super();
        setOdaTipi(OdaTipi.DELUXE);
    }

    public DeluxeOda(String odaNumarasi, int kapasite, BigDecimal gecelikFiyat,
                     String ozellikler, int kat, boolean balkonMevcut, String manzaraTipi) {
        super(odaNumarasi, OdaTipi.DELUXE, kapasite, gecelikFiyat, ozellikler, kat);
        this.balkonMevcut = balkonMevcut;
        if (manzaraTipi != null && !manzaraTipi.isBlank()) {
            this.manzaraTipi = manzaraTipi;
        }
    }

    @Override
    public OdaTipi getSinifOdaTipi() {
        return OdaTipi.DELUXE;
    }

    @Override
    public double getTipKonforCarpani() {
        return 1.25;
    }

    @Override
    public List<String> getVarsayilanDonanimlar() {
        return List.of("Ucretsiz Wi-Fi", "Klima", "Smart TV", "Ozel Balkon", "Espresso Makinesi", "Minibar");
    }

    public boolean isBalkonMevcut() {
        return balkonMevcut;
    }

    public void setBalkonMevcut(boolean balkonMevcut) {
        this.balkonMevcut = balkonMevcut;
    }

    public String getManzaraTipi() {
        return manzaraTipi;
    }

    public void setManzaraTipi(String manzaraTipi) {
        this.manzaraTipi = manzaraTipi;
    }
}
