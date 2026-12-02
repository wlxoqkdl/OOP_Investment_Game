# 전략 구현·연결 규칙

2026-12-02. 전략은 TradingStrategy.decide(MarketSnapshot, AccountState)를 구현하고 TradeDecision 하나를 반환한다. 원본 Account·Market이나 거래 실행 서비스를 소유하지 않는다.

## RandomStrategy — 구현 완료, 기능 브랜치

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

## MomentumStrategy — 미구현

- 직전 수익률 -1% 이하 보유 종목 50% 올림 매도 우선.
- 매도 없으면 +1% 이상 최고 상승 종목, 현금 최대 20%, 매수 후 단일 종목 비중 40% 이하.
- 동률은 코드 오름차순, 최초 직전 가격 없으면 HOLD.
- Random과 같은 FeePolicy·TradingStrategy 계약을 유지한다. 구현·경계 검증은 다음 태스크다.

콘솔은 전략을 판단하거나 거래를 실행하지 않는다. [콘솔 계약](CONSOLE_CONTRACT.md)의 입출력만 현영님이 독립 구현한다.
