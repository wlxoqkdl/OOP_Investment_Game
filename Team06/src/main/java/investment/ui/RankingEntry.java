package investment.ui;

import java.util.Objects;

/** 최종 순위 표시용 값. Game이 계산·정렬한 결과를 전달하며 콘솔은 재계산하지 않는다. */
public record RankingEntry(String playerId, String playerName, long totalAssets) {

    public RankingEntry {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(playerName, "playerName");
        if (playerId.isBlank()) {
            throw new IllegalArgumentException("playerId가 비어 있습니다");
        }
        if (playerName.isBlank()) {
            throw new IllegalArgumentException("playerName이 비어 있습니다");
        }
        if (totalAssets < 0) {
            throw new IllegalArgumentException("totalAssets는 0 이상이어야 합니다: " + totalAssets);
        }
    }
}
