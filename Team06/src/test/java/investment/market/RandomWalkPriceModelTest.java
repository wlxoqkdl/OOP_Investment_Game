package investment.market;

import java.util.Map;
import java.util.OptionalLong;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RandomWalkPriceModelTest {
    private final PriceModel model = new RandomWalkPriceModel(7);

    private long price(RiskLevel risk, long current, double z) {
        return model.nextPrice(new CommonStock("AAA", "가상종목", risk, current),
                new PriceContext(Map.of("AAA", current), Map.of(), z));
    }

    @Test void matchesAgreedNormalVolatilityExample() {
        assertEquals(10_076, price(RiskLevel.NORMAL, 10_000, 1));
    }

    @Test void riskGroupsHaveDifferentVolatility() {
        assertEquals(10_039, price(RiskLevel.DEFENSIVE, 10_000, 1));
        assertEquals(10_114, price(RiskLevel.GROWTH, 10_000, 1));
    }

    @Test void zeroShockAppliesOnlyDailyDriftDividedByConfiguredTurns() {
        var stock = new CommonStock("AAA", "가상종목", RiskLevel.NORMAL, 1_000_000);
        var context = new PriceContext(Map.of("AAA", 1_000_000L), Map.of(), 0);
        assertEquals(1_000_071, model.nextPrice(stock, context));
        assertEquals(1_000_500, new RandomWalkPriceModel(1).nextPrice(stock, context));
    }

    @Test void capsExtremeReturnsAtEightPercent() {
        assertEquals(10_800, price(RiskLevel.GROWTH, 10_000, 1_000_000));
        assertEquals(9_200, price(RiskLevel.GROWTH, 10_000, -1_000_000));
    }

    @Test void minimumPriceIsOneWon() {
        assertEquals(1, price(RiskLevel.GROWTH, 1, -1_000_000));
        assertEquals(1, price(RiskLevel.NORMAL, 1, 0));
    }

    @Test void rejectsUnrepresentablePriceInsteadOfSaturating() {
        assertThrows(ArithmeticException.class,
                () -> price(RiskLevel.NORMAL, Long.MAX_VALUE, 1_000_000));
        assertEquals(Long.MAX_VALUE, price(RiskLevel.NORMAL, Long.MAX_VALUE,
                -0.0005 / 7 / (0.02 / StrictMath.sqrt(7))));
    }

    @Test void stockMetadataAndModelArgumentsAreValidated() {
        assertThrows(IllegalArgumentException.class, () -> new RandomWalkPriceModel(0));
        assertThrows(IllegalArgumentException.class, () -> new CommonStock(" ", "종목", RiskLevel.NORMAL, 1));
        assertThrows(IllegalArgumentException.class, () -> new CommonStock("AAA", " ", RiskLevel.NORMAL, 1));
        assertThrows(IllegalArgumentException.class, () -> new CommonStock("AAA", "종목", RiskLevel.NORMAL, 0));
        assertThrows(IllegalArgumentException.class, () -> new CommonStock("AAA", "종목", RiskLevel.NORMAL, 1,
                OptionalLong.of(0)));
        assertThrows(NullPointerException.class, () -> model.nextPrice(null,
                new PriceContext(Map.of(), Map.of(), 0)));
    }
}
