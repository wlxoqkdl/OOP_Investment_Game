package investment.trading;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TradeServiceTest {

    private final Map<String, Long> prices = new HashMap<>();
    private TradeService service;

    @BeforeEach
    void setUp() {
        service = new TradeService(code -> prices.getOrDefault(code, 0L));
    }

    private TradeResult buy(Account account, String code, long quantity) {
        return service.execute(account, new Order(OrderType.BUY, code, quantity));
    }

    private TradeResult sell(Account account, String code, long quantity) {
        return service.execute(account, new Order(OrderType.SELL, code, quantity));
    }

    // ----- 체결 -----

    @Test
    void 정상_매수_매도_후_현금_보유량_거래_내역이_함께_바뀐다() {
        Account account = new Account(10_000_000);

        prices.put("AAA", 50_000L);
        TradeResult bought = buy(account, "AAA", 10);
        // 500,000 + 수수료 500
        assertEquals(TradeStatus.FILLED, bought.status());
        assertEquals(9_499_500, account.getCash());
        assertEquals(10, account.quantityOf("AAA"));

        prices.put("AAA", 60_000L);
        TradeResult sold = sell(account, "AAA", 4);
        // 240,000 - 수수료 240 = 239,760
        assertEquals(TradeStatus.FILLED, sold.status());
        assertEquals(9_739_260, account.getCash());
        assertEquals(6, account.quantityOf("AAA"));

        assertEquals(List.of(
                new Transaction(OrderType.BUY, "AAA", 10, 50_000, 500),
                new Transaction(OrderType.SELL, "AAA", 4, 60_000, 240)), account.getTransactions());
    }

    @Test
    void 추가_매수하면_평균_매입가가_갱신된다() {
        Account account = new Account(10_000_000);
        prices.put("AAA", 10_000L);
        buy(account, "AAA", 10);
        prices.put("AAA", 13_000L);
        buy(account, "AAA", 20);

        HoldingState holding = account.snapshot(prices::get).holdings().get(0);
        assertEquals(30, holding.quantity());
        assertEquals(12_000, holding.averagePrice());   // (100,000 + 260,000) / 30
    }

    @Test
    void 일원짜리_1주를_매도하면_현금은_그대로고_보유량만_준다() {
        Account account = new Account(10_000);
        prices.put("PENNY", 1L);
        buy(account, "PENNY", 3);   // 3원 + 수수료 1원
        long cash = account.getCash();

        // 금액 1원 - 수수료 1원(올림) = 0원
        TradeResult result = sell(account, "PENNY", 1);

        assertTrue(result.isFilled());
        assertEquals(cash, account.getCash());
        assertEquals(2, account.quantityOf("PENNY"));
        assertEquals(0, result.filledTransaction().orElseThrow().cashChange());
    }

    // ----- 거절: 계좌는 하나도 바뀌지 않는다 -----

    @Test
    void 현금보다_비싸게_매수하면_잔고_부족이고_계좌는_그대로다() {
        Account account = new Account(10_000);
        prices.put("AAA", 20_000L);

        TradeResult result = buy(account, "AAA", 1);

        assertEquals(TradeStatus.INSUFFICIENT_FUNDS, result.status());
        assertTrue(result.filledTransaction().isEmpty());
        assertUnchanged(account, 10_000);
    }

    @Test
    void 수수료_때문에_현금이_모자라도_잔고_부족이다() {
        Account account = new Account(10_000);
        prices.put("AAA", 5_000L);

        // 10,000 + 수수료 10 > 10,000
        assertEquals(TradeStatus.INSUFFICIENT_FUNDS, buy(account, "AAA", 2).status());
        assertUnchanged(account, 10_000);
    }

    @Test
    void 보유량보다_많이_매도하면_보유량_부족이고_계좌는_그대로다() {
        Account account = new Account(100_000);
        prices.put("AAA", 1_000L);
        buy(account, "AAA", 5);
        long cash = account.getCash();

        TradeResult result = sell(account, "AAA", 6);

        assertEquals(TradeStatus.INSUFFICIENT_SHARES, result.status());
        assertEquals(cash, account.getCash());
        assertEquals(5, account.quantityOf("AAA"));
        assertEquals(1, account.getTransactions().size());
    }

    @Test
    void 보유하지_않은_종목을_매도하면_보유량_부족이다() {
        Account account = new Account(10_000);
        prices.put("AAA", 1_000L);

        assertEquals(TradeStatus.INSUFFICIENT_SHARES, sell(account, "AAA", 1).status());
        assertUnchanged(account, 10_000);
    }

    @Test
    void 시세가_없는_종목이면_가격_오류이고_계좌는_그대로다() {
        Account account = new Account(10_000);

        assertEquals(TradeStatus.UNKNOWN_SYMBOL, buy(account, "NONE", 1).status());
        assertUnchanged(account, 10_000);
    }

    @Test
    void 주문_금액이_long을_넘으면_금액_초과이고_계좌는_그대로다() {
        Account account = new Account(10_000);
        prices.put("AAA", Long.MAX_VALUE);

        assertEquals(TradeStatus.AMOUNT_TOO_LARGE, buy(account, "AAA", 2).status());
        assertUnchanged(account, 10_000);
    }

    @Test
    void 거절된_주문은_거래_내역에_남지_않는다() {
        Account account = new Account(10_000);
        prices.put("AAA", 20_000L);

        buy(account, "AAA", 1);
        sell(account, "AAA", 1);

        assertTrue(account.getTransactions().isEmpty());
    }

    // ----- 최대 매수 수량 -----

    @Test
    void 현금_10000원_주가_5000원이면_최대_1주() {
        assertEquals(1, service.maxBuyQuantity(10_000, 5_000));
    }

    @Test
    void 최대_수량은_수수료까지_딱_맞으면_포함한다() {
        assertEquals(2, service.maxBuyQuantity(10_010, 5_000));   // 10,000 + 10
        assertEquals(0, service.maxBuyQuantity(0, 5_000));
        assertEquals(0, service.maxBuyQuantity(4_999, 5_000));
    }

    @Test
    void 최대_수량은_실제로_살_수_있는_가장_큰_수량이다() {
        long[] priceCases = {1, 7, 999, 1_000, 1_001, 5_000, 123_457};
        long[] cashCases = {1, 1_000, 1_001, 10_000, 99_999, 1_000_000, 10_000_000};
        for (long price : priceCases) {
            for (long cash : cashCases) {
                long q = service.maxBuyQuantity(cash, price);
                String msg = "cash=" + cash + ", price=" + price + ", q=" + q;
                assertTrue(FeePolicy.buyCost(price * q) <= cash, msg);
                assertTrue(FeePolicy.buyCost(price * (q + 1)) > cash, msg);
            }
        }
    }

    @Test
    void 최대_수량으로_실제_매수가_체결된다() {
        Account account = new Account(10_000);
        prices.put("AAA", 3_333L);

        long q = service.maxBuyQuantity(account.getCash(), 3_333);

        assertTrue(buy(account, "AAA", q).isFilled());
        assertEquals(TradeStatus.INSUFFICIENT_FUNDS, buy(account, "AAA", 1).status());
    }

    @Test
    void 가격이_0_이하면_최대_수량을_구할_수_없다() {
        assertThrows(IllegalArgumentException.class, () -> service.maxBuyQuantity(10_000, 0));
    }

    // ----- 비율 매수 -----

    @Test
    void 비율_100퍼센트는_전체_현금_최대_수량과_같다() {
        long[] cashCases = {1, 10_000, 10_010, 99_999, 10_000_000};
        long[] priceCases = {1, 999, 5_000, 123_457};
        for (long cash : cashCases) {
            for (long price : priceCases) {
                assertEquals(service.maxBuyQuantity(cash, price),
                        service.maxBuyQuantityByPercent(cash, price, 100),
                        "cash=" + cash + ", price=" + price);
            }
        }
    }

    @Test
    void 비율_매수는_현금의_퍼센트만큼을_예산으로_쓴다() {
        // 10,000,000의 50% = 5,000,000 → 5,000원짜리 999주 (4,995,000 + 수수료 4,995)
        assertEquals(999, service.maxBuyQuantityByPercent(10_000_000, 5_000, 50));
        // 20,020의 50% = 10,010 → 2주 (10,000 + 수수료 10)가 딱 맞는다
        assertEquals(2, service.maxBuyQuantityByPercent(20_020, 5_000, 50));
        // 20,019의 50% = 10,009 (원 미만 버림) → 1주
        assertEquals(1, service.maxBuyQuantityByPercent(20_019, 5_000, 50));
        assertEquals(0, service.maxBuyQuantityByPercent(10_000, 5_000, 1));
    }

    @Test
    void 비율_매수의_예산은_큰_현금에서도_넘치지_않고_버림으로_계산한다() {
        long cash = Long.MAX_VALUE / 2;
        long budget = BigInteger.valueOf(cash).multiply(BigInteger.valueOf(37))
                .divide(BigInteger.valueOf(100)).longValueExact();

        assertEquals(0, service.maxBuyQuantityByPercent(cash, budget, 37));
        assertEquals(1, service.maxBuyQuantityByPercent(cash, budget / 2, 37));
    }

    @Test
    void 비율이_1부터_100이_아니면_예외() {
        assertThrows(IllegalArgumentException.class, () -> service.maxBuyQuantityByPercent(10_000, 1_000, 0));
        assertThrows(IllegalArgumentException.class, () -> service.maxBuyQuantityByPercent(10_000, 1_000, 101));
    }

    private static void assertUnchanged(Account account, long cash) {
        assertEquals(cash, account.getCash());
        assertTrue(account.getTransactions().isEmpty());
    }
}
