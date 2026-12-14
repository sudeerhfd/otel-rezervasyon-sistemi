-- Otel Rezervasyon ve Musteri Takip Sistemi
-- MySQL 8+ Iliskisel Veritabani Semasi

CREATE DATABASE IF NOT EXISTS otel_rezervasyon_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE otel_rezervasyon_db;

CREATE TABLE IF NOT EXISTS kullanicilar (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ad VARCHAR(80) NOT NULL,
    soyad VARCHAR(80) NOT NULL,
    eposta VARCHAR(120) NOT NULL UNIQUE,
    telefon VARCHAR(25) NOT NULL,
    kullanici_adi VARCHAR(60) NOT NULL UNIQUE,
    sifre_hash VARCHAR(255) NOT NULL,
    rol VARCHAR(20) NOT NULL, -- MUSTERI, ADMIN, RESEPSIYONIST, MUHASEBE, KAT_GOREVLISI
    olusturma_tarihi DATETIME NOT NULL,
    aktif BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS musteriler (
    id BIGINT PRIMARY KEY,
    musteri_no VARCHAR(30) NOT NULL UNIQUE,
    toplam_konaklama INT NOT NULL DEFAULT 0,
    adres VARCHAR(255),
    CONSTRAINT fk_musteri_kullanici FOREIGN KEY (id) REFERENCES kullanicilar(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS personeller (
    id BIGINT PRIMARY KEY,
    personel_no VARCHAR(30) NOT NULL UNIQUE,
    departman VARCHAR(80) NOT NULL,
    unvan VARCHAR(80),
    CONSTRAINT fk_personel_kullanici FOREIGN KEY (id) REFERENCES kullanicilar(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS odalar (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    oda_tipi_sinifi VARCHAR(31) NOT NULL,
    oda_numarasi VARCHAR(20) NOT NULL UNIQUE,
    oda_tipi VARCHAR(20) NOT NULL,
    kapasite INT NOT NULL,
    gecelik_fiyat DECIMAL(10,2) NOT NULL,
    durum VARCHAR(20) NOT NULL,
    ozellikler TEXT,
    kat INT NOT NULL DEFAULT 1,
    resim_url VARCHAR(500) NULL,
    balkon_mevcut BOOLEAN NULL,
    manzara_tipi VARCHAR(60) NULL,
    jakuzi_mevcut BOOLEAN NULL,
    oturma_odasi_mevcut BOOLEAN NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS rezervasyonlar (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    rezervasyon_kodu VARCHAR(30) NOT NULL UNIQUE,
    musteri_id BIGINT NOT NULL,
    oda_id BIGINT NOT NULL,
    giris_tarihi DATE NOT NULL,
    cikis_tarihi DATE NOT NULL,
    kisi_sayisi INT NOT NULL,
    gece_sayisi BIGINT NOT NULL,
    temel_tutar DECIMAL(10,2) NOT NULL,
    ek_hizmet_tutari DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    toplam_tutar DECIMAL(10,2) NOT NULL,
    durum VARCHAR(25) NOT NULL,
    fiyat_stratejisi VARCHAR(30) NOT NULL,
    ozel_notlar VARCHAR(500),
    olusturma_tarihi DATETIME NOT NULL,
    check_in_tarihi DATETIME NULL,
    check_out_tarihi DATETIME NULL,
    CONSTRAINT fk_rez_musteri FOREIGN KEY (musteri_id) REFERENCES musteriler(id),
    CONSTRAINT fk_rez_oda FOREIGN KEY (oda_id) REFERENCES odalar(id),
    INDEX idx_rez_tarihler (oda_id, giris_tarihi, cikis_tarihi)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS rezervasyon_ek_hizmetleri (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    rezervasyon_id BIGINT NOT NULL,
    hizmet_kodu VARCHAR(40) NOT NULL,
    hizmet_adi VARCHAR(100) NOT NULL,
    ek_ucret DECIMAL(10,2) NOT NULL,
    CONSTRAINT fk_ek_hizmet_rez FOREIGN KEY (rezervasyon_id) REFERENCES rezervasyonlar(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS odemeler (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    rezervasyon_id BIGINT NOT NULL,
    tutar DECIMAL(10,2) NOT NULL,
    odeme_yontemi VARCHAR(30) NOT NULL,
    odeme_durumu VARCHAR(25) NOT NULL,
    referans_kodu VARCHAR(50) NOT NULL,
    aciklama VARCHAR(255),
    islem_tarihi DATETIME NOT NULL,
    CONSTRAINT fk_odeme_rez FOREIGN KEY (rezervasyon_id) REFERENCES rezervasyonlar(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS bildirimler (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    kullanici_id BIGINT NOT NULL,
    baslik VARCHAR(120) NOT NULL,
    mesaj VARCHAR(500) NOT NULL,
    okundu BOOLEAN NOT NULL DEFAULT FALSE,
    tarih DATETIME NOT NULL,
    CONSTRAINT fk_bildirim_kullanici FOREIGN KEY (kullanici_id) REFERENCES kullanicilar(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS islem_loglari (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    olay_tipi VARCHAR(50) NOT NULL,
    rezervasyon_kodu VARCHAR(30),
    aciklama VARCHAR(500) NOT NULL,
    olusturma_tarihi DATETIME NOT NULL
) ENGINE=InnoDB;
