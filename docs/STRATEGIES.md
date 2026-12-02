# 전략 구현·연결 규칙

2026-12-02. 전략은 TradingStrategy.decide(MarketSnapshot, AccountState)를 구현하고 TradeDecision 하나를 반환한다. 원본 Account·Market이나 거래 실행 서비스를 소유하지 않는다.

## RandomStrategy — 구현 완료·PR #8 main 반영

```java
var config = GameConfig.defaults();
var fees = new FeePolicy(config.feeBasisPoints());
TradingStrategy random = new RandomStrategy(config.botSeedBase(), fees);
var decision = random.decide(marketSnapshot, accountState);
// Game/BotPlayer가 BUY/SELL일 때만 decision.toOrder()를 실행할 예정이다.
```

- 생성자: RandomStrategy(long seed, FeePolicy fees), 테스트용 RandomStrategy(Random random, FeePolicy fees).
- 시장과 분리된 봇 전용 Random을 사용한다. 동일 시드·호출 순서·스냅샷이면 같은 결정 시퀀스다. 같은 전략 인스턴스를 여러 봇이 공유하지 않는다.
- nextInt(3)의 0/1/2는 BUY/SELL/HOLD이며 각각 1/3이다. 선택 후 매매할 수 없으면 HOLD, 다른 행동이나 종목으로 재추첨하지 않는다.
- 매수 후보는 현재 공개된 일반 주식만, 코드순 목록에서 무작위 1개. 현재 현금/10 내림 예산으로 FeePolicy.maxBuyableQuantity를 호출한다. 수수료 포함 최대 수량 0이면 HOLD다.
- 매도 후보는 현재 시장에 등록된 일반 주식 보유분(양수 수량)만, 코드순 목록에서 무작위 1개. 보유 수량/4 올림을 곱셈 오버플로 없이 계산한다.
- 최초 이전 가격 없음은 Random의 HOLD 조건이 아니다. 이전 가격이 필요한 Momentum과 다르다.
- 수수료 정책은 Game이 거래 실행에 사용하는 것과 같은 인스턴스를 주입한다. static 기본 수수료 계산을 복제하지 않는다.
- RNG 내부 상태는 결정마다 전진하지만 계좌·시장·거래 기록은 바꾸지 않는다. Game은 봇 거절 시 같은 턴 재호출하지 않고 HOLD로 처리해야 한다.

## 검증

기존 77개+Random 11개=88개 전체 테스트 통과, 실패·오류·생략 0. Oracle Java 21.0.12.1 / IntelliJ Maven 3.9.9에서 clean verify 성공.

- 강제 난수 입력으로 BUY/SELL/HOLD·종목 선택 분기 확인.
- 수수료 포함 현금 10% 예산, 10bp/20bp 주입 차이, long 최대 현금.
- 보유 1/3/4/5/8/Long.MAX_VALUE주의 25% 올림과 초과 매도 방지.
- 빈 시장·현금 부족·미보유·미등록 보유분·제외 ETF의 HOLD.
- 동일 시드 200회 결정 시퀀스, 호출 후 스냅샷·기록 불변.
- 변화하는 시장에서 35회 결정과 체결이 유효하고 시장 난수 흐름에 영향이 없음.

이 35회는 Random 봇 하나의 연결 테스트이며 사람+봇 2명의 105회 행동 게임 완주가 아니다. 실제 Game/BotPlayer 연결은 후속 구현이다.

## MomentumStrategy — 구현 완료, 기능 브랜치

생성자: `MomentumStrategy(FeePolicy fees)`. 같은 TradingStrategy 계약을 구현하며 거래 실행과 같은 FeePolicy를 주입한다. 난수는 사용하지 않는다.

1. 현재 등록된 일반 주식 보유분 중 직전 수익률 -1% 이하 종목을 검사한다. 여러 개면 코드 오름차순 첫 종목의 50% 올림 수량을 매도한다. 매수 신호보다 우선한다.
2. 매도 후보가 없으면 이전 가격이 있는 일반 주식 중 +1% 이상 종목을 상승률 내림차순·동률 코드 오름차순으로 선택한다.
3. 최상위 후보에 대해 현재 현금/5 내림을 수수료 포함 예산으로 사용한다. FeePolicy.maxBuyableQuantity로 가능한 상한을 구한다.
4. 매수 후 해당 종목 평가액이 수수료 차감 후 총자산의 40% 이하인 가장 큰 수량을 이진 탐색한다. 0이면 HOLD하며 차순위 종목을 다시 탐색하지 않는다.
5. 이전 가격 없음·빈 시장·매매 불가·미등록 보유분·제외 ETF는 HOLD 또는 후보 제외다. 최초 이전 가격이 없는 턴은 HOLD다.

### 경계 계산과 구체화

- ±1%는 `100*(현재가-직전가)`와 `±직전가`의 정수 비교로 판정한다. 상승률 순위도 교차 곱으로 비교해 큰 가격의 1원 차이와 동률을 보존한다.
- 매수 후 종목 평가액=`기존 보유량*현재가+추가 거래대금`, 매수 후 총자산=`기존 총자산-수수료`.
- 비중은 `5*매수후종목평가액 <= 2*매수후총자산`으로 검사한다. BigInteger로 중간 곱셈을 처리하며 저장·주문 수량은 long이다.
- 기존 시세 상승으로 이미 한도를 넘은 보유분을 강제로 매도하는 별도 리밸런싱은 추가하지 않는다. 40%는 신규 매수 대상의 매수 후 검사다.
- 위 복수 후보 선택·수수료 반영·0주 HOLD는 기존 수치 규칙을 구현 가능한 계약으로 구체화했다. Game은 같은 시세의 MarketSnapshot과 AccountState를 전달해야 한다.
- 클래스는 원본 Account/Market·거래 기록을 변경하지 않는다. 결과는 Game/BotPlayer가 실행한다.

### 검증 결과

기존 88개+Momentum 20개=**108개 전체 테스트 통과**, 실패·오류·생략 0. Java 21.0.12.1 / IntelliJ Maven 3.9.9에서 clean verify 성공.

- ±1% 포함 경계, long 가격의 경계 1원 차이, 수익률 순위·정확한 비율 동률.
- 매도 우선·복수 매도 코드순·50% 올림(long 최대 수량 포함).
- 수수료 포함 현금 20%·10/20bp 차이, 40% 정확 경계·수수료 차감 후 비중·매수 불가 HOLD.
- 5가지 수수료율×100개 고정 시드 계좌 조건에서 이진 탐색 결과와 독립 전수 수량 검산 일치.
- 기존 계좌·스냅샷·기록 불변, 같은 인터페이스로 Random/Momentum의 다른 행동 확인.
- 두 전략을 35회 시장 갱신에 연결해 거래 유효성·Momentum 매수 후 비중 확인. 사람 입력·105회 행동·GameClock을 포함한 전체 게임 완주 검증은 아직 아니다.

콘솔은 전략을 판단하거나 거래를 실행하지 않는다. [콘솔 계약](CONSOLE_CONTRACT.md)의 입출력만 현영님이 독립 구현한다.
