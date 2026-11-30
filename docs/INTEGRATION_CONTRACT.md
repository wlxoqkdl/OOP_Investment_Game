# 병합·버전·공개 계약 기준 v1

> 2026-12-01: 아래 내용은 과거 Notion 원본 이식안이다. 사용자가 혼합안을 채택했고 실제 구현은 [공통 계약 v2](SHARED_CONTRACTS.md)가 우선한다. 현재 API·수정 결과·원격 PR 상태는 v2를 따른다.

> 2026-11-30 재분석: 이 문서는 Notion 원본을 그대로 이식하는 목표안이다. [규약 비교 및 최종 권장안](CONTRACT_COMPARISON.md)에서는 기존 이름·동등한 호출 방식의 재사용을 권장한다. 아래 rename·내부 상태 교체를 모두 필수 병합 조건으로 해석하지 않는다. Notion의 실제 계약 변경 및 팀원 합의는 아직 완료되지 않았다.

기준일: 2026-11-30. Notion의 [UML 계약](https://app.notion.com/p/418d3bc4b0858186a777d4ba96276452), [개발 기준안](https://app.notion.com/p/418d3bc4b0858101a21bc1286872a1f0), [협업규칙](https://app.notion.com/p/416d3bc4b08581b28373f1c943fc4fa6)을 코드에 적용하기 위한 규약이다.
Notion에 없는 필드명·타입 표현과 단계 순서는 이 문서의 구현 제안이며 팀원 공동 검토 전이다. 기존 Notion과 원격 PR은 수정하지 않았다.

## 1. 도구 버전

| 항목 | 통일 기준 | 근거·적용 상태 |
| --- | --- | --- |
| Java 언어·컴파일 타깃 | 21, preview 미사용 | Notion 및 PR #1/#3 pom.xml의 release=21 |
| JDK 실행 환경 | 양쪽 Java 21, 재현 검증 시 동일 배포판·패치 기록 | 현재 로컬 Oracle 21.0.12.1 확인, 최현영 PC 상세 버전 미확인 |
| Maven | 3.9.11 | 골격 검증 기록의 버전. 현재 셸 PATH에는 mvn 없음; 양쪽 설치 확인 필요 |
| JUnit Jupiter | 5.13.4 | 기존 pom.xml 유지 |
| maven-compiler-plugin | 3.14.1 | 기존 pom.xml 유지 |
| maven-surefire-plugin | 3.5.4 | 기존 pom.xml 유지 |
| maven-jar-plugin | 3.4.2 | 기존 pom.xml 유지 |
| 좌표·인코딩 | investment:oop-investment-game:0.1.0-SNAPSHOT / UTF-8 | 기존 pom.xml 유지 |
| 빌드 시스템 | Maven만 사용 | PR #2의 Gradle 설정을 #3과 중복 반영하지 않음 |

최신 버전으로의 임의 업그레이드는 하지 않는다. IntelliJ Project SDK·language level과 Maven runner/importer JDK를 모두 21로 지정한다. IDE 버전 자체의 일치는 필수가 아니다.
버전 변경 시 pom.xml·문서·양쪽 테스트를 한 PR에서 갱신한다. 현재 main에는 pom.xml이 없으며 이 설정은 #1/#3에 존재한다. Maven Wrapper는 현재 없으므로 ./mvnw가 있다고 가정하지 않는다.

검증 명령: `java -version`, `mvn -version`, `mvn clean verify`, `java -jar target/oop-investment-game-0.1.0-SNAPSHOT.jar`.
PR에는 실제 JDK 배포판·패치, Maven 버전, 커밋 SHA, 테스트 결과와 콘솔 실행 결과를 기록한다.

## 2. 패키지·소유권

| 소유자 | 패키지·파일 |
| --- | --- |
| 이진태 | investment.Main, investment.config, investment.game, investment.market, investment.player, investment.ui |
| 이진태 | investment.strategy의 TradingStrategy·TradeDecision·Action·RandomStrategy·MomentumStrategy |
| 최현영 | investment.trading 전체: Account·AccountState·Portfolio·Holding·AccountSnapshot·HoldingSnapshot·Order·OrderSide·Transaction·TradeResult·TradeStatus·TradeService·FeePolicy |
| 최현영 | investment.strategy의 ConservativeStrategy·AggressiveStrategy |
| 공동 검토 | 공유 API·DTO, pom.xml, 문서와 통합 테스트. 실제 수정자는 PR에 명시 |

시장과 계좌 스냅샷은 각 소유 패키지에 둔다. strategy는 양쪽 불변 스냅샷과 공통 계산 정책에 의존한다. trading은 시장의 불변 DTO에만 의존하고, market은 trading에 의존하지 않는다. game/Main에서 조립한다. 다른 담당 파일 변경은 이유·영향·테스트를 PR에 남기고 소유자 리뷰를 받는다.

## 3. 공통 공개 API

아래는 Notion에 명시된 서명을 우선한 목표 계약이다. 현재 PR #3에 이미 적용된 API 목록이 아니다.

```java
// investment.market
MarketSnapshot Market.snapshot();
MarketSnapshot Market.advancePrices();
long PriceModel.nextPrice(TradableAsset asset, PriceContext context);

// investment.trading
AccountSnapshot Account.snapshot(MarketSnapshot market);
long FeePolicy.fee(long grossWon);
long FeePolicy.maxBuyableQuantity(long budgetWon, long unitPriceWon);
TradeResult TradeService.execute(Account account, Order order, MarketSnapshot market);

// investment.player / investment.strategy
TradeDecision Player.decide(MarketSnapshot market, AccountSnapshot account);
TradeDecision TradingStrategy.decide(MarketSnapshot market, AccountSnapshot account);
// investment.game
void Game.run();
```

FeePolicy는 GameConfig.feeBasisPoints를 생성자로 받는 인스턴스이며 기본값 10이다. 생성자는 기본안 `FeePolicy(int feeBasisPoints)`로 고정해 구현한다. TradeService에는 같은 FeePolicy 인스턴스를 주입한다. 시장은 execute 호출 때 명시적으로 넘겨 오래된 PriceSource를 계속 참조하는 문제를 피한다.

### DTO 구체화 제안

Notion은 DTO의 의미를 정했으나 전체 생성자·정확한 필드명은 공통 타입 PR에서 확정하도록 남겼다. 아래 이름을 구현 기본안으로 사용하고, 변경 시 양쪽 호출부를 같은 PR에서 검증한다.

| 타입 | 구현 기본안 | 소유자 |
| --- | --- | --- |
| QuoteSnapshot | code:String, currentPriceWon:long, previousPriceWon:OptionalLong, assetType:AssetType, riskLevel:RiskLevel | 이진태 |
| MarketSnapshot | turn:int, quotes:Map<String, QuoteSnapshot> | 이진태 |
| HoldingSnapshot | code:String, quantity:long, totalCostWon:long | 최현영 |
| AccountSnapshot | cashWon:long, holdings:Map<String, HoldingSnapshot>, totalAssetsWon:long | 최현영 |
| TradeDecision | action:Action, code:Optional<String>, quantity:long | 이진태 |
| Order | side:OrderSide, code:String, quantity:long | 최현영 |

AssetType의 기본 값은 COMMON_STOCK/ETF, RiskLevel은 DEFENSIVE/NORMAL/GROWTH로 제안한다. ETF 위험 등급의 구체 배정은 상품 데이터 PR에 명시한다.
컬렉션과 요소는 방어적으로 복사·불변으로 노출한다. 정렬은 복사 Map의 순회 순서에 기대지 않고 코드 오름차순으로 명시한다. PriceContext는 갱신 전/이번 갱신 가격과 Z를 보관하되 전략에 노출하지 않는다.

최초 시세는 turn=0, 이전 가격 없음. 매 행동 라운드 후 갱신으로 turn이 1씩 증가하며, 35번째 갱신 결과 turn=35로 결산하는 것을 구현 기본안으로 정한다.
Action은 BUY/SELL/HOLD, OrderSide는 BUY/SELL. HOLD는 code 비어 있음·quantity=0이며 주문을 만들지 않는다.
금액·가격·수량·남은 총 원가는 long, 수익률만 double. 평균 단가는 총 원가에서 산출하고, 그 값을 곱해 총 원가를 복원하지 않는다.

### 결과·실패 규약

| Notion 기준 TradeStatus | 의미 |
| --- | --- |
| EXECUTED | 성공. 수수료·거래 기록이 결과에 존재 |
| INVALID_QUANTITY | 수량 0 이하 |
| UNKNOWN_SYMBOL | 미등록 코드 |
| INSUFFICIENT_CASH | 수수료 포함 현금 부족 |
| INSUFFICIENT_HOLDING | 보유량 부족 |
| INVALID_PRICE | 등록 종목의 잘못된 가격 |
| AMOUNT_OVERFLOW | 금액·수량 계산 범위 초과 |

TradeService에서 예상 거절을 TradeResult로 반환한다. Order 생성 시 수량 0을 먼저 예외로 막아 INVALID_QUANTITY 경로를 없애지 않는다. null 필수 객체와 내부 불변식 손상은 프로그래밍 오류로 구분한다. 미등록 심볼과 잘못된 시세는 별도로 판정한다.
사람의 거절은 재입력, 봇의 거절은 HOLD. ConsoleView가 문자·정수 변환·잘못된 메뉴 입력을 처리한다.

## 4. PR #3에서 해소할 차이

이 표는 이름 변경·어댑터로 해결되는 항목과 동작 수정이 필요한 항목을 모두 포함한다. 모든 항목은 아직 미해소다.

| 현재 코드 | Notion 기준 목표·필요 조치 | 담당 |
| --- | --- | --- |
| AccountState가 공개 조회 record, HoldingState가 평균가 중심 | AccountState는 내부 불변 원장, 공개 AccountSnapshot·HoldingSnapshot을 별도 제공 | 최현영 |
| Account가 cash·Portfolio·history를 순서대로 변경 | 변경 후 현금·보유·총 원가·기록을 포함한 불변 AccountState를 먼저 완성한 후 단일 교체 | 최현영 |
| Holding이 평균가만 보관하고 추가 매수 때 평균가×수량 사용 | 총 매입 원가 보관. 부분 매도 차감은 floor(기존 원가×매도량/기존 수량), 전량 매도 시 원가 0 | 최현영 |
| OrderType, FILLED 등 PR 전용 이름 | OrderSide, EXECUTED 및 표준 실패 코드로 전환, 관련 테스트·호출부 함께 변경 | 최현영 |
| snapshot(PriceSource), execute(Account,Order), 생성자 PriceSource | snapshot(MarketSnapshot), execute(Account,Order,MarketSnapshot)와 FeePolicy 주입 | 공동, 각 소유 영역 |
| FeePolicy static 10bp 상수 | 생성자 수수료 주입, fee/maxBuyableQuantity 인스턴스 API, 20bp 회귀 | 최현영 |
| maxBuyQuantity 한 주씩 감소, 큰 값에서 비용 덧셈 overflow 가능 | 이진 탐색, 예산 비교 시 오버플로 안전 처리, q 가능·q+1 불가 경계 검증 | 최현영 |
| Order 생성자에서 수량 오류 예외 | 거래 결과 INVALID_QUANTITY로 거절, 실패 상태 보존 | 최현영 |
| 미등록 종목도 INVALID_PRICE | UNKNOWN_SYMBOL과 INVALID_PRICE 구분 | 최현영 |
| GameConfig 없음, 시작 자금 연결 TODO | 이진태가 설정 생성·조립, 최현영은 주입 값 사용 | 공동 |

원가 차이 예: 1원에 2주, 2원에 1주를 사면 총 원가 4원이다. 평균가를 1원으로 절삭 저장한 뒤 다시 2원에 1주를 사면 현 구현은 기존 원가를 3원으로 복원해 총 5원으로 계산한다. 정확한 총 원가는 6원이다. 공개 스냅샷 이름만 바꿔서는 이 손실을 해결할 수 없다.
부분 매도 기준 예: 원가 10원·3주에서 1주 매도 시 원가 3원 차감, 7원이 남아야 한다(TEST-TRADE-002).

## 5. 브랜치·병합 순서

1. PR #1의 빌드·콘솔·작성자 외 리뷰를 확인하고 main에 병합한다.
2. #3을 최신 main 기준으로 갱신하고 base를 main으로 바꾼다. #1을 squash/rebase 병합했다면 옛 골격 커밋이 diff에 중복되지 않게 거래 변경만 재배치한다. 이미 공유된 브랜치를 임의 force push하지 않는다.
3. 최신 main에서 공통 계약 PR을 준비한다. 이진태는 시장 DTO·전략 API·설정, 최현영은 trading DTO·결과 API를 각각 소유하며 한 통합 후보에서 컴파일을 확인한다. 계약 코드가 준비되지 않은 main을 가정해 상대 브랜치를 깨뜨리지 않는다.
4. #3에서 위 차이를 해소하고 공통 계약을 반영한다. 계약 PR과 #3 사이 의존성은 PR 본문에 기록하고, 계약을 먼저 병합한 뒤 #3의 base diff와 테스트를 다시 확인한다.
5. 이후 각 feature 브랜치는 검증된 최신 main에서 시작한다. 시장→전략→게임 PR을 순서대로 통합하며 의존 PR이 남았으면 main 반영 완료로 표시하지 않는다.
6. #2는 #3에 이관됐음을 기록한 뒤 중복 PR로 닫는 것을 권장한다. 실제 닫기·base 변경·병합은 이번 문서 작업에서 수행하지 않았다.

Phase 0 중간에 계약 스텁을 추가한다면 빈 성공 구현을 완료 처리하지 않는다. 단계별로 실행 가능한 테스트와 최종 게임 수용 테스트를 구분한다.

## 6. PR 완료 기준

- 소유권과 공개 API 변경 내역, 연관 Notion 요구사항·테스트 ID, base/head SHA를 명시한다.
- Maven/JDK 버전 기록 후 `mvn clean verify` 성공, 기존 회귀와 해당 Phase 정상·예외·경계 검증 통과.
- 거래 변경은 현금·수량·총 원가·기록 보존, 계약 변경은 Player/전략/거래 호출부 컴파일 확인.
- 사람·봇은 같은 턴 시세, 참가자당 유효 행동 1회, 실패 시 재입력/HOLD, 마지막 갱신 후 결산.
- 작성자 외 팀원 리뷰, 이진태의 통합 검증. 양쪽 PC 실행 결과는 실제 확인 후 기록한다.
- PR 설명과 PROJECT_STATUS의 상태를 구현/검증/병합으로 구분해 갱신한다. 실행하지 않은 테스트는 미실시로 둔다.

이 규약의 문서 정리는 완료했지만, 실제 API 전환·pom 수정·빌드 재실행·팀원 승인·PR 병합은 완료되지 않았다.
