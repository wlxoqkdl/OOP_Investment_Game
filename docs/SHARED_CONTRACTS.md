# 공통 계약 v2 — 실제 구현 기준

2026-12-01. 사용자가 승인한 '현영님 API 재사용 + Notion 동작 규칙'을 적용했다.
이 문서가 이전 INTEGRATION_CONTRACT의 일괄 rename 목표보다 우선한다. 기능 범위는 [축소 결정](SCOPE.md)을 따른다. 2026-12-02 Notion 범위 문서에도 축소 결정을 반영했다.

## 코드 출처와 범위

- 작업 브랜치: feature/shared-contracts, 기반 main의 골격 병합 커밋 fb6edd7.
- 계좌·거래 코드와 기존 테스트는 현영님 PR #3의 5f4b58e에서 가져와 수정했다. 통합 과정에서 원본 커밋을 조상으로 보존했다. PR #3을 통해 main에 병합했다(3aaf1a1).
- GameConfig, 시장·가격 계산 입력 DTO, 전략 공통 타입을 추가했다. Market·가격 모델은 Phase 1 PR #6으로 main에 반영했다. Random 전략은 PR #8로 main에 반영했고 Momentum은 후속 기능 브랜치에서 구현했다. Player·턴 엔진·콘솔 주문 메뉴는 미구현이다.
- 현재 Main은 기존 골격 실행을 유지한다. 게임 일수·수수료 설정은 공통 타입과 연결 테스트에서 검증했으며 아직 35턴 게임 루프는 없다.

## 유지한 공개 계약

| API | 규칙 |
| --- | --- |
| Account(long initialCash) | 조립 시 config.initialCash() 전달, 계좌는 참가자마다 분리 |
| Account.snapshot(PriceSource) → AccountState | 현영님 읽기 전용 DTO 이름 유지 |
| TradeService(PriceSource) | 기존 호출 호환, 기본 10bp |
| TradeService(PriceSource, FeePolicy) | 설정 수수료 주입 |
| execute(Account, Order) → TradeResult | FILLED, INSUFFICIENT_FUNDS/SHARES 등 기존 이름 유지 |
| maxBuyQuantity / maxBuyQuantityByPercent | 기존 이름 유지. 주입 FeePolicy와 같은 계산 사용 |
| Order(OrderType, String, long) | 0 이하 수량·잘못된 형식은 InvalidOrderException. UI는 재입력, 봇 경계는 HOLD로 처리할 예정 |
| TradingStrategy.decide(MarketSnapshot, AccountState) → TradeDecision | 계좌 원본·가격 계산 문맥을 전달하지 않음 |

HOLD는 code=Optional.empty(), quantity=0. toOrder()는 Optional.empty()를 반환한다. BUY/SELL만 Order로 변환된다.
TradeDecision도 유효한 행동 값만 생성한다. 후속 UI/봇 경계에서 예상 입력 오류를 잡고, 모든 RuntimeException을 무조건 숨기지 않는다.

## 확정한 데이터 형태

| 타입 | record 필드 |
| --- | --- |
| GameConfig | initialCash, days, turnsPerDay, feeBasisPoints, marketSeed, botSeedBase, newsEnabled |
| QuoteSnapshot | code, currentPrice, previousPrice:OptionalLong, assetType:AssetType, riskLevel:RiskLevel |
| MarketSnapshot | turn:int, quotes:Map<String,QuoteSnapshot> |
| PriceContext | previousPrices:Map<String,Long>, updatedPrices:Map<String,Long>, gaussian:double |
| HoldingState | 기존 code, quantity, averagePrice, currentPrice, marketValue, profit + totalCost:long |
| AccountState | 기존 cash, holdings:List<HoldingState>, marketValue, totalAssets |
| TradeDecision | action:Action, code:Optional<String>, quantity:long |

기존 6인자 HoldingState 생성자도 유지하며 totalCost는 marketValue-profit으로 계산한다. 새 내부 조회 경로는 정확한 총 원가를 7번째 인자로 전달한다. record component가 늘어났으므로 향후 record pattern을 사용한다면 해당 호출부도 7개 필드로 맞춘다.
AssetType=COMMON_STOCK/ETF, RiskLevel=DEFENSIVE/NORMAL/GROWTH. 가격·금액·수량·총 원가는 long, 변동률 계산만 double.
최초 turn=0이며 이전 가격 없음. Phase 1 Market은 일반 주식 6종 갱신을 완료하고 turn을 증가시킨 새 스냅샷을 반환한다. 현재 DTO는 갱신 엔진 자체를 구현하지 않는다.

## 시세 연결과 실패 구분

MarketSnapshot은 입력 Map을 복사하고 코드 오름차순·수정 불가로 제공한다. QuoteSnapshot과 PriceContext도 불변 값이며 가격은 양수다.
asPriceSource()는 해당 스냅샷의 고정 가격·등록 목록만 읽는다. 다음 스냅샷을 만들어도 기존 서비스 체결 가격은 바뀌지 않는다.

```java
var config = GameConfig.defaults();
var fees = new FeePolicy(config.feeBasisPoints());
// market은 실제 Market 구현이 공급할 해당 턴의 MarketSnapshot
var prices = market.asPriceSource();
var trading = new TradeService(prices, fees);
var account = new Account(config.initialCash());
var accountView = account.snapshot(prices);
```

게임은 한 턴의 모든 참가자에게 같은 market/prices를 사용하고, 참가자 행동 완료 뒤 가격을 한 번 갱신해야 한다. 결산 시에는 갱신 후 스냅샷으로 계좌를 재평가한다. 이 턴 규칙의 전체 엔진 검증은 후속 Phase다.

PriceSource는 단일 추상 메소드를 유지해 기존 람다를 계속 지원하며 containsSymbol을 default 메소드로 추가했다. 레거시 람다는 0을 미등록 코드로 간주한다. 등록 목록을 가진 소스는 containsSymbol을 반드시 재정의한다.
UNKNOWN_SYMBOL은 미등록 코드, INVALID_PRICE는 등록된 코드의 0 이하 가격이다. MarketSnapshot 어댑터는 등록 여부를 정확히 제공한다. 등록됐지만 가격 0인 외부 소스를 만들면 containsSymbol을 재정의해야 두 경우를 구별할 수 있다.

## 거래·원가·수수료 규칙

- Holding은 수수료 제외 총 원가를 저장한다. 표시 평균가는 totalCost/quantity 내림이며 원가 복원에 사용하지 않는다.
- 추가 매수는 기존 원가+거래대금. 부분 매도는 floor(기존 총 원가×매도 수량/기존 수량)을 차감한다. 중간 곱셈에는 BigInteger를 사용하고 저장값은 long이다. 전량 매도 시 원가와 보유분을 제거한다.
- 평가손익=현재가×수량-남은 총 원가. 총자산=현금+보유 평가액이다. 수수료는 실제 현금에서 반영한다.
- FeePolicy(int basisPoints)는 0~10000bp를 허용한다. 기본값 10, fee(gross)는 원 단위 올림이다. 설정 범위 제한으로 매도 순입금액은 음수가 되지 않는다.
- 기존 static feeOf/buyCost/sellProceeds는 기본 10bp 호환용이다. 설정 수수료가 필요한 새 호출은 주입 인스턴스의 fee/maxBuyableQuantity를 사용한다.
- 최대 수량은 이진 탐색으로 계산하며 gross+fee를 넘치게 더하지 않고 fee<=budget-gross로 비교한다.
- 매수 금액+수수료의 오버플로는 BUY에서만 검사한다. SELL은 순입금과 계좌 현금 증가를 검사한다.
- 계좌 구조는 전면 재설계하지 않았다. 예상 실패 사전 계산, 패키지 내부 상태 변경, 실패 시 현금·수량·원가·기록 보존을 회귀 테스트로 확인했다. 단일 스레드 전제다.

## 버전·검증·남은 작업

pom.xml 변경 없음: Java release 21 / JUnit 5.13.4 / Compiler 3.14.1 / Surefire 3.5.4 / JAR 3.4.2 / UTF-8.
실제 검증 환경은 Oracle Java 21.0.12.1 / IntelliJ Maven 3.9.9. 기존 문서의 Maven 3.9.11은 이전 검증 기준이며 이번에 그 버전으로 실행했다고 표시하지 않는다.

`mvn clean verify`에서 62개 테스트 통과. 기존 48개 중 미등록 종목 기대값 한 곳을 UNKNOWN_SYMBOL로 수정했고, 오류 회귀 6개와 공통 계약 연결 8개를 추가했다.
위 62개는 거래·공통 타입 단계의 검증 기록이다. 현재 Random은 main 반영, Momentum은 PR #9 구현 후보이며 전체 후보 검증은 108개다. JAR는 골격 출력이고 실제 35턴 게임은 미구현이다. 코드 이해·호출 흐름·미구현 경계는 [CODE_GUIDE](CODE_GUIDE.md), 진행 상태는 PROJECT_STATUS를 따른다.

기존 feature/account-trading을 이 통합본으로 fast-forward 갱신하고 PR #3의 base를 main으로 맞췄다. 원본 커밋을 삭제하거나 force push하지 않았다. 기존 수정 전 검증 보고서는 5f4b58e에 대한 역사 기록이며 현재 통합 후보는 회귀 62개를 통과한 수정본이다. 최종 재검증 후 PR #3을 main에 병합했다(3aaf1a1).

## 범위 축소에 따른 보존 규칙

AssetType.ETF·withDays(10)·비율 계산 및 기존 단위 회귀는 호환용 보존이다. 제품은 6종목·2봇·35턴·정수/MAX만 제공한다. ETF 모델·70턴·추가 전략·비율 메뉴는 구현 목표에서 제외한다. 게임은 GameConfig와 주입 FeePolicy를 사용해 중복 계산·설정 불일치를 피한다.

## Phase 1 가격 API

PriceModel.nextPrice(TradableAsset, PriceContext), Market.standard(GameConfig), Market.snapshot()/advancePrices()가 구현됐다. TradableAsset은 읽기 전용 인터페이스, CommonStock은 불변 record이며 내부 가격 계산을 갖지 않는다. Game 조립부에서는 한 턴 스냅샷/서비스를 공유하고 다음 턴 새 서비스로 바꾼다. 상세는 [시장 엔진](MARKET_ENGINE.md)을 따른다. 기존 거래 API는 변경하지 않았다.

전략별 생성자·예산·수량·난수 주입·구현 상태는 [STRATEGIES.md](STRATEGIES.md)를 따른다. 현영님 콘솔 API와 기존 거래 계약은 변경하지 않는다.
