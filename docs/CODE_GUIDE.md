# 코드 구조·메소드 이해 가이드

작성·대조일: 2026-12-02. 소스 기준: `bb418b4`(Momentum 구현 후보, PR #9). main에는 Random(PR #8)까지 반영됐으며 Momentum은 미병합이다. 이 문서는 기능 목록이나 진행 보고서가 아니라 **코드를 찾아 설명하고 변경하기 위한 학습 문서**다.

## 1. 읽는 순서와 갱신 약속

1. 2~4절에서 현재 실행 범위·전체 구조·OOP 근거를 읽는다.
2. 5~9절에서 클래스의 상태·생성자·메소드·불변식을 확인한다.
3. 10절의 매매·가격 갱신·전략 호출을 소스에서 직접 따라간다.
4. 11~13절의 개선 사례·질문·수정 연습으로 자신의 설명을 확인한다.

코드 구조를 바꾸는 PR은 **PROJECT_STATUS와 별개로 이 가이드도 같은 PR에서 갱신**한다. 클래스 추가/삭제/역할 변경, 생성자·메소드·접근 범위 변경, 호출 경로·상속/인터페이스·예외·상태 변경·설계 이유 변경을 반영한다. 변경이 없는 설명을 반복 복사할 필요는 없다.
자동 생성 record 접근자는 관련 필드 묶음으로 설명한다. 중요한 계산·상태 변경·경계 처리는 별도로 설명한다. 줄 번호는 고정하지 않고 소스 파일·메소드 이름으로 찾는다.

| 문서 | 담당 내용 |
| --- | --- |
| [PROJECT_STATUS](../PROJECT_STATUS.md) | 구현·검증·병합·미완료 상태와 다음 작업 |
| **이 CODE_GUIDE** | 구조·메소드·호출 순서·설계 이유·학습/수정 근거 |
| [SHARED_CONTRACTS](SHARED_CONTRACTS.md) | 공개 API와 데이터·실패 규약 |
| [MARKET_ENGINE](MARKET_ENGINE.md), [STRATEGIES](STRATEGIES.md) | 모듈별 계산 규칙·세부 검증 |
| [CONSOLE_CONTRACT](CONSOLE_CONTRACT.md) | 현영님 콘솔 작업의 구현 전 계약 |
| [SCOPE](SCOPE.md) | 현재 필수/제외·제출 기준·결정 이유 |

이 가이드를 최종 README의 OOP 요약·UML·발표 PDF의 설명 근거로 활용하되, 구현이 바뀌면 최종 소스에 맞춰 수정한다. 문서 작성이 팀원의 코드 이해를 입증하는 것은 아니다.

## 2. 현재 실행과 구현 범위

### 지금 Main을 실행하면

```text
Main.main(args)
  → new Game(System.out)
  → Game.run()
  → "OOP 모의투자 게임", "프로젝트 골격 실행 완료" 출력
```

[Main](../src/main/java/investment/Main.java)은 실행 진입점이고 [Game](../src/main/java/investment/game/Game.java)은 현재 PrintStream을 주입받아 두 줄을 출력한다. Main의 private 생성자는 유틸리티 진입 클래스의 인스턴스 생성을 막는다. **Main이 아직 시장·봇·거래를 조립하지 않는다.**

### 별도로 구현·테스트된 부분

- 설정, 거래·계좌·수수료·원가·조회 DTO.
- 일반 주식 6종·가격 정책·시세 갱신·불변 스냅샷.
- Random, Momentum(후보)의 판단과 주문 변환, 거래·시장 연결 테스트.
- Player/HumanPlayer/BotPlayer·GameClock·실제 게임 루프는 미구현이다. 콘솔은 현영님 담당 계약만 있으며 이 소스 기준에는 구현 파일이 없다.
- 108개 테스트 통과는 위 모듈 검증 결과다. 사람 포함 3명의 35턴·105회 행동 완주가 끝났다는 의미는 아니다.

## 3. 모듈과 객체 협력

| 패키지 | 책임 | 직접 맡지 않는 것 |
| --- | --- | --- |
| investment.config | 게임 초기값·기간·시드·수수료 설정 | 매매 실행 |
| investment.market | 종목 상태·가격 정책·고정 시세 | 계좌 변경·봇 주문 |
| investment.trading | 주문 검증·금액 계산·계좌 반영·원가·기록 | 입력·턴 진행 |
| investment.strategy | 스냅샷을 읽고 TradeDecision 반환 | 실제 체결·시세 갱신 |
| investment.game | 현재 골격, 추후 참가자 행동과 시간 조율 | 모든 계산을 한 메소드에 직접 구현 |
| investment.player / ui | 현재 미구현, 참가자 공통 기능과 입출력 예정 | 콘솔에서 거래·턴을 직접 변경 |

다음은 현재 구현된 주요 관계다. 클래스의 모든 필드를 나열한 최종 제출 UML이 아니라 학습용 구조도다.

```mermaid
classDiagram
    class TradableAsset {
        <<interface>>
    }
    class PriceModel {
        <<interface>>
    }
    class PriceSource {
        <<interface>>
    }
    class TradingStrategy {
        <<interface>>
    }
    TradableAsset <|.. CommonStock
    PriceModel <|.. RandomWalkPriceModel
    Market --> PriceModel : nextPrice 호출
    Market o-- CommonStock : 불변 상태 교체
    Market --> MarketSnapshot : snapshot 생성
    MarketSnapshot --> PriceSource : 고정 시세 어댑터
    TradeService --> PriceSource : 가격과 등록 여부
    TradeService --> FeePolicy : 수수료
    TradeService --> Account : settle 호출
    Account *-- Portfolio
    Account *-- TransactionHistory
    Portfolio *-- Holding
    Account --> AccountState : 조회 복사본
    TradingStrategy <|.. RandomStrategy
    TradingStrategy <|.. MomentumStrategy
    RandomStrategy --> FeePolicy
    MomentumStrategy --> FeePolicy
    TradingStrategy --> TradeDecision
    TradeDecision --> Order : HOLD 외 변환
```

AccountState는 공개 **조회 record**다. 과거 Notion의 '내부 불변 원장 AccountState 단일 교체' 설계를 그대로 구현한 클래스가 아니다. 현재 계좌는 내부 가변 필드를 보호하고 예상 실패를 계산한 후 변경한다.

## 4. 교수님 평가와 현재 OOP 근거

| 항목 | 실제 근거 | 현재 한계/설명 포인트 |
| --- | --- | --- |
| 은닉성 | Account의 private cash/portfolio/history, package-private Portfolio/Holding, package-private settle | cash setter가 없고 거래 경로로 변경. settle은 같은 패키지에서 접근 가능하며 Java가 TradeService 한 클래스만 허용하는 것은 아님 |
| 추상성 | TradingStrategy·PriceModel·TradableAsset·PriceSource | 구체 상태·계산·조회 방식 대신 필요한 계약만 전달 |
| 다형성 | Market.priceModel은 PriceModel 타입이며 nextPrice를 호출. Random/Momentum은 같은 TradingStrategy 계약 | 전략은 테스트에서 같은 타입으로 호출. 실제 BotPlayer/Game 연결은 아직 없음 |
| 상속성 | Player→HumanPlayer/BotPlayer 공통 기능 재사용 계획 | 아직 미구현. record의 Record 상속·예외의 RuntimeException 상속만으로 과제의 도메인 상속 구현 완료라 설명하지 않음 |
| 책임 분리 | 정책/시장/계좌/전략/입출력 경계 | 이후 Game을 입력·가격·거래·전략 계산이 몰리는 클래스로 만들지 않아야 함 |

OOP 핵심 원리 30점+구조 20점, 기능 20점, 이해/수정 15점, 과정/협업 10점, 발표 5점이다. 점수를 확보했다고 단정하지 않는다. 인터페이스 선언뿐 아니라 실제 호출 위치와 분리한 이유를 보여줘야 한다.

SOLID 설명은 실제 코드 범위로 제한한다. 예: PriceModel에 계산 위임, 생성자로 FeePolicy/PriceSource 주입, 전략 구현 교체. '모든 SOLID 완전 충족'이라고 검증 없이 주장하지 않는다.

## 5. 설정·값 객체·컬렉션

### GameConfig

[소스](../src/main/java/investment/config/GameConfig.java)

| 생성자/메소드 | 입력→반환·역할 | 오류·상태 |
| --- | --- | --- |
| record 생성자 | 자금·일수·하루 턴·bp·시장/봇 시드·뉴스 설정 | 음수 자금, 0 이하 시간, bp 0~10000 밖은 거절. 총 턴 곱셈 초과도 거절 |
| defaults() | 기본 GameConfig | 1,000만/5일/7턴/10bp/고정 시드/뉴스 false |
| totalTurns() | days×turnsPerDay → int | Math.multiplyExact, 설정 변경 없음 |
| withDays(days) | 새 GameConfig | 원본 불변. 10일 생성 가능하나 제품 70턴 모드는 제외 |

record는 생성자·필드 접근자·값 비교를 간결하게 제공한다. 내부 컬렉션이 있으면 record라는 이유만으로 자동 깊은 불변이 되는 것은 아니다.

### 조회·계산 입력 record

| 타입·소스 | 필드와 생성 시 처리 | 접근/용도 |
| --- | --- | --- |
| [QuoteSnapshot](../src/main/java/investment/market/QuoteSnapshot.java) | code/currentPrice/previousPrice/assetType/riskLevel. null·빈 코드·0 이하 가격 거절 | previousPrice는 OptionalLong. 최초 이전 가격 없음 |
| [MarketSnapshot](../src/main/java/investment/market/MarketSnapshot.java) | turn/quotes. 음수 턴·키/코드 불일치 거절. TreeMap 정렬 후 수정 불가 LinkedHashMap 복사 | quotes()로 불변 시세. asPriceSource()는 해당 스냅샷만 읽는 어댑터 |
| [PriceContext](../src/main/java/investment/market/PriceContext.java) | previousPrices/updatedPrices/gaussian. Map.copyOf, 양수 가격·유한 난수 검사 | PriceModel 전용. 전략에 미래 계산 문맥을 전달하지 않음 |
| [AccountState](../src/main/java/investment/trading/AccountState.java) | cash/holdings/marketValue/totalAssets. 공개 생성자는 holdings를 List.copyOf | 패키지 내부 of(cash,holdings,prices)가 시세로 평가액·총자산을 계산. 가격 오류/오버플로는 예외 |
| [HoldingState](../src/main/java/investment/trading/HoldingState.java) | code/quantity/averagePrice/currentPrice/marketValue/profit/totalCost | 7인자 record 생성자와 기존 6인자 호환 생성자. 후자는 totalCost=marketValue-profit. 내부 조회는 정확한 원가를 직접 전달 |

AccountState의 직접 생성자가 금액 합계의 정합성까지 검사하는 것은 아니다. 운영에서는 Account.snapshot 경로로 만들고 같은 턴 시세를 전략에 전달한다. 테스트 fixture를 만들 때도 합계를 맞춘다.
MarketSnapshot·PriceContext의 복사는 외부 Map 변경을 차단한다. AccountState는 리스트를 복사하고 요소도 불변 HoldingState여서 보유 원본을 노출하지 않는다.

### enum과 실패 타입

- [RiskLevel](../src/main/java/investment/market/RiskLevel.java): DEFENSIVE/NORMAL/GROWTH. 가격 모델의 일간 변동성 선택.
- [AssetType](../src/main/java/investment/market/AssetType.java): COMMON_STOCK/ETF. ETF 값은 호환용이며 상품 구현은 제외.
- [OrderType](../src/main/java/investment/trading/OrderType.java): BUY/SELL만. [Action](../src/main/java/investment/strategy/Action.java)은 HOLD까지 포함.
- [TradeStatus](../src/main/java/investment/trading/TradeStatus.java): FILLED/UNKNOWN_SYMBOL/INSUFFICIENT_FUNDS/INSUFFICIENT_SHARES/INVALID_PRICE/AMOUNT_TOO_LARGE.
- [InvalidOrderException](../src/main/java/investment/trading/InvalidOrderException.java): 잘못된 주문 형식. 이 예외 상속만으로 도메인 상속 학습 목표를 충족한다고 보지 않는다.

## 6. 계좌·거래 메소드

### Order·Transaction·TradeResult

| 타입·메소드 | 입력·반환·설계 이유 |
| --- | --- |
| [Order](../src/main/java/investment/trading/Order.java) 생성자 | type/code/quantity 불변 요청. null 종류·빈 코드·0 이하 수량은 InvalidOrderException. 수수료·잔액 판정은 하지 않음 |
| [Transaction](../src/main/java/investment/trading/Transaction.java) 생성자 | type/code/quantity/price/fee 체결 기록. 기본 record 생성자가 모든 거래 규칙을 검사하지는 않음. 서비스가 검증한 뒤 생성 |
| Transaction.amount() | price×quantity → long, multiplyExact |
| Transaction.cashChange() | BUY는 -(대금+수수료), SELL은 대금-수수료 |
| [TradeResult](../src/main/java/investment/trading/TradeResult.java) 생성자 | status/transaction/message. FILLED일 때만 transaction 존재하도록 검사 |
| TradeResult.filled(transaction), rejected(status,message) | 패키지 내부 팩토리. 성공 또는 정상 거절 결과 생성 |
| isFilled(), filledTransaction() | 성공 여부, Optional 체결 기록. 거절을 성공처럼 처리하지 않음 |

Order는 요청이고 Transaction은 실제 성공 체결이다. 실패 주문을 TransactionHistory에 넣지 않는다. HOLD도 Order로 만들지 않는다.

### TradeService·PriceSource

[TradeService 소스](../src/main/java/investment/trading/TradeService.java), [PriceSource 소스](../src/main/java/investment/trading/PriceSource.java)

| 메소드 | 처리·호출 | 상태 변경 |
| --- | --- | --- |
| TradeService(prices), (prices,fees) | 시세·수수료 주입. 1인자 생성자는 기본 10bp 호환용 | 의존 객체 저장만 |
| execute(account,order) | 등록 여부→현재가→대금/수수료→매수 비용/보유량→Transaction→account.settle→TradeResult | 성공 시 계좌 변경. 예상 거절은 결과, null/내부 손상은 호출 오류 예외 |
| maxBuyQuantity(cash,price) | 주입 FeePolicy.maxBuyableQuantity에 위임 | 없음 |
| maxBuyQuantityByPercent(cash,price,percent) | 1~100 검사, 오버플로 없는 비율 예산 계산 후 위 메소드 | 없음. 메뉴는 제외지만 호환 함수 유지 |
| PriceSource.priceOf(code) | 가격 조회 계약 | 구현에 위임 |
| PriceSource.containsSymbol(code) | default는 가격 0을 미등록으로 판단 | 등록 목록이 있으면 재정의. 스냅샷 어댑터는 정확한 목록으로 구분 |

정상 거절: 없는 종목·잘못된 가격·잔액/보유 부족·산술 초과. 예: 매도는 대금+수수료를 더할 필요가 없다. BUY 분기에서만 해당 합계 초과를 검사한다.
예외와 결과를 구분해야 UI는 잘못된 숫자를 재입력하고 봇은 예상 거래 거절을 HOLD로 처리할 수 있다. 그 UI/Game 처리는 아직 미구현이다.

### FeePolicy

[소스](../src/main/java/investment/trading/FeePolicy.java)

| 메소드 | 의미·핵심 이유 |
| --- | --- |
| FeePolicy(), FeePolicy(bp) | 기본 10bp 또는 설정 주입. 0~10000 범위로 제한 |
| fee(amount) | 거래대금×bp/10000 원 단위 올림. 몫/나머지로 나눠 곱셈 초과 회피. 음수 대금 거절 |
| maxBuyableQuantity(budget,price) | [0,budget/price] 이진 탐색. 가격 양수 검사, 0 이하 예산은 0 |
| static feeOf/buyCost/sellProceeds | 기존 기본 10bp 호출 호환용. 설정 수수료 모드의 새 호출에 사용하지 않음 |

MAX 판정은 `gross+fee <= budget`을 넘치게 계산하는 대신 `fee(gross) <= budget-gross`로 비교한다. 후보 중간값도 합계 오버플로를 피한다. 가능한 수량 q가 예산 이내이고 q+1은 초과하는 두 경계가 테스트 근거다.

### Account·Portfolio·Holding·TransactionHistory

| 타입·메소드 | 역할과 변경 내용 |
| --- | --- |
| [Account](../src/main/java/investment/trading/Account.java)(initialCash) | 음수 자금 거절, 비어 있는 Portfolio/TransactionHistory 소유 |
| getCash(), quantityOf(code), getTransactions() | 조회. 거래 목록은 수정 불가 복사본 |
| snapshot(prices) | Portfolio의 보유분과 현금을 AccountState.of에 전달해 독립 평가 값 생성 |
| settle(transaction) | package-private. 새 현금·매도 수량 사전 검사→보유 반영→현금·기록 확정 |
| [Portfolio](../src/main/java/investment/trading/Portfolio.java).quantityOf/holdings | 코드별 수량, 보유 목록 복사. 클래스 자체도 package-private |
| Portfolio.add(code,quantity,price) | 신규 Holding 생성 또는 기존 addShares |
| Portfolio.remove(code,quantity) | removeShares 후 전량 매도라면 Map에서 제거 |
| [Holding](../src/main/java/investment/trading/Holding.java)(code,quantity,price) | 양수 수량/가격 검사, 총 원가=quantity×price를 안전하게 초기화 |
| getCode/getQuantity/getTotalCost/getAveragePrice | 평균가는 totalCost/quantity 내림인 표시용 값 |
| profit(currentPrice) | 현재가×수량-총 원가. 수수료 제외 손익 |
| addShares(quantity,price) | 새 수량·총 원가를 모두 계산한 뒤 필드 변경 |
| removeShares(quantity) | 비례 원가를 내림 차감. BigInteger 중간 계산, 저장은 long. 전량은 원가 0 |
| toString() | 코드·수량·표시 평균가 문자열. 거래 계산 근거가 아님 |
| [TransactionHistory](../src/main/java/investment/trading/TransactionHistory.java).add/snapshot/size | 성공 기록 추가·불변 복사·건수. 패키지 내부 보조 타입 |

LinkedHashMap은 코드별 검색과 일관된 보유 삽입 순서를 제공한다. ArrayList는 체결 순서 보관에 사용한다. 'final Portfolio'라고 내부 내용까지 불변인 것은 아니며, 접근 범위·검사·조회 복사로 보호한다.

현재는 내부 필드를 순서대로 확정하는 구조다. 정상적으로 예상하는 거절·산술 오류가 변경 전에 발생하도록 설계·회귀 검증했다. DB 트랜잭션·멀티스레드 안전성을 보장하는 구조라고 설명하지 않는다.

## 7. 시장·가격 메소드

| 타입·메소드 | 역할·입출력·상태 |
| --- | --- |
| [TradableAsset](../src/main/java/investment/market/TradableAsset.java).code/currentPrice/riskLevel | 모델에 필요한 읽기 전용 계약. 상태 변경 없음 |
| [CommonStock](../src/main/java/investment/market/CommonStock.java) 생성자 | code/name/risk/current/previous. 최초 4인자 생성자는 previous 없음. 코드·가격·분류는 QuoteSnapshot 불변식 재사용 |
| CommonStock.withPrice(price) | 패키지 내부. 직전 가격을 보존하는 새 종목 반환, 기존 record 변경 안 함 |
| CommonStock.snapshot() | 일반 주식 QuoteSnapshot 생성 |
| [StockCatalog](../src/main/java/investment/market/StockCatalog.java).standardStocks() | 가상 6종 불변 목록. private 생성자로 팩토리 전용 사용 |
| [PriceModel](../src/main/java/investment/market/PriceModel.java).nextPrice(asset,context) | 다음 가격 long 반환 계약 |
| [RandomWalkPriceModel](../src/main/java/investment/market/RandomWalkPriceModel.java)(turnsPerDay) | 양수 하루 턴 수 주입 |
| RandomWalkPriceModel.nextPrice | 위험군 σ→턴 수익률→±8% 제한→원 반올림→1원 하한. long 초과 거절, 종목 변경 안 함 |
| [Market](../src/main/java/investment/market/Market.java)(stocks,model,seed) | 빈 목록·중복 코드 거절, 코드순 복사, 전용 Random 소유 |
| Market.standard(config) | 표준 6종+RandomWalkPriceModel(config.turnsPerDay)+config.marketSeed 조립 |
| stocks() | 현재 불변 CommonStock 목록 복사 |
| snapshot() | 현재 턴·종목 QuoteSnapshot. 시세/RNG를 진행하지 않음 |
| advancePrices() | 다음 턴 검사→전체 시드 난수 확보→모델 계산→전체 결과 검증→상태 교체 |
| snapshotOf(turn,stocks) | private 공통 스냅샷 조립 함수 |

가격은 `r=0.0005/7+(sigma/sqrt(7))*Z`, 다음 가격은 `max(1,round(price*(1+r)))`다. 방어/일반/성장 σ는 0.01/0.02/0.03. 기본 데이터·수치는 [시장 설명](MARKET_ENGINE.md)을 참고한다.
BigDecimal은 long 가격의 곱셈·반올림·초과 검사를 위해 사용한다. 모든 금액을 소수로 저장하는 것은 아니다.

Market은 전체 계산이 끝날 때까지 기존 stocks/turn을 바꾸지 않는다. pendingGaussian은 같은 턴 모델 실패 후 재시도할 때 같은 난수를 재사용하게 한다. 순수 PriceModel이 외부 객체를 변경하는 경우까지 복구하는 장치는 아니다.

## 8. 전략과 행동 메소드

### 공통 계약·행동 값

| 타입·메소드 | 의미 |
| --- | --- |
| [TradingStrategy](../src/main/java/investment/strategy/TradingStrategy.java).decide(market,account) | 공개 현재 시세와 자신의 계좌 조회만 읽고 TradeDecision 반환 |
| [TradeDecision](../src/main/java/investment/strategy/TradeDecision.java) 생성자 | HOLD는 코드 없음/수량 0, BUY/SELL은 코드 있음/양수 수량 |
| hold()/buy(code,q)/sell(code,q) | 조건에 맞는 행동 값 생성 |
| toOrder() | HOLD는 Optional.empty, 나머지는 기존 OrderType의 주문 |

판단과 체결을 나눈 이유: 전략을 바꿔도 계좌·거래 검증을 복제하지 않고, 같은 시세·계좌로 전략만 독립 테스트할 수 있다.

### RandomStrategy

[소스](../src/main/java/investment/strategy/RandomStrategy.java)

| 메소드 | 설명 |
| --- | --- |
| 생성자 (seed,fees)/(Random,fees) | 시장과 분리된 봇 난수·거래와 동일 FeePolicy 주입 |
| decide | nextInt(3)로 BUY/SELL/HOLD 각 1/3 |
| buy (private) | 일반 주식 코드순 후보에서 1개 추첨. 현금/10 예산의 수수료 포함 max 수량. 0이면 HOLD |
| sell (private) | 현재 시세가 있는 일반 주식 보유분 추첨, 보유량/4 올림 매도 |

매매 불가면 재추첨하지 않는다. 난수 내부 상태만 전진하며 계좌·시장 원본을 바꾸지 않는다. 최초 이전 가격 없음은 Random의 HOLD 사유가 아니다.

### MomentumStrategy — 현재 소스에는 있으나 PR #9 미병합

[소스](../src/main/java/investment/strategy/MomentumStrategy.java), [세부 규칙](STRATEGIES.md)

| 메소드 | 설명 |
| --- | --- |
| MomentumStrategy(fees) | 거래와 같은 수수료 정책 주입, 난수 없음 |
| decide | -1% 보유분 50% 올림 매도 우선. 없으면 +1% 이상 상승률순·동률 코드순 첫 후보 매수 |
| maxBuyQuantity (private) | 현금/5 예산 상한과 매수 후 대상 종목 비중 40%를 만족하는 최대 q 탐색 |
| hasSignalData | 현재 일반 주식·이전 가격 존재 여부 |
| changeTimesHundred | 100×(현재-이전), BigInteger 경계 계산 |
| isUpOnePercent/isDownOnePercent | 위 값과 ±이전 가격을 비교. 실수 오차 없이 포함 경계 판정 |
| compareReturn | 현재가/이전가를 교차 곱으로 비교. 가격 크기·소수 반올림에 의존하지 않음 |

복수 매도는 코드순 첫 후보다. 최상위 매수 후보가 한도상 불가능하면 HOLD하며 차순위 재탐색은 하지 않는다. 기존 보유분이 시세 상승으로 40%를 넘었다고 강제 매도하는 기능은 없다.
매수 후 비중은 `5*(기존 종목 평가액+추가 거래대금) <= 2*(기존 총자산-수수료)`다. 정수 저장값을 유지하면서 중간 곱셈만 BigInteger로 계산한다.

## 9. 아직 없는 코드와 앞으로의 연결

다음은 **설계 예정**이며 현재 실행 가능한 메소드 설명으로 사용하면 안 된다.

- Player가 ID·이름·계좌 관련 공통 기능을 보유하고 HumanPlayer/BotPlayer가 decide를 오버라이딩해 재사용한다.
- BotPlayer는 TradingStrategy 타입으로 판단을 위임한다. HumanPlayer는 콘솔 조회·입력·MAX와 EOF를 처리한다.
- Game이 같은 턴 스냅샷을 3명에게 주고 유효 행동 뒤 Market.advancePrices를 한 번 호출한다.
- GameClock이 5일/7턴을 관리하고 마지막 갱신 후 순위를 만든다. 형식 오류/거절은 같은 턴 재입력 또는 봇 HOLD로 분리한다.
- ConsoleView와 입력/순위 DTO는 [콘솔 계약](CONSOLE_CONTRACT.md)에만 정의돼 있다. 도메인 계산을 콘솔에 복제하지 않는다.

Player 구조를 추가할 때 실제 상속·오버라이딩·공통 기능 재사용·호출 위치를 이 가이드의 구조도와 메소드 표에 추가한다. 현재 구조도에 미구현 클래스를 구현된 것처럼 넣지 않는다.

## 10. 코드로 따라가는 실행 예시

아래 거래·시장·전략 흐름은 테스트에서 실행 가능한 모듈 협력이며 아직 Main에서 모두 호출하지는 않는다.

### 매수와 매도

```mermaid
sequenceDiagram
    participant C as 호출부 또는 테스트
    participant S as TradeService
    participant F as FeePolicy
    participant A as Account
    participant P as Portfolio/Holding
    C->>S: execute(account, order)
    S->>S: 종목/가격/수량별 조건·대금 검증
    S->>F: fee(amount)
    alt 정상 거절
        S-->>C: rejected TradeResult (계좌 불변)
    else 체결 가능
        S->>A: settle(transaction)
        A->>A: 새 현금·매도 수량 사전 검사
        A->>P: add/remove → 원가·수량 반영
        A->>A: 현금·성공 기록 확정
        S-->>C: FILLED TradeResult
    end
```

수량 0 같은 형식 오류는 execute 이전 Order 생성자에서 거절된다. 위 그림의 '거래 거절'과 구분한다.

검산 예: 현금 1,000,000원으로 10,000원×3주 매수. 대금 30,000·수수료 30 → 현금 969,970·수량 3·원가 30,000. 같은 시세 총자산 999,970.
이후 12,000원에 1주 매도. 수수료 12·입금 11,988 → 현금 981,958·수량 2·원가 20,000. 현재 평가액 24,000·수수료 제외 평가손익 4,000·총자산 1,005,958.

### 시세 갱신

```text
Market.advancePrices()
 → 모든 종목의 현재 가격을 previous에 복사
 → 코드순 Z 확보(pendingGaussian)
 → 각 종목마다 PriceContext → priceModel.nextPrice
 → CommonStock.withPrice로 새 상태 구성
 → 전체 MarketSnapshot 생성 성공
 → stocks/turn 교체, pendingGaussian 해제
```

10,000원·Z=1·일간 변동성 2%·하루 7턴 → 10,076원. 이전 스냅샷은 10,000원을 계속 읽는다. 새 턴 TradeService는 새 PriceSource로 조립하고, 결산도 새 시세로 Account.snapshot을 호출한다.

### 전략 판단과 주문 연결

```text
marketSnapshot + account.snapshot(marketSnapshot.asPriceSource())
 → TradingStrategy.decide(...)
 → TradeDecision
 → toOrder(): HOLD면 비어 있음
 → BUY/SELL이면 같은 턴 시세/수수료의 TradeService.execute
 → 체결 결과를 표시/처리 (Game·콘솔 연결은 예정)
```

Random 예: 현금 100,000·종목 가격 1,000이면 매수 예산 10,000. 10주는 비용 10,010으로 불가, 9주는 9,009로 가능하다.
Momentum 비중 예: 현금 10,000·대상 60주×100원=6,000·총자산 16,000. 4주 추가 시 종목 6,400이지만 수수료 1원으로 총자산은 15,999라 40% 초과. 3주가 한도다. 수수료 0이면 4주가 가능하다.

## 11. 실제 설계 개선 사례

| 이전 문제/안 | 현재 개선 | 이유·근거 |
| --- | --- | --- |
| 절삭 평균가×수량으로 원가 복원 | totalCost 보존, 평균가 파생 | 반복 매수·부분 매도 손익 정확성. Pr3ReviewRegressionTest |
| 최대 수량을 한 주씩 감소 | FeePolicy 이진 탐색·안전 비교 | 큰 예산의 오버플로·반복 수 감소. 경계 및 q/q+1 검증 |
| 매도에도 매수 비용 합계 검사 | BUY 분기에서만 amount+fee 검사 | 표현 가능한 매도 순입금을 잘못 거절하지 않음 |
| 고정 static 수수료만 사용 | 생성자로 FeePolicy 주입 | 거래·MAX·전략이 같은 정책 사용, 20bp 테스트 가능 |
| Notion 이름으로 전면 교체 계획 | AccountState/OrderType/FILLED 등 기존 API 재사용 | 중복 DTO·불필요한 rename 회피, 실제 계산 문제에 수정 집중 |
| live 시세를 주문 사이에 읽을 위험 | 스냅샷 어댑터 | 같은 턴의 참가자 체결 가격 공정성 |
| 종목마다 계산·상태 혼합 가능성 | 종목은 불변 값, PriceModel은 계산, Market은 조율 | 가격 정책 독립 테스트·전체 갱신 실패 보호 |
| ETF를 포함한 확대 계획 | 6종·2전략·35턴으로 범위 확정 | 미완성 확장 대신 OOP/완주/이해도·제출 일치에 집중 |

근거는 [수정 전 검증](reviews/PR_3_REVIEW.md), [규약 비교](CONTRACT_COMPARISON.md), [범위 결정](SCOPE.md), 실제 Git/테스트에 있다. 코드가 없었던 설계안을 실행한 초기 프로그램이라고 표현하지 않는다.

## 12. 교수님 질문 대비

| 질문 | 코드에서 보여줄 위치와 답의 핵심 |
| --- | --- |
| Account와 TradeService를 나눈 이유? | 서비스는 시세/주문 검증·금액 계산, 계좌는 자기 상태 반영·조회. 입력은 별도 |
| private이면 은닉성이 완성되나? | setter·내부 참조 노출·컬렉션 수정 가능성도 확인. package-private 보조 타입·조회 복사와 함께 설명 |
| snapshot은 왜 필요한가? | 원본 보호+같은 턴 시세 고정. 생성 후 원본 갱신해도 기존 조회 값 유지 |
| PriceModel 인터페이스의 실제 호출은? | Market.advancePrices의 priceModel.nextPrice. 테스트에서 다른 정책·오류 모델 주입 |
| 두 전략의 다형성은? | TradingStrategy 변수/List로 동일 decide 호출. 게임 호출은 Player 구현 후 추가 설명 |
| 상속을 어디서 재사용하나? | 현재 도메인 Player 계층 미구현이라고 답한다. 구현 후 공통 상태·메소드와 오버라이딩/호출을 보여준다 |
| 왜 record인가? | 불변 값·생성자 검증·값 비교. 컬렉션은 별도 복사가 필요 |
| 총 원가와 평균가는 왜 둘 다 설명하나? | 원가는 정확한 장부 값, 평균가는 표시용 내림. 평균가로 원가 복원하면 나머지 손실 |
| BigInteger가 왜 필요한가? | long 저장 범위 안의 값끼리도 비율 교차 곱이 넘칠 수 있음. 중간 계산만 확장 |
| HOLD와 0주 주문은 같나? | HOLD는 주문 없음. Order 수량 0은 형식 오류 |
| 실패했는데 계좌가 바뀌지 않는 근거? | 사전 검사·변경 순서와 회귀 테스트. 모든 동시성/메모리 오류를 보장한다고 과장하지 않음 |
| AI 코드를 무엇을 검토·수정했나? | 원가·수수료·오버플로·실패 보존의 전후 코드/PR/테스트를 설명. 팀원이 직접 이해·재실행해야 함 |

## 13. 코드 수정·재실행 연습

| 연습 | 수정·확인 위치 | 그대로 유지할 계약 |
| --- | --- | --- |
| 수수료를 10→20bp | GameConfig를 조립할 때 값 변경, 같은 FeePolicy 주입. 금액·MAX·전략 테스트 실행 | 여러 클래스의 static 상수를 따로 바꾸지 않음 |
| 가상 종목 이름·시작가 변경 | StockCatalog, 필요 fixture·문서. 종목 수/위험군 2개씩 확인 | 실제 시세 API 추가 없음 |
| Random 예산 10% 변경 | Random.buy 예산 줄, 규칙 문서·경계 기대값 함께 변경 | TradeService/FeePolicy 계산 복제 금지 |
| Momentum 1%/40% 변경 | 신호 비교·비중 조건·경계 테스트와 전략 문서 | 소수 비교로 바꿔 정밀도를 잃지 않음 |
| 가격 모델 교체 | 새 PriceModel 구현 후 Market 생성자에 주입 | 종목·계좌·TradeService의 거래 API는 유지 |
| 입력 오류 메시지 수정 | 이후 ConsoleView·콘솔 테스트 | 오류가 턴 소모/거래 실행으로 바뀌지 않음 |

연습은 별도 브랜치에서 하고 제출 규칙 변경으로 자동 반영하지 않는다. '어디를 바꾸면 어떤 테스트/문서가 영향을 받는가'를 두 사람이 직접 설명한다. 새 전략 추가는 구조 설명용 예시일 뿐 제외 기능을 다시 필수로 만드는 지시가 아니다.

## 14. 테스트로 소스 확인하기

| 테스트 | 설명할 근거 |
| --- | --- |
| [TradeServiceTest](../src/test/java/investment/trading/TradeServiceTest.java)·[AccountTest](../src/test/java/investment/trading/AccountTest.java) | 정상/거절 거래·금액·상태 반영 |
| [FeePolicyTest](../src/test/java/investment/trading/FeePolicyTest.java)·[HoldingTest](../src/test/java/investment/trading/HoldingTest.java) | 올림·평균/원가·산술 경계 |
| [Pr3ReviewRegressionTest](../src/test/java/investment/trading/Pr3ReviewRegressionTest.java) | 실제로 발견한 결함을 막는 회귀 |
| [AccountStateTest](../src/test/java/investment/trading/AccountStateTest.java)·[SharedContractsTest](../src/test/java/investment/SharedContractsTest.java) | 불변 조회·시세 고정·수수료 주입·API 연결 |
| [MarketTest](../src/test/java/investment/market/MarketTest.java)·[RandomWalkPriceModelTest](../src/test/java/investment/market/RandomWalkPriceModelTest.java) | 시드·순서·오류 복구·수치 검산 |
| [RandomStrategyTest](../src/test/java/investment/strategy/RandomStrategyTest.java)·[MomentumStrategyTest](../src/test/java/investment/strategy/MomentumStrategyTest.java) | 같은 인터페이스의 다른 판단·예산·비중·상태 불변 |
| [MainTest](../src/test/java/investment/MainTest.java) | 실제 진입점은 아직 골격 출력임을 확인 |

최종 확인된 실행은 Java 21.0.12.1 / IntelliJ Maven 3.9.9에서 108개 통과다. 이번 가이드 작성으로 코드를 변경하거나 테스트를 새로 실행한 것은 아니다. 기존 테스트는 해당 버전의 근거이며 이후 코드 수정 시 관련 테스트를 실행한다.

```sh
mvn clean verify
java -jar target/oop-investment-game-0.1.0-SNAPSHOT.jar
```

IntelliJ 내장 Maven 경로와 기존 실행 상세는 PROJECT_STATUS를 참조한다. 문서·소스 대조는 설명의 정확성을 확인하며 실제 게임 완주나 팀원의 이해도를 대신하지 않는다.
