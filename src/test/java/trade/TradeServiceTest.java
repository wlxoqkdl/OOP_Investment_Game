package trade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.HashMap;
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

    @Test
    void 정상_매수_매도_후_현금과_보유_수량이_함께_바뀐다() {
        Account account = new Account(10_000_000);
        Portfolio portfolio = new Portfolio();

        prices.put("AAA", 50_000L);
        Transaction buy = service.execute(account, portfolio, new Order(OrderType.BUY, "AAA", 10));
        // 500,000 + 수수료 500
        assertEquals(9_499_500, account.getCash());
        assertEquals(10, portfolio.quantityOf("AAA"));
        assertEquals(new Transaction(OrderType.BUY, "AAA", 10, 50_000, 500), buy);
        assertEquals(-500_500, buy.cashChange());

        prices.put("AAA", 60_000L);
        Transaction sell = service.execute(account, portfolio, new Order(OrderType.SELL, "AAA", 4));
        // 240,000 - 수수료 240 = 239,760
        assertEquals(9_739_260, account.getCash());
        assertEquals(6, portfolio.quantityOf("AAA"));
        assertEquals(new Transaction(OrderType.SELL, "AAA", 4, 60_000, 240), sell);
        assertEquals(239_760, sell.cashChange());
        assertEquals(50_000, portfolio.getHolding("AAA").orElseThrow().getAveragePrice());
    }

    @Test
    void 현금보다_비싸게_매수하면_예외이고_현금과_보유량이_그대로다() {
        Account account = new Account(10_000);
        Portfolio portfolio = new Portfolio();
        portfolio.add("BBB", 3, 1_000);
        prices.put("AAA", 20_000L);

        assertThrows(InsufficientFundsException.class,
                () -> service.execute(account, portfolio, new Order(OrderType.BUY, "AAA", 1)));

        assertEquals(10_000, account.getCash());
        assertEquals(0, portfolio.quantityOf("AAA"));
        assertEquals(3, portfolio.quantityOf("BBB"));
        assertEquals(1, portfolio.getHoldings().size());
    }

    @Test
    void 수수료_때문에_현금이_모자라도_예외이고_변화가_없다() {
        Account account = new Account(10_000);
        Portfolio portfolio = new Portfolio();
        prices.put("AAA", 5_000L);

        // 10,000 + 수수료 10 > 10,000
        assertThrows(InsufficientFundsException.class,
                () -> service.execute(account, portfolio, new Order(OrderType.BUY, "AAA", 2)));

        assertEquals(10_000, account.getCash());
        assertEquals(0, portfolio.quantityOf("AAA"));
    }

    @Test
    void 보유량보다_많이_매도하면_예외이고_변화가_없다() {
        Account account = new Account(10_000);
        Portfolio portfolio = new Portfolio();
        portfolio.add("AAA", 5, 1_000);
        prices.put("AAA", 1_000L);

        assertThrows(InsufficientSharesException.class,
                () -> service.execute(account, portfolio, new Order(OrderType.SELL, "AAA", 6)));

        assertEquals(10_000, account.getCash());
        assertEquals(5, portfolio.quantityOf("AAA"));
        assertEquals(1_000, portfolio.getHolding("AAA").orElseThrow().getAveragePrice());
    }

    @Test
    void 보유하지_않은_종목을_매도하면_예외() {
        Account account = new Account(10_000);
        Portfolio portfolio = new Portfolio();
        prices.put("AAA", 1_000L);

        assertThrows(InsufficientSharesException.class,
                () -> service.execute(account, portfolio, new Order(OrderType.SELL, "AAA", 1)));
        assertEquals(10_000, account.getCash());
    }

    @Test
    void 가격이_0_이하면_예외이고_변화가_없다() {
        Account account = new Account(10_000);
        Portfolio portfolio = new Portfolio();

        assertThrows(InvalidOrderException.class,
                () -> service.execute(account, portfolio, new Order(OrderType.BUY, "NONE", 1)));
        assertEquals(10_000, account.getCash());
        assertEquals(0, portfolio.getHoldings().size());
    }

    @Test
    void 추가_매수하면_평균_매입가가_갱신된다() {
        Account account = new Account(10_000_000);
        Portfolio portfolio = new Portfolio();

        prices.put("AAA", 10_000L);
        service.execute(account, portfolio, new Order(OrderType.BUY, "AAA", 10));
        prices.put("AAA", 13_000L);
        service.execute(account, portfolio, new Order(OrderType.BUY, "AAA", 20));

        Holding holding = portfolio.getHolding("AAA").orElseThrow();
        assertEquals(30, holding.getQuantity());
        assertEquals(12_000, holding.getAveragePrice());   // (100,000 + 260,000) / 30
    }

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
    void 최대_수량은_실제로_살_수_있는_수량과_일치한다() {
        long[] priceCases = {1, 7, 999, 1_000, 1_001, 5_000, 123_457};
        long[] cashCases = {1, 1_000, 1_001, 10_000, 99_999, 1_000_000, GameConfig.INITIAL_CASH};
        for (long price : priceCases) {
            for (long cash : cashCases) {
                long q = service.maxBuyQuantity(cash, price);
                long cost = price * q + GameConfig.feeOf(price * q);
                long nextCost = price * (q + 1) + GameConfig.feeOf(price * (q + 1));
                String msg = "cash=" + cash + ", price=" + price + ", q=" + q;
                assertEquals(true, cost <= cash, msg);
                assertEquals(true, nextCost > cash, msg);
            }
        }
    }

    @Test
    void maxBuyQuantity로_구한_수량은_실제로_매수된다() {
        Account account = new Account(10_000);
        Portfolio portfolio = new Portfolio();
        prices.put("AAA", 3_333L);

        long q = service.maxBuyQuantity(account.getCash(), 3_333);
        service.execute(account, portfolio, new Order(OrderType.BUY, "AAA", q));

        assertEquals(q, portfolio.quantityOf("AAA"));
        assertThrows(InsufficientFundsException.class,
                () -> service.execute(account, portfolio, new Order(OrderType.BUY, "AAA", 1)));
    }
}
