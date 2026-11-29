package investment.trading;

/**
 * 한 종목 보유 정보의 읽기 전용 스냅샷.
 *
 * @param averagePrice 수수료를 제외한 평균 매입가 (원 미만 버림)
 * @param currentPrice 스냅샷을 만든 시점의 현재가
 * @param marketValue  현재가 × 수량
 * @param profit       (현재가 - 평균 매입가) × 수량
 */
public record HoldingState(String code, long quantity, long averagePrice,
                           long currentPrice, long marketValue, long profit) {
}
