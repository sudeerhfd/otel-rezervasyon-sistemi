package com.klu.otel.service;

import com.klu.otel.dto.MusteriYaniti;
import com.klu.otel.dto.OdemeYaniti;
import com.klu.otel.dto.OdaYaniti;
import com.klu.otel.dto.RezervasyonYaniti;
import com.klu.otel.model.*;
import com.klu.otel.model.enums.OdemeDurum;
import com.klu.otel.pattern.factory.OdaFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Component
public class DtoMapper {

    public MusteriYaniti musteriYaniti(Musteri m) {
        return new MusteriYaniti(
                m.getId(),
                m.getMusteriNo(),
                m.getAd(),
                m.getSoyad(),
                m.getEposta(),
                m.getTelefon(),
                m.getKullaniciAdi(),
                m.getAdres(),
                m.getToplamKonaklama(),
                m.getOlusturmaTarihi()
        );
    }

    public OdaYaniti odaYaniti(BaseRoom oda, boolean musait, BigDecimal tahminiTutar) {
        String resimUrl = (oda.getResimUrl() == null || oda.getResimUrl().isBlank())
                ? OdaFactory.varsayilanResimUrl(oda.getOdaTipi())
                : oda.getResimUrl();
        return new OdaYaniti(
                oda.getId(),
                oda.getOdaNumarasi(),
                oda.getOdaTipi(),
                oda.getKapasite(),
                oda.getGecelikFiyat(),
                oda.getDurum(),
                oda.getOzellikler(),
                oda.getKat(),
                oda.getTipKonforCarpani(),
                oda.getVarsayilanDonanimlar(),
                musait,
                tahminiTutar,
                resimUrl
        );
    }

    public OdemeYaniti odemeYaniti(Odeme odeme) {
        String iadeEngel = OdemeService.iadeEngelNedeni(odeme);
        return new OdemeYaniti(
                odeme.getId(),
                odeme.getRezervasyon().getId(),
                odeme.getRezervasyon().getRezervasyonKodu(),
                odeme.getTutar(),
                odeme.getOdemeYontemi(),
                odeme.getOdemeDurumu(),
                odeme.getReferansKodu(),
                odeme.getAciklama(),
                odeme.getIslemTarihi(),
                odeme.getRezervasyon().getDurum(),
                iadeEngel == null,
                iadeEngel
        );
    }

    public RezervasyonYaniti rezervasyonYaniti(Rezervasyon rez, List<Odeme> odemeler) {
        BigDecimal odenen = odemeler.stream()
                .filter(o -> o.getOdemeDurumu() != OdemeDurum.IADE_EDILDI)
                .map(Odeme::getTutar)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal kalan = rez.getToplamTutar().subtract(odenen);
        if (kalan.compareTo(BigDecimal.ZERO) < 0) {
            kalan = BigDecimal.ZERO;
        }

        OdemeDurum genelOdemeDurumu;
        boolean iadeMevcut = odemeler.stream().anyMatch(o -> o.getOdemeDurumu() == OdemeDurum.IADE_EDILDI);
        if (odenen.compareTo(BigDecimal.ZERO) <= 0) {
            genelOdemeDurumu = iadeMevcut ? OdemeDurum.IADE_EDILDI : OdemeDurum.ODENMEDI;
        } else if (odenen.compareTo(rez.getToplamTutar()) >= 0) {
            genelOdemeDurumu = OdemeDurum.ODENDI;
        } else {
            genelOdemeDurumu = OdemeDurum.KISMI;
        }

        List<String> ekHizmetAdlari = rez.getEkHizmetler().stream()
                .map(RezervasyonEkHizmet::getHizmetAdi)
                .toList();

        return new RezervasyonYaniti(
                rez.getId(),
                rez.getRezervasyonKodu(),
                rez.getMusteri().getId(),
                rez.getMusteri().getMusteriNo(),
                rez.getMusteri().tamAdGetir(),
                rez.getOda().getId(),
                rez.getOda().getOdaNumarasi(),
                rez.getOda().getOdaTipi(),
                rez.getGirisTarihi(),
                rez.getCikisTarihi(),
                rez.getKisiSayisi(),
                rez.getGeceSayisi(),
                rez.getTemelTutar(),
                rez.getEkHizmetTutari(),
                rez.getToplamTutar(),
                odenen,
                kalan,
                genelOdemeDurumu,
                rez.getDurum(),
                rez.getFiyatStratejisi(),
                rez.getOzelNotlar(),
                ekHizmetAdlari,
                rez.getOlusturmaTarihi(),
                rez.getCheckInTarihi(),
                rez.getCheckOutTarihi(),
                rez.tarihiGecmisMi(LocalDate.now())
        );
    }
}
