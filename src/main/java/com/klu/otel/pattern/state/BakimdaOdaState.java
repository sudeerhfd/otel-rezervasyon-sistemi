package com.klu.otel.pattern.state;

import com.klu.otel.model.enums.OdaDurum;
import org.springframework.stereotype.Component;
import java.util.EnumSet;
import java.util.Set;

@Component
public class BakimdaOdaState extends AbstractOdaState {
    @Override
    public OdaDurum getDurum() {
        return OdaDurum.BAKIMDA;
    }

    @Override
    public Set<OdaDurum> izinVerilenHedefDurumlar() {
        return EnumSet.of(OdaDurum.MUSAIT, OdaDurum.TEMIZLIKTE);
    }
}
