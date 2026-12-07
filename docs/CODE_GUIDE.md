# 코드 가이드

이 문서는 콘솔과 게임 루프가 연결된 소스를 설명합니다. 구현·병합 상태와 검증 시점은 [PROJECT_STATUS](../PROJECT_STATUS.md)에 기록합니다.

## 1. 어디서 시작할까

`Main.main()`은 표준 입출력을 `Reader`·`PrintWriter`로 준비하고 `Main.run(Reader, PrintWriter)`를 호출합니다. 출력은 JVM이 표준 출력에 맞춰 정한 `stdout.encoding`(`System.out.charset()`)을 사용합니다. 콘솔이면 콘솔 코드 페이지이므로, 입력을 파일로 리다이렉트해 `System.console()`이 없더라도 Windows CP949 콘솔에서 한글이 깨지지 않습니다. 입력은 터미널의 문자 인코딩을 사용하며, 터미널 정보가 없으면 UTF-8을 사용합니다. `System.console()`이 있을 때(사람이 콘솔에서 직접 입력할 때)만 `Main.run(Reader, PrintWriter, Runnable clearScreen)`에 화면 지우기를 넘겨 각 턴 헤더 직전에 화면을 지웁니다. Windows 기본 콘솔은 Java가 쓴 ANSI 제어 문자를 처리하지 않아 `cmd /c cls`를 실행하고, 그 밖의 OS는 ANSI 지우기를 씁니다. 리다이렉트·IDE 실행·테스트용 `run(Reader, PrintWriter)`는 지우지 않습니다. `run()`은 `ConsoleView`와 `ConsoleDecisionSource`를 구성하고 기본 설정의 게임을 시작합니다. 인자가 `--demo` 하나면 `run(..., demo=true)`가 `Main.demoConfig()` = `GameConfig.defaults().withDays(1)`로 1일 7턴만 진행하고 각 턴 머리글 아래에 `[데모 모드]` 안내를 표시합니다. 콘솔에서는 턴마다 화면을 지우므로 시작 화면에만 출력하면 곧바로 사라지기 때문입니다. 가격 모델이 하루 턴 수를 쓰므로 일수만 줄이고 시드·턴 수·수수료는 그대로라 본 게임 1일차와 같은 진행이 재현됩니다. 그 밖의 인자는 사용법을 표준 오류에 출력하고 종료 코드 2로 끝납니다. 발표 대본은 `demo/demo-input.txt`이며 `MainTest`가 재생해 결과를 확인합니다. [Main](../src/main/java/investment/Main.java)

| 패키지 | 담당 |
| --- | --- |
| `investment.config` | `GameConfig`가 초기 자금, 기간, 수수료, 시드를 보관 |
| `investment.market` | 종목 상태, 가격 정책, 턴마다 고정된 시세 |
| `investment.trading` | 계좌, 매매 검증과 체결, 수수료, 보유 원가와 기록 |
| `investment.strategy` | 같은 조회 데이터로 각 봇이 판단을 내리는 규칙 |
| `investment.game` | 참가자 조립, 턴·결산 진행, 사람 콘솔 메뉴를 참가자 결정에 연결 |
| `investment.player` | 참가자 공통 계좌와 사람·봇의 판단 및 거래 결과 처리 |
| `investment.ui` | `ConsoleView`가 메뉴·종목·수량 입력 형식 검증과 화면 출력을 담당 |

```mermaid
classDiagram
    Main --> Game : standard, run
    Main --> ConsoleView
    Game o-- Player
    Game --> Market
    Game --> GameClock
    Game --> HumanStanding : 턴 시작 경쟁 현황
    Game --> BotTrade : 직전 턴 봇 체결
    Game --> TradeService
    Player <|-- HumanPlayer
    Player <|-- BotPlayer
    Game *-- Account
    Game --> Turn : 읽기 전용 판단 정보
    Player --> Turn : decide
    HumanPlayer --> DecisionSource
    DecisionSource <|.. ConsoleDecisionSource
    ConsoleDecisionSource --> ConsoleView
    BotPlayer --> TradingStrategy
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
3. 서비스는 주문을 체결하기 전에 `Transaction`을 만듭니다. 생성자는 주문 종류, 종목 코드, 양수 가격·수량, 거래대금 이하의 0원 이상 수수료를 검사합니다. 거래대금과 매수 총액도 `long` 범위 안이어야 합니다. 유효한 기록을 `Account.settle(Transaction)`에 반영합니다. `Account`가 현금·보유분·거래 기록을 소유하고 예상 실패를 확인한 뒤 상태를 갱신합니다. `settle`은 패키지 범위이며 현재 운영 호출은 `TradeService`가 맡습니다. [TradeService](../src/main/java/investment/trading/TradeService.java) · [Account](../src/main/java/investment/trading/Account.java)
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

1. `Game.standard(config, humanInput)`이 시장과 사람·Random·Momentum 참가자를 조립합니다. 각 `Player`는 ID·이름·초기 자금을 제공하고, `Game`이 참가자 ID별 계좌를 소유합니다. 두 전략·턴별 거래 서비스·MAX 계산은 같은 `FeePolicy`를 사용합니다. [Game](../src/main/java/investment/game/Game.java) · [Player](../src/main/java/investment/player/Player.java)
2. `Game.run(showTurn)`은 시장의 0부터 시작하는 턴을 `GameClock`의 1부터 시작하는 표기로 바꿔 표시합니다. `Game.run(showTurn, showStanding)`은 매 턴 `showTurn` 직후·참가자가 행동하기 전에, 결산과 같은 `rankings()`로 모든 계좌를 그 턴의 같은 시세로 평가해 사람 참가자의 읽기 전용 `Game.HumanStanding`(순위·총자산이 가장 높은 봇 이름·그 봇과의 총자산 격차·총자산·초기 자금)을 전달합니다. 총자산은 현금과 보유 주식 평가액의 합입니다. 순위는 최종 순위 규칙(총자산 내림차순·동점 ID 오름차순)의 위치이므로 시작 턴처럼 모두 같으면 ID가 앞선 `human`이 1위입니다. 가장 앞선 봇은 그 정렬에서 처음 나오는 `BotPlayer`입니다. 사람과 봇이 모두 있는 구성에서 경쟁 현황을 요청한 경우에만 중간 순위를 계산합니다. 순위 계산은 참가자를 보유한 `Game`이 맡고 콘솔은 출력 형식만 맡습니다. 한 인자 `run(showTurn)`은 턴별 경쟁 현황 계산을 생략하고 완주하면 마지막 시세로 최종 순위를 계산합니다. 세 인자 `Game.run(showTurn, showStanding, showBotTrades)`는 경쟁 현황 다음에 직전 턴 봇 체결 목록(`List<Game.BotTrade>`)을 전달합니다. `playTurn()`이 봇의 `TradeResult.filledTransaction()`이 있을 때만 봇 이름과 체결 기록을 참가자 순서대로 모으므로 관망(주문 없음)과 거절은 들어가지 않고, 사람의 체결도 넣지 않습니다. 봇은 한 턴에 한 번만 행동하므로 봇마다 최대 한 건입니다. 첫 턴이나 직전 턴에 봇 체결이 없으면 빈 목록입니다. 턴마다 스냅샷 하나와 그 스냅샷의 가격을 사용하는 `TradeService` 하나를 세 참가자에게 적용합니다. 게임 인스턴스는 한 번 실행하며 다시 실행하면 `IllegalStateException`이 발생합니다. [GameClock](../src/main/java/investment/game/GameClock.java)
3. `Game`은 `Player.decide(Turn)`에 시세·계좌 조회·체결 기록·MAX 조회가 가능한 읽기 전용 값을 전달합니다. 계좌 정보는 결정 시점에 복사하고 요청할 때 평가합니다. `HumanPlayer`는 이 값을 `DecisionSource.decide()`에 넘기고, `BotPlayer`는 시세와 계좌 평가를 전략에 전달합니다. `ConsoleDecisionSource`는 각 턴의 첫 `decide()`에서 시세(`showMarket`)와 한 줄 자산 요약(`showStatus`), 그리고 `updateStanding()`으로 받아 둔 이번 턴 경쟁 현황(`showStanding`)을 메뉴 바로 위에 자동으로 한 번 표시합니다. 마지막으로 요약한 시장 턴을 기억하므로, 같은 턴에서 거래 거절 후 다시 결정할 때는 반복하지 않습니다. 직전 턴에 사람의 주문이 체결됐으면 요약 앞에 `[지난 턴] 체결 메시지`를 한 번 다시 표시해, 화면을 지운 뒤에도 결과를 볼 수 있게 합니다. 그 다음에 `updateBotTrades()`로 받아 둔 직전 턴 봇 체결을 `showOpponentTrades`로 한 번 표시합니다(없으면 생략). 조회를 표시하고 같은 메뉴로 돌아오며, 매수·매도에서는 종목 입력 뒤 등록 종목이면 `Turn.maxQuantity()`로 구한 MAX 기준 수량과 현재가를 `showOrderGuide`로 안내한 다음 수량을 읽습니다. 미등록 종목은 안내 없이 기존 판정 규칙을 따릅니다. 매매나 관망을 선택하면 `TradeDecision`을 반환합니다. [HumanPlayer](../src/main/java/investment/player/HumanPlayer.java) · [ConsoleDecisionSource](../src/main/java/investment/game/ConsoleDecisionSource.java)
4. `Game`이 계좌와 주문을 `TradeService.execute()`에 넘긴 뒤 참가자의 `handleTradeResult()`를 호출합니다. 체결이나 관망이면 `Game`이 그 참가자의 턴 행동을 끝냅니다. 거절됐을 때는 사람은 결과를 표시하고 재입력을 요청하며, 봇은 관망으로 처리합니다. [BotPlayer](../src/main/java/investment/player/BotPlayer.java)
5. 각 입력 단계에서 EOF가 오면 `ConsoleDecisionSource`와 `Game.run()`이 빈 결과를 반환합니다. `Main`은 종료 안내를 한 번 출력합니다. 미완성 주문을 실행하지 않으며, 해당 턴의 나머지 참가자와 가격 갱신을 중단합니다.

- **직접 수량** · 게임이 입력받은 수량으로 주문을 만들면 `TradeService.execute`가 종목 등록 여부를 확인합니다. 미등록 종목은 `UNKNOWN_SYMBOL`로 거절합니다.
- **MAX** · `Player.Turn.maxQuantity()`가 턴 스냅샷으로 종목 등록 여부를 확인합니다. 미등록이면 빈 값, 등록 종목에 거래 가능량이 없으면 0을 돌려줍니다. 두 경우 모두 안내 후 메뉴를 다시 표시합니다.

세 참가자가 턴을 마친 뒤 시장을 한 번 갱신합니다. 결산은 마지막 갱신 시세로 계좌를 다시 평가하고 `Game.Standing`을 총자산 내림차순·동점 ID 오름차순으로 정렬합니다. `Main`은 그 순서대로 `RankingEntry`로 변환해 `ConsoleView`에 전달합니다. 턴 시작 경쟁 현황은 `Main`이 `game.run(showTurn, decisions::updateStanding)`으로 연결합니다. 직전 턴 봇 체결도 `game.run(showTurn, decisions::updateStanding, decisions::updateBotTrades)`로 연결합니다. `ConsoleDecisionSource.updateStanding()`이 `Game.HumanStanding`을 `investment.ui.StandingSummary`로, `updateBotTrades()`가 `Game.BotTrade`를 `investment.ui.OpponentTrade`로 바꿔 두었다가 턴 요약에서 표시하므로 `ui` 패키지는 `game` 패키지에 의존하지 않습니다. [콘솔 계약](CONSOLE_CONTRACT.md)

### 콘솔 입출력 (`investment.ui`)

`ConsoleView(Reader, PrintWriter)`는 주입받은 스트림만 사용하고 닫지 않습니다. `ConsoleView(Reader, PrintWriter, Map<String, String> names)`는 종목 코드 → 회사 이름 표를 복사해 두고, 종목을 표시하는 곳(시세·자산·자산 요약·주문 정보·거래 내역)에 `DEF01 한빛생활`처럼 코드와 이름을 함께 씁니다. 표에 없는 코드와 두 인자 생성자는 코드만 표시합니다. `Main`은 `StockCatalog.standardStocks()`의 코드·이름으로 이 표를 만듭니다. 시장의 `QuoteSnapshot`에는 이름이 없으므로 시장·거래 코드는 바꾸지 않았습니다. `Reader`가 `BufferedReader`면 그대로, 아니면 한 번만 감싸서 모든 입력 메소드가 같은 버퍼를 씁니다. 입력 형식 검증과 화면 표시를 담당합니다. [ConsoleView](../src/main/java/investment/ui/ConsoleView.java)

| 입력 메소드 | 반환 | 허용 형식 |
| --- | --- | --- |
| `readMenu()` | `Optional<MenuAction>` | 빈 줄과 `----` 구분선 뒤에 한 줄 메뉴를 출력한 뒤 앞뒤 공백을 뺀 `1`~`6` 한 글자. `1 QUOTES`, `2 ACCOUNT`, `3 HISTORY`, `4 BUY`, `5 SELL`, `6 HOLD` |
| `readSymbol()` | `Optional<String>` | 앞뒤 공백을 뺀 비어 있지 않은 문자열이 이름 표의 회사 이름과 같으면(공백 무시) 그 코드, 아니면 `Locale.ROOT` 대문자로 변환. 종목 등록 여부는 판단하지 않음. 판정은 위 **직접 수량**(`TradeService.execute`)·**MAX**(게임 쪽 선확인) 규칙을 따름 |
| `readQuantity()` | `Optional<QuantityInput>` | ASCII 숫자만으로 된 1 이상 `long`(선행 0 허용)은 `EXACT`. 대소문자 무관 `MAX`는 `Kind.MAX`, `quantity=0` |

- 각 입력 메소드는 프롬프트를 출력·flush한 뒤 한 줄을 읽습니다. 형식이 틀리면 `[오류]` 안내 후 같은 메소드에서 다시 읽습니다. 빈 줄도 형식 오류이며 EOF가 아닙니다.
- 앞뒤 공백은 `String.strip()`으로 제거합니다. 전각 공백(U+3000)도 제거 대상에 포함합니다.
- **EOF** · `readLine()`이 `null`일 때만 즉시 `Optional.empty()`를 반환합니다. 기본값(HOLD·0·빈 종목)으로 바꾸지 않습니다. 매수·매도 도중 EOF가 나오면 게임은 주문 없이 '입력 종료'를 한 번 알리고 끝냅니다.
- **읽기 오류** · `IOException`은 `UncheckedIOException`으로 전달하며 EOF로 처리하지 않습니다.
- **출력 오류** · 출력 메소드와 입력 프롬프트는 `PrintWriter.checkError()`로 flush와 실패 확인을 함께 수행합니다. 실패하면 `UncheckedIOException`을 전달합니다. 프롬프트의 출력 실패는 입력을 읽기 전에 전달합니다. `PrintWriter`는 원래 예외를 노출하지 않으므로 출력 실패를 알리는 `IOException`을 원인으로 사용합니다.
- `QuantityInput`의 `MAX`는 '최대 수량 선택'이지 0주 주문이 아닙니다. 실제 수량은 읽기 전용 턴에서 같은 수수료 정책의 `FeePolicy.maxBuyableQuantity()` 또는 보유량으로 구합니다. 부호·소수점·쉼표·%·`long` 초과는 재입력합니다.

| 출력 메소드 | 표시 내용 |
| --- | --- |
| `showTurn(day, turnInDay, turnsPerDay)` | 빈 줄 뒤 `====` 굵은 선 두 줄로 감싼 `[n일차 t/T턴]`. 1부터 시작하며 범위 밖 값은 `IllegalArgumentException` |
| `showMarket(MarketSnapshot)` | 코드순으로 코드·현재가·직전가·변동률·위험군. 직전가가 없으면 `-` |
| `showAccount(AccountState)` | 현금·평가액·총자산과 코드순 보유 종목의 수량·평균단가·매입원가·현재가·평가액·평가손익 |
| `showStatus(AccountState)` | 한 줄 요약 `[내 자산] 현금 · 평가액 · 총자산 · 보유 코드 수량, ...`(코드순, 없으면 `없음`) |
| `showOpponentTrades(List<OpponentTrade>)` | 한 줄 `[지난 턴 상대 거래] Random DEF01 5주 매도 · Momentum GRO01 12주 매수`. 전달 순서 그대로 `이름 코드 수량 매수/매도`를 ` · `로 잇고, 빈 목록이면 아무것도 출력하지 않음. 체결 여부는 판단하지 않음 |
| `showStanding(StandingSummary)` | 한 줄 `[경쟁 현황] 현재 n위 · 봇이름보다 n원 앞섬`/`뒤처짐`(격차 0이면 `봇이름과 동일`)` · 수익률 ±x.xx%`. 순위·격차는 전달값 그대로, 수익률만 `(총자산 / 초기 자금 - 1) × 100`으로 표시용 산출하며 초기 자금이 0이면 `-` |
| `showOrderGuide(OrderType, code, currentPrice, maxQuantity)` | `[주문 정보] 코드 현재가 · 최대 매수 가능 n주`(매수) 또는 `· 보유 n주`(매도). 수량은 호출자가 계산해 전달하며, 현재가 0 이하·음수 수량은 `IllegalArgumentException` |
| `showTransactions(List<Transaction>)` | 전달 순서대로 매수/매도·코드·수량·체결가·수수료 |
| `showTradeResult(TradeResult)` | 체결은 `[체결] message`, 거절은 `[거절: STATUS] message` |
| `showRanking(List<RankingEntry>)` | 전달 순서대로 `n위 이름 (ID) 총자산`. 재정렬하지 않음 |
| `showMessage` / `showError` | 일반 안내 / `[오류]` 접두 안내 |

- 금액은 `10,000원`, 손익은 `+3,000원`·`-5,000원`, 변동률은 `+1.00%` 형식입니다. 환경 locale과 무관하게 `Locale.ROOT`로 고정합니다. 변동률은 `(현재가 / 직전가 - 1) × 100`, 경쟁 현황의 수익률은 `(총자산 / 초기 자금 - 1) × 100`인 표시 전용 계산이며, 손익·총자산·수수료·원가는 전달된 값을 그대로 씁니다.
- 구역을 쉽게 구분하도록 `[시세]`·`[자산]`·`[내 자산]`·`[거래 내역]`·`[최종 순위]`와 체결·거절 결과 앞에 빈 줄을 하나 출력합니다. 턴 경계는 `====`, 메뉴 앞은 `----`로 구분합니다. 입력을 기다리는 프롬프트는 모두 `▶ `로 시작해 표시 출력과 구별합니다.
- 빈 보유·거래·순위 목록은 안내 문구를 출력합니다. 입력 목록은 바꾸지 않고, 보유 종목 정렬은 복사본에서 합니다.
- `null` 인자나 `null` 원소는 출력 전에 `NullPointerException`으로 거절합니다. 잔액 부족 같은 거래 실패와 구분합니다.
- `RankingEntry(playerId, playerName, totalAssets)`는 ID·이름의 null/공백과 음수 총자산을 거절하는 표시용 값입니다.

## 6. 발표에서 설명할 코드와 테스트

- **은닉성** · `Account`의 현금·보유분·기록과 조회 복사본을 따라갑니다. 부분 매도 시 표시 평균가로 원가를 복원하지 않는 이유를 설명할 수 있습니다.
- **추상화와 다형성** · `Market`의 `PriceModel.nextPrice` 호출과 두 봇의 공통 `TradingStrategy.decide`를 확인합니다. 같은 턴 시세 고정과 수수료 주입은 참가자마다 다른 체결 기준을 쓰는 일을 막습니다.
- **상속** · `Player`가 ID·이름·초기 자금과 읽기 전용 판단 규약을 제공하고, `HumanPlayer`와 `BotPlayer`가 각자의 판단과 거래 결과 처리 방식을 구현합니다. 각 계좌와 체결 시점은 `Game`에서 관리합니다.
- **수정 연습** · 설정 수수료를 10→20bp로 바꾸고 거래·MAX·전략 테스트의 영향을 확인합니다. 종목 시작가를 바꾼다면 `StockCatalog`와 필요한 fixture를 함께 확인합니다.

| 확인할 내용 | 코드 근거 |
| --- | --- |
| 정상·거절·회귀 거래 | [TradeServiceTest](../src/test/java/investment/trading/TradeServiceTest.java), [Pr3ReviewRegressionTest](../src/test/java/investment/trading/Pr3ReviewRegressionTest.java) |
| 총 원가·수수료 올림·MAX | [HoldingTest](../src/test/java/investment/trading/HoldingTest.java), [FeePolicyTest](../src/test/java/investment/trading/FeePolicyTest.java) |
| 고정 시세·시장 재현과 상태 보존 | [SharedContractsTest](../src/test/java/investment/SharedContractsTest.java), [MarketTest](../src/test/java/investment/market/MarketTest.java) |
| 두 봇의 조건·예산·비중·35회 연계 | [RandomStrategyTest](../src/test/java/investment/strategy/RandomStrategyTest.java), [MomentumStrategyTest](../src/test/java/investment/strategy/MomentumStrategyTest.java) |
| 콘솔 입력 형식·재입력·EOF·읽기 및 출력 오류·출력 불변 | [ConsoleViewTest](../src/test/java/investment/ui/ConsoleViewTest.java), [QuantityInputTest](../src/test/java/investment/ui/QuantityInputTest.java) |
| 동일 턴 체결가, 105회 행동 기회, 35회 갱신, 마지막 시세 순위 | [GameTest](../src/test/java/investment/game/GameTest.java) |
| 실행 진입점의 조회·재입력·매매·EOF·35턴 순위 표시 | [MainTest](../src/test/java/investment/MainTest.java) |
