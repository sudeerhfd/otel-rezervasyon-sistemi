# Yönerge Uyum Raporu – PRJ-4 Otel Rezervasyon ve Müşteri Takip Sistemi

Durum: ✅ karşılandı · ⚠️ kısmen / dikkat · ❌ eksik (sizin yapmanız gerekir)

## A. PRJ-4 işlevsel gereksinimleri

| Gereksinim | Durum | Karşılandığı yer |
|---|---|---|
| Müşteri kaydı (ad, soyad, e-posta, telefon, şifre) | ✅ | `AuthController /kayit`, `KayitIstegi` |
| Kullanıcı adı / e-posta / müşteri no ile giriş | ✅ | `KullaniciDetayServisi` |
| Profil görüntüleme + iletişim güncelleme, şifre değiştirme | ✅ | `MusteriController` |
| Tarih, kişi sayısı, oda tipi ile müsait oda arama | ✅ | `GET /api/odalar/musait` |
| Sonuçta tip, özellik, fiyat, kapasite, uygunluk | ✅ | `OdaYaniti` |
| Rezervasyon oluşturma, listeleme, detay, kurallı iptal | ✅ | `RezervasyonController`, `OnaylandiState` |
| Geçmiş konaklamalar (tarih, oda, ücret) | ✅ | `/gecmis-konaklamalar` |
| Personel girişi, müşteri kaydı, listeleme/arama (ad, soyad, tel, no) | ✅ | `MusteriController`, `MusteriRepository.araMusteri` |
| Müşteri detayı: rezervasyon, geçmiş konaklama, ödeme durumu | ✅ | `MusteriDetayYaniti` |
| Oda oluştur / güncelle / listele / ara / sil | ✅ | `OdaController`, `OdaService` |
| Oda durumları (müsait, rezerve, dolu, temizlikte, bakımda) | ✅ | `OdaDurum`, `OdaState` |
| Personel müşteri adına rezervasyon | ✅ | `POST /api/rezervasyonlar/personel` |
| Rezervasyon filtreleme (tarih, müşteri, oda no, oda tipi) | ✅ | `RezervasyonRepository.filtreleRezervasyonlar` |
| Check-in / check-out | ✅ | `OnaylandiState`, `KonaklamadaState` |
| Ödeme kaydı / görüntüleme (simülasyon) | ✅ | `OdemeService` |

## B. İş kuralları

| Kural | Durum |
|---|---|
| Çıkış > giriş | ✅ `RezervasyonService.tarihVeKapasiteDogrula` |
| Çakışan tarih engeli (+ oda satır kilidi) | ✅ `cakisanRezervasyonVarMi`, `findByIdForUpdate` |
| Kişi sayısı ≤ kapasite | ✅ `BaseRoom.kapasiteUygunMu` |
| Toplam tutar = gece × fiyat (+ strateji + ek hizmet) | ✅ `RezervasyonBuilder` |
| Check-in yalnızca geçerli (ONAYLANDI) rezervasyonda | ✅ |
| Check-out sonrası oda durumu güncellenir (TEMIZLIKTE) | ✅ `OdaDurumObserver` |
| İptal oda müsaitliğini geri verir | ✅ `OdaDurumObserver`, çakışma sorgusu iptalleri hariç tutar |
| Müşteri yalnızca kendi verisine erişir | ✅ `@PreAuthorize` + sahiplik kontrolü |

## C. Ortak gereksinimler (Madde 5)

| Madde | Durum | Not |
|---|---|---|
| CRUD | ✅ | Oda: tam CRUD; müşteri, rezervasyon, ödeme: C/R/U (+iptal/iade) |
| Kullanıcı arayüzü | ✅ | Vanilla JS SPA (`static/`) |
| Rol bazlı yetkilendirme | ✅ | MUSTERI / ADMIN / RESEPSIYONIST / MUHASEBE / KAT_GOREVLISI, `@PreAuthorize`, JWT |
| İlişkisel DB + kalıcılık | ✅ | MySQL, `docs/schema.sql`, `DataInitializer` yalnızca boş DB'de çalışır |
| Doğrulama / hata mesajları | ✅ | Bean Validation + `GlobalExceptionHandler` |
| Singleton | ✅ | `OtelKurallariYoneticisi` |
| Factory | ✅ | `OdaFactory` |
| Observer | ✅ | `RezervasyonOlayYoneticisi` + 3 observer |
| State | ✅ | Rezervasyon (5) ve oda (5) durumları |
| En az 2 ek desen (toplam ≥ 6) | ✅ | Strategy, Builder, Decorator (toplam 7) |
| En az 2 Abstract Class | ✅ | `BaseUser`, `BaseRoom` (+ `AbstractOdaState`, `OdaFiyatDecorator`) |
| UML: Use-Case, ER, Class, Sequence | ✅ | `docs/uml-diyagramlari.md` (bu teslimde kodla hizalandı) |
| README içeriği | ⚠️ | Ekip üyesi/GitHub bağlantısı ve depo linki sizin doldurmanız gereken alan |

## D. Teslim (Madde 8) – SİZİN yapmanız gerekenler

1. ❌ **GitHub deposu**: zip içinde `.git` klasörü yok. Depoyu oluşturup projeyi push edin; **her ekip üyesi kendi hesabıyla en az birkaç commit atmalı** (katkılar GitHub'dan izlenecek).
2. ❌ README'deki depo bağlantısını ve (varsa) diğer ekip üyelerinin GitHub profillerini ekleyin.
3. ⚠️ Sunumdan önce `mvn clean test` ve `mvn spring-boot:run` ile uygulamanın temiz MySQL'de açıldığını kendi makinenizde doğrulayın.

## E. Sunumda sorulabilecek zayıf noktalar

- **KDV**: `OtelKurallariYoneticisi` KDV oranını tutuyor ve API'den döndürüyor ama tutar hesabına uygulanmıyor. Sorulursa "fiyatlar KDV dahil kabul edilmiştir" diyebilirsiniz.
- **Strateji seçimi**: fiyatlandırma stratejisi tarih aralığına göre sunucu tarafından otomatik seçilir (`FiyatStratejiSecici.otomatikSec`); arayüzde kullanıcı yalnızca hafta sonu (+%15) ve 5+ gece (%12 indirim) kuralları hakkında bilgilendirilir.
- **Yönetici hesabı**: ayrı `ADMIN` rolü vardır; yeni rol testleri henüz çalıştırılmamıştır.
- **Çift rezervasyon koruması** uygulama katmanındaki satır kilidine dayanır, DB düzeyinde ayrıca kısıt yoktur (README'de belirtilmiş).
- Singleton, State, Observer, Factory için "bu desen olmasaydı ne olurdu?" sorusuna hazırlıklı olun (Madde 5.5).
