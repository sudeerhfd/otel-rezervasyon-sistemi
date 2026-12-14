package com.klu.otel.pattern.state;

import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Iptal isleminin hangi kurala gore yapilacagini tasiyan deger nesnesi.
 *
 * @param simdi           karsilastirmada kullanilacak anlik tarih-saat
 * @param checkInSaati    otelin check-in saati (orn. 14:00)
 * @param sureSaat        rezervasyon check-in saatinden en az kac saat once iptal edilebilir
 * @param sureKontroluYap false ise (personel iptali) sure kurali uygulanmaz
 */
public record IptalPolitikasi(LocalDateTime simdi, LocalTime checkInSaati, int sureSaat, boolean sureKontroluYap) {

    public static IptalPolitikasi musteri(LocalTime checkInSaati, int sureSaat) {
        return new IptalPolitikasi(LocalDateTime.now(), checkInSaati, sureSaat, true);
    }

    public static IptalPolitikasi musteri(LocalDateTime simdi, LocalTime checkInSaati, int sureSaat) {
        return new IptalPolitikasi(simdi, checkInSaati, sureSaat, true);
    }

    public static IptalPolitikasi personel() {
        return new IptalPolitikasi(LocalDateTime.now(), LocalTime.of(14, 0), 0, false);
    }
}
