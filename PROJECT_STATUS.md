# 프로젝트 진행 현황

기준일: 2026-12-02. 통합 기준: `main`, 시장 엔진 PR #6 병합 커밋 `180a3dc`.

## 현재 main과 Momentum 전략 작업

코드 이해 문서: [CODE_GUIDE.md](docs/CODE_GUIDE.md)를 현재 Momentum 후보 소스 기준으로 작성했다. 클래스·메소드·실제 호출·설계 이유·수정 연습과 미구현 상속/게임을 구분한다. 이후 구조 변경 시 CODE_GUIDE를 같은 PR에서 갱신하고 진행·검증은 이 PROJECT_STATUS에 별도로 기록한다. 이번 문서 작업은 운영 코드·테스트 실행 결과를 바꾸지 않는다.

- main 반영 완료: PR #1 골격, #3 거래/공통 계약, #4 병합 기록, #5 축소 범위, #6 시장 엔진, #7 콘솔 계약, #8 Random 전략(`5f63134`). #2는 이전 중복 PR로 CLOSED다.
- 현영님 콘솔 계약·메소드·Claude CLI 프롬프트는 main에 공유됐다. 콘솔 실제 구현·테스트 완료를 가정하지 않는다.
- feature/momentum-strategy에서 MomentumStrategy와 테스트 20개를 추가했다. 전체 **108개 통과**, 실패·오류·생략 0. Momentum은 아직 main 병합 전이다.
- Momentum: -1% 이하 보유분 50% 올림 매도 우선, 매도 없으면 +1% 이상 최고 상승 종목에 현금 20% 예산·매수 후 해당 종목 비중 40% 제한.
- 수수료 차감 후 총자산으로 비중을 검사하고 ±1%·상승률 순위는 정수 비교한다. 500개 조건의 독립 전수 수량 검산과 두 전략의 35회 시장 연결 테스트를 통과했다.
- 기존 시장·거래·설정·콘솔 API는 변경하지 않았다. 다음은 전략 통합과 Player/HumanPlayer/BotPlayer·GameClock·게임 루프 구현이다.
- API·후보 선택·정량 검증: [전략 문서](docs/STRATEGIES.md). 아직 사람 포함 105회 행동 완주는 미구현이다.


## Phase 1 시장·가격 엔진 구현

협업 후속 배정: 진태님은 핵심 전략·참가자·게임·통합, 현영님은 콘솔 입출력·콘솔 DTO·관련 테스트를 담당한다. [콘솔 계약 및 Claude CLI 프롬프트](docs/CONSOLE_CONTRACT.md)를 작성했으며 콘솔 코드 자체는 아직 미구현이다. 기존 DTO만 사용해 시장 PR #6 병합 전에도 병행 구현 가능하다.

[PR #6](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/6)은 재검증 77개 테스트·JAR 실행 통과 후 main에 병합했다. 병합 커밋은 `180a3dc14ca1db633dec6b8c6c27d213544e7d3b`이다. 기존 PR #1/#3/#4/#5와 함께 시장 엔진도 main에 반영됐다.

- TradableAsset 읽기 전용 인터페이스·CommonStock 불변 종목·PriceModel·RandomWalkPriceModel·Market·StockCatalog 추가.
- 가상 일반 주식 6종(방어/일반/성장 각 2종), GameConfig의 하루 턴 수·시장 시드 사용, 코드순 갱신.
- ±8% 수익률 제한·1원 하한·원 단위 반올림·long 초과 거절, 직전 가격 보관.
- 전체 계산 후 상태 교체, 오류 시 가격·턴 부분 반영 방지·동일 난수 입력 재시도.
- 기존 MarketSnapshot/PriceSource/AccountState/TradeService API와 연결. 기존 거래·설정 코드 및 pom.xml 변경 없음.
- clean verify **77개 통과(기존 62+시장/가격 15), 실패·오류·생략 0**. 같은 시드 35회 갱신·스냅샷 독립성·3계좌 동일 체결가·갱신 후 평가 검증.
- JAR는 아직 골격 메시지를 출력한다. 실제 게임 루프·봇 전략·105회 행동 완주는 미구현이다.
- 상세 API·가상 종목·정량 근거는 [시장 엔진 문서](docs/MARKET_ENGINE.md), 테스트는 src/test/java/investment/market/에 있다.


## 개발 범위 축소 확정 — 2026-12-02

사용자 승인으로 [SCOPE.md](docs/SCOPE.md)를 최종 범위로 정했다. 원래 계획으로 복귀하지 않고 현재 축소안과 최소 메뉴를 유지한다. 제외는 연기가 아니라 이번 프로젝트에서 구현하지 않는다는 뜻이다.

- 필수: 콘솔·일반 주식 6종·사람 1명＋Random/Momentum 봇 2명·5일/35턴·직접 수량/MAX·현물 매매/HOLD·수수료·조회/기록/순위·오류 처리.
- 수용: 3명·105회 행동 기회·가격 갱신 35회, 같은 턴 동일 시세·마지막 갱신 후 결산.
- 제외: ETF/레버리지·12종목·70턴 제공·Conservative/Aggressive·비율 주문 메뉴·뉴스·가격 전체 이력/차트·GUI·Gemini·저장/불러오기·외부 시세. 선물·증거금·강제청산 제외 유지.
- 기존 10일 설정·비율 계산 함수·ETF enum·62개 회귀는 보존한다. 운영 Java 소스는 이번 문서 변경에서 수정하지 않았다.
- OOP 실제 적용·코드 설명/수정·최종 UML/README/PDF·AI 활용/실제 기여 기록은 필수다. 사용자 제공 마감은 12/8 22:00 KST, 제출은 2026-OOP에 Fork & PR. 정확한 소유자/분반/팀 번호는 미확인.
- Notion 요구사항·테스트·기획·프로젝트 홈·의사결정·관련 기준 문서에 반영했다. 일정 DB 행은 수정하지 않았으며 상충하는 과거 일정은 구현 약속이 아니다.


## 최종 병합·재검증 완료

- 2026-12-01 22:11:18 KST, [PR #3](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/3)을 main에 병합했다. 병합 커밋은 `3aaf1a18094a7effd951a43a2bee7456e38adf33`이다.
- 검증 head `f1b657159ad8fecf3a3afd885424d11d5d69babe`를 지정해 병합했으며 원격·로컬 main 반영을 확인했다.
- 병합 직전 Maven clean verify의 62개 테스트가 통과했고, JAR 골격 실행도 정상 종료했다.
- 추가 고정 시드 검증: 수수료 0/10/20/500/10000bp마다 2,000회씩 총 10,000회 거래를 독립 모델과 비교했다. 현금·수량·총 원가·손익·총자산·거절 후 상태 보존이 모두 일치했다.
- 새 병합 차단 결함은 발견하지 못했다. 시장 엔진·전략 2종·35/70턴 게임은 아래와 같이 후속 범위로 남는다.

## 통합 정리 이력

- 병합된 통합 PR: [PR #3 — 계좌·거래 수정 및 Phase 0 공통 계약 통합](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/3).
- 기존 feature/account-trading을 fast-forward로 갱신했다. 현영님 원본 커밋 `5f4b58e`는 통합 이력의 조상으로 보존했으며 force push하지 않았다.
- Phase 0·거래 수정 커밋 `112f95f`, 원본 이력 연결 커밋 `82ffa2b`, 통합 문서 정리 `10efd3c`를 반영했다.
- PR #3의 base를 feature/project-bootstrap에서 main으로 변경하고 변경 내용·검증 결과·후속 범위를 갱신했다. 병합 전 OPEN / MERGEABLE / CLEAN을 확인했고 이후 MERGED를 확인했다.
- 이전 Gradle [PR #2](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/2)는 PR #3으로 대체되어 CLOSED 처리했다. 중복 거래 모듈을 별도로 병합하지 않는다.
- 골격 [PR #1](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/1)은 MERGED이며 골격 시점 문서는 PR #3의 최신 진행 현황과 공통 계약으로 갱신됐다.

## 이번 변경·수정 내역

| 구분 | 반영 내용 | 검증·주의점 |
| --- | --- | --- |
| API 호환 | AccountState·OrderType·FILLED·execute(Account, Order)·Order 생성자 검증 유지 | 신규 AccountSnapshot 중복 도입 없음 |
| 총 원가 | 평균가만 저장하던 구조에서 정확한 totalCost 보존으로 변경 | 반복 매수 손익과 부분 매도 원가 나머지 회귀 통과 |
| 보유 조회 | HoldingState.totalCost 추가, 기존 6인자 생성자 유지 | 평균가는 표시용 파생 값, 손익은 평가액-총 원가 |
| 수수료 | FeePolicy 생성자 설정 주입, 기존 기본 10bp 호출 호환 | 20bp·올림·매매 현금 반영 검증 |
| 최대 매수량 | 한 주씩 감소 대신 이진 탐색·안전한 예산 비교 | long 최대 예산과 q/q+1 경계 검증 |
| 매도 오류 | SELL에 불필요했던 amount+fee 계산 제거 | 순입금은 유효하지만 매수 비용이 넘치는 사례 통과 |
| 종목 오류 | UNKNOWN_SYMBOL 추가, 등록된 잘못된 가격과 구분 | 스냅샷 등록 목록으로 판정. 레거시 가격 람다는 0을 미등록으로 취급 |
| 공통 설정 | GameConfig, 기본 35턴·10일 설정·시드·수수료 | 설정값 검증 완료, 실제 턴 엔진은 미구현 |
| 시장 DTO | QuoteSnapshot·MarketSnapshot·PriceContext·분류 타입 추가 | 복사·수정 불가·코드순·최초 이전 가격 없음 검증 |
| 시세 연결 | MarketSnapshot.asPriceSource() 추가 | 다음 시장 스냅샷 생성 후에도 같은 턴 참가자 체결가 유지 |
| 전략 계약 | TradingStrategy·TradeDecision·Action 추가 | AccountState 입력, HOLD는 주문 미생성 |
| 상태 보존 | 기존 계좌 변경 구조 유지, 실패 사전 검사 | 거절·현금 오버플로 후 계좌 보존 및 스냅샷 독립성 회귀 통과 |
| 협업·문서 | 총괄 최종 검토 규정 및 공통 계약 v2, README·진행 현황 갱신 | 과거 검토 보고서와 현재 수정본의 상태를 구분 |

## 현재 상태

| 항목 | 구현·검증 상태 | 원격 반영 |
| --- | --- | --- |
| Java 21·Maven·Main·Game 골격 | 빌드·실행 검증 완료 | PR #1로 main 반영, fb6edd7 |
| 현영님 계좌·거래 기반 | PR #3의 5f4b58e 코드를 재사용 | PR #3으로 main 반영 |
| 원가·최대 매수량·매도 경계 오류 수정 | 현재 브랜치 구현, 기존 실패 회귀 4개 모두 통과 | PR #3으로 main 반영 |
| GameConfig | 1,000만 원·5일·7턴·10bp·고정 시드, 10일 설정 지원 | PR #3으로 main 반영 |
| 공통 시장 DTO·가격 문맥 | 방어적 복사·고정 가격 PriceSource·등록 종목 구분 | PR #3으로 main 반영 |
| 전략 공통 타입 | TradingStrategy·TradeDecision·Action, AccountState 재사용 | PR #3으로 main 반영 |
| 전체 테스트 | Momentum 후보 108개 통과, main Random 88개 검증 | 기능 브랜치/기준 구분 |
| 시장·종목·가격 모델 | Phase 1 구현·시장/가격 15개 신규 테스트 통과 | PR #6으로 main 반영 |
| 전략·참가자·콘솔·게임 | Random main 반영, Momentum 후보 구현·20개 신규 테스트 통과, 나머지 미구현 | Momentum 기능 브랜치 |
| 35턴·순위 | 미구현·미검증 | — |

## 공통 계약

[공통 계약 v2](docs/SHARED_CONTRACTS.md)가 현재 구현 기준이다. 현영님의 AccountState·OrderType·FILLED·execute(Account, Order)를 유지한다.

- Holding은 총 원가를 보존하고 일부 매도 원가를 비례 배분 후 내림한다. 평균가를 곱해 원가를 복원하지 않는다.
- FeePolicy를 설정값으로 주입하며 수수료는 원 단위 올림이다. maxBuyQuantity는 이진 탐색과 오버플로 안전 비교를 사용한다.
- MarketSnapshot.asPriceSource()는 한 턴 시세를 고정한다. UNKNOWN_SYMBOL과 등록 종목의 INVALID_PRICE를 구분한다.
- Order 수량 오류는 기존 생성자 예외, HOLD는 주문 없음으로 유지한다. 실제 사람 재입력·봇 HOLD 경계는 게임 구현 시 연결한다.
- 계좌 구조 전면 재설계는 하지 않고 예상 실패 후 현금·수량·총 원가·거래 기록 보존을 검증한다.
- 프로젝트 총괄·최종 검토·병합 책임자는 이진태이며 작성자 외 팀원 리뷰는 사용자 지시에 따라 필수가 아니다.

## 실행 근거

Oracle Java 21.0.12.1, IntelliJ 내장 Maven 3.9.9에서 실행했다. pom.xml의 Java release 21, JUnit 5.13.4 및 기존 플러그인 버전은 유지했다. 기존 문서의 Maven 3.9.11은 이전 검증 환경이다.

```sh
"/Applications/IntelliJ IDEA CE.app/Contents/plugins/maven/lib/maven3/bin/mvn" -o -B -Dmaven.repo.local=/private/tmp/investment-review-m2 clean verify
java -jar target/oop-investment-game-0.1.0-SNAPSHOT.jar
```

테스트: 기존 48개(미등록 종목 기대값 1곳 갱신), 오류 회귀 6개, 공통 타입·시세·수수료 연결 8개. 합계 62개 통과. 실제 JAR 실행은 기존 제목·골격 메시지 출력이며 완성된 게임 시연은 아니다.

## 다음 작업

1. Momentum 후보를 검토·통합하고 Player·HumanPlayer·BotPlayer를 구현한다. 콘솔은 현영님이 별도 병행한다.
2. GameClock·Game을 구현해 두 전략·콘솔을 연결하고 35턴·105회 행동 기회를 검증한다.
3. 기본 게임 통합·오류 수정 후 최종 UML·README·발표 PDF·AI/기여 기록·코드 수정 시연을 준비한다.
4. 양쪽 PC 실행·UML·발표 자료·정확한 발표일 및 제출 경로는 별도 확인한다.
