package com.klu.otel.pattern.state;

import com.klu.otel.exception.IsKuraliIhlaliException;
import com.klu.otel.model.Rezervasyon;
import com.klu.otel.model.enums.OdaDurum;
import com.klu.otel.model.enums.RezervasyonDurum;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Component
public class OnaylandiState implements RezervasyonState {

    @Override
    public RezervasyonDurum getDurum() {
        return RezervasyonDurum.ONAYLANDI;
    }

    @Override
    public void onayla(Rezervasyon rezervasyon) {
        throw new IsKuraliIhlaliException("Rezervasyon zaten onaylanmis durumdadir.");
    }

    @Override
    public void iptalEt(Rezervasyon rezervasyon, IptalPolitikasi politika) {
        if (rezervasyon.tarihiGecmisMi(politika.simdi().toLocalDate())) {
            throw new IsKuraliIhlaliException("Tarihi gecmis rezervasyon iptal edilemez.");
        }
        if (politika.sureKontroluYap()) {
            LocalDateTime checkInZamani = rezervasyon.getGirisTarihi().atTime(politika.checkInSaati());
            LocalDateTime sonIptalZamani = checkInZamani.minusHours(politika.sureSaat());
            if (politika.simdi().isAfter(sonIptalZamani)) {
                throw new IsKuraliIhlaliException("Rezervasyon, check-in saatinden ("
                        + politika.checkInSaati() + ") en az " + politika.sureSaat()
                        + " saat once (en gec "
                        + sonIptalZamani.format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"))
                        + ") iptal edilebilir; daha az sure kaldigi icin iptal edilemez.");
            }
        }
        rezervasyon.setDurum(RezervasyonDurum.IPTAL_EDILDI);
    }

    @Override
    public void checkInYap(Rezervasyon rezervasyon) {
        LocalDate bugun = LocalDate.now();
        if (bugun.isBefore(rezervasyon.getGirisTarihi())) {
            throw new IsKuraliIhlaliException("Giris tarihinden (" + rezervasyon.getGirisTarihi()
                    + ") once check-in yapilamaz.");
        }
        if (!bugun.isBefore(rezervasyon.getCikisTarihi())) {
            throw new IsKuraliIhlaliException("Rezervasyonun konaklama suresi gecmis; check-in yapilamaz.");
        }
        OdaDurum odaDurumu = rezervasyon.getOda().getDurum();
        if (odaDurumu == OdaDurum.BAKIMDA || odaDurumu == OdaDurum.TEMIZLIKTE || odaDurumu == OdaDurum.DOLU) {
            throw new IsKuraliIhlaliException("Oda su anda '" + odaDurumu + "' durumunda oldugu icin check-in yapilamaz.");
        }
        rezervasyon.setDurum(RezervasyonDurum.KONAKLAMADA);
        rezervasyon.setCheckInTarihi(LocalDateTime.now());
    }

    @Override
    public void checkOutYap(Rezervasyon rezervasyon) {
        throw new IsKuraliIhlaliException("Check-in yapilmamis rezervasyon icin check-out yapilamaz.");
    }
}
