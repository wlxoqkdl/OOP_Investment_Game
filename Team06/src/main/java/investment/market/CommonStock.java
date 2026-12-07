package investment.market;

import java.util.Objects;
import java.util.OptionalLong;

/** 종목 상태 값. 가격 계산을 하지 않으며 갱신 시 새 값으로 교체된다. */
public record CommonStock(String code, String name, RiskLevel riskLevel,
                          long currentPrice, OptionalLong previousPrice) implements TradableAsset {
    public CommonStock {
        Objects.requireNonNull(name, "name");
        // 시세 데이터와 같은 코드·가격·분류 불변식을 적용한다.
        new QuoteSnapshot(code, currentPrice, previousPrice, AssetType.COMMON_STOCK, riskLevel);
        if (name.isBlank()) {
            throw new IllegalArgumentException("종목 이름이 필요합니다");
        }
    }

    public CommonStock(String code, String name, RiskLevel riskLevel, long currentPrice) {
        this(code, name, riskLevel, currentPrice, OptionalLong.empty());
    }

    CommonStock withPrice(long price) {
        return new CommonStock(code, name, riskLevel, price, OptionalLong.of(currentPrice));
    }

    public QuoteSnapshot snapshot() {
        return new QuoteSnapshot(code, currentPrice, previousPrice, AssetType.COMMON_STOCK, riskLevel);
    }
}
