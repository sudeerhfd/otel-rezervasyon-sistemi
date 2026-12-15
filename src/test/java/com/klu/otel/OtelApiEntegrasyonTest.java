package com.klu.otel;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.klu.otel.model.BaseRoom;
import com.klu.otel.model.Musteri;
import com.klu.otel.model.Odeme;
import com.klu.otel.model.Personel;
import com.klu.otel.model.Rezervasyon;
import com.klu.otel.model.enums.OdemeDurum;
import com.klu.otel.model.enums.OdemeYontemi;
import com.klu.otel.model.enums.RezervasyonDurum;
import com.klu.otel.pattern.builder.RezervasyonBuilder;
import com.klu.otel.pattern.singleton.OtelKurallariYoneticisi;
import com.klu.otel.repository.MusteriRepository;
import com.klu.otel.repository.OdaRepository;
import com.klu.otel.repository.OdemeRepository;
import com.klu.otel.repository.PersonelRepository;
import com.klu.otel.repository.RezervasyonRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OtelApiEntegrasyonTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PersonelRepository personelRepository;

    @Autowired
    private OdaRepository odaRepository;

    @Autowired
    private MusteriRepository musteriRepository;

    @Autowired
    private RezervasyonRepository rezervasyonRepository;

    @Autowired
    private OdemeRepository odemeRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String personelToken;

    @BeforeEach
    void hazirla() throws Exception {
        if (personelRepository.findByPersonelNoIgnoreCase("PRS-TEST1").isEmpty()) {
            Personel yonetici = new Personel(
                    "Test", "Personel", "personel@test.com", "05001112233",
                    "testpersonel", passwordEncoder.encode("123456"),
                    "PRS-TEST1", "Resepsiyon", "Uzman"
            );
            yonetici.setRol(com.klu.otel.model.enums.KullaniciRol.ADMIN);
            personelRepository.save(yonetici);
        }

        MvcResult loginRes = mockMvc.perform(post("/api/auth/giris")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"kimlik":"PRS-TEST1","sifre":"123456"}
                                """))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(loginRes.getResponse().getContentAsString());
        personelToken = json.get("token").asText();
    }

    @Test
    void tamRezervasyonCheckInCheckOutVeGuvenlikSenaryosu() throws Exception {
        // 1. Personel yeni bir Suit oda olusturur (Factory)
        MvcResult odaRes = mockMvc.perform(post("/api/odalar")
                        .header("Authorization", "Bearer " + personelToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "odaNumarasi":"901",
                                  "odaTipi":"SUIT",
                                  "kapasite":4,
                                  "gecelikFiyat":3000.00,
                                  "ozellikler":"Jakuzi, Panoramik",
                                  "kat":4
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.odaNumarasi").value("901"))
                .andReturn();
        long odaId = objectMapper.readTree(odaRes.getResponse().getContentAsString()).get("id").asLong();

        // 2. Musteri kayit olur
        String uniq = String.valueOf(System.nanoTime()).substring(0, 6);
        MvcResult kayitRes = mockMvc.perform(post("/api/auth/kayit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                  "ad":"Deniz",
                                  "soyad":"Aydin",
                                  "eposta":"deniz%s@test.com",
                                  "telefon":"05551234567",
                                  "kullaniciAdi":"deniz%s",
                                  "sifre":"123456",
                                  "adres":"Kirklareli"
                                }
                                """, uniq, uniq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.kullaniciKodu").isNotEmpty())
                .andReturn();
        JsonNode musteriJson = objectMapper.readTree(kayitRes.getResponse().getContentAsString());
        String musteriToken = musteriJson.get("token").asText();
        String musteriNo = musteriJson.get("kullaniciKodu").asText();

        // 3. Musteri no ile tekrar giris yapabilmeli
        mockMvc.perform(post("/api/auth/giris")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"kimlik":"%s","sifre":"123456"}
                                """, musteriNo)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("MUSTERI"));

        // 4. Rol kontrolu: Musteri yeni oda olusturamaz (403)
        mockMvc.perform(post("/api/odalar")
                        .header("Authorization", "Bearer " + musteriToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"odaNumarasi":"902","odaTipi":"STANDART","kapasite":2,"gecelikFiyat":1000,"kat":1}
                                """))
                .andExpect(status().isForbidden());

        // 5. Musait oda arama ve rezervasyon olusturma
        // Check-in yalnizca giris gununden itibaren yapilabildigi icin rezervasyon bugun baslar
        LocalDate giris = LocalDate.now();
        LocalDate cikis = LocalDate.now().plusDays(2);

        double beklenenOdaTutari = 0.0;
        for (LocalDate g = giris; g.isBefore(cikis); g = g.plusDays(1)) {
            boolean haftaSonu = g.getDayOfWeek() == DayOfWeek.FRIDAY || g.getDayOfWeek() == DayOfWeek.SATURDAY;
            beklenenOdaTutari += haftaSonu ? 3450.0 : 3000.0;
        }
        double beklenenToplam = beklenenOdaTutari + 1000.0 + 500.0; // + (250*2*2) kahvalti + 500 gec cikis

        mockMvc.perform(get("/api/odalar/musait")
                        .param("girisTarihi", giris.toString())
                        .param("cikisTarihi", cikis.toString())
                        .param("kisiSayisi", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].odaNumarasi", hasItem("901")));

        MvcResult rezRes = mockMvc.perform(post("/api/rezervasyonlar")
                        .header("Authorization", "Bearer " + musteriToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                  "odaId":%d,
                                  "girisTarihi":"%s",
                                  "cikisTarihi":"%s",
                                  "kisiSayisi":2,
                                  "ekHizmetler":["KAHVALTI","GEC_CIKIS"]
                                }
                                """, odaId, giris, cikis)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.durum").value("ONAYLANDI"))
                .andExpect(jsonPath("$.toplamTutar").value(beklenenToplam))
                .andReturn();
        long rezId = objectMapper.readTree(rezRes.getResponse().getContentAsString()).get("id").asLong();

        // 6. Cakisan rezervasyon engellenmeli
        mockMvc.perform(post("/api/rezervasyonlar")
                        .header("Authorization", "Bearer " + musteriToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                  "odaId":%d,
                                  "girisTarihi":"%s",
                                  "cikisTarihi":"%s",
                                  "kisiSayisi":2
                                }
                                """, odaId, giris.plusDays(1), cikis.plusDays(1))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.hata", containsString("cakisan")));

        // 7. Personel Check-In -> Odeme Kaydi -> Check-Out
        mockMvc.perform(post("/api/rezervasyonlar/" + rezId + "/check-in")
                        .header("Authorization", "Bearer " + personelToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durum").value("KONAKLAMADA"));

        mockMvc.perform(post("/api/odemeler")
                        .header("Authorization", "Bearer " + personelToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(java.util.Locale.US, """
                                {"rezervasyonId":%d,"tutar":%.2f,"odemeYontemi":"KREDI_KARTI","aciklama":"Tam odeme"}
                                """, rezId, beklenenToplam)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.odemeDurumu").value("ODENDI"));

        mockMvc.perform(post("/api/rezervasyonlar/" + rezId + "/check-out")
                        .header("Authorization", "Bearer " + personelToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durum").value("TAMAMLANDI"));

        // 8. Musterinin gecmis konaklamalarinda ve bildirimlerinde gorunmeli
        mockMvc.perform(get("/api/rezervasyonlar/gecmis-konaklamalar")
                        .header("Authorization", "Bearer " + musteriToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/sistem/bildirimler")
                        .header("Authorization", "Bearer " + musteriToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(3))));
    }

    @Test
    void musteriIptalVeCaprazErisimEngeliTesti() throws Exception {
        MvcResult odaRes = mockMvc.perform(post("/api/odalar")
                        .header("Authorization", "Bearer " + personelToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"odaNumarasi":"905","odaTipi":"DELUXE","kapasite":3,"gecelikFiyat":2200,"kat":2}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long odaId = objectMapper.readTree(odaRes.getResponse().getContentAsString()).get("id").asLong();

        String u1 = "u1" + System.nanoTime();
        String u2 = "u2" + System.nanoTime();

        MvcResult m1Res = mockMvc.perform(post("/api/auth/kayit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"ad":"M1","soyad":"Bir","eposta":"%s@t.com","telefon":"0501","kullaniciAdi":"%s","sifre":"123456"}
                                """, u1, u1)))
                .andExpect(status().isCreated())
                .andReturn();
        String token1 = objectMapper.readTree(m1Res.getResponse().getContentAsString()).get("token").asText();

        MvcResult m2Res = mockMvc.perform(post("/api/auth/kayit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"ad":"M2","soyad":"Iki","eposta":"%s@t.com","telefon":"0502","kullaniciAdi":"%s","sifre":"123456"}
                                """, u2, u2)))
                .andExpect(status().isCreated())
                .andReturn();
        String token2 = objectMapper.readTree(m2Res.getResponse().getContentAsString()).get("token").asText();

        LocalDate giris = LocalDate.now().plusDays(5);
        LocalDate cikis = LocalDate.now().plusDays(7);
        MvcResult rezRes = mockMvc.perform(post("/api/rezervasyonlar")
                        .header("Authorization", "Bearer " + token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"odaId":%d,"girisTarihi":"%s","cikisTarihi":"%s","kisiSayisi":2}
                                """, odaId, giris, cikis)))
                .andExpect(status().isCreated())
                .andReturn();
        long rezId = objectMapper.readTree(rezRes.getResponse().getContentAsString()).get("id").asLong();

        // Baskasinin rezervasyonuna erisim veya iptal 403 donmeli
        mockMvc.perform(get("/api/rezervasyonlar/" + rezId)
                        .header("Authorization", "Bearer " + token2))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/rezervasyonlar/" + rezId + "/iptal")
                        .header("Authorization", "Bearer " + token2))
                .andExpect(status().isForbidden());

        // Sahibi iptal edince oda tekrar MUSAIT olur
        mockMvc.perform(post("/api/rezervasyonlar/" + rezId + "/iptal")
                        .header("Authorization", "Bearer " + token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durum").value("IPTAL_EDILDI"));

        mockMvc.perform(get("/api/odalar")
                        .header("Authorization", "Bearer " + personelToken)
                        .param("odaNumarasi", "905"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].durum").value("MUSAIT"));
    }

    @Test
    void rezervasyonDogrudanOnayliOlusurVeOdemeIadeTesti() throws Exception {
        MvcResult odaRes = mockMvc.perform(post("/api/odalar")
                        .header("Authorization", "Bearer " + personelToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"odaNumarasi":"909","odaTipi":"STANDART","kapasite":2,"gecelikFiyat":1500,"kat":1}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long odaId = objectMapper.readTree(odaRes.getResponse().getContentAsString()).get("id").asLong();

        String uniq = "u" + System.nanoTime();
        MvcResult musteriRes = mockMvc.perform(post("/api/auth/kayit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"ad":"Ece","soyad":"Yildiz","eposta":"%s@t.com","telefon":"0533","kullaniciAdi":"%s","sifre":"123456"}
                                """, uniq, uniq)))
                .andExpect(status().isCreated())
                .andReturn();
        String mToken = objectMapper.readTree(musteriRes.getResponse().getContentAsString()).get("token").asText();

        LocalDate giris = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        LocalDate cikis = giris.plusDays(2);
        // Istemci otomatikOnayla:false veya fiyatStratejisi gonderse bile sunucu dogrudan ONAYLANDI ve otomatik tarife uygular
        MvcResult rezRes = mockMvc.perform(post("/api/rezervasyonlar")
                        .header("Authorization", "Bearer " + mToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"odaId":%d,"girisTarihi":"%s","cikisTarihi":"%s","kisiSayisi":1,"otomatikOnayla":false,"fiyatStratejisi":"UZUN_KONAKLAMA"}
                                """, odaId, giris, cikis)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.durum").value("ONAYLANDI"))
                .andExpect(jsonPath("$.fiyatStratejisi").value("STANDART"))
                .andExpect(jsonPath("$.toplamTutar").value(3000.0))
                .andReturn();
        long rezId = objectMapper.readTree(rezRes.getResponse().getContentAsString()).get("id").asLong();

        // Odeme kaydet + iade et
        MvcResult payRes = mockMvc.perform(post("/api/odemeler")
                        .header("Authorization", "Bearer " + personelToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"rezervasyonId":%d,"tutar":3000.00,"odemeYontemi":"KREDI_KARTI","aciklama":"Tam odeme"}
                                """, rezId)))
                .andExpect(status().isCreated())
                .andReturn();
        long odemeId = objectMapper.readTree(payRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/odemeler/" + odemeId + "/iade")
                        .header("Authorization", "Bearer " + mToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/odemeler/" + odemeId + "/iade")
                        .header("Authorization", "Bearer " + personelToken)
                        .param("aciklama", "Musteri talebi"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.odemeDurumu").value("IADE_EDILDI"));

        mockMvc.perform(get("/api/rezervasyonlar/" + rezId)
                        .header("Authorization", "Bearer " + mToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.odenenTutar").value(0))
                .andExpect(jsonPath("$.genelOdemeDurumu").value("IADE_EDILDI"));
    }

    @Test
    void otomatikFiyatStratejisiKullaniciSeciminiYoksaymali() throws Exception {
        long odaId = odaOlustur("S" + (System.nanoTime() % 100_000_000L), 1000);
        String mToken = musteriKaydet("strat");

        LocalDate cuma = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.FRIDAY));
        LocalDate pazar = cuma.plusDays(2); // 2 hafta sonu gecesi (Cuma + Cumartesi) -> +%15 = 2300
        LocalDate pazartesi = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        LocalDate cumartesi = pazartesi.plusDays(5); // 5 gece -> %12 indirim = 4400

        // Onizlemede istemci STANDART gonderse bile hafta sonu otomatik secilmeli
        mockMvc.perform(post("/api/rezervasyonlar/onizleme")
                        .header("Authorization", "Bearer " + mToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"odaId":%d,"girisTarihi":"%s","cikisTarihi":"%s","kisiSayisi":1,"fiyatStratejisi":"STANDART"}
                                """, odaId, cuma, pazar)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.uygulananStrateji").value("HAFTA_SONU"))
                .andExpect(jsonPath("$.toplamTutar").value(2300.0));

        // 5 gece ve uzeri konaklamada otomatik uzun konaklama indirimi uygulanmali
        mockMvc.perform(post("/api/rezervasyonlar/onizleme")
                        .header("Authorization", "Bearer " + mToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"odaId":%d,"girisTarihi":"%s","cikisTarihi":"%s","kisiSayisi":1,"fiyatStratejisi":"STANDART"}
                                """, odaId, pazartesi, cumartesi)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.uygulananStrateji").value("UZUN_KONAKLAMA"))
                .andExpect(jsonPath("$.toplamTutar").value(4400.0));

        // Rezervasyon olusturmada da hafta sonu otomatik uygulanmali
        mockMvc.perform(post("/api/rezervasyonlar")
                        .header("Authorization", "Bearer " + mToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"odaId":%d,"girisTarihi":"%s","cikisTarihi":"%s","kisiSayisi":1,"fiyatStratejisi":"STANDART"}
                                """, odaId, cuma, pazar)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fiyatStratejisi").value("HAFTA_SONU"))
                .andExpect(jsonPath("$.toplamTutar").value(2300.0));
    }

    @Test
    void odaSilmeVeRezervasyonluOdaKorumasiTesti() throws Exception {
        // Rezervasyonu olmayan oda silinebilir (CRUD - Delete)
        MvcResult bosOda = mockMvc.perform(post("/api/odalar")
                        .header("Authorization", "Bearer " + personelToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"odaNumarasi":"951","odaTipi":"STANDART","kapasite":2,"gecelikFiyat":1200,"kat":1}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long bosOdaId = objectMapper.readTree(bosOda.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(delete("/api/odalar/" + bosOdaId)
                        .header("Authorization", "Bearer " + personelToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/odalar")
                        .header("Authorization", "Bearer " + personelToken)
                        .param("odaNumarasi", "951"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Rezervasyon kaydi olan oda silinemez
        MvcResult doluOda = mockMvc.perform(post("/api/odalar")
                        .header("Authorization", "Bearer " + personelToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"odaNumarasi":"952","odaTipi":"STANDART","kapasite":2,"gecelikFiyat":1200,"kat":1}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long doluOdaId = objectMapper.readTree(doluOda.getResponse().getContentAsString()).get("id").asLong();

        String uniq = "sil" + System.nanoTime();
        MvcResult musteriRes = mockMvc.perform(post("/api/auth/kayit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"ad":"Sil","soyad":"Test","eposta":"%s@t.com","telefon":"0540","kullaniciAdi":"%s","sifre":"123456"}
                                """, uniq, uniq)))
                .andExpect(status().isCreated())
                .andReturn();
        String mToken = objectMapper.readTree(musteriRes.getResponse().getContentAsString()).get("token").asText();

        mockMvc.perform(post("/api/rezervasyonlar")
                        .header("Authorization", "Bearer " + mToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"odaId":%d,"girisTarihi":"%s","cikisTarihi":"%s","kisiSayisi":2}
                                """, doluOdaId, LocalDate.now().plusDays(20), LocalDate.now().plusDays(22))))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/odalar/" + doluOdaId)
                        .header("Authorization", "Bearer " + personelToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.hata", containsString("silinemez")));

        // Musteri oda silemez
        mockMvc.perform(delete("/api/odalar/" + doluOdaId)
                        .header("Authorization", "Bearer " + mToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void erkenCheckInVeIptalSuresiKurallariTesti() throws Exception {
        MvcResult odaRes = mockMvc.perform(post("/api/odalar")
                        .header("Authorization", "Bearer " + personelToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"odaNumarasi":"953","odaTipi":"STANDART","kapasite":2,"gecelikFiyat":1000,"kat":1}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long odaId = objectMapper.readTree(odaRes.getResponse().getContentAsString()).get("id").asLong();

        String uniq = "kural" + System.nanoTime();
        MvcResult musteriRes = mockMvc.perform(post("/api/auth/kayit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"ad":"Kural","soyad":"Test","eposta":"%s@t.com","telefon":"0541","kullaniciAdi":"%s","sifre":"123456"}
                                """, uniq, uniq)))
                .andExpect(status().isCreated())
                .andReturn();
        String mToken = objectMapper.readTree(musteriRes.getResponse().getContentAsString()).get("token").asText();

        // Gelecek tarihli onayli rezervasyonda check-in reddedilir
        MvcResult gelecek = mockMvc.perform(post("/api/rezervasyonlar")
                        .header("Authorization", "Bearer " + mToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"odaId":%d,"girisTarihi":"%s","cikisTarihi":"%s","kisiSayisi":2}
                                """, odaId, LocalDate.now().plusDays(10), LocalDate.now().plusDays(12))))
                .andExpect(status().isCreated())
                .andReturn();
        long gelecekId = objectMapper.readTree(gelecek.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/rezervasyonlar/" + gelecekId + "/check-in")
                        .header("Authorization", "Bearer " + personelToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.hata", containsString("check-in")));

        // Bugun baslayan onayli rezervasyonda check-in saatine 6 saatten az kalmissa musteri iptal edemez, personel edebilir
        MvcResult bugun = mockMvc.perform(post("/api/rezervasyonlar")
                        .header("Authorization", "Bearer " + mToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"odaId":%d,"girisTarihi":"%s","cikisTarihi":"%s","kisiSayisi":2}
                                """, odaId, LocalDate.now(), LocalDate.now().plusDays(1))))
                .andExpect(status().isCreated())
                .andReturn();
        long bugunId = objectMapper.readTree(bugun.getResponse().getContentAsString()).get("id").asLong();

        OtelKurallariYoneticisi kurallar = OtelKurallariYoneticisi.getInstance();
        String oncekiCheckIn = kurallar.getCheckInSaati();
        try {
            if (!LocalTime.now().isAfter(LocalTime.of(8, 0))) {
                String yakinCheckIn = LocalTime.now().plusHours(2).format(DateTimeFormatter.ofPattern("HH:mm"));
                kurallar.yapilandir(null, null, yakinCheckIn, null);
            }

            mockMvc.perform(post("/api/rezervasyonlar/" + bugunId + "/iptal")
                            .header("Authorization", "Bearer " + mToken))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.hata", containsString("6 saat")));
        } finally {
            kurallar.yapilandir(null, null, oncekiCheckIn, null);
        }

        mockMvc.perform(post("/api/rezervasyonlar/" + bugunId + "/iptal")
                        .header("Authorization", "Bearer " + personelToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durum").value("IPTAL_EDILDI"));
    }

    @Test
    void odemeYapilmisRezervasyonIptalEdilinceOtomatikIadeEdilmeli() throws Exception {
        OdemeSenaryosu s = odemeSenaryosuHazirla();

        // Musteri kartla odeme yapar
        kartOde(s.musteriToken(), s.rezervasyonId(), GECERLI_KART, gecerliSkt(), "123")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.odemeDurumu").value("ODENDI"));

        // Musteri rezervasyonu (check-in saatinden 6+ saat once) iptal edince odeme otomatik iade edilir
        mockMvc.perform(post("/api/rezervasyonlar/" + s.rezervasyonId() + "/iptal")
                        .header("Authorization", "Bearer " + s.musteriToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durum").value("IPTAL_EDILDI"))
                .andExpect(jsonPath("$.odenenTutar").value(0))
                .andExpect(jsonPath("$.genelOdemeDurumu").value("IADE_EDILDI"));

        JsonNode odemeler = odemeleriGetir(s.rezervasyonId());
        assertEquals(1, odemeler.size());
        assertEquals("IADE_EDILDI", odemeler.get(0).get("odemeDurumu").asText());
        assertTrue(odemeler.get(0).get("aciklama").asText().contains("otomatik iade"));

        mockMvc.perform(get("/api/sistem/bildirimler")
                        .header("Authorization", "Bearer " + s.musteriToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].baslik", hasItems("Rezervasyon Iptal Edildi", "Odeme Iade Edildi")))
                .andExpect(jsonPath("$[*].mesaj", hasItem(containsString("6 saat once"))));
    }

    // ------------------------------------------------------------------
    // Kartla odeme (simulasyon) testleri
    // ------------------------------------------------------------------

    private static final String GECERLI_KART = "4242424242424242";

    private record OdemeSenaryosu(String musteriToken, long rezervasyonId, BigDecimal toplam) {}

    private static String sktFormatla(YearMonth ay) {
        return ay.format(DateTimeFormatter.ofPattern("MM/yy"));
    }

    private static String gecerliSkt() {
        return sktFormatla(YearMonth.now().plusYears(2));
    }

    private long odaOlustur(String odaNo, int gecelikFiyat) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/odalar")
                        .header("Authorization", "Bearer " + personelToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"odaNumarasi":"%s","odaTipi":"STANDART","kapasite":2,"gecelikFiyat":%d,"kat":1}
                                """, odaNo, gecelikFiyat)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private String musteriKaydet(String onek) throws Exception {
        String uniq = onek + System.nanoTime();
        MvcResult res = mockMvc.perform(post("/api/auth/kayit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"ad":"Kart","soyad":"Test","eposta":"%s@t.com","telefon":"0500","kullaniciAdi":"%s","sifre":"123456"}
                                """, uniq, uniq)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }

    /** Yeni oda + yeni musteri + 2 hafta ici gecelik (STANDART tarife) onayli rezervasyon hazirlar; toplam 2000 TRY. */
    private OdemeSenaryosu odemeSenaryosuHazirla() throws Exception {
        long odaId = odaOlustur("K" + (System.nanoTime() % 100_000_000L), 1000);
        String token = musteriKaydet("odm");
        LocalDate pazartesi = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        MvcResult res = mockMvc.perform(post("/api/rezervasyonlar")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"odaId":%d,"girisTarihi":"%s","cikisTarihi":"%s","kisiSayisi":2}
                                """, odaId, pazartesi, pazartesi.plusDays(2))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.durum").value("ONAYLANDI"))
                .andReturn();
        JsonNode rez = objectMapper.readTree(res.getResponse().getContentAsString());
        BigDecimal toplam = rez.get("toplamTutar").decimalValue();
        assertEquals(0, toplam.compareTo(new BigDecimal("2000")), "Senaryo toplam tutari 2000 TRY olmali");
        return new OdemeSenaryosu(token, rez.get("id").asLong(), toplam);
    }

    private String kartIstegi(long rezId, String kartNo, String skt, String cvv) {
        return String.format("""
                {"rezervasyonId":%d,"kartSahibi":"Test Sahibi","kartNumarasi":"%s","sonKullanma":"%s","cvv":"%s"}
                """, rezId, kartNo, skt, cvv);
    }

    private ResultActions kartOde(String token, long rezId, String kartNo, String skt, String cvv) throws Exception {
        return mockMvc.perform(post("/api/odemeler/kart")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(kartIstegi(rezId, kartNo, skt, cvv)));
    }

    private ResultActions personelOdemeAl(long rezId, BigDecimal tutar) throws Exception {
        return mockMvc.perform(post("/api/odemeler")
                .header("Authorization", "Bearer " + personelToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(String.format("""
                        {"rezervasyonId":%d,"tutar":%s,"odemeYontemi":"NAKIT","aciklama":"Test tahsilat"}
                        """, rezId, tutar.toPlainString())));
    }

    private JsonNode odemeleriGetir(long rezId) throws Exception {
        MvcResult res = mockMvc.perform(get("/api/odemeler/rezervasyon/" + rezId)
                        .header("Authorization", "Bearer " + personelToken))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString());
    }

    private BigDecimal tahsilEdilenToplam(long rezId) throws Exception {
        BigDecimal toplam = BigDecimal.ZERO;
        for (JsonNode o : odemeleriGetir(rezId)) {
            if (!"IADE_EDILDI".equals(o.get("odemeDurumu").asText())) {
                toplam = toplam.add(o.get("tutar").decimalValue());
            }
        }
        return toplam;
    }

    /** Verilen islerin tamamini ayni anda baslatir (kapi acilana kadar bekletir) ve HTTP durum kodlarini dondurur. */
    private List<Integer> esZamanliCalistir(List<Callable<Integer>> isler) throws Exception {
        ExecutorService havuz = Executors.newFixedThreadPool(isler.size());
        try {
            CountDownLatch hazir = new CountDownLatch(isler.size());
            CountDownLatch baslat = new CountDownLatch(1);
            List<Future<Integer>> gelecekler = new ArrayList<>();
            for (Callable<Integer> is : isler) {
                gelecekler.add(havuz.submit(() -> {
                    hazir.countDown();
                    baslat.await();
                    return is.call();
                }));
            }
            assertTrue(hazir.await(10, TimeUnit.SECONDS), "Tum is parcaciklari hazir olmali");
            baslat.countDown();
            List<Integer> durumlar = new ArrayList<>();
            for (Future<Integer> f : gelecekler) {
                durumlar.add(f.get(30, TimeUnit.SECONDS));
            }
            return durumlar;
        } finally {
            havuz.shutdownNow();
        }
    }

    @Test
    void kartlaBasariliOdemeKalanBorcuSunucudaHesaplar() throws Exception {
        OdemeSenaryosu s = odemeSenaryosuHazirla();

        // Istemci "tutar" gondermeye calissa bile yok sayilir; tahsil edilen tutar sunucudaki kalan borctur.
        MvcResult res = mockMvc.perform(post("/api/odemeler/kart")
                        .header("Authorization", "Bearer " + s.musteriToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"rezervasyonId":%d,"kartSahibi":"Test Sahibi","kartNumarasi":"%s","sonKullanma":"%s","cvv":"123","tutar":1.00}
                                """, s.rezervasyonId(), GECERLI_KART, gecerliSkt())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.odemeDurumu").value("ODENDI"))
                .andExpect(jsonPath("$.odemeYontemi").value("KREDI_KARTI"))
                .andExpect(jsonPath("$.tutar").value(2000.0))
                .andExpect(jsonPath("$.aciklama", containsString("**** 4242")))
                .andReturn();
        assertTrue(!res.getResponse().getContentAsString().contains(GECERLI_KART),
                "Yanit tam kart numarasini icermemeli");

        mockMvc.perform(get("/api/rezervasyonlar/" + s.rezervasyonId())
                        .header("Authorization", "Bearer " + s.musteriToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.odenenTutar").value(2000.0))
                .andExpect(jsonPath("$.kalanTutar").value(0))
                .andExpect(jsonPath("$.genelOdemeDurumu").value("ODENDI"));

        JsonNode odemeler = odemeleriGetir(s.rezervasyonId());
        assertEquals(1, odemeler.size());
        assertTrue(!odemeler.toString().contains(GECERLI_KART), "Kart numarasi kaydedilmemeli");
    }

    @Test
    void gecersizKartBilgileriReddedilirVeOdemeOlusmaz() throws Exception {
        OdemeSenaryosu s = odemeSenaryosuHazirla();

        // 15 haneli kart numarasi
        kartOde(s.musteriToken(), s.rezervasyonId(), "424242424242424", gecerliSkt(), "123")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.hata", containsString("16 haneli")));
        // Rakam olmayan karakter iceren kart numarasi
        kartOde(s.musteriToken(), s.rezervasyonId(), "4242abcd42424242", gecerliSkt(), "123")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.hata", containsString("16 haneli")));
        // Gecersiz ay (13) ve yanlis bicim
        kartOde(s.musteriToken(), s.rezervasyonId(), GECERLI_KART, "13/40", "123")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.hata", containsString("AA/YY")));
        kartOde(s.musteriToken(), s.rezervasyonId(), GECERLI_KART, "1240", "123")
                .andExpect(status().isBadRequest());
        // Bos kart sahibi
        mockMvc.perform(post("/api/odemeler/kart")
                        .header("Authorization", "Bearer " + s.musteriToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"rezervasyonId":%d,"kartSahibi":"  ","kartNumarasi":"%s","sonKullanma":"%s","cvv":"123"}
                                """, s.rezervasyonId(), GECERLI_KART, gecerliSkt())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.hata", containsString("Kart sahibi")));

        assertEquals(0, odemeleriGetir(s.rezervasyonId()).size());
    }

    @Test
    void suresiGecmisKartReddedilirGecerliAyKabulEdilir() throws Exception {
        OdemeSenaryosu s = odemeSenaryosuHazirla();

        kartOde(s.musteriToken(), s.rezervasyonId(), GECERLI_KART, sktFormatla(YearMonth.now().minusMonths(1)), "123")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.hata", containsString("son kullanma")));
        assertEquals(0, odemeleriGetir(s.rezervasyonId()).size());

        // Kart, son kullanma ayinin sonuna kadar gecerlidir: icinde bulunulan ay kabul edilir.
        kartOde(s.musteriToken(), s.rezervasyonId(), GECERLI_KART, sktFormatla(YearMonth.now()), "123")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.odemeDurumu").value("ODENDI"));
        assertEquals(1, odemeleriGetir(s.rezervasyonId()).size());
    }

    @Test
    void gecersizCvvReddedilirVeOdemeOlusmaz() throws Exception {
        OdemeSenaryosu s = odemeSenaryosuHazirla();

        for (String cvv : new String[]{"12", "1234", "abc", "1 2"}) {
            kartOde(s.musteriToken(), s.rezervasyonId(), GECERLI_KART, gecerliSkt(), cvv)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.hata", containsString("CVV")));
        }
        assertEquals(0, odemeleriGetir(s.rezervasyonId()).size());
    }

    @Test
    void baskaMusterininRezervasyonuKartlaOdenemez() throws Exception {
        OdemeSenaryosu s = odemeSenaryosuHazirla();
        String digerMusteri = musteriKaydet("diger");

        kartOde(digerMusteri, s.rezervasyonId(), GECERLI_KART, gecerliSkt(), "123")
                .andExpect(status().isForbidden());
        // Kart odeme ucu yalnizca MUSTERI rolune aciktir
        kartOde(personelToken, s.rezervasyonId(), GECERLI_KART, gecerliSkt(), "123")
                .andExpect(status().isForbidden());
        // Kimlik dogrulamasi olmadan erisim reddedilir
        mockMvc.perform(post("/api/odemeler/kart")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(kartIstegi(s.rezervasyonId(), GECERLI_KART, gecerliSkt(), "123")))
                .andExpect(status().is4xxClientError());

        assertEquals(0, odemeleriGetir(s.rezervasyonId()).size());
        // Sahibi ise odeyebilir
        kartOde(s.musteriToken(), s.rezervasyonId(), GECERLI_KART, gecerliSkt(), "123")
                .andExpect(status().isCreated());
    }

    @Test
    void iptalEdilmisRezervasyonKartlaOdenemez() throws Exception {
        OdemeSenaryosu s = odemeSenaryosuHazirla();

        mockMvc.perform(post("/api/rezervasyonlar/" + s.rezervasyonId() + "/iptal")
                        .header("Authorization", "Bearer " + s.musteriToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durum").value("IPTAL_EDILDI"));

        kartOde(s.musteriToken(), s.rezervasyonId(), GECERLI_KART, gecerliSkt(), "123")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.hata", containsString("Iptal edilmis")));
        assertEquals(0, odemeleriGetir(s.rezervasyonId()).size());
    }

    @Test
    void tekrarOdemeVeFazlaTahsilatEngellenir() throws Exception {
        OdemeSenaryosu s = odemeSenaryosuHazirla();

        // Personel 750 TRY alir; kart odemesi yalnizca kalan 1250 TRY'yi tahsil eder.
        personelOdemeAl(s.rezervasyonId(), new BigDecimal("750.00"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.odemeDurumu").value("KISMI"));
        kartOde(s.musteriToken(), s.rezervasyonId(), GECERLI_KART, gecerliSkt(), "123")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tutar").value(1250.0))
                .andExpect(jsonPath("$.odemeDurumu").value("ODENDI"));

        // Borc kapandi: ikinci kart odemesi ve personel odemesi reddedilir
        kartOde(s.musteriToken(), s.rezervasyonId(), GECERLI_KART, gecerliSkt(), "123")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.hata", containsString("tamamen")));
        personelOdemeAl(s.rezervasyonId(), new BigDecimal("1.00"))
                .andExpect(status().isBadRequest());

        assertEquals(2, odemeleriGetir(s.rezervasyonId()).size());
        assertEquals(0, tahsilEdilenToplam(s.rezervasyonId()).compareTo(s.toplam()));
    }

    @Test
    void esZamanliKartOdemeleriYalnizcaBirKezTahsilEder() throws Exception {
        OdemeSenaryosu s = odemeSenaryosuHazirla();

        List<Callable<Integer>> isler = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            isler.add(() -> kartOde(s.musteriToken(), s.rezervasyonId(), GECERLI_KART, gecerliSkt(), "123")
                    .andReturn().getResponse().getStatus());
        }
        List<Integer> durumlar = esZamanliCalistir(isler);

        assertEquals(1, durumlar.stream().filter(d -> d == 201).count(), "Tam olarak bir odeme basarili olmali: " + durumlar);
        assertEquals(7, durumlar.stream().filter(d -> d == 400).count(), "Digerleri is kurali hatasi almali: " + durumlar);
        assertEquals(1, odemeleriGetir(s.rezervasyonId()).size());
        assertEquals(0, tahsilEdilenToplam(s.rezervasyonId()).compareTo(s.toplam()), "Fazla tahsilat olmamali");
    }

    @Test
    void esZamanliKismiOdemelerToplamBorcuAsmaz() throws Exception {
        OdemeSenaryosu s = odemeSenaryosuHazirla(); // toplam 2000 TRY

        // 6 adet 500 TRY'lik personel tahsilati (toplam 3000) + 2 kart odemesi (her biri kalan borcun tamami) ayni anda
        List<Callable<Integer>> isler = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            isler.add(() -> personelOdemeAl(s.rezervasyonId(), new BigDecimal("500.00"))
                    .andReturn().getResponse().getStatus());
        }
        for (int i = 0; i < 2; i++) {
            isler.add(() -> kartOde(s.musteriToken(), s.rezervasyonId(), GECERLI_KART, gecerliSkt(), "123")
                    .andReturn().getResponse().getStatus());
        }
        List<Integer> durumlar = esZamanliCalistir(isler);

        long basarili = durumlar.stream().filter(d -> d == 201).count();
        assertTrue(durumlar.stream().allMatch(d -> d == 201 || d == 400), "Yalnizca 201/400 beklenir: " + durumlar);
        assertEquals(basarili, odemeleriGetir(s.rezervasyonId()).size(), "Her basarili istek tam bir odeme kaydi olusturmali");
        assertEquals(0, tahsilEdilenToplam(s.rezervasyonId()).compareTo(s.toplam()),
                "Toplam tahsilat tam olarak rezervasyon tutarina esit olmali (fazla veya eksik degil)");

        mockMvc.perform(get("/api/rezervasyonlar/" + s.rezervasyonId())
                        .header("Authorization", "Bearer " + s.musteriToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.odenenTutar").value(2000.0))
                .andExpect(jsonPath("$.kalanTutar").value(0))
                .andExpect(jsonPath("$.genelOdemeDurumu").value("ODENDI"));
    }

    @Test
    void gecmisTarihAramaKapasiteKisitlamaVeKonaklamadaDurumKorumasi() throws Exception {
        // 1. Gecmis tarihe musait oda arama reddedilmeli
        mockMvc.perform(get("/api/odalar/musait")
                        .param("girisTarihi", LocalDate.now().minusDays(1).toString())
                        .param("cikisTarihi", LocalDate.now().plusDays(1).toString())
                        .param("kisiSayisi", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.hata", containsString("bugunden once")));

        // 2. Gecersiz istek bicimi veya eksik parametre 400 + hata JSON donmeli
        mockMvc.perform(get("/api/odalar/musait"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.hata").isNotEmpty());

        mockMvc.perform(post("/api/odalar")
                        .header("Authorization", "Bearer " + personelToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"odaTipi\":\"GECERSIZ_TIP\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.hata").isNotEmpty());

        // 3. Aktif rezervasyonda kapasite dusurme ve konaklamada manuel oda durumu degisimi engellenmeli
        MvcResult odaRes = mockMvc.perform(post("/api/odalar")
                        .header("Authorization", "Bearer " + personelToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"odaNumarasi":"960","odaTipi":"DELUXE","kapasite":4,"gecelikFiyat":2000,"kat":2}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long odaId = objectMapper.readTree(odaRes.getResponse().getContentAsString()).get("id").asLong();

        String mToken = musteriKaydet("koruma");
        MvcResult rezRes = mockMvc.perform(post("/api/rezervasyonlar")
                        .header("Authorization", "Bearer " + mToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"odaId":%d,"girisTarihi":"%s","cikisTarihi":"%s","kisiSayisi":3}
                                """, odaId, LocalDate.now(), LocalDate.now().plusDays(2))))
                .andExpect(status().isCreated())
                .andReturn();
        long rezId = objectMapper.readTree(rezRes.getResponse().getContentAsString()).get("id").asLong();

        // 3 kisilik aktif rezervasyon varken kapasite 2'ye dusurulemez
        mockMvc.perform(put("/api/odalar/" + odaId)
                        .header("Authorization", "Bearer " + personelToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"kapasite":2,"gecelikFiyat":2000,"ozellikler":"Test","kat":2}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.hata", containsString("kapasite")));

        // Check-In sonrasi oda manuel MUSAIT yapilamaz
        mockMvc.perform(post("/api/rezervasyonlar/" + rezId + "/check-in")
                        .header("Authorization", "Bearer " + personelToken))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/odalar/" + odaId + "/durum")
                        .header("Authorization", "Bearer " + personelToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"durum":"MUSAIT"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.hata", containsString("check-out")));

        // Es zamanli Check-Out yalnizca bir kez basarili olmali ve toplamKonaklama 1 artmali
        List<Callable<Integer>> isler = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            isler.add(() -> mockMvc.perform(post("/api/rezervasyonlar/" + rezId + "/check-out")
                            .header("Authorization", "Bearer " + personelToken))
                    .andReturn().getResponse().getStatus());
        }
        List<Integer> durumlar = esZamanliCalistir(isler);
        assertEquals(1, durumlar.stream().filter(d -> d == 200).count(), "Tam olarak bir check-out basarili olmali: " + durumlar);
        assertEquals(3, durumlar.stream().filter(d -> d == 400).count(), "Digerleri reddedilmeli: " + durumlar);

        mockMvc.perform(get("/api/musteriler/profil")
                        .header("Authorization", "Bearer " + mToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.toplamKonaklama").value(1));
    }

    @Test
    void checkInYapilmisVeTarihiGecmisRezervasyondaIadeVeIslemEngellenmeli() throws Exception {
        // 1. Check-in yapilmis rezervasyonda odeme iadesi engellenir
        long odaId = odaOlustur("CI" + (System.nanoTime() % 100_000_000L), 1200);
        String mToken = musteriKaydet("checkin");

        MvcResult rezRes = mockMvc.perform(post("/api/rezervasyonlar")
                        .header("Authorization", "Bearer " + mToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {"odaId":%d,"girisTarihi":"%s","cikisTarihi":"%s","kisiSayisi":1}
                                """, odaId, LocalDate.now(), LocalDate.now().plusDays(2))))
                .andExpect(status().isCreated())
                .andReturn();
        long rezId = objectMapper.readTree(rezRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult payRes = personelOdemeAl(rezId, new BigDecimal("500.00"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.iadeEdilebilir").value(true))
                .andReturn();
        long odemeId = objectMapper.readTree(payRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/rezervasyonlar/" + rezId + "/check-in")
                        .header("Authorization", "Bearer " + personelToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durum").value("KONAKLAMADA"));

        mockMvc.perform(post("/api/odemeler/" + odemeId + "/iade")
                        .header("Authorization", "Bearer " + personelToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.hata", containsString("Check-in yapilmis")));

        // Odeme listesinde iadeEdilebilir=false donmeli
        mockMvc.perform(get("/api/odemeler/rezervasyon/" + rezId)
                        .header("Authorization", "Bearer " + personelToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].iadeEdilebilir").value(false));

        // Check-out (TAMAMLANDI) sonrasinda da iade ve yeni tahsilat engellenir
        mockMvc.perform(post("/api/rezervasyonlar/" + rezId + "/check-out")
                        .header("Authorization", "Bearer " + personelToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durum").value("TAMAMLANDI"));

        mockMvc.perform(post("/api/odemeler/" + odemeId + "/iade")
                        .header("Authorization", "Bearer " + personelToken))
                .andExpect(status().isBadRequest());

        personelOdemeAl(rezId, new BigDecimal("100.00"))
                .andExpect(status().isBadRequest());

        // 2. Tarihi gecmis rezervasyonda iade, odeme ve iptal engellenir
        BaseRoom oda = odaRepository.findById(odaId).orElseThrow();
        Musteri musteri = musteriRepository.findAll().get(0);
        Rezervasyon gecmisRez = RezervasyonBuilder.yeni()
                .rezervasyonKodu("REZ-GECMIS-" + System.nanoTime())
                .musteri(musteri)
                .oda(oda)
                .tarihler(LocalDate.now().minusDays(6), LocalDate.now().minusDays(3))
                .kisiSayisi(1)
                .baslangicDurumu(RezervasyonDurum.ONAYLANDI)
                .build();
        gecmisRez = rezervasyonRepository.save(gecmisRez);
        Odeme gecmisOdeme = odemeRepository.save(new Odeme(
                gecmisRez,
                new BigDecimal("1200.00"),
                OdemeYontemi.NAKIT,
                OdemeDurum.ODENDI,
                "PAY-GECMIS-1",
                "Eski odeme"
        ));

        mockMvc.perform(get("/api/rezervasyonlar/" + gecmisRez.getId())
                        .header("Authorization", "Bearer " + personelToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tarihiGecmis").value(true));

        mockMvc.perform(post("/api/odemeler/" + gecmisOdeme.getId() + "/iade")
                        .header("Authorization", "Bearer " + personelToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.hata", containsString("Tarihi gecmis")));

        personelOdemeAl(gecmisRez.getId(), new BigDecimal("100.00"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.hata", containsString("Tarihi gecmis")));

        mockMvc.perform(post("/api/rezervasyonlar/" + gecmisRez.getId() + "/iptal")
                        .header("Authorization", "Bearer " + personelToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.hata", containsString("Tarihi gecmis")));
    }

    @Test
    void odaResimleriVeOzelResimUrlDestegiTesti() throws Exception {
        // Varsayilan resim URL'si oda tipine gore otomatik atanmali
        mockMvc.perform(post("/api/odalar")
                        .header("Authorization", "Bearer " + personelToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"odaNumarasi":"971","odaTipi":"DELUXE","kapasite":3,"gecelikFiyat":3200,"kat":2}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.resimUrl").value("/images/rooms/deluxe-1.jpg"));

        // Ozel resim URL'si korunmali
        mockMvc.perform(post("/api/odalar")
                        .header("Authorization", "Bearer " + personelToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"odaNumarasi":"972","odaTipi":"SUIT","kapasite":4,"gecelikFiyat":5600,"kat":3,"resimUrl":"/images/rooms/suit-2.jpg"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.resimUrl").value("/images/rooms/suit-2.jpg"));

        // Statik oda gorseli kimlik dogrulamasi olmadan erisilebilir olmali
        mockMvc.perform(get("/images/rooms/standart-1.jpg"))
                .andExpect(status().isOk());
    }

    @Test
    void rolYetkileri() throws Exception {
        String[][] yasak = {{"RESEPSIYONIST", "/api/personeller"}, {"MUHASEBE", "/api/personeller"},
                {"MUHASEBE", "/api/sistem/loglar"}, {"RESEPSIYONIST", "/api/sistem/loglar"},
                {"KAT_GOREVLISI", "/api/odemeler"}, {"KAT_GOREVLISI", "/api/rezervasyonlar"},
                {"KAT_GOREVLISI", "/api/musteriler"}};
        for (String[] y : yasak) {
            mockMvc.perform(get(y[1]).with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
                    .user("u").roles(y[0]))).andExpect(status().isForbidden());
        }
        mockMvc.perform(get("/api/personeller")).andExpect(status().isUnauthorized());
    }

    @Test
    void muhasebeOdemeVeIadeAkisiCalismali() throws Exception {
        if (personelRepository.findByPersonelNoIgnoreCase("PRS-MUH1").isEmpty()) {
            Personel muhasebeci = new Personel(
                    "Merve", "Hesap", "muhasebe@test.com", "05009998877",
                    "testmuhasebe", passwordEncoder.encode("123456"),
                    "PRS-MUH1", "Muhasebe", "Muhasebe Uzmani"
            );
            muhasebeci.setRol(com.klu.otel.model.enums.KullaniciRol.MUHASEBE);
            personelRepository.save(muhasebeci);
        }

        MvcResult muhLogin = mockMvc.perform(post("/api/auth/giris")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"kimlik":"PRS-MUH1","sifre":"123456"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String muhasebeToken = objectMapper.readTree(muhLogin.getResponse().getContentAsString()).get("token").asText();

        MvcResult odaRes = mockMvc.perform(post("/api/odalar")
                        .header("Authorization", "Bearer " + personelToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"odaNumarasi":"975","odaTipi":"STANDART","kapasite":2,"gecelikFiyat":1500.00,"kat":1}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long odaId = objectMapper.readTree(odaRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult musteriRes = mockMvc.perform(post("/api/auth/kayit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ad":"Kerem","soyad":"Mali","eposta":"kerem.mali@test.com","telefon":"05334445566","kullaniciAdi":"keremmali","sifre":"123456"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String musteriToken = objectMapper.readTree(musteriRes.getResponse().getContentAsString()).get("token").asText();

        LocalDate giris = LocalDate.now().plusDays(4);
        LocalDate cikis = giris.plusDays(2);
        MvcResult rezRes = mockMvc.perform(post("/api/rezervasyonlar")
                        .header("Authorization", "Bearer " + musteriToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"odaId":%d,"girisTarihi":"%s","cikisTarihi":"%s","kisiSayisi":1}
                                """.formatted(odaId, giris, cikis)))
                .andExpect(status().isCreated())
                .andReturn();
        long rezId = objectMapper.readTree(rezRes.getResponse().getContentAsString()).get("id").asLong();

        // Muhasebeci rezervasyonlari ve odemeleri listeleyebilmeli, odeme alabilmeli ve iade edebilmeli
        mockMvc.perform(get("/api/rezervasyonlar")
                        .header("Authorization", "Bearer " + muhasebeToken))
                .andExpect(status().isOk());

        MvcResult odemeRes = mockMvc.perform(post("/api/odemeler")
                        .header("Authorization", "Bearer " + muhasebeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"rezervasyonId":%d,"tutar":1000.00,"odemeYontemi":"NAKIT","aciklama":"Muhasebe tahsilati"}
                                """.formatted(rezId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.odemeDurumu").value("KISMI"))
                .andReturn();
        long odemeId = objectMapper.readTree(odemeRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/odemeler")
                        .header("Authorization", "Bearer " + muhasebeToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/odemeler/" + odemeId + "/iade")
                        .header("Authorization", "Bearer " + muhasebeToken)
                        .param("aciklama", "Muhasebe iadesi"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.odemeDurumu").value("IADE_EDILDI"));
    }
}
