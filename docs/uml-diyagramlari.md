# UML Diyagramları

Bu dosya, kaynak kod ile birebir tutarlı Use-Case, ER, Class, State ve Sequence diyagramlarını içerir.

---

## 1. Use-Case Diagram

```mermaid
flowchart LR
    M["Müşteri (MUSTERI)"]
    A["Yönetici (ADMIN)"]
    R["Resepsiyonist (RESEPSIYONIST)"]
    H["Muhasebe (MUHASEBE)"]
    K["Kat Görevlisi (KAT_GOREVLISI)"]

    subgraph Sistem["Otel Rezervasyon ve Müşteri Takip Sistemi"]
        UC0(["Kayıt Ol (yalnızca müşteri)"])
        UC1(["Giriş Yap (kullanıcı adı / e-posta / müşteri/personel no)"])
        UC2(["Profil ve Şifre Güncelle"])
        UC3(["Müsait Oda Ara (tarih, kişi, oda tipi)"])
        UC14(["Fiyat Önizleme (Strategy + Decorator)"])
        UC4(["Rezervasyon Oluştur"])
        UC4b(["Kendi Rezervasyonunu Listele / İptal Et"])
        UC5(["Geçmiş Konaklamaları Görüntüle"])
        UC6(["Bildirimleri Görüntüle"])
        UC13(["Kartla Ödeme Yap (simülasyon)"])

        UC7(["Müşteri Kaydı Oluştur / Ara / Detay Gör"])
        UC8(["Oda Oluştur (Factory) / Güncelle / Sil"])
        UC8b(["Oda Temizlik/Bakım Durumu Yönet (State)"])
        UC9(["Müşteri Adına Rezervasyon Oluştur"])
        UC9b(["Rezervasyonları Filtrele (tarih, müşteri, oda no, tip, durum)"])
        UC9c(["Rezervasyon Onayla / İptal Et"])
        UC10(["Check-In ve Check-Out İşlemleri"])
        UC11(["Ödeme Kaydet / Tümünü Listele / İade Et"])
        UC12(["Denetim Loglarını Görüntüle (Observer)"])
        UC8c(["Oda Listesini Görüntüle"])
        UC11b(["Rezervasyonun Ödeme Durumunu Görüntüle"])
        UC15(["Personel Ekle / Güncelle / Listele / Pasifleştir"])
    end

    M --> UC0 & UC1 & UC2 & UC3 & UC14 & UC4 & UC4b & UC5 & UC6 & UC13
    A --> UC1 & UC2 & UC3 & UC14 & UC6 & UC15 & UC7 & UC8 & UC8b & UC8c & UC9 & UC9b & UC9c & UC10 & UC11 & UC11b & UC12
    R --> UC1 & UC2 & UC3 & UC14 & UC6 & UC7 & UC8c & UC9 & UC9b & UC9c & UC10 & UC11b
    H --> UC1 & UC2 & UC3 & UC6 & UC9b & UC11 & UC11b
    K --> UC1 & UC2 & UC3 & UC6 & UC8b & UC8c
```

---

## 2. ER Diagram (MySQL İlişkisel Veritabanı)

```mermaid
erDiagram
    KULLANICILAR ||--o| MUSTERILER : "JOINED kalitim"
    KULLANICILAR ||--o| PERSONELLER : "JOINED kalitim"
    MUSTERILER ||--o{ REZERVASYONLAR : "olusturur"
    ODALAR ||--o{ REZERVASYONLAR : "tahsis edilir"
    REZERVASYONLAR ||--o{ REZERVASYON_EK_HIZMETLERI : "icerir"
    REZERVASYONLAR ||--o{ ODEMELER : "sahiptir"
    KULLANICILAR ||--o{ BILDIRIMLER : "alir"

    KULLANICILAR {
        bigint id PK
        varchar ad
        varchar soyad
        varchar eposta UK
        varchar telefon
        varchar kullanici_adi UK
        varchar sifre_hash
        varchar rol
        datetime olusturma_tarihi
        boolean aktif
    }
    MUSTERILER {
        bigint id PK,FK
        varchar musteri_no UK
        int toplam_konaklama
        varchar adres
    }
    PERSONELLER {
        bigint id PK,FK
        varchar personel_no UK
        varchar departman
        varchar unvan
    }
    ODALAR {
        bigint id PK
        varchar oda_tipi_sinifi
        varchar oda_numarasi UK
        varchar oda_tipi
        int kapasite
        decimal gecelik_fiyat
        varchar durum
        text ozellikler
        int kat
        boolean balkon_mevcut
        varchar manzara_tipi
        boolean jakuzi_mevcut
        boolean oturma_odasi_mevcut
    }
    REZERVASYONLAR {
        bigint id PK
        varchar rezervasyon_kodu UK
        bigint musteri_id FK
        bigint oda_id FK
        date giris_tarihi
        date cikis_tarihi
        int kisi_sayisi
        bigint gece_sayisi
        decimal temel_tutar
        decimal ek_hizmet_tutari
        decimal toplam_tutar
        varchar durum
        varchar fiyat_stratejisi
        varchar ozel_notlar
        datetime olusturma_tarihi
        datetime check_in_tarihi
        datetime check_out_tarihi
    }
    REZERVASYON_EK_HIZMETLERI {
        bigint id PK
        bigint rezervasyon_id FK
        varchar hizmet_kodu
        varchar hizmet_adi
        decimal ek_ucret
    }
    ODEMELER {
        bigint id PK
        bigint rezervasyon_id FK
        decimal tutar
        varchar odeme_yontemi
        varchar odeme_durumu
        varchar referans_kodu
        varchar aciklama
        datetime islem_tarihi
    }
    BILDIRIMLER {
        bigint id PK
        bigint kullanici_id FK
        varchar baslik
        varchar mesaj
        boolean okundu
        datetime tarih
    }
    ISLEM_LOGLARI {
        bigint id PK
        varchar olay_tipi
        varchar rezervasyon_kodu
        varchar aciklama
        datetime olusturma_tarihi
    }
```

---

## 3. Class Diagram (Abstract Class'lar ve Tasarım Desenleri)

```mermaid
classDiagram
    class BaseUser {
        <<abstract>>
        -Long id
        -String ad
        -String soyad
        -String eposta
        -String telefon
        -String kullaniciAdi
        -String sifreHash
        -KullaniciRol rol
        +tamAdGetir() String
        +iletisimBilgisiGuncelle(...)
        +getYetkiler()* List~String~
        +getKullaniciKodu()* String
    }
    class Musteri {
        -String musteriNo
        -int toplamKonaklama
        -String adres
        +konaklamaSayisiniArtir()
        +getYetkiler() List~String~
        +getKullaniciKodu() String
    }
    class Personel {
        -String personelNo
        -String departman
        -String unvan
        +getYetkiler() List~String~
        +getKullaniciKodu() String
    }
    BaseUser <|-- Musteri
    BaseUser <|-- Personel
    class KullaniciRol {
        <<enumeration>>
        MUSTERI
        ADMIN
        RESEPSIYONIST
        MUHASEBE
        KAT_GOREVLISI
    }
    BaseUser --> KullaniciRol : rol
    note for Personel "Rol: ADMIN, RESEPSIYONIST, MUHASEBE veya KAT_GOREVLISI"

    class BaseRoom {
        <<abstract>>
        -Long id
        -String odaNumarasi
        -OdaTipi odaTipi
        -int kapasite
        -BigDecimal gecelikFiyat
        -OdaDurum durum
        -String ozellikler
        -int kat
        +kapasiteUygunMu(int) boolean
        +hesaplaTemelTutar(long) BigDecimal
        +rezervasyonaUygunFizikselDurumdaMi() boolean
        +getSinifOdaTipi()* OdaTipi
        +getTipKonforCarpani()* double
        +getVarsayilanDonanimlar()* List~String~
    }
    class StandartOda
    class DeluxeOda {
        -boolean balkonMevcut
        -String manzaraTipi
    }
    class SuitOda {
        -boolean jakuziMevcut
        -boolean oturmaOdasiMevcut
    }
    class Rezervasyon {
        -Long id
        -String rezervasyonKodu
        -LocalDate girisTarihi
        -LocalDate cikisTarihi
        -int kisiSayisi
        -long geceSayisi
        -BigDecimal temelTutar
        -BigDecimal ekHizmetTutari
        -BigDecimal toplamTutar
        -RezervasyonDurum durum
        -FiyatStratejiTipi fiyatStratejisi
        +ekHizmetEkle(RezervasyonEkHizmet)
    }
    class Odeme {
        -Long id
        -BigDecimal tutar
        -OdemeYontemi odemeYontemi
        -OdemeDurum odemeDurumu
        -String referansKodu
    }
    class RezervasyonEkHizmet {
        -Long id
        -String hizmetKodu
        -String hizmetAdi
        -BigDecimal ekUcret
    }
    Musteri "1" -- "0..*" Rezervasyon
    BaseRoom "1" -- "0..*" Rezervasyon
    Rezervasyon "1" *-- "0..*" Odeme
    Rezervasyon "1" *-- "0..*" RezervasyonEkHizmet
    BaseRoom <|-- StandartOda
    BaseRoom <|-- DeluxeOda
    BaseRoom <|-- SuitOda

    class OdaFactory {
        +odaOlustur(OdaTipi, String, int, BigDecimal, String, int) BaseRoom
    }
    OdaFactory ..> BaseRoom : uretir

    class OtelKurallariYoneticisi {
        -OtelKurallariYoneticisi instance$
        -String otelAdi
        -BigDecimal kdvOrani
        -String checkInSaati
        -String checkOutSaati
        -int uzunKonaklamaEsigi
        -int iptalSuresiSaat
        -OtelKurallariYoneticisi()
        +getInstance()$ OtelKurallariYoneticisi
    }

    class FiyatlandirmaStratejisi {
        <<interface>>
        +getTip() FiyatStratejiTipi
        +getAciklama() String
        +hesapla(BaseRoom, LocalDate, LocalDate) BigDecimal
    }
    FiyatlandirmaStratejisi <|.. StandartFiyatStratejisi
    FiyatlandirmaStratejisi <|.. HaftaSonuFiyatStratejisi
    FiyatlandirmaStratejisi <|.. UzunKonaklamaIndirimStratejisi

    class OdaHizmetBileseni {
        <<interface>>
        +getToplamFiyat() BigDecimal
        +getAciklama() String
        +getEkHizmetler() List~RezervasyonEkHizmet~
    }
    class OdaFiyatDecorator {
        <<abstract>>
        #OdaHizmetBileseni sarilanBilesen
        #getHizmetKodu()* String
        #getHizmetAdi()* String
        #getEkUcret()* BigDecimal
    }
    OdaHizmetBileseni <|.. TemelOdaBileseni
    OdaHizmetBileseni <|.. OdaFiyatDecorator
    OdaFiyatDecorator <|-- KahvaltiDecorator
    OdaFiyatDecorator <|-- SpaDecorator
    OdaFiyatDecorator <|-- GecCikisDecorator

    class RezervasyonBuilder {
        +musteri(Musteri) RezervasyonBuilder
        +oda(BaseRoom) RezervasyonBuilder
        +tarihler(LocalDate, LocalDate) RezervasyonBuilder
        +fiyatStratejisi(FiyatlandirmaStratejisi) RezervasyonBuilder
        +ekHizmetKodlari(List~String~) RezervasyonBuilder
        +build() Rezervasyon
    }
    RezervasyonBuilder --> FiyatlandirmaStratejisi
    RezervasyonBuilder --> OdaHizmetBileseni
    RezervasyonBuilder ..> Rezervasyon : insa eder

    class RezervasyonState {
        <<interface>>
        +onayla(Rezervasyon)
        +iptalEt(Rezervasyon, IptalPolitikasi)
        +checkInYap(Rezervasyon)
        +checkOutYap(Rezervasyon)
    }
    RezervasyonState <|.. BeklemedeState
    RezervasyonState <|.. OnaylandiState
    RezervasyonState <|.. KonaklamadaState
    RezervasyonState <|.. TamamlandiState
    RezervasyonState <|.. IptalEdildiState
    RezervasyonStateBaglami o-- RezervasyonState
    RezervasyonState ..> IptalPolitikasi : kullanir

    class OdaState {
        <<interface>>
        +getDurum() OdaDurum
        +izinVerilenHedefDurumlar() Set~OdaDurum~
        +durumaGec(BaseRoom, OdaDurum)
    }
    class AbstractOdaState {
        <<abstract>>
        +durumaGec(BaseRoom, OdaDurum)
    }
    OdaState <|.. AbstractOdaState
    AbstractOdaState <|-- MusaitOdaState
    AbstractOdaState <|-- RezerveOdaState
    AbstractOdaState <|-- DoluOdaState
    AbstractOdaState <|-- TemizlikteOdaState
    AbstractOdaState <|-- BakimdaOdaState
    OdaStateBaglami o-- OdaState

    class RezervasyonOlayYoneticisi {
        -List~RezervasyonObserver~ gozlemciler
        +olayYayinla(RezervasyonOlayi)
    }
    class RezervasyonObserver {
        <<interface>>
        +olayGerceklesti(RezervasyonOlayi)
    }
    RezervasyonOlayYoneticisi o-- RezervasyonObserver
    RezervasyonObserver <|.. OdaDurumObserver
    RezervasyonObserver <|.. BildirimObserver
    RezervasyonObserver <|.. IslemLogObserver

    class FiyatStratejiSecici {
        +stratejiGetir(FiyatStratejiTipi, LocalDate, LocalDate) FiyatlandirmaStratejisi
        +otomatikSec(LocalDate, LocalDate) FiyatlandirmaStratejisi
    }
    FiyatStratejiSecici o-- FiyatlandirmaStratejisi
    FiyatStratejiSecici ..> OtelKurallariYoneticisi : esik degerini okur

    class EkHizmetDecoratorFabrikasi {
        +uygula(OdaHizmetBileseni, List~String~, long, int)$ OdaHizmetBileseni
    }
    EkHizmetDecoratorFabrikasi ..> OdaFiyatDecorator : zincir kurar

    class RezervasyonStateBaglami {
        +onayla(Rezervasyon)
        +iptalEt(Rezervasyon, IptalPolitikasi)
        +checkInYap(Rezervasyon)
        +checkOutYap(Rezervasyon)
    }
    class OdaStateBaglami {
        +durumDegistir(BaseRoom, OdaDurum)
    }
    class IptalPolitikasi {
        <<record>>
        +musteri(LocalTime, int)$ IptalPolitikasi
        +personel()$ IptalPolitikasi
    }
    IptalPolitikasi ..> OtelKurallariYoneticisi : iptal suresi

    class Bildirim {
        -Long id
        -String baslik
        -String mesaj
        -boolean okundu
    }
    class IslemLog {
        -Long id
        -String olayTipi
        -String rezervasyonKodu
        -String aciklama
    }
    BaseUser "1" -- "0..*" Bildirim : alir
    BildirimObserver ..> Bildirim : kaydeder
    IslemLogObserver ..> IslemLog : kaydeder
    OdaDurumObserver ..> OdaStateBaglami : oda gecisi
```

---

## 4. State Diagram (Rezervasyon Durum Geçişleri)

```mermaid
stateDiagram-v2
    [*] --> BEKLEMEDE : Rezervasyon Alindi
    BEKLEMEDE --> ONAYLANDI : onayla()
    BEKLEMEDE --> IPTAL_EDILDI : iptalEt()
    ONAYLANDI --> KONAKLAMADA : checkInYap() [bugun >= giris tarihi]
    ONAYLANDI --> IPTAL_EDILDI : iptalEt() [musteri: check-in'den en az 6 saat once, personel: sinirsiz]
    KONAKLAMADA --> TAMAMLANDI : checkOutYap()
    TAMAMLANDI --> [*]
    IPTAL_EDILDI --> [*]
```

---

## 5. Sequence Diagram (Müşteri Rezervasyon Oluşturma İş Akışı)

```mermaid
sequenceDiagram
    actor M as Musteri (Web UI)
    participant RC as RezervasyonController
    participant RS as RezervasyonService
    participant OR as OdaRepository
    participant RR as RezervasyonRepository
    participant FS as FiyatStratejiSecici
    participant RB as RezervasyonBuilder
    participant OY as RezervasyonOlayYoneticisi
    participant OD as OdaDurumObserver
    participant BO as BildirimObserver

    M->>RC: POST /api/rezervasyonlar (JWT + Istek)
    RC->>RS: musteriRezervasyonOlustur(musteriId, istek)
    RS->>OR: findByIdForUpdate(odaId) (PESSIMISTIC_WRITE kilidi)
    OR-->>RS: BaseRoom (satir kilitli)
    RS->>RS: tarihVeKapasiteDogrula (cikis > giris, gecmis tarih yok, kisi <= kapasite, oda bakimda degil)
    RS->>RR: cakisanRezervasyonVarMi(odaId, giris, cikis)
    RR-->>RS: false (cakisma yok)
    RS->>FS: otomatikSec(giris, cikis)
    FS-->>RS: FiyatlandirmaStratejisi (Singleton esik degeri ile)
    RS->>RB: build() (Strategy + Decorator dogrulamalari)
    RB-->>RS: Rezervasyon nesnesi
    RS->>RR: save(rezervasyon)
    RR-->>RS: Kaydedilen Rezervasyon
    RS->>OY: olayYayinla(OLUSTURULDU)
    OY->>OD: olayGerceklesti() -> Oda durumu REZERVE
    OY->>BO: olayGerceklesti() -> Musteriye Bildirim kaydet
    RS-->>RC: RezervasyonYaniti
    RC-->>M: 201 Created (Rezervasyon Kodu ve Tutar)
```

---

## 6. Sequence Diagram (Müşteri Kartla Ödeme — Eş Zamanlı Güvenli)

```mermaid
sequenceDiagram
    actor M as Musteri (Web UI)
    participant OC as OdemeController
    participant OS as OdemeService
    participant RS as RezervasyonService
    participant RR as RezervasyonRepository
    participant OR as OdemeRepository
    participant OY as RezervasyonOlayYoneticisi

    M->>OC: POST /api/odemeler/kart (JWT + kart bilgisi, tutar YOK)
    OC->>OC: @Valid (kart no 16 hane, AA/YY, CVV 3 hane) -> hatada 400
    OC->>OS: kartlaOde(istek, caller)
    Note over OS: @Transactional baslar
    OS->>RS: rezervasyonBulKilitli(rezervasyonId)
    RS->>RR: findByIdForUpdate(id) (PESSIMISTIC_WRITE kilidi)
    RR-->>RS: Rezervasyon (satir kilitli; es zamanli odemeler burada bekler)
    OS->>OS: Sahiplik kontrolu (baska musteri -> 403)
    OS->>OS: Son kullanma kontrolu (gecmis ay -> 400)
    OS->>OR: findByRezervasyonIdOrderByIslemTarihiDesc(id) (kilitten SONRA)
    OR-->>OS: Mevcut odemeler (iade edilenler haric toplanir)
    OS->>OS: kalan = toplamTutar - odenen (iptal -> 400, kalan <= 0 -> 400)
    OS->>OR: save(Odeme: tutar = kalan, KREDI_KARTI)
    OS->>OY: olayYayinla(ODEME_ALINDI)
    Note over OS: commit -> kilit birakilir
    OS-->>OC: OdemeYaniti
    OC-->>M: 201 Created
```

ADMIN/MUHASEBE ödeme kaydı (`POST /api/odemeler`) ve iade (`POST /api/odemeler/{id}/iade`) aynı rezervasyon kilidini
(`RezervasyonService.rezervasyonBulKilitli`) kullanır; böylece tahsilat ve iade aynı rezervasyon üzerinde sıralı işlenir.
