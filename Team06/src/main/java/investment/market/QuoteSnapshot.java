package investment.market;

import java.util.Objects;
import java.util.OptionalLong;

/** 직전 가격이 없는 최초 턴은 OptionalLong.empty(). 가격은 원 단위다. */
public record QuoteSnapshot(String code, long currentPrice, OptionalLong previousPrice,
                            AssetType assetType, RiskLevel riskLevel) {
    public QuoteSnapshot {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(previousPrice, "previousPrice");
        Objects.requireNonNull(assetType, "assetType");
        Objects.requireNonNull(riskLevel, "riskLevel");
        if (code.isBlank() || currentPrice <= 0
                || (previousPrice.isPresent() && previousPrice.getAsLong() <= 0)) {
            throw new IllegalArgumentException("종목 코드와 양수 가격이 필요합니다");
        }
    }
}
