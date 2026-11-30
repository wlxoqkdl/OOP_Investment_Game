package investment.market;

import java.util.Map;

/** 가격 모델 전용 입력. 전략에는 전달하지 않는다. */
public record PriceContext(Map<String, Long> previousPrices, Map<String, Long> updatedPrices,
                           double gaussian) {
    public PriceContext {
        previousPrices = Map.copyOf(previousPrices);
        updatedPrices = Map.copyOf(updatedPrices);
        if (!Double.isFinite(gaussian)
                || previousPrices.values().stream().anyMatch(price -> price <= 0)
                || updatedPrices.values().stream().anyMatch(price -> price <= 0)) {
            throw new IllegalArgumentException("양수 가격과 유한한 정규난수 값이 필요합니다");
        }
    }
}
