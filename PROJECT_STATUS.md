# 프로젝트 진행 현황

기준일 2026-12-03. 이 문서는 구현·검증·병합 상태를 기록합니다. 코드와 공개 계약은 [코드 가이드](docs/CODE_GUIDE.md), 확정 범위와 제출 조건은 [README](README.md)에 있습니다.

## main에 반영된 코드

- Java 21·Maven 골격, 계좌·거래, 가상 주식 6종의 시장과 가격 엔진, Random·Momentum 전략이 들어 있습니다.
- Momentum [PR #9](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/9)는 커밋 `349eafd`로 병합했습니다. 병합 전 head `bb418b4`에서 Maven `clean verify` **108개 통과, 실패·오류·생략 0**을 확인했습니다. 이 단계의 JAR 실행은 골격 출력까지입니다.
- 문서 통합 [PR #11](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/11)은 `b4ba017`, 직접 수량·MAX의 종목 검증 설명을 수정한 [PR #12](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/12)는 `c1ee097`로 병합했습니다.

## 콘솔 PR #13 검토와 보완

- 최현영의 원본 커밋 `b63fef4`는 콘솔 입출력·표시용 DTO·테스트를 구현했습니다. `7153bfd`는 프롬프트 flush와 `BufferedReader` 재사용 테스트를 보강했습니다. 원본 head의 임시 병합본에서 **176개 통과, 실패·오류·생략 0**을 확인했습니다. [콘솔 PR #13](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/13)
- 이진태의 검토·보완에서는 쓰기 또는 flush가 실패해도 입력을 읽고 순위 출력이 정상 반환하던 문제를 재현했습니다. `PrintWriter.checkError()`를 적용하고 회귀 테스트 8건을 추가했습니다. 수정 전 8건 모두 실패했고 수정 후 Maven `clean verify` **184개 통과, 실패·오류·생략 0**을 확인했습니다.
- JAR 실행은 제목과 골격 완료 문구까지 확인했습니다. 콘솔의 병합 이력은 PR #13에서 확인할 수 있습니다. `Main`·게임 루프 연결은 후속 작업입니다. [콘솔 PR #13](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/13)

## 별도 작업 중

- 로컬 `feature/player-game-loop`의 `d5b3199`에 `Player`·`HumanPlayer`·`BotPlayer`, `GameClock`, 게임 루프가 있습니다. `main`으로 병합되기 전인 작업입니다.
- 해당 로컬 작업에서 **112개 통과, 실패·오류·생략 0**을 확인했습니다. 주입된 사람 결정으로 참가자 3명의 35턴·105회 행동 기회·35회 가격 갱신을 검증했습니다. 동일 체결가, MAX, 거래 거절, EOF 중단, 마지막 갱신 후 순위도 테스트했습니다.
- 콘솔 구현과 `Main` 연결 기준은 [콘솔 계약](docs/CONSOLE_CONTRACT.md)에 있습니다. 기존 [코드 가이드 PR #10](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/10)의 활용할 내용은 문서 통합에 옮겼습니다.

## 다음 완료 기준

1. 콘솔 PR #13 병합 뒤 최신 `main`에서 로컬 게임 루프와 콘솔을 `HumanPlayer`·`Main`으로 연결합니다. JAR에서 사람 1명과 봇 2명의 첫 턴을 실행합니다.
2. 정상 매수·매도, 직접 수량·MAX, 조회와 재입력, 메뉴·종목·수량 단계의 EOF, 같은 턴 체결가를 확인합니다. 35턴을 실제 콘솔에서 끝까지 실행해 마지막 갱신 후 순위를 확인합니다.
3. 최종 소스와 README·UML·발표 PDF를 대조합니다. 양쪽 PC에서 실행을 확인하고 팀원별 기여·AI 활용 수준·코드 수정 시연을 정리합니다. 교수 저장소 소유자 URL·분반·팀 폴더를 확인합니다.

## 변경 이력과 검증 근거

| 단계 | 당시 근거 |
| --- | --- |
| 골격 | PR #1 병합 `fb6edd7`. 이전 Gradle 거래 PR #2는 PR #3으로 대체해 닫았습니다. |
| 계좌·거래 | 최현영이 개설한 PR #3은 계좌·거래 구현과 테스트 원본 `5f4b58e`, 이진태의 공통 계약·원가·수수료·MAX·매도 경계 보완 `112f95f`를 포함해 `3aaf1a1`로 병합됐습니다. 62개 테스트 및 독립 모형과 10,000회 거래 비교를 통과했습니다. PR #4에서 병합 결과를 기록했습니다. |
| 범위·시장·콘솔 계약 | PR #5에서 범위를 확정했습니다. PR #6 시장 엔진 단계에서 77개 테스트를 통과했고 PR #7에서 콘솔 계약을 공유했습니다. |
| 봇 전략 | Random PR #8 단계에서 88개, Momentum PR #9 단계에서 108개를 통과했습니다. |

이진태의 검증 환경은 Oracle Java 21.0.12.1과 IntelliJ 내장 Maven 3.9.9입니다. 변경 이력 표의 수치는 각 단계 당시 결과입니다. 이번 콘솔 브랜치 검증은 위 PR #13 항목에 기록했습니다.

삭제한 계획·규약·모듈 설명 원문은 [PR #9 병합 시점의 문서](https://github.com/wlxoqkdl/OOP_Investment_Game/tree/349eafd7147ada66bf6c82a1d7deb025cab01764/docs)에서 확인할 수 있습니다. 병합 전 리뷰도 당시 내용 그대로 남아 있습니다. [PR #1 리뷰 원문](https://github.com/wlxoqkdl/OOP_Investment_Game/blob/349eafd7147ada66bf6c82a1d7deb025cab01764/docs/reviews/PR_1_REVIEW.md) · [PR #3 리뷰 원문](https://github.com/wlxoqkdl/OOP_Investment_Game/blob/349eafd7147ada66bf6c82a1d7deb025cab01764/docs/reviews/PR_3_REVIEW.md)
