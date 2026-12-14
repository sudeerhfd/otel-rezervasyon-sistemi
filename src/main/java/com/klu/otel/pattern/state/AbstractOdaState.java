package com.klu.otel.pattern.state;

import com.klu.otel.exception.IsKuraliIhlaliException;
import com.klu.otel.model.BaseRoom;
import com.klu.otel.model.enums.OdaDurum;

public abstract class AbstractOdaState implements OdaState {

    @Override
    public void durumaGec(BaseRoom oda, OdaDurum hedefDurum) {
        if (hedefDurum == null) {
            throw new IsKuraliIhlaliException("Hedef oda durumu bos olamaz.");
        }
        if (hedefDurum == getDurum()) {
            return;
        }
        if (!izinVerilenHedefDurumlar().contains(hedefDurum)) {
            throw new IsKuraliIhlaliException(
                    "Oda '" + getDurum() + "' durumundan dogrudan '" + hedefDurum + "' durumuna gecirilemez."
            );
        }
        oda.setDurum(hedefDurum);
    }
}
