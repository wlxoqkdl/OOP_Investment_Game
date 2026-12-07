package investment.ui;

import java.util.Objects;

/**
 * 턴 시작 시 사람 참가자의 경쟁 현황 표시용 값. Game이 계산한 결과를 전달하며 콘솔은 순위·격차를 재계산하지 않는다.
 *
 * @param rank            최종 순위 규칙(총자산 내림차순·동점 ID 오름차순)으로 정렬한 위치(1부터)
 * @param leadingBotName  총자산이 가장 높은 봇의 이름
 * @param gapToLeadingBot 사람 총자산 − 그 봇의 총자산(양수 앞섬, 음수 뒤처짐, 0 동일)
 * @param totalAssets     사람 총자산(현금 + 보유 주식 평가액)
 * @param initialCash     초기 자금. 수익률 표시에만 쓴다
 */
public record StandingSummary(int rank, String leadingBotName, long gapToLeadingBot,
                              long totalAssets, long initialCash) {

    public StandingSummary {
        Objects.requireNonNull(leadingBotName, "leadingBotName");
        if (leadingBotName.isBlank()) {
            throw new IllegalArgumentException("leadingBotName이 비어 있습니다");
        }
        if (rank < 1) {
            throw new IllegalArgumentException("순위는 1 이상이어야 합니다: " + rank);
        }
        if (totalAssets < 0 || initialCash < 0) {
            throw new IllegalArgumentException(
                    "총자산과 초기 자금은 0 이상이어야 합니다: totalAssets=" + totalAssets + ", initialCash=" + initialCash);
        }
    }
}
