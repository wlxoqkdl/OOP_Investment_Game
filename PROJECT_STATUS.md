# 프로젝트 진행 현황

기준일 2026-12-05. 이 문서는 구현·검증·병합 상태를 기록합니다. 코드와 공개 계약은 [코드 가이드](docs/CODE_GUIDE.md), 확정 범위와 제출 조건은 [README](README.md)에 있습니다.

## main에 반영된 코드

- Java 21·Maven 골격, 계좌·거래, 가상 주식 6종의 시장과 가격 엔진, Random·Momentum 전략이 들어 있습니다.
- Momentum [PR #9](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/9)는 커밋 `349eafd`로 병합했습니다. 병합 전 head `bb418b4`에서 Maven `clean verify` **108개 통과, 실패·오류·생략 0**을 확인했습니다. 이 단계의 JAR 실행은 골격 출력까지입니다.
- 문서 통합 [PR #11](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/11)은 `b4ba017`, 직접 수량·MAX의 종목 검증 설명을 수정한 [PR #12](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/12)는 `c1ee097`로 병합했습니다.
- 콘솔 [PR #13](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/13)은 `6a3207f`로 병합했습니다. 최현영 원본 두 커밋과 이진태의 보완 커밋 `65d78b5`가 각각 이력에 남아 있습니다.

## 콘솔 PR #13 검토와 보완

- 최현영의 원본 커밋 `b63fef4`는 콘솔 입출력·표시용 DTO·테스트를 구현했습니다. `7153bfd`는 프롬프트 flush와 `BufferedReader` 재사용 테스트를 보강했습니다. 원본 head의 임시 병합본에서 **176개 통과, 실패·오류·생략 0**을 확인했습니다. [콘솔 PR #13](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/13)
- 이진태의 검토·보완에서는 쓰기 또는 flush가 실패해도 입력을 읽고 순위 출력이 정상 반환하던 문제를 재현했습니다. `PrintWriter.checkError()`를 적용하고 회귀 테스트 8건을 추가했습니다. 수정 전 8건 모두 실패했고 수정 후 Maven `clean verify` **184개 통과, 실패·오류·생략 0**을 확인했습니다.
- PR #13 병합 커밋에서 184개 테스트가 다시 통과했고, 당시 JAR는 제목과 골격 완료 문구를 출력했습니다.

## 로컬 게임 통합

- `feature/console-game`은 병합 커밋 `6a3207f`에서 시작했습니다. 기존 로컬 커밋 `d5b3199`의 참가자·게임 루프와 테스트를 가져오고 `Main`과 `ConsoleDecisionSource`를 연결했습니다. 통합 브랜치 검토와 병합이 남아 있습니다.
- `mvn clean verify`에서 **192개 통과, 실패·오류·생략 0**을 확인했습니다. `GameTest`는 35턴·105회 행동 기회·35회 가격 갱신, 동일 턴 체결가와 마지막 가격 기준 순위를 검증합니다.
- macOS에서 패키징한 JAR에 테스트 입력을 넣어 첫 턴 조회·직접 매수 후 2턴 진입, 잘못된 입력과 주문 거절 후 재시도, 수수료를 포함한 MAX 매수·전량 매도, 메뉴·종목·수량 단계의 EOF를 확인했습니다. 35턴 시나리오는 참가자 3명의 최종 순위를 표시하고 정상 종료했습니다.

## 콘솔 UX 보완

- 최현영의 `feature/console-ux`는 `feature/console-game`의 `997c50b` 위에서 시작했습니다. 턴 시작 시 직전 체결(`[지난 턴]`)·시세·한 줄 자산 요약 자동 표시, 수량 입력 전 `[주문 정보]` 안내(`6e24c70`), 콘솔 직접 입력 시 턴마다 화면 지우기(`1fd6579`), 한 줄 메뉴(`96607bc`)를 추가했습니다.
- Windows 11·OpenJDK 21.0.2·IntelliJ 내장 Maven 3.9.16에서 `mvn clean verify` **203개 통과, 실패·오류·생략 0**을 확인했습니다.
- 패키징한 JAR에 리다이렉트 입력을 넣어 턴 요약, 매수 `[주문 정보]`의 최대 매수 가능 수량, 매도 MAX 전량 매도, 다음 턴의 `[지난 턴]` 재표시, EOF 종료를 확인했습니다. 리다이렉트 실행에서는 화면을 지우지 않습니다. Windows 콘솔에서 직접 입력할 때의 `cls` 동작은 아직 수동 확인이 남아 있습니다.
- 이후 가독성 보완으로 턴 머리글을 `====` 두 줄로 감싸고, 각 구역·메뉴·체결 결과 앞에 빈 줄을 넣었습니다. 입력 프롬프트 앞에는 `▶ ` 표시를 붙였습니다. 형식 회귀 테스트 2건을 추가해 `mvn test` **205개 통과, 실패·오류·생략 0**을 확인했습니다.
- 종목을 `DEF01 한빛생활`처럼 코드와 회사 이름으로 표시하고, 매수·매도에서 회사 이름 입력도 받도록 했습니다. 이름 표는 `Main`이 `StockCatalog`에서 만들어 `ConsoleView`에 넘기며 시장·거래 코드는 바꾸지 않았습니다. 출력 형식 변화에 맞춰 이진태가 작성한 `MainTest`의 시세·거래 내역 기대 문구 3곳에 회사 이름을 넣었고, 이름 입력·표시 테스트 3건을 추가했습니다. 이전 JAR가 실행 중인 게임 창에서 잠겨 `clean`은 실패했고, `clean` 없이 `mvn verify` **208개 통과, 실패·오류·생략 0**과 JAR 재패키징을 확인했습니다.

## 발표 데모 모드

- `feature/demo-mode`는 `feature/console-ux`(PR #15) 위에서 시작했습니다. `--demo` 실행 옵션으로 같은 시드·하루 턴 수의 1일 7턴만 진행하고, 시연 대본 `demo/demo-input.txt`와 안내 [demo/README.md](demo/README.md)를 추가했습니다. 시장·거래·게임 코드는 바꾸지 않았습니다.
- 데모 7턴 완주·일반 실행의 데모 안내 미표시·대본 재생 결과(플레이어 1위 10,131,999원) 테스트 3건을 추가했습니다. 이전 JAR가 열린 게임 창에서 잠겨 `clean`은 실패했고, `clean` 없이 `mvn verify` **211개 통과, 실패·오류·생략 0**과 JAR 재패키징을 확인했습니다. JAR에서 `--demo` 대본 재생과 잘못된 옵션의 종료 코드 2를 확인했습니다.

## 다음 완료 기준

1. 게임 통합 브랜치와 콘솔 UX 브랜치를 검토하고 PR로 `main`에 반영합니다.
2. 팀원 두 PC에서 병합된 JAR를 실행해 메뉴 표시, 정상 매매, 잘못된 입력 후 복구와 최종 순위 시연을 확인합니다.
3. 최종 소스와 README·UML·발표 PDF를 대조합니다. 팀원별 기여·AI 활용 수준·코드 수정 시연을 정리하고 교수 저장소 소유자 URL·분반·팀 폴더를 확인합니다.

## 변경 이력과 검증 근거

| 단계 | 당시 근거 |
| --- | --- |
| 골격 | PR #1 병합 `fb6edd7`. 이전 Gradle 거래 PR #2는 PR #3으로 대체해 닫았습니다. |
| 계좌·거래 | 최현영이 개설한 PR #3은 계좌·거래 구현과 테스트 원본 `5f4b58e`, 이진태의 공통 계약·원가·수수료·MAX·매도 경계 보완 `112f95f`를 포함해 `3aaf1a1`로 병합됐습니다. 62개 테스트 및 독립 모형과 10,000회 거래 비교를 통과했습니다. PR #4에서 병합 결과를 기록했습니다. |
| 범위·시장·콘솔 계약 | PR #5에서 범위를 확정했습니다. PR #6 시장 엔진 단계에서 77개 테스트를 통과했고 PR #7에서 콘솔 계약을 공유했습니다. |
| 봇 전략 | Random PR #8 단계에서 88개, Momentum PR #9 단계에서 108개를 통과했습니다. |

이진태의 검증 환경은 Oracle Java 21.0.12.1과 IntelliJ 내장 Maven 3.9.9입니다. 변경 이력 표의 수치는 각 단계 당시 결과입니다.

삭제한 계획·규약·모듈 설명 원문은 [PR #9 병합 시점의 문서](https://github.com/wlxoqkdl/OOP_Investment_Game/tree/349eafd7147ada66bf6c82a1d7deb025cab01764/docs)에서 확인할 수 있습니다. 병합 전 리뷰도 당시 내용 그대로 남아 있습니다. [PR #1 리뷰 원문](https://github.com/wlxoqkdl/OOP_Investment_Game/blob/349eafd7147ada66bf6c82a1d7deb025cab01764/docs/reviews/PR_1_REVIEW.md) · [PR #3 리뷰 원문](https://github.com/wlxoqkdl/OOP_Investment_Game/blob/349eafd7147ada66bf6c82a1d7deb025cab01764/docs/reviews/PR_3_REVIEW.md)
