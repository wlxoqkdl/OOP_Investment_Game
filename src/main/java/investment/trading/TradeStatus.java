package investment.trading;

/** 거래 처리 결과의 종류. FILLED만 성공이고 나머지는 계좌가 바뀌지 않은 거절이다. */
public enum TradeStatus {
    /** 체결됨 */
    FILLED,
    /** 수수료를 포함한 매수 금액보다 현금이 적음 */
    INSUFFICIENT_FUNDS,
    /** 매도 수량보다 보유 수량이 적음 */
    INSUFFICIENT_SHARES,
    /** 가격이 0 이하이거나 시세를 알 수 없는 종목 */
    INVALID_PRICE,
    /** 주문 금액이 계산 범위를 넘음 */
    AMOUNT_TOO_LARGE
}
