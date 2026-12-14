package com.klu.otel.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Observer deseni tarafindan kullanicilara uretilen sistem ici bildirim kaydi.
 */
@Entity
@Table(name = "bildirimler")
public class Bildirim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "kullanici_id", nullable = false)
    private BaseUser kullanici;

    @Column(nullable = false, length = 120)
    private String baslik;

    @Column(nullable = false, length = 500)
    private String mesaj;

    @Column(nullable = false)
    private boolean okundu = false;

    @Column(nullable = false)
    private LocalDateTime tarih = LocalDateTime.now();

    public Bildirim() {
    }

    public Bildirim(BaseUser kullanici, String baslik, String mesaj) {
        this.kullanici = kullanici;
        this.baslik = baslik;
        this.mesaj = mesaj;
        this.tarih = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public BaseUser getKullanici() {
        return kullanici;
    }

    public void setKullanici(BaseUser kullanici) {
        this.kullanici = kullanici;
    }

    public String getBaslik() {
        return baslik;
    }

    public void setBaslik(String baslik) {
        this.baslik = baslik;
    }

    public String getMesaj() {
        return mesaj;
    }

    public void setMesaj(String mesaj) {
        this.mesaj = mesaj;
    }

    public boolean isOkundu() {
        return okundu;
    }

    public void setOkundu(boolean okundu) {
        this.okundu = okundu;
    }

    public LocalDateTime getTarih() {
        return tarih;
    }

    public void setTarih(LocalDateTime tarih) {
        this.tarih = tarih;
    }
}
