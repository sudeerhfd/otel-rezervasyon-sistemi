package com.klu.otel.pattern.state;

import com.klu.otel.model.enums.OdaDurum;
import org.springframework.stereotype.Component;
import java.util.EnumSet;
import java.util.Set;

@Component
public class MusaitOdaState extends AbstractOdaState {
    @Override
    public OdaDurum getDurum() {
        return OdaDurum.MUSAIT;
    }

    @Override
    public Set<OdaDurum> izinVerilenHedefDurumlar() {
        return EnumSet.of(OdaDurum.REZERVE, OdaDurum.DOLU, OdaDurum.TEMIZLIKTE, OdaDurum.BAKIMDA);
    }
}
