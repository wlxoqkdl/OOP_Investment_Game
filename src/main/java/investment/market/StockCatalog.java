package investment.market;

import java.util.List;

/** 실제 시장과 무관한 게임용 가상 종목. 위험군별 두 종목을 제공한다. */
public final class StockCatalog {
    private StockCatalog() {
    }

    public static List<CommonStock> standardStocks() {
        return List.of(
                new CommonStock("DEF01", "한빛생활", RiskLevel.DEFENSIVE, 10_000),
                new CommonStock("DEF02", "푸른식품", RiskLevel.DEFENSIVE, 20_000),
                new CommonStock("NOR01", "중앙산업", RiskLevel.NORMAL, 30_000),
                new CommonStock("NOR02", "미래물류", RiskLevel.NORMAL, 40_000),
                new CommonStock("GRO01", "새봄테크", RiskLevel.GROWTH, 50_000),
                new CommonStock("GRO02", "도약바이오", RiskLevel.GROWTH, 25_000));
    }
}
