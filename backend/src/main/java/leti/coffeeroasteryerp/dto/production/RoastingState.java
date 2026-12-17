package leti.coffeeroasteryerp.dto.production;

import java.math.BigDecimal;

public record RoastingState(long greenLotId, BigDecimal actualGreenKg, BigDecimal actualRoastedKg, String status) {}
