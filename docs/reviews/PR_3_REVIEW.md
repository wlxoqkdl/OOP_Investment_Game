# PR #3 병합 전 검증

## 최종 재검증·병합 완료

2026-12-01, head `f1b657159ad8fecf3a3afd885424d11d5d69babe`에서 clean verify(62개 통과), JAR 골격 실행, 변경 파일·공통 API·원본 이력·충돌 여부를 재확인했다. 추가로 고정 시드 20261201+bp를 사용해 수수료율 0/10/20/500/10000bp마다 2,000회씩 총 10,000회 거래를 독립 모델과 비교했다. 현금·수량·총 원가·평가손익·총자산·실패 상태 보존이 모두 일치했다. 새 병합 차단 결함은 발견하지 못했다.

사용자의 조건부 병합 승인에 따라 검증 head를 --match-head-commit으로 지정하여 병합했다. GitHub MERGED 확인, 병합 커밋 `3aaf1a18094a7effd951a43a2bee7456e38adf33`, 병합 시각 2026-12-01 22:11:18 KST. 원격·로컬 main 반영을 확인했다. 아래 최초 보류 판정은 수정 전 코드의 역사 기록이다.

독립 모델 검증 소스: [FinalMergeProbe.java](FinalMergeProbe.java). 빌드 후 `javac --release 21 -cp target/classes -d /private/tmp docs/reviews/FinalMergeProbe.java` 및 `java -cp /private/tmp:target/classes FinalMergeProbe`로 재현할 수 있다. 운영 Java 소스에 포함되는 파일은 아니다.

> 후속 상태: 아래는 수정 전 5f4b58e의 검증 기록이다. 발견 결함은 Phase 0 통합 후보에서 수정했고, 기존 48개 및 추가 14개를 합쳐 62개 테스트가 통과했다. 현재 API는 [공통 계약 v2](../SHARED_CONTRACTS.md)를 따른다. 기존 PR #3을 통합 후보로 갱신하며, 아래 '병합 보류'는 수정 전 코드에 대한 판정이다.

판정: **수정 후 재검증 필요. 현재 병합 보류 권장. 실제 merge·PR 리뷰 게시·브랜치 수정은 수행하지 않았다.**

## 대상·환경

- 확인일: 2026-11-30 (KST).
- [PR #3](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/3): OPEN, head `5f4b58e988c56166db4ffd2b11a54270fa90ad7a`.
- base는 main이 아니라 feature/project-bootstrap (`9c7443473af99383a6a51fa382a9504da93aa210`).
- GitHub: MERGEABLE / CLEAN, reviews 없음, statusCheckRollup 없음. 이는 파일 충돌이 없다는 의미이며 기능 검증 통과를 의미하지 않는다.
- Oracle Java 21.0.12.1, IntelliJ 내장 Apache Maven 3.9.9. 문서 기준 Maven 3.9.11과 패치 버전이 다르며 이번 실행 결과는 3.9.9에서 확인했다.
- 최신 원격 브랜치를 fetch하고 /private/tmp/pr3-review-au93p3o5 에 git archive로 추출했다. 작업 저장소·PR 운영 코드는 수정하지 않았다.

## PROJECT_STATUS.md 존재 여부

| 위치 | 결과 |
| --- | --- |
| origin/main @84c87a026f4091dee4ee54e38aa33cb628f1046e | 없음. 추적 파일은 .gitignore 하나 |
| origin/feature/project-bootstrap (PR #1) | 루트에 PROJECT_STATUS.md 있음 |
| origin/feature/account-trading (PR #3) | 루트에 PROJECT_STATUS.md 있음. #1에서 상속 |

실제 파일명은 PROJECT_STATUS.md이며 projectstatus.md가 아니다. #1이 main에 병합되어야 문서·pom.xml·Main·골격이 main에 들어온다. PR #3의 변경 22개 파일에는 PROJECT_STATUS.md 수정이 포함되지 않는다. 브랜치 문서는 11/14 계획을 담고 있어 최신 구현·테스트 결과를 갱신할 필요가 있다.

## 실행 결과

| 검사 | 결과 |
| --- | --- |
| 원본 PR: mvn clean verify | 성공, 기존 JUnit 48개 통과·실패 0·오류 0·생략 0, JAR 생성 |
| java -jar target/oop-investment-game-0.1.0-SNAPSHOT.jar | 종료 코드 0, 게임 제목과 골격 완료 메시지 출력 |
| 추가 회귀 테스트 6개 | 2개 통과 / 4개 실패 / 실행 오류 0 |
| 현금 오버플로 거절 후 계좌 보존 | 통과: 현금·수량·거래 내역 보존 |
| 보유분이 있는 스냅샷의 독립성·수정 불가 | 통과 |

JAR 실행은 골격 확인이다. 아직 게임 35턴 완주·4개 봇·시장 통합이 구현됐다는 의미는 아니다.

## 수정할 결함

### R1. 총 원가를 보존하지 않아 평가손익이 틀림 — 높음

[Holding.java 48~66행](https://github.com/wlxoqkdl/OOP_Investment_Game/blob/5f4b58e988c56166db4ffd2b11a54270fa90ad7a/src/main/java/investment/trading/Holding.java#L48)

평균 매입가를 정수로 절삭한 뒤 추가 매수에서 평균가×수량으로 원가를 복원한다. 부분 매도에서도 수량만 줄여 남은 총 원가의 나머지를 보존하지 않는다.

- 1원×2주, 2원×1주, 2원×1주 매수: 정확한 원가는 6원, 현재가 2원의 평가액은 8원, 수수료 제외 손익은 2원이다. 실제 profit은 4원이다.
- 3원×2주, 4원×1주 매수 후 4원에 1주 매도: Notion의 총 원가 10원에서 floor(10/3)=3원을 차감해 남은 원가는 7원, 평가액 8원, 손익 1원이다. 실제 profit은 2원이다.
- 각 사례는 repeatedPurchasesPreserveExactCost / partialSalePreservesRemainingCostRemainder에서 실패했다.

필요 수정: long 총 원가 저장, 평균가는 파생 값, 부분 매도 원가 배분·전량 매도 원가 제거. HoldingState에 원가를 노출해 조회와 전략이 동일 근거를 사용하게 한다. 총자산은 현금+현재가×수량이므로 이 결함이 그 계산을 직접 틀리게 하지는 않는다. 평가손익·원가 기록·평균가 기반 전략에는 영향을 준다.

### R2. 최대 매수 수량 계산에서 오버플로 예외 — 중간

[TradeService.java 69~81행](https://github.com/wlxoqkdl/OOP_Investment_Game/blob/5f4b58e988c56166db4ffd2b11a54270fa90ad7a/src/main/java/investment/trading/TradeService.java#L69)

maxBuyQuantity(Long.MAX_VALUE,1)은 예산·가격이 유효한 양수임에도 첫 후보의 수수료 포함 비용 덧셈에서 ArithmeticException을 던진다. 최대 가능 수량은 존재한다. 한 주씩 감소하는 방식은 큰 예산에서 반복 수도 커진다.

필요 수정: 오버플로 안전한 예산 비교와 이진 탐색. q의 비용은 예산 이하, q+1은 초과하는 두 경계를 검증한다. 기본 1,000만 원에서 곧바로 재현되는 오류는 아니며 long 경계 조건 결함이다.

### R3. 매도에 불필요한 매수 비용을 계산해 정상 매도 거절 — 중간

[TradeService.java 30~38행](https://github.com/wlxoqkdl/OOP_Investment_Game/blob/5f4b58e988c56166db4ffd2b11a54270fa90ad7a/src/main/java/investment/trading/TradeService.java#L30)

BUY/SELL을 구분하기 전에 amount+fee를 계산한다. SELL은 amount-fee만 필요하지만 전자의 오버플로로 AMOUNT_TOO_LARGE가 된다.

재현: 현금 2원에서 가격 1원 종목 1주 매수(수수료 1원) → 현금 0원·1주 보유. 가격을 Long.MAX_VALUE-1로 변경 후 1주 매도하면 수수료 차감 후 입금액은 long 범위인데 거래가 거절된다.

필요 수정: 매수 비용 덧셈은 BUY 분기에서만 계산하고, SELL은 순입금액과 변경 후 현금의 오버플로를 따로 검사한다. 이 또한 기본 시연 범위를 넘어선 경계 조건이다.

## 구조·누락 확인

| 항목 | 분류·조치 |
| --- | --- |
| Account·Portfolio·Holding, 주문·기록·결과, 수수료, 조회 DTO, 단위 테스트 | 이번 PR의 핵심 구조 존재 |
| cash/portfolio/history 순차 변경 | 구조만으로 결함으로 단정하지 않음. 예상 실패 사전 검사와 상태 보존 경로 확인. 추가 현금 오버플로 회귀도 통과 |
| GameConfig 수수료 주입 | 미구현. 고정 10bp를 설정 기반으로 바꾸고 20bp 회귀 추가 필요 |
| PriceSource | 임시 연결점. 통합 시 동일 턴 불변 시세 고정 필요. 현재 미등록 코드와 잘못된 가격을 구분하지 못함 |
| 수량 0 이하 | 생성자 예외로 거절됨. 빠진 검증은 아니지만 사람 재입력/봇 HOLD의 경계 처리가 아직 없음 |
| ConservativeStrategy·AggressiveStrategy 및 전략 테스트 | 현영님 전체 담당 중 미구현. PR #3은 계좌·거래 모듈이므로 이들 부재만으로 거래 PR 결함으로 판정하지 않음 |
| 시장·게임·전략·35턴 통합 | 후속 작업. 이번 단위 테스트 통과로 전체 프로젝트 완료를 표시하면 안 됨 |
| 이름 차이(FILLED/OrderType/AccountState) | 이름만으로 병합 차단 사유 아님. 기존 API 재사용 권장안을 따르되 실제 계약은 문서에 반영 |

Notion 기준 참조: [개발 기준안 D-01/D-08/D-16](https://app.notion.com/p/418d3bc4b0858101a21bc1286872a1f0), [테스트 TEST-TRADE-002/TEST-FEE-006](https://app.notion.com/p/418d3bc4b08581db9e28ff9c9e2e5fb6).

## 병합 판단과 다음 조치

1. R1~R3 수정과 회귀 테스트 통과 후 재검증한다. R2/R3는 극단값 조건이지만 코드 수정 지점이 작고 합의된 long 안전성 범위이므로 함께 해결하는 것을 권장한다.
2. 수수료 주입과 아직 연결할 수 없는 시장·전략 작업은 완료 범위를 명시해 관리한다. 공개 계약을 바꾸면 양쪽 테스트와 문서를 같이 갱신한다.
3. #1을 먼저 검토·병합해 main에 골격과 PROJECT_STATUS.md를 반영한다.
4. #3을 최신 main에 맞추고 base를 main으로 변경, diff에 거래 변경만 남는지 확인한 후 Maven verify·콘솔 실행과 작성자 외 리뷰를 완료한다.
5. 실제 결과를 PROJECT_STATUS.md에 기록한다. #2는 #3의 이전 구현이므로 중복 병합하지 않는다.

## 재현용 테스트

동봉한 Pr3ReviewRegressionTest.java는 리뷰용 파일이다. PR #3 checkout의 src/test/java/investment/trading/에 복사한 뒤 실행한다. 현재 버전에서 실패하도록 작성된 결함 회귀이며 자동으로 운영 프로젝트에 포함하지 않았다.

이번 실행 명령:

```sh
"/Applications/IntelliJ IDEA CE.app/Contents/plugins/maven/lib/maven3/bin/mvn" -Dmaven.repo.local=/private/tmp/investment-review-m2 clean verify
java -jar target/oop-investment-game-0.1.0-SNAPSHOT.jar
# 리뷰용 테스트 복사 후
"/Applications/IntelliJ IDEA CE.app/Contents/plugins/maven/lib/maven3/bin/mvn" -o -B -Dmaven.repo.local=/private/tmp/investment-review-m2 -Dtest=Pr3ReviewRegressionTest test
```
