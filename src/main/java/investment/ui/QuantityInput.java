package investment.ui;

import java.util.Objects;

/**
 * 사용자가 입력한 수량 선택.
 * EXACT는 1 이상의 수량, MAX는 quantity=0이다. MAX의 0은 '최대 수량 선택'을 뜻하며 0주 주문이 아니다.
 * 실제 MAX 수량은 콘솔이 아니라 게임 쪽 거래 계산이 결정한다.
 */
public record QuantityInput(Kind kind, long quantity) {

    public enum Kind { EXACT, MAX }

    public QuantityInput {
        Objects.requireNonNull(kind, "kind");
        if (kind == Kind.EXACT && quantity < 1) {
            throw new IllegalArgumentException("EXACT 수량은 1 이상이어야 합니다: " + quantity);
        }
        if (kind == Kind.MAX && quantity != 0) {
            throw new IllegalArgumentException("MAX 선택의 quantity는 0이어야 합니다: " + quantity);
        }
    }

    public static QuantityInput exact(long quantity) {
        return new QuantityInput(Kind.EXACT, quantity);
    }

    public static QuantityInput max() {
        return new QuantityInput(Kind.MAX, 0);
    }
}
