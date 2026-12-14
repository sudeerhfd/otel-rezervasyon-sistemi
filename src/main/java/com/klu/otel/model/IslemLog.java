package com.klu.otel.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Observer deseni tarafindan veritabanina kaydedilen denetim/aktivite kaydi.
 */
@Entity
@Table(name = "islem_loglari")
public class IslemLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "olay_tipi", nullable = false, length = 50)
    private String olayTipi;

    @Column(name = "rezervasyon_kodu", length = 30)
    private String rezervasyonKodu;

    @Column(nullable = false, length = 500)
    private String aciklama;

    @Column(name = "olusturma_tarihi", nullable = false)
    private LocalDateTime olusturmaTarihi = LocalDateTime.now();

    public IslemLog() {
    }

    public IslemLog(String olayTipi, String rezervasyonKodu, String aciklama) {
        this.olayTipi = olayTipi;
        this.rezervasyonKodu = rezervasyonKodu;
        this.aciklama = aciklama;
        this.olusturmaTarihi = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getOlayTipi() {
        return olayTipi;
    }

    public void setOlayTipi(String olayTipi) {
        this.olayTipi = olayTipi;
    }

    public String getRezervasyonKodu() {
        return rezervasyonKodu;
    }

    public void setRezervasyonKodu(String rezervasyonKodu) {
        this.rezervasyonKodu = rezervasyonKodu;
    }

    public String getAciklama() {
        return aciklama;
    }

    public void setAciklama(String aciklama) {
        this.aciklama = aciklama;
    }

    public LocalDateTime getOlusturmaTarihi() {
        return olusturmaTarihi;
    }

    public void setOlusturmaTarihi(LocalDateTime olusturmaTarihi) {
        this.olusturmaTarihi = olusturmaTarihi;
    }
}
