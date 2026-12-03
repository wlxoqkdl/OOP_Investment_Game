package investment.ui;

import java.util.Optional;

/** 콘솔 메뉴. 번호와 값은 콘솔 계약(docs/CONSOLE_CONTRACT.md 3절)으로 고정한다. */
public enum MenuAction {
    QUOTES(1, "시세 조회"),
    ACCOUNT(2, "자산 조회"),
    HISTORY(3, "거래 내역"),
    BUY(4, "매수"),
    SELL(5, "매도"),
    HOLD(6, "관망");

    private final int number;
    private final String label;

    MenuAction(int number, String label) {
        this.number = number;
        this.label = label;
    }

    public int number() {
        return number;
    }

    public String label() {
        return label;
    }

    /** 1~6에 대응하는 메뉴. 범위 밖이면 비어 있다. */
    public static Optional<MenuAction> fromNumber(int number) {
        for (MenuAction action : values()) {
            if (action.number == number) {
                return Optional.of(action);
            }
        }
        return Optional.empty();
    }
}
