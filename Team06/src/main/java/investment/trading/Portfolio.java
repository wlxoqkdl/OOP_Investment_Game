package investment.trading;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 보유 종목 목록. 키는 종목 코드.
 * Account 안에서만 쓰이며, 변경은 같은 패키지에서만 할 수 있다.
 * 밖으로는 AccountState(읽기 전용 스냅샷)를 통해 보여 준다.
 */
class Portfolio {

    private final Map<String, Holding> holdings = new LinkedHashMap<>();

    long quantityOf(String code) {
        Holding holding = holdings.get(code);
        return holding == null ? 0 : holding.getQuantity();
    }

    /** 보유 순서대로의 목록. 안의 Holding은 이 패키지 밖에서 바꿀 수 없다. */
    List<Holding> holdings() {
        return List.copyOf(holdings.values());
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
            throw new IllegalArgumentException(code + " 종목을 보유하고 있지 않습니다");
        }
        holding.removeShares(quantity);
        if (holding.getQuantity() == 0) {
            holdings.remove(code);
        }
    }
}
