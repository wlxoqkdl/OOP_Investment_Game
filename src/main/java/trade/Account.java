package trade;

/**
 * 플레이어의 현금 계좌. 외부에서는 잔고 조회만 가능하고,
 * 입출금은 같은 패키지의 TradeService만 수행한다.
 */
public class Account {

    private long cash;

    public Account() {
        this(GameConfig.INITIAL_CASH);
    }

    public Account(long initialCash) {
        if (initialCash < 0) {
            throw new IllegalArgumentException("초기 현금은 음수일 수 없습니다: " + initialCash);
        }
        this.cash = initialCash;
    }

    public long getCash() {
        return cash;
    }

    void deposit(long amount) {
        requirePositive(amount);
        cash = Math.addExact(cash, amount);
    }

    void withdraw(long amount) {
        requirePositive(amount);
        if (amount > cash) {
            throw new InsufficientFundsException(
                    "잔고 부족: 필요 " + amount + "원, 보유 " + cash + "원");
        }
        cash -= amount;
    }

    private static void requirePositive(long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("금액은 0보다 커야 합니다: " + amount);
        }
    }
}
