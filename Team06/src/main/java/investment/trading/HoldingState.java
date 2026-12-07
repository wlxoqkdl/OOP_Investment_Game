package investment.trading;

/**
 * 한 종목 보유 정보의 읽기 전용 스냅샷.
 *
 * @param averagePrice 수수료를 제외한 평균 매입가 (원 미만 버림)
 * @param currentPrice 스냅샷을 만든 시점의 현재가
 * @param marketValue  현재가 × 수량
 * @param profit       평가액 - 남은 총 매입 원가 (수수료 제외)
 * @param totalCost    남은 총 매입 원가, 절삭 평균가로 복원하지 않는다
 */
public record HoldingState(String code, long quantity, long averagePrice,
                           long currentPrice, long marketValue, long profit, long totalCost) {

    /** 기존 호출 호환용. 정확한 원가는 평가액과 수수료 제외 손익의 차이다. */
    public HoldingState(String code, long quantity, long averagePrice,
                        long currentPrice, long marketValue, long profit) {
        this(code, quantity, averagePrice, currentPrice, marketValue, profit,
                Math.subtractExact(marketValue, profit));
    }
}
