package trade;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * 보유 종목 목록. 키는 종목 코드.
 * 외부에는 수정 불가능한 복사본만 내보내므로 TradeService를 거치지 않고는 바꿀 수 없다.
 */
public class Portfolio {

    private final Map<String, Holding> holdings = new LinkedHashMap<>();

    /** 수정 불가능한 복사본. 반환된 Map이나 그 안의 Holding을 바꿔도 원본에 영향이 없다. */
    public Map<String, Holding> getHoldings() {
        Map<String, Holding> copy = new LinkedHashMap<>();
        holdings.forEach((code, holding) -> copy.put(code, holding.copy()));
        return Collections.unmodifiableMap(copy);
    }

    public Optional<Holding> getHolding(String code) {
        return Optional.ofNullable(holdings.get(code)).map(Holding::copy);
    }

    public long quantityOf(String code) {
        Holding holding = holdings.get(code);
        return holding == null ? 0 : holding.getQuantity();
    }

    void add(String code, long quantity, long price) {
        Holding holding = holdings.get(code);
        if (holding == null) {
            holdings.put(code, new Holding(code, quantity, price));
        } else {
            holding.addShares(quantity, price);
        }
    }

    /** 전량 매도하면 목록에서 제거한다. */
    void remove(String code, long quantity) {
        Holding holding = holdings.get(code);
        if (holding == null) {
            throw new InsufficientSharesException(code + " 종목을 보유하고 있지 않습니다");
        }
        holding.removeShares(quantity);
        if (holding.getQuantity() == 0) {
            holdings.remove(code);
        }
    }
}
