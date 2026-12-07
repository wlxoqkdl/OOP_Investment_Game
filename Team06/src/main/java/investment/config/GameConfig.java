package investment.config;

/** 게임 조립 시 계좌·거래·시장에 전달하는 공통 설정. */
public record GameConfig(long initialCash, int days, int turnsPerDay, int feeBasisPoints,
                         long marketSeed, long botSeedBase, boolean newsEnabled) {
    public GameConfig {
        if (initialCash < 0 || days <= 0 || turnsPerDay <= 0) {
            throw new IllegalArgumentException("자금은 0 이상, 일수와 하루 턴 수는 양수여야 합니다");
        }
        if (feeBasisPoints < 0 || feeBasisPoints > 10_000) {
            throw new IllegalArgumentException("수수료는 0~10000bp여야 합니다");
        }
        Math.multiplyExact(days, turnsPerDay);
    }

    public static GameConfig defaults() {
        return new GameConfig(10_000_000, 5, 7, 10, 20261114L, 20261115L, false);
    }

    public int totalTurns() {
        return Math.multiplyExact(days, turnsPerDay);
    }

    public GameConfig withDays(int days) {
        return new GameConfig(initialCash, days, turnsPerDay, feeBasisPoints,
                marketSeed, botSeedBase, newsEnabled);
    }
}
