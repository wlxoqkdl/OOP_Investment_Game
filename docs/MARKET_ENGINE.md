# Phase 1 시장·가격 엔진

2026-12-02 구현. 범위는 일반 주식 6종이며 ETF·전체 가격 이력 출력·차트는 추가하지 않는다. 기존 거래 API와 금액 계산 코드는 변경하지 않았다.

## 책임과 공개 API

| 타입 | 역할·주요 메소드 |
| --- | --- |
| TradableAsset | 가격 모델이 읽는 code/currentPrice/riskLevel 계약. 상태 변경 메소드 없음 |
| CommonStock | 코드·가상 이름·위험군·현재가·직전 가격을 보관하는 불변 record. snapshot()으로 QuoteSnapshot 생성 |
| PriceModel | nextPrice(TradableAsset, PriceContext) → long. 다음 가격만 계산 |
| RandomWalkPriceModel | 하루 턴 수를 주입받아 일간 추세·변동성을 턴 단위로 환산 |
| StockCatalog | standardStocks()로 가상 일반 주식 6종 제공 |
| Market | standard(GameConfig), snapshot(), advancePrices(), stocks(). 가격 정책에 위임하고 성공 후 시장 상태 교체 |

TradableAsset은 추상 부모 클래스 대신 읽기 전용 인터페이스다. ETF가 제외된 상태에서 상속을 형식적으로 늘리지 않고 가격 정책과 종목 상태를 분리한다. 교수님 상속 평가 근거는 이후 Player/HumanPlayer/BotPlayer의 공통 기능 재사용으로 구현해야 한다.

## 기본 가상 종목

종목과 초기 가격은 이번 구현에서 정한 게임 데이터이며 실제 시세·금융상품이 아니다. 카탈로그 생성 목록과 무관하게 시장 계산·조회는 코드 오름차순이다.

| 코드 | 이름 | 위험군 | 초기 가격 |
| --- | --- | --- | --- |
| DEF01 | 한빛생활 | 방어형 | 10,000원 |
| DEF02 | 푸른식품 | 방어형 | 20,000원 |
| GRO01 | 새봄테크 | 성장형 | 50,000원 |
| GRO02 | 도약바이오 | 성장형 | 25,000원 |
| NOR01 | 중앙산업 | 일반형 | 30,000원 |
| NOR02 | 미래물류 | 일반형 | 40,000원 |

## 가격·갱신 규칙

- 일간 추세 0.0005, 일간 표준편차 방어형 0.01·일반형 0.02·성장형 0.03.
- r=0.0005/turnsPerDay+(sigma/sqrt(turnsPerDay))*Z. 턴 수익률을 [-0.08,0.08]로 제한하고 가격을 원 단위 반올림·최소 1원으로 만든다.
- 가격과 금액의 저장 타입은 long이다. 가격 곱셈·반올림은 BigDecimal로 처리해 Math.round(double)의 long 최대값 포화 대신 표현 범위 초과를 명시적으로 거절한다.
- GameConfig.turnsPerDay와 marketSeed를 사용한다. Random.nextGaussian() 입력을 코드순으로 배정한다. 동일 JDK·설정·종목·시드·모델이면 동일 흐름이다.
- 최초 turn=0·이전 가격 없음. advancePrices() 한 번에 turn+1, 직전 가격을 보존한다. 전체 가격 이력 저장은 추가하지 않았다.
- 계산 중 모델 오류·잘못된 가격이 발생하면 가격·턴은 부분 반영하지 않는다. 해당 턴의 정규난수 입력을 보존해 순수 가격 모델 재시도에서도 난수 흐름이 바뀌지 않는다. 모델 자체의 외부 상태 변경은 계약에서 금지한다.
- 다음 상태와 스냅샷 생성 성공 후 새 상태를 반영한다. 기존 CommonStock·스냅샷·조회 목록은 바뀌지 않는다. 단일 스레드 전제다.

## 거래 연결

```java
var config = GameConfig.defaults();
var market = Market.standard(config);
var turn = market.snapshot();
var prices = turn.asPriceSource();
var service = new TradeService(prices, new FeePolicy(config.feeBasisPoints()));
// 이 turn/prices/service로 같은 턴의 모든 참가자를 처리한다.
// 참가자 처리가 끝난 뒤 다음 시세로 넘어간다.
var next = market.advancePrices();
// 결산·평가는 account.snapshot(next.asPriceSource())를 사용한다.
```

기존 서비스는 생성 당시 스냅샷에 고정되므로 자동으로 새 가격을 읽지 않는다. 다음 턴에는 새 스냅샷으로 서비스를 조립한다. 이 예시의 조립은 Phase 3 Game에 연결할 작업이며 아직 Main은 골격 출력만 한다.

## 검증

Oracle Java 21.0.12.1 / IntelliJ Maven 3.9.9, clean verify **77개 통과(기존 62+신규 15)**, 실패·오류·생략 0. JAR 골격 실행 확인.

- 일반형 10,000원·Z=1 → 10,076원. 같은 조건 방어형 10,039원·성장형 10,114원.
- 일간 추세 환산·위험군 변동성·±8% 제한·1원 하한·long 초과 거절.
- 6종목/위험군별 2종, 입력 목록 순서와 조회 호출 횟수에 무관한 35회 난수 재현, 다른 시드의 첫 갱신 차이.
- 직전 가격·스냅샷 독립성·코드순 모델 호출·문맥 복사·중복 코드 거절.
- 모델 오류·가격 0 거절 시 가격/턴 보존과 같은 난수 입력 재시도.
- 3개 계좌의 같은 턴 체결가, 갱신 후 총자산 재평가, 미등록 코드 거절 후 계좌 보존.

35회 시장 갱신 검증은 사람/봇 105회 행동을 포함한 게임 완주 검증이 아니다. 위 수치는 Phase 1 검증 기록이다. 이후 Random은 main 반영, Momentum은 PR #9 후보로 구현했다. 최신 코드 설명은 [CODE_GUIDE](CODE_GUIDE.md)와 [전략 문서](STRATEGIES.md), 진행 상태는 PROJECT_STATUS를 따른다.
