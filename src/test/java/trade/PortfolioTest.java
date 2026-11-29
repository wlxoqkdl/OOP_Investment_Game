package trade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class PortfolioTest {

    @Test
    void 추가_매수하면_평균_매입가를_다시_계산한다() {
        Portfolio portfolio = new Portfolio();
        portfolio.add("AAA", 10, 1_000);
        portfolio.add("AAA", 10, 2_000);

        Holding holding = portfolio.getHolding("AAA").orElseThrow();
        assertEquals(20, holding.getQuantity());
        assertEquals(1_500, holding.getAveragePrice());
    }

    @Test
    void 평균_매입가의_원_미만은_버린다() {
        Portfolio portfolio = new Portfolio();
        portfolio.add("AAA", 1, 1_000);
        portfolio.add("AAA", 2, 1_001);   // 3,002 / 3 = 1,000.67

        assertEquals(1_000, portfolio.getHolding("AAA").orElseThrow().getAveragePrice());
    }

    @Test
    void 받은_목록은_수정할_수_없다() {
        Portfolio portfolio = new Portfolio();
        portfolio.add("AAA", 5, 1_000);
        Map<String, Holding> holdings = portfolio.getHoldings();

        assertThrows(UnsupportedOperationException.class,
                () -> holdings.put("BBB", new Holding("BBB", 1, 1)));
        assertThrows(UnsupportedOperationException.class, () -> holdings.remove("AAA"));
        assertThrows(UnsupportedOperationException.class, holdings::clear);
        assertEquals(5, portfolio.quantityOf("AAA"));
    }

    @Test
    void 받은_Holding을_바꿔도_원본은_그대로다() {
        Portfolio portfolio = new Portfolio();
        portfolio.add("AAA", 5, 1_000);

        portfolio.getHoldings().get("AAA").addShares(100, 9_999);
        portfolio.getHolding("AAA").orElseThrow().removeShares(5);

        Holding original = portfolio.getHolding("AAA").orElseThrow();
        assertEquals(5, original.getQuantity());
        assertEquals(1_000, original.getAveragePrice());
    }

    @Test
    void 평가액은_종목별_현재가_곱하기_수량의_합이다() {
        Portfolio portfolio = new Portfolio();
        portfolio.add("AAA", 10, 1_000);
        portfolio.add("BBB", 3, 50_000);
        Map<String, Long> prices = Map.of("AAA", 1_200L, "BBB", 40_000L);

        assertEquals(10 * 1_200 + 3 * 40_000, portfolio.marketValue(prices::get));
    }

    @Test
    void 보유_종목이_없으면_평가액은_0이다() {
        assertEquals(0, new Portfolio().marketValue(code -> 1_000L));
    }

    @Test
    void 평가할_때_가격이_0_이하면_예외() {
        Portfolio portfolio = new Portfolio();
        portfolio.add("AAA", 1, 1_000);

        assertThrows(InvalidOrderException.class, () -> portfolio.marketValue(code -> 0L));
    }

    @Test
    void 전량_매도하면_목록에서_빠진다() {
        Portfolio portfolio = new Portfolio();
        portfolio.add("AAA", 5, 1_000);
        portfolio.remove("AAA", 5);

        assertTrue(portfolio.getHoldings().isEmpty());
        assertEquals(0, portfolio.quantityOf("AAA"));
    }
}
