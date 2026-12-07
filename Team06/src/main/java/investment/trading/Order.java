package investment.trading;

/**
 * 매수·매도 주문서. 만들 때 형식을 검사한다.
 * 잔고나 보유량처럼 계좌 상태에 따라 달라지는 검사는 TradeService가 한다.
 */
public record Order(OrderType type, String code, long quantity) {

    public Order {
        if (type == null) {
            throw new InvalidOrderException("주문 종류가 없습니다");
        }
        if (code == null || code.isBlank()) {
            throw new InvalidOrderException("종목 코드가 비어 있습니다");
        }
        if (quantity <= 0) {
            throw new InvalidOrderException("수량은 0보다 커야 합니다: " + quantity);
        }
    }
}
