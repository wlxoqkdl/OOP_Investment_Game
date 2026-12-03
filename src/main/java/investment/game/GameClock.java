package investment.game;

/** 화면에 표시할 1부터 시작하는 게임 진행 시각. */
public record GameClock(int turn, int turnsPerDay) {
    public GameClock {
        if (turn < 1 || turnsPerDay < 1) {
            throw new IllegalArgumentException("턴 번호와 하루 턴 수는 양수여야 합니다");
        }
    }

    public int day() {
        return (turn - 1) / turnsPerDay + 1;
    }

    public int turnInDay() {
        return (turn - 1) % turnsPerDay + 1;
    }
}
