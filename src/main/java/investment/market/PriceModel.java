package investment.market;

/** 다음 가격만 계산한다. 종목·시장·계좌 상태를 변경하지 않는다. */
@FunctionalInterface
public interface PriceModel {
    long nextPrice(TradableAsset asset, PriceContext context);
}
