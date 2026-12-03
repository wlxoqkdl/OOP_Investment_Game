# 코드 가이드

소스 기준은 Momentum이 반영된 `main`입니다. 구현·병합 상태와 검증 시점은 [PROJECT_STATUS](../PROJECT_STATUS.md)에 기록합니다.

## 1. 어디서 시작할까

`Main.main()`은 `new Game(System.out).run()`을 호출합니다. 현재 `main` 브랜치에서는 여기서 제목과 골격 완료 문구를 출력합니다. 시장·거래·전략의 협력은 각각의 테스트에서 확인할 수 있습니다. [Main](../src/main/java/investment/Main.java) · [Game](../src/main/java/investment/game/Game.java)

| 패키지 | 담당 |
| --- | --- |
| `investment.config` | `GameConfig`가 초기 자금, 기간, 수수료, 시드를 보관 |
| `investment.market` | 종목 상태, 가격 정책, 턴마다 고정된 시세 |
| `investment.trading` | 계좌, 매매 검증과 체결, 수수료, 보유 원가와 기록 |
| `investment.strategy` | 같은 조회 데이터로 각 봇이 판단을 내리는 규칙 |
| `investment.game` | 현재 실행 골격. 참가자·턴·결산 연결은 기능 브랜치에서 작업 |

```mermaid
classDiagram
    Market --> PriceModel : nextPrice
    PriceModel <|.. RandomWalkPriceModel
    Market o-- CommonStock
    TradableAsset <|.. CommonStock
    Market --> MarketSnapshot
    MarketSnapshot --> PriceSource : asPriceSource
    TradeService --> PriceSource
    TradeService --> FeePolicy
    TradeService --> Account : settle
    Account *-- Portfolio
    Account *-- TransactionHistory
    Portfolio *-- Holding
    Account --> AccountState : snapshot
    TradingStrategy <|.. RandomStrategy
    TradingStrategy <|.. MomentumStrategy
    TradingStrategy --> TradeDecision : decide
    TradeDecision --> Order : toOrder
```

## 2. 시장·설정

- `GameConfig.defaults()`는 1,000만 원, 5일·하루 7턴, 10bp, 시장 시드 `20261114`, 봇 시드 `20261115`, 뉴스 꺼짐을 설정합니다. 자금·기간·수수료 범위와 총 턴의 정수 범위를 검사합니다. `withDays(10)`과 `AssetType.ETF`는 기존 호환 요소입니다. [GameConfig](../src/main/java/investment/config/GameConfig.java)
- `Market.standard(config)`는 6종목과 `RandomWalkPriceModel`을 조립합니다. `snapshot()`은 코드순 불변 `MarketSnapshot`을 반환합니다. 최초 스냅샷은 `turn=0`이고 `QuoteSnapshot.previousPrice()`는 비어 있습니다. [Market](../src/main/java/investment/market/Market.java) · [MarketSnapshot](../src/main/java/investment/market/MarketSnapshot.java)
- `advancePrices()`는 코드순으로 난수를 배정하고 `PriceModel.nextPrice(TradableAsset, PriceContext)`를 호출합니다. `PriceContext`는 갱신 전 가격, 같은 갱신에서 앞서 계산한 가격, 정규난수를 전달합니다. 전체 종목의 계산과 새 스냅샷 생성이 성공해야 상태와 턴을 바꿉니다. 오류 후 다시 시도할 때는 기존 난수 입력을 사용합니다.
- 가격 모델의 턴 수익률은 `0.0005/turnsPerDay + sigma/sqrt(turnsPerDay)*Z`입니다. 일간 변동성은 방어 0.01·일반 0.02·성장 0.03입니다. 수익률은 ±8% 범위로 제한하고, 가격은 원 단위 반올림·최소 1원을 적용합니다. `BigDecimal`로 반올림하고 `long` 범위 초과를 검사합니다. [가격 모델](../src/main/java/investment/market/RandomWalkPriceModel.java)

| 코드 | 가상 종목 | 위험군 | 시작가 |
| --- | --- | --- | ---: |
| DEF01 | 한빛생활 | 방어 | 10,000원 |
| DEF02 | 푸른식품 | 방어 | 20,000원 |
| GRO01 | 새봄테크 | 성장 | 50,000원 |
| GRO02 | 도약바이오 | 성장 | 25,000원 |
| NOR01 | 중앙산업 | 일반 | 30,000원 |
| NOR02 | 미래물류 | 일반 | 40,000원 |

종목의 원본 데이터는 [StockCatalog](../src/main/java/investment/market/StockCatalog.java)에 있습니다.

## 3. 주문 한 건이 계좌에 반영되는 순서

1. `MarketSnapshot.asPriceSource()`로 해당 턴에 고정된 가격과 종목 등록 목록을 제공합니다. 이 어댑터로 만든 `TradeService`는 시장이 갱신된 뒤에도 생성 시점의 가격을 읽습니다.
2. `Order(OrderType, code, quantity)`는 비어 있는 주문 종류·코드와 0 이하 수량을 `InvalidOrderException`으로 거절합니다. 주문이 유효하면 `TradeService.execute(Account, Order)`가 등록 여부, 가격, 수량·잔고, 금액 범위를 검사합니다.
3. 서비스는 체결될 때만 `Account.settle(Transaction)`로 반영합니다. `Account`가 현금·보유분·거래 기록을 소유하고 예상 실패를 확인한 뒤 상태를 갱신합니다. `settle`은 패키지 범위이며 현재 운영 호출은 `TradeService`가 맡습니다. [TradeService](../src/main/java/investment/trading/TradeService.java) · [Account](../src/main/java/investment/trading/Account.java)
4. 주문 거절은 `TradeResult`의 상태로 판단합니다. 주요 값은 `FILLED`, `UNKNOWN_SYMBOL`, `INVALID_PRICE`, `INSUFFICIENT_FUNDS`, `INSUFFICIENT_SHARES`, `AMOUNT_TOO_LARGE`입니다. 기본 `PriceSource` 람다는 가격 0을 미등록으로 봅니다. 등록된 0원 가격을 구분하는 외부 소스는 `containsSymbol`을 재정의해야 합니다.

| 조회·계산 API | 규칙 |
| --- | --- |
| `Account.snapshot(PriceSource)` | `AccountState(cash, holdings, marketValue, totalAssets)`로 현금과 조회값을 제공합니다. 보유 목록은 복사합니다. |
| `HoldingState` | `code, quantity, averagePrice, currentPrice, marketValue, profit, totalCost`로 조회합니다. 내부 계좌 조회에서 실제 총 원가를 넘깁니다. 기존 6인자 생성자는 `marketValue - profit`으로 원가를 계산합니다. |
| `Account.getTransactions()` | 체결 순서의 불변 `Transaction(type, code, quantity, price, fee)` 목록을 제공합니다. |
| `TradeService(PriceSource, FeePolicy)` | 거래와 MAX에 설정 수수료를 사용합니다. 시세만 받는 기존 생성자는 기본 10bp입니다. |
| `TradeService.maxBuyQuantity(cash, price)` | 수수료를 포함한 가능 수량을 계산합니다. 매도 MAX는 보유량입니다. 기존 비율 계산 함수는 호환용입니다. |

가격·수량·원가·금액은 `long`으로 저장합니다. 매입 원가는 수수료를 제외한 총액으로 보존하고 평균가는 표시용으로 내림합니다. 부분 매도는 `floor(총 원가 × 매도량 / 이전 수량)`을 차감하고 전량 매도는 잔여 원가를 없앱니다. 평가손익은 평가액에서 원가를 뺀 값이며 수수료는 현금에 반영합니다. [Holding](../src/main/java/investment/trading/Holding.java)

`FeePolicy`는 0~10,000bp를 허용하며 수수료를 원 단위로 올립니다. MAX는 이진 탐색에서 `fee <= budget - gross`를 비교해 합계 오버플로를 피합니다. 매수에서만 거래대금과 수수료를 더하고, 매도에서는 순입금과 입금 후 현금을 계산합니다. [FeePolicy](../src/main/java/investment/trading/FeePolicy.java)

## 4. 두 봇의 판단

두 구현체는 `TradingStrategy.decide(MarketSnapshot, AccountState)`로 읽기 전용 시세와 계좌를 받고 `TradeDecision`을 반환합니다. `HOLD`는 종목 없이 수량 0이며 `toOrder()`는 비어 있습니다. 매매는 양수 수량의 주문으로 변환합니다. [TradingStrategy](../src/main/java/investment/strategy/TradingStrategy.java) · [TradeDecision](../src/main/java/investment/strategy/TradeDecision.java)

| 전략 | 판단 |
| --- | --- |
| [Random](../src/main/java/investment/strategy/RandomStrategy.java) | 시장과 분리된 난수로 매수·매도·관망을 각 1/3 확률로 고릅니다. 코드순 후보 중 한 종목을 뽑습니다. 매수는 현금 10% 내림을 수수료 포함 예산으로, 매도는 보유량의 25% 올림을 사용합니다. 실행할 수 없으면 관망합니다. 최초 턴에도 판단할 수 있습니다. |
| [Momentum](../src/main/java/investment/strategy/MomentumStrategy.java) | 직전 대비 −1% 이하인 보유 종목이 있으면 코드순 첫 종목을 50% 올림 매도합니다. 그 외에는 +1% 이상인 최고 상승률 종목을 고르며 동점은 코드순입니다. 현금 20% 내림을 수수료 포함 예산으로 사용하고, 수수료 차감 후 총자산 대비 매수 대상 비중을 40% 이하로 제한합니다. 최초 시세처럼 직전 가격이 없거나 최고 후보를 살 수 없으면 관망합니다. |

Momentum은 정수 교차 곱과 `BigInteger`로 ±1% 경계와 수익률 순위를 비교합니다. 매수 후 비중은 `5 × 매수 후 종목 평가액 <= 2 × (총자산 - 수수료)`를 검사합니다. 두 전략과 거래 서비스에는 같은 수수료 정책을 주입합니다.

## 5. 콘솔과 게임 연결 계약

콘솔 API와 입력 검증은 [콘솔 계약](CONSOLE_CONTRACT.md)에 있습니다. 완성된 게임은 `GameConfig`로 시장과 참가자별 계좌를 조립하고, 한 턴의 스냅샷으로 조회·판단·체결을 처리합니다. 조회와 사람 거래 거절 후에는 같은 턴에서 재입력하고, 봇 거절은 관망으로 처리합니다. EOF에서는 미완성 주문과 나머지 행동을 중단합니다.

- **직접 수량** · 게임이 입력받은 수량으로 주문을 만들면 `TradeService.execute`가 종목 등록 여부를 확인합니다. 미등록 종목은 `UNKNOWN_SYMBOL`로 거절합니다.
- **MAX** · 게임 쪽에서 턴 스냅샷으로 종목 등록 여부를 확인한 뒤 최대 수량을 계산합니다. 미등록 종목이거나 계산 결과가 0이면 안내 후 재입력하고 주문을 만들지 않습니다.

세 참가자가 턴을 마친 뒤 시장을 한 번 갱신합니다. 결산은 마지막 갱신 시세로 계좌를 다시 평가하고 총자산 내림차순·동점 ID 오름차순으로 정렬합니다. `Player` 계층과 `GameClock`을 포함한 별도 기능 브랜치의 구현·검증은 [PROJECT_STATUS](../PROJECT_STATUS.md)에서 확인합니다.

## 6. 발표에서 설명할 코드와 테스트

- **은닉성** · `Account`의 현금·보유분·기록과 조회 복사본을 따라갑니다. 부분 매도 시 표시 평균가로 원가를 복원하지 않는 이유를 설명할 수 있습니다.
- **추상화와 다형성** · `Market`의 `PriceModel.nextPrice` 호출과 두 봇의 공통 `TradingStrategy.decide`를 확인합니다. 같은 턴 시세 고정과 수수료 주입은 참가자마다 다른 체결 기준을 쓰는 일을 막습니다.
- **상속** · 참가자 공통 상태와 사람·봇의 판단 방식은 기능 브랜치의 `Player` 계층이 맡습니다. 최종 시연에서는 게임 루프에서의 호출과 UML을 맞춥니다.
- **수정 연습** · 설정 수수료를 10→20bp로 바꾸고 거래·MAX·전략 테스트의 영향을 확인합니다. 종목 시작가를 바꾼다면 `StockCatalog`와 필요한 fixture를 함께 확인합니다.

| 확인할 내용 | 코드 근거 |
| --- | --- |
| 정상·거절·회귀 거래 | [TradeServiceTest](../src/test/java/investment/trading/TradeServiceTest.java), [Pr3ReviewRegressionTest](../src/test/java/investment/trading/Pr3ReviewRegressionTest.java) |
| 총 원가·수수료 올림·MAX | [HoldingTest](../src/test/java/investment/trading/HoldingTest.java), [FeePolicyTest](../src/test/java/investment/trading/FeePolicyTest.java) |
| 고정 시세·시장 재현과 상태 보존 | [SharedContractsTest](../src/test/java/investment/SharedContractsTest.java), [MarketTest](../src/test/java/investment/market/MarketTest.java) |
| 두 봇의 조건·예산·비중·35회 연계 | [RandomStrategyTest](../src/test/java/investment/strategy/RandomStrategyTest.java), [MomentumStrategyTest](../src/test/java/investment/strategy/MomentumStrategyTest.java) |
| 현재 실제 진입점 | [MainTest](../src/test/java/investment/MainTest.java) |
