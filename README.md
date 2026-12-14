# Otel Rezervasyon ve Müşteri Takip Sistemi

**Kırklareli Üniversitesi — Mühendislik Fakültesi — Yazılım Mühendisliği Bölümü**  
*Yazılım Mimarisi ve Tasarımı Dönem Projesi*

---

## 1. Projenin Amacı ve Kapsamı

Bu uygulama, müşterilerin tarih aralığı, kişi sayısı ve oda tipi kriterleriyle müsait otel odalarını sorgulayabildiği, ek hizmetler seçerek rezervasyon oluşturup takip edebildiği; ADMIN, resepsiyonist, muhasebe ve kat görevlisi rollerindeki personelin ise kendi yetkisine göre müşteri, oda envanteri, oda durumları, rezervasyon, check-in/check-out ve ödeme süreçlerini yönetebildiği rol tabanlı bir web uygulamasıdır.

---

## 2. Kullanıcı Rolleri ve Rol Tabanlı Yetkiler

| Rol | Açıklama | Temel Yetkiler |
| :--- | :--- | :--- |
| **`MUSTERI`** | Otel müşterisi | Sisteme kayıt, kullanıcı adı / e-posta / müşteri numarası ile giriş, kendi profilini ve şifresini güncelleme, müsait oda arama, ek hizmet seçerek rezervasyon oluşturma, yalnızca kendi rezervasyonlarını ve geçmiş konaklamalarını görüntüleme, kurallara uygun iptal, bildirim takibi. |
| **`ADMIN`** | Yönetici | Personel yönetimi (`/api/personeller`, silme = pasifleştirme), oda ekleme/güncelleme/silme ve durum yönetimi, müşteri, rezervasyon, check-in/out, ödeme/iade, işlem logları. |
| **`RESEPSIYONIST`** | Resepsiyon görevlisi | Müşteri işlemleri, oda listesi, rezervasyon oluşturma/onaylama/iptal, check-in/out, rezervasyonun ödeme durumunu görüntüleme. |
| **`MUHASEBE`** | Muhasebe personeli | Ödeme kayıtları, tahsilat ve iade, rezervasyonları görüntüleme. |
| **`KAT_GOREVLISI`** | Kat hizmetleri | Oda listesi; yalnızca `MUSAIT` (temiz), `TEMIZLIKTE` (kirli) ve `BAKIMDA` durumları arasında geçiş. |

Personel rolleri tek `Personel` sınıfında `rol` alanıyla ayrılır. Eski `PERSONEL` kayıtları açılışta `RESEPSIYONIST` yapılır.

---

## 3. Uygulama Mimarisi ve Kullanılan Teknolojiler

- **Programlama Dili:** Java 21 (JDK 25 üzerinde `--release 21` uyumlu derleme)
- **Backend Framework:** Spring Boot 3.5.7 (Spring Web, Spring Data JPA, Spring Security, Bean Validation)
- **Güvenlik:** JWT (JSON Web Token — `jjwt 0.12.6`) + BCrypt şifre hashleme + `@PreAuthorize` metod bazlı yetkilendirme
- **Veritabanı:** MySQL 8+ (ilişkisel veritabanı, `docs/schema.sql`)
- **Frontend:** Responsive HTML5, CSS3, Vanilla JS SPA (`src/main/resources/static/`)
- **Test Altyapısı:** JUnit 5, Mockito, Spring Boot Test, MockMvc, H2 bellek-içi test profili (`test` profili)

### Katmanlı Mimari
- `model/`: Abstract sınıflar (`BaseUser`, `BaseRoom`) ve JPA varlıkları
- `pattern/`: 7 Tasarım Deseni paketleri (`singleton`, `factory`, `observer`, `state`, `strategy`, `builder`, `decorator`)
- `repository/`: Spring Data JPA veri erişim arayüzleri
- `service/`: İş kuralları, çakışma/kapasite kontrolleri ve desen orkestrasyonu
- `controller/`: REST API uç noktaları ve rol yetkilendirmeleri
- `security/` & `config/`: JWT filtreleri, şifreleme, başlangıç veri yükleyicisi (`DataInitializer`)

---

## 4. Abstract Class Kullanımı (Yönerge Madde 5.3)

1. **`BaseUser` (`src/main/java/com/klu/otel/model/BaseUser.java`)**
   - Müşteri ve personel rollerinin ortak kimlik, iletişim ve doğrulama davranışlarını (`tamAdGetir()`, `iletisimBilgisiGuncelle()`, `sifreGuncelle()`) ve soyut metotlarını (`getYetkiler()`, `getKullaniciKodu()`) tanımlar.
   - Somut alt sınıflar: `Musteri`, `Personel` (`InheritanceType.JOINED`).
2. **`BaseRoom` (`src/main/java/com/klu/otel/model/BaseRoom.java`)**
   - Tüm oda tipleri için ortak oda numarası, kapasite, gecelik fiyat, durum ve kapasite/tutar hesaplama davranışlarını (`kapasiteUygunMu()`, `hesaplaTemelTutar()`) ve soyut metotları (`getSinifOdaTipi()`, `getTipKonforCarpani()`, `getVarsayilanDonanimlar()`) tanımlar.
   - Somut alt sınıflar: `StandartOda`, `DeluxeOda`, `SuitOda` (`InheritanceType.SINGLE_TABLE`).

---

## 5. Tasarım Desenleri (4 Zorunlu + 3 Ek = 7 Desen)

| Desen | Paket & Sınıflar | Amaç ve Çözdüğü Tasarım Problemi |
| :--- | :--- | :--- |
| **Singleton** *(Zorunlu)* | `pattern.singleton.OtelKurallariYoneticisi` | Check-in/check-out saatleri, KDV oranı, para birimi ve uzun konaklama eşiği gibi merkezi otel politikalarının double-checked locking ile tek örnekten tutarlı yönetilmesi. |
| **Factory** *(Zorunlu)* | `pattern.factory.OdaFactory` | Oda tipine göre doğru `BaseRoom` alt sınıfının (`StandartOda`, `DeluxeOda`, `SuitOda`) varsayılan donanımlarıyla üretilmesini `EnumMap` tabanlı fabrika üzerinden kapsüller. |
| **Observer** *(Zorunlu)* | `pattern.observer.RezervasyonOlayYoneticisi`, `OdaDurumObserver`, `BildirimObserver`, `IslemLogObserver` | Rezervasyon oluşturma, onay, iptal, check-in, check-out ve ödeme olaylarında oda durumu güncellemesi, müşteri bildirimi ve denetim loglamasını servis katmanını şişirmeden otomatik tetikler. |
| **State** *(Zorunlu)* | `pattern.state.RezervasyonState` (+5 durum) ve `pattern.state.OdaState` (+5 durum) | Rezervasyon (`BEKLEMEDE`, `ONAYLANDI`, `KONAKLAMADA`, `TAMAMLANDI`, `IPTAL_EDILDI`) ve oda (`MUSAIT`, `REZERVE`, `DOLU`, `TEMIZLIKTE`, `BAKIMDA`) yaşam döngülerini `if-else` yığını olmadan durum nesnelerine devreder; geçersiz geçişleri engeller. |
| **Strategy** *(Ek 1)* | `pattern.strategy.FiyatlandirmaStratejisi`, `StandartFiyatStratejisi`, `HaftaSonuFiyatStratejisi`, `UzunKonaklamaIndirimStratejisi` | Konaklama tutarını tarife tipine (standart, hafta sonu +%15, 5+ gece %12 indirim) göre çalışma zamanında değiştirilebilir algoritmalarla hesaplar. |
| **Builder** *(Ek 2)* | `pattern.builder.RezervasyonBuilder` | Müşteri, oda, tarih aralığı, kişi sayısı, strateji ve ek hizmetlerden oluşan `Rezervasyon` nesnesini doğrulama kurallarıyla adım adım inşa eder. |
| **Decorator** *(Ek 3)* | `pattern.decorator.OdaHizmetBileseni`, `TemelOdaBileseni`, `KahvaltiDecorator`, `SpaDecorator`, `GecCikisDecorator` | Temel konaklama fiyatına kahvaltı, SPA veya geç çıkış gibi ek hizmetleri alt sınıf patlaması olmadan dinamik olarak ekler. |

### Tasarım Desenleri Arasındaki İlişkiler
- **Singleton -> Strategy & State:** `OtelKurallariYoneticisi`, uzun konaklama eşiği (`FiyatStratejiSecici`, `UzunKonaklamaIndirimStratejisi`) ve iptal süresi kuralını (`RezervasyonService` -> `IptalPolitikasi` -> `OnaylandiState`) merkezi olarak besler.
- **Factory -> Abstract Class (`BaseRoom`):** `OdaFactory`, oda tipine göre `StandartOda`, `DeluxeOda` veya `SuitOda` nesnelerini üretir; bu nesneler `Builder` ve `Strategy` tarafından ortak `BaseRoom` arayüzüyle kullanılır.
- **Builder -> Strategy + Decorator:** `RezervasyonBuilder`, seçilen `FiyatlandirmaStratejisi` ile temel oda tutarını hesaplar, ardından `EkHizmetDecoratorFabrikasi` üzerinden `OdaFiyatDecorator` zincirini uygulayarak `Rezervasyon` nesnesini inşa eder.
- **State <-> Observer:** `RezervasyonStateBaglami` rezervasyon yaşam döngüsü geçişlerini doğrular; ardından `RezervasyonOlayYoneticisi` olayı yayınlar ve `OdaDurumObserver` ilgili oda geçişini `OdaStateBaglami` üzerinden gerçekleştirirken `BildirimObserver` ve `IslemLogObserver` kayıt oluşturur.

---

## 5.1 İş Kuralları ve Veri Tutarlılığı

| Kural | Uygulandığı yer |
| :--- | :--- |
| Çıkış tarihi giriş tarihinden sonra olmalı; geçmiş tarihe rezervasyon yapılamaz | `RezervasyonService.tarihVeKapasiteDogrula` |
| Kişi sayısı oda kapasitesini aşamaz; bakımdaki odaya rezervasyon yapılamaz | `RezervasyonService.tarihVeKapasiteDogrula`, `BaseRoom` |
| Aynı oda için çakışan tarih aralıkları engellenir (`yeni_giris < mevcut_cikis` ve `yeni_cikis > mevcut_giris`; çıkış günü yeni giriş yapılabilir) | `RezervasyonRepository.cakisanRezervasyonVarMi` |
| **Eş zamanlı rezervasyon koruması:** oda satırı `PESSIMISTIC_WRITE` ile kilitlenir, çakışma kontrolü kilit altında yapılır | `OdaRepository.findByIdForUpdate`, `OdaService.odaBulKilitli` |
| **Check-in:** yalnızca ONAYLANDI durumundaki rezervasyonda ve giriş gününden itibaren (çıkış gününden önce) yapılabilir; oda bakımda/temizlikte/dolu ise yapılamaz | `OnaylandiState.checkInYap` |
| **İptal süresi ve otomatik iade:** onaylı rezervasyonu müşteri check-in saatinden (`14:00`) en az `app.otel.iptal-suresi-saat` (varsayılan 6) saat önce iptal edebilir; daha az süre kalmışsa iptal edilemez. İptal edilen rezervasyona ait ödeme varsa otomatik iade edilir; ADMIN ve RESEPSIYONIST süre kuralına takılmaz; konaklamadaki ve tamamlanmış rezervasyon iptal edilemez | `OnaylandiState.iptalEt`, `RezervasyonService.iptalEt`, `IptalPolitikasi`, `OtelKurallariYoneticisi` |
| Müşteri yalnızca kendi rezervasyonunun kalan tutarını kartla ödeyebilir (simülasyon; kart numarası ve CVV saklanmaz). Tutar istemciden alınmaz; geçmiş son kullanma tarihi, geçersiz kart/CVV, iptal edilmiş rezervasyon ve borcu kapanmış rezervasyon reddedilir | `OdemeService.kartlaOde`, `KartOdemeIstegi`, `POST /api/odemeler/kart` |
| **Eş zamanlı ödeme güvenliği:** ödeme (kartlı ve elle kayıt) ile iade sırasında rezervasyon satırı `PESSIMISTIC_WRITE` ile kilitlenir; kalan borç kilit alındıktan sonra hesaplanır, böylece aynı anda gelen isteklerle fazla tahsilat yapılamaz | `RezervasyonRepository.findByIdForUpdate`, `RezervasyonService.rezervasyonBulKilitli`, `OdemeService.odemeKaydet/kartlaOde/odemeIadeEt` |
| İptal edilen rezervasyon oda müsaitliğini geri verir | `OdaDurumObserver`, çakışma sorgusu iptalleri hariç tutar |
| **Oda silme (CRUD - Delete):** yalnızca ADMIN; rezervasyon kaydı olan veya dolu oda silinemez (oda bunun yerine `BAKIMDA` yapılabilir) | `OdaService.odaSil`, `DELETE /api/odalar/{id}` |
| Müşteri yalnızca kendi profil ve rezervasyonlarına erişir | `RezervasyonService.detayGetir/iptalEt`, `@PreAuthorize` |

> **Arayüz güvenliği (XSS):** `static/js/app.js` içinde dinamik HTML'e basılan tüm değerler `esc()` ile kaçırılır. `esc()` yalnızca HTML metin ve tırnaklı öznitelik bağlamları içindir; kullanıcı girdisi hiçbir zaman `onclick="..."` gibi JavaScript bağlamına yazılmaz. Oda numarası, rezervasyon kodu, ID gibi değerler `data-*` özniteliklerinde taşınır ve tek bir delegasyonlu `click`/`change` dinleyicisi (`tiklamaEylemleri`) üzerinden `dataset` ile okunur.

> Bilinen sınır: çift rezervasyon koruması uygulama katmanındaki satır kilidine dayanır; veritabanında ayrıca tarih aralığı için benzersizlik kısıtı (gece bazlı tablo) bulunmaz.

---

## 6. UML Diyagramları ve SQL Dosyaları

- UML Diyagramları (Use-Case, ER, Class, State, Sequence): [docs/uml-diyagramlari.md](docs/uml-diyagramlari.md)
- MySQL Kurulum Şeması: [docs/schema.sql](docs/schema.sql)

---

## 7. Kurulum, Yapılandırma ve Çalıştırma

### Ön Gereksinimler
- Java 21+ (veya Java 25)
- Apache Maven 3.9+
- MySQL 8.0+ (varsayılan `localhost:3306`)

### 1) Veritabanı Hazırlığı
Uygulama `createDatabaseIfNotExist=true` ile `otel_rezervasyon_db` veritabanını otomatik oluşturur; manuel kurulum için:
```sql
SOURCE docs/schema.sql;
```
Bağlantı ayarları `src/main/resources/application.properties` içindedir. MySQL şifreniz boş değilse `DB_PASSWORD` ortam değişkenini tanımlayın (örn. `DB_PASSWORD=sifreniz mvn spring-boot:run`). Üretim benzeri kullanımda `JWT_SECRET` ortam değişkeniyle varsayılan JWT anahtarını değiştirin (`DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD` ortam değişkenleriyle özelleştirilebilir).

### 2) Testlerin Çalıştırılması ve Paketleme
```bash
mvn clean test
mvn package
```
Testler H2 bellek-içi veritabanında (`test` profili) çalışır; MySQL gerekmez. `OtelApiEntegrasyonTest` kartla ödeme için başarılı ödeme, geçersiz kart, süresi geçmiş kart, geçersiz CVV, başka müşterinin rezervasyonu, iptal edilmiş rezervasyon, tekrar ödeme ve iki eş zamanlı ödeme senaryosunu (yalnızca bir tahsilat; fazla tahsilat yok) kapsar.

### 3) Uygulamanın Çalıştırılması
```bash
mvn spring-boot:run
```
veya paketlenen JAR ile:
```bash
java -jar target/otel-rezervasyon-sistemi-1.0.0.jar
```
Tarayıcıdan `http://localhost:8080` adresine gidin.

### Demo Hesaplar (İlk Çalıştırmada Otomatik Oluşturulur)
| Rol | Kullanıcı Adı | Kod | Şifre |
| :--- | :--- | :--- | :--- |
| **ADMIN** | `admin` | `DEMO-1` | `Demo#admin2026` |
| **RESEPSIYONIST** | `resepsiyon` | `DEMO-2` | `Demo#resepsiyon2026` |
| **MUHASEBE** | `muhasebe` | `DEMO-3` | `Demo#muhasebe2026` |
| **KAT_GOREVLISI** | `katgorevlisi` | `DEMO-4` | `Demo#katgorevlisi2026` |
| **RESEPSIYONIST** | `personel1` | `PRS-101` | `Klu#Resepsiyon2026!` |
| **ADMIN** (eski veritabanında RESEPSIYONIST) | `yonetici` | `PRS-102` | `Klu#Mudur2026!` |
| **Müşteri 1** | `ahmet` | `MUS-1001` | `123456` |
| **Müşteri 2** | `zeynep` | `MUS-1002` | `123456` |

> Demo şifreleri yalnızca sunum içindir; gerçek kullanımda değiştirilebilir.

---

## 8. Ekip Üyeleri

**GitHub Deposu:** `https://github.com/<kullanici-adi>/otel-rezervasyon-sistemi` *(depo bağlantınızı buraya yazın)*


| Ad Soyad | GitHub Profili |
| :--- | :--- |
| Sude Naz Çolak | https://github.com/sudeerhfd |
| Feyza Nur Erbaş | https://github.com/Feyza-swe |
| Dilan Çelik | https://github.com/Dilan-celik |

```bash
