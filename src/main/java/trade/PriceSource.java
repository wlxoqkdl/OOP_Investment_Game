package trade;

/** 현재 주가 조회. Market이 구현할 예정. */
@FunctionalInterface
public interface PriceSource {
    long priceOf(String code);
}
