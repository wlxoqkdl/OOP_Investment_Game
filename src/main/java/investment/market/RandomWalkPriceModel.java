package investment.market;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/** 고정된 일간 추세와 위험군 변동성을 턴 단위로 환산하는 가격 정책. */
public final class RandomWalkPriceModel implements PriceModel {
    private static final double DAILY_DRIFT = 0.0005;
    private static final double MAX_TURN_RETURN = 0.08;
    private final int turnsPerDay;

    public RandomWalkPriceModel(int turnsPerDay) {
        if (turnsPerDay <= 0) {
            throw new IllegalArgumentException("하루 턴 수는 양수여야 합니다");
        }
        this.turnsPerDay = turnsPerDay;
    }

    @Override
    public long nextPrice(TradableAsset asset, PriceContext context) {
        Objects.requireNonNull(asset, "asset");
        Objects.requireNonNull(context, "context");
        if (asset.currentPrice() <= 0) {
            throw new IllegalArgumentException("현재가는 양수여야 합니다");
        }
        double sigma = switch (asset.riskLevel()) {
            case DEFENSIVE -> 0.01;
            case NORMAL -> 0.02;
            case GROWTH -> 0.03;
        };
        double rate = DAILY_DRIFT / turnsPerDay
                + sigma / StrictMath.sqrt(turnsPerDay) * context.gaussian();
        rate = Math.max(-MAX_TURN_RETURN, Math.min(MAX_TURN_RETURN, rate));
        // Math.round(double)의 long 최대값 포화 대신 표현 범위 초과를 명시적으로 거절한다.
        long price = BigDecimal.valueOf(asset.currentPrice()).multiply(BigDecimal.valueOf(1 + rate))
                .setScale(0, RoundingMode.HALF_UP).longValueExact();
        return Math.max(1, price);
    }
}
