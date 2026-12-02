package investment.market;

/** 가격 모델에 필요한 읽기 전용 상품 정보. 상태 변경은 Market이 담당한다. */
public interface TradableAsset {
    String code();
    long currentPrice();
    RiskLevel riskLevel();
}
