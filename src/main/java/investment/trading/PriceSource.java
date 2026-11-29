package investment.trading;

/**
 * 현재 주가 조회.
 * 임시 인터페이스: 이진태 담당인 시장 스냅샷 타입이 정해지면 그 타입으로 바꾸거나,
 * 시장 스냅샷이 이 인터페이스를 구현하도록 연결한다.
 */
@FunctionalInterface
public interface PriceSource {

    /** 종목의 현재가. 알 수 없는 종목이면 0 이하를 돌려준다. */
    long priceOf(String code);
}
