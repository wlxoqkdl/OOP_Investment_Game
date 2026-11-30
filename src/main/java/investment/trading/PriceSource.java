package investment.trading;

/**
 * 현재 주가 조회.
 * 한 턴 동안 불변인 MarketSnapshot.asPriceSource()를 주입한다.
 */
@FunctionalInterface
public interface PriceSource {

    /** 종목의 현재가. 미등록 코드의 기본 반환값은 0이다. */
    long priceOf(String code);

    /** 레거시 람다는 0을 미등록 코드로 취급한다. 등록 목록이 있으면 반드시 재정의한다. */
    default boolean containsSymbol(String code) {
        return priceOf(code) != 0;
    }
}
