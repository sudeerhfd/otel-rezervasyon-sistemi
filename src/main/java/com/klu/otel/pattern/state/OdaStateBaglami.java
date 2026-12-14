package com.klu.otel.pattern.state;

import com.klu.otel.exception.IsKuraliIhlaliException;
import com.klu.otel.model.BaseRoom;
import com.klu.otel.model.enums.OdaDurum;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class OdaStateBaglami {

    private final Map<OdaDurum, OdaState> durumHaritasi = new EnumMap<>(OdaDurum.class);

    public OdaStateBaglami(List<OdaState> durumlar) {
        for (OdaState durum : durumlar) {
            durumHaritasi.put(durum.getDurum(), durum);
        }
    }

    public void durumDegistir(BaseRoom oda, OdaDurum hedefDurum) {
        OdaState mevcutState = durumHaritasi.get(oda.getDurum());
        if (mevcutState == null) {
            throw new IsKuraliIhlaliException("Gecersiz oda durumu: " + oda.getDurum());
        }
        mevcutState.durumaGec(oda, hedefDurum);
    }
}
