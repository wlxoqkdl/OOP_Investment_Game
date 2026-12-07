# 현영님 콘솔 작업 계약·Claude CLI 전달 프롬프트

2026-12-02에 작성한 계약입니다. 최현영이 [PR #13](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/13)에서 콘솔 API를 구현했습니다. 현재 게임 연결과 검증 상태는 [PROJECT_STATUS](../PROJECT_STATUS.md)에 기록합니다.
범위와 협업 규칙은 [README](../README.md), 계좌·거래 타입은 [코드 가이드](CODE_GUIDE.md), 현재 통합 상태는 [PROJECT_STATUS](../PROJECT_STATUS.md)를 따른다.

## 1. 역할과 병행 작업

- 이진태: 시장·전략 2종·Player/HumanPlayer/BotPlayer·GameClock·게임 진행·거래 실행·MAX 계산·결산 정렬·최종 통합.
- 최현영: 콘솔 출력·입력 파싱·콘솔 DTO·해당 테스트. 현재 문서의 인터페이스와 출력 데이터로 구현한다.
- 콘솔은 이미 main에 있는 MarketSnapshot·AccountState·Transaction·TradeResult를 사용한다. 시장 엔진 PR #6도 main에 반영됐으며, 아직 없는 Player·GameClock을 기다릴 필요가 없다.
- 화면 문구·공백·구분선은 현영님이 정할 수 있다. 메뉴 번호·메소드·자료형·EOF 의미는 이 계약을 유지한다.
- 계약 변경이 필요하면 실제 코드와 충돌하는 지점·대안을 PR에 기록하고 진태님과 먼저 맞춘다. 임의로 핵심 API를 변경하거나 다른 DTO를 중복 생성하지 않는다.

## 2. 초기 콘솔 구현 PR의 파일 소유권

| 파일 | 담당·규칙 |
| --- | --- |
| src/main/java/investment/ui/ConsoleView.java | 최현영, 입출력·형식 검증·표시 |
| src/main/java/investment/ui/MenuAction.java | 최현영, 아래 enum 값 고정 |
| src/main/java/investment/ui/QuantityInput.java | 최현영, 정수/MAX 선택 값 |
| src/main/java/investment/ui/RankingEntry.java | 최현영, 최종 표시용 값 |
| src/test/java/investment/ui/*Test.java | 최현영, 스트림 주입 단위 테스트 |
| docs/CODE_GUIDE.md의 콘솔 설명 | 최현영, 구현된 메소드·입출력·EOF 규약 갱신 |

Main·Game·game/config/market/player/strategy/trading·pom.xml은 이 작업에서 변경하지 않는다. 핵심 로직 호출은 추후 진태님이 연결한다. 콘솔 확인을 이유로 MainTest나 기존 테스트의 기대값을 변경하지 않는다.
테스트와 PR 설명에 실행·AI 활용 근거를 남긴다. 진태님이 최종 통합 후 프로젝트 진행 문서를 갱신한다.

## 3. 메뉴와 입력 계약

| 번호 | MenuAction | 의미 | 게임에서 행동 소모 |
| --- | --- | --- | --- |
| 1 | QUOTES | 시세 조회 | 없음 |
| 2 | ACCOUNT | 자산 조회 | 없음 |
| 3 | HISTORY | 거래 내역 | 없음 |
| 4 | BUY | 매수 선택 | 실제 체결 성공 후 |
| 5 | SELL | 매도 선택 | 실제 체결 성공 후 |
| 6 | HOLD | 관망 | 있음 |

MenuAction 값은 QUOTES, ACCOUNT, HISTORY, BUY, SELL, HOLD 여섯 개만 둔다. 임의의 종료·취소·비율·설정 메뉴를 추가하지 않는다. 입력 종료는 EOF 신호로 처리한다.
ConsoleView는 행동 소모 여부를 판단하거나 턴을 변경하지 않는다. 표의 게임 처리 규칙은 진태님 구현 책임이다.

### QuantityInput

```java
public record QuantityInput(Kind kind, long quantity) {
    public enum Kind { EXACT, MAX }
    // public static QuantityInput exact(long quantity)
    // public static QuantityInput max()
}
```

- EXACT는 quantity가 1 이상, MAX는 quantity=0이다. null Kind 또는 잘못된 조합은 생성자에서 거절한다.
- exact(n), max() 정적 팩토리를 제공한다. MAX의 0은 '선택값'이며 실제 주문 수량 0을 허용하는 뜻이 아니다.
- 화면에서 EXACT는 십진 숫자 문자열만 허용한다. 앞뒤 공백과 선행 0은 허용하고, 부호·소수점·쉼표·퍼센트는 허용하지 않는다. long을 넘는 값은 오류 안내 후 재입력한다.
- MAX는 대소문자 무관하게 인식한다. 실제 가능한 매수·매도 수량을 콘솔에서 계산하지 않는다.

### RankingEntry

```java
public record RankingEntry(String playerId, String playerName, long totalAssets) {}
```

- ID·이름은 null/공백 불가, totalAssets는 0 이상.
- Game이 계산·정렬한 목록을 전달한다. 콘솔은 전달 순서대로 1위부터 표시하며 재정렬·합산하지 않는다. 동점의 ID 오름차순 처리는 Game 책임이다.
- Player 또는 Account 원본을 화면에 전달하지 않기 위한 최소 표시용 DTO다.

## 4. ConsoleView 공개 메소드

기본 생성자는 아래 하나로 고정한다. 추가 생성자나 전역 System.in/out 참조는 필요하지 않다.

```java
public ConsoleView(java.io.Reader input, java.io.PrintWriter output);
public ConsoleView(java.io.Reader input, java.io.PrintWriter output, java.util.Map<String, String> names);

public java.util.Optional<MenuAction> readMenu();
public java.util.Optional<String> readSymbol();
public java.util.Optional<QuantityInput> readQuantity();

public void showTurn(int day, int turnInDay, int turnsPerDay);
public void showMarket(investment.market.MarketSnapshot market);
public void showAccount(investment.trading.AccountState account);
public void showStatus(investment.trading.AccountState account);
public void showStanding(StandingSummary standing);
public void showOpponentTrades(java.util.List<OpponentTrade> trades);
public void showOrderGuide(investment.trading.OrderType type, String code, long currentPrice, long maxQuantity);
public void showTransactions(java.util.List<investment.trading.Transaction> transactions);
public void showTradeResult(investment.trading.TradeResult result);
public void showRanking(java.util.List<RankingEntry> ranking);
public void showMessage(String message);
public void showError(String message);
```

### Reader·PrintWriter·EOF

- 주입된 Reader를 하나의 BufferedReader로 감싸거나 이미 BufferedReader면 재사용한다. 메소드마다 입력 버퍼를 새로 만들지 않는다.
- 각 입력 메소드는 프롬프트를 출력·flush한 뒤 한 줄을 읽는다. readMenu는 메뉴도 함께 출력한다.
- 형식이 잘못된 줄은 안내하고 해당 메소드에서 반복 입력한다. 유효한 값 또는 EOF가 나올 때만 반환한다.
- 줄의 내용이 빈 문자열인 것과 Reader.readLine()의 null을 구분한다. null만 EOF이며 Optional.empty()를 반환한다. EOF를 HOLD·0·빈 종목으로 변환하지 않는다.
- 읽기와 출력 실패는 UncheckedIOException으로 전달한다. 출력에서는 PrintWriter.checkError()로 flush와 오류 확인을 함께 수행한다. 프롬프트 출력이 실패하면 입력을 읽기 전에 예외를 전달한다. EOF는 읽기 실패와 구분한다.
- 주입받은 입력·출력은 닫지 않는다. System.exit(), 프로세스 종료, Reader.ready()를 이용한 EOF 추정, Scanner의 토큰/줄 혼용을 사용하지 않는다.
- 생성자 null 인자는 즉시 거절한다. 출력·입력 테스트는 StringReader/StringWriter로 수행한다.

### 입력별 세부 동작

- readMenu: 앞뒤 공백 제거 후 정확히 1~6만 허용한다. 0·7·문자·빈 줄은 재입력한다.
- `readSymbol()`은 `String.strip()`으로 앞뒤 공백을 제거한다. 회사 이름 표가 있으면 입력과 이름에서 스페이스를 빼고 비교해 일치하는 종목 코드를 반환한다. 일치하는 이름이 없으면 입력을 `Locale.ROOT` 기준 대문자로 바꿔 반환한다. 빈 줄이면 재입력한다. 종목 존재 여부 확인은 직접 수량 주문에서 TradeService가, MAX 선택에서 게임이 담당한다.
- readQuantity: 위 QuantityInput 규칙대로 반환한다. 현재가·잔액·보유량을 받거나 주문을 생성하지 않는다.
- 각 입력 메소드에서 EOF를 만나면 즉시 Optional.empty()를 반환한다. Game이 미완성 주문과 현재 턴을 중단하고, Main이 '입력이 종료되었습니다.'를 한 번 알린다.

## 5. 출력 데이터와 금지 계산

| 메소드 | 표시할 값·규칙 |
| --- | --- |
| showTurn | 1부터 시작하는 day·turnInDay, 하루 turnsPerDay. 범위 밖 값은 호출 오류로 거절 |
| showMarket | 종목 표시명·현재가·직전 가격·변동률·위험군. 종목 코드순. 이전 가격 없으면 '-' 등으로 표시 |
| showAccount | cash·marketValue·totalAssets 및 보유 종목 표시명·quantity·averagePrice·totalCost·currentPrice·marketValue·profit |
| showStatus | 턴 시작 시 한 줄 요약: cash·marketValue·totalAssets와 보유 종목 표시명·quantity(코드순). 값은 전달된 스냅샷 그대로 |
| showOpponentTrades | 턴 요약의 `[지난 턴]` 다음 한 줄: `[지난 턴 상대 거래] Random DEF01 5주 매도 · Momentum GRO01 12주 매수`. Game이 직전 턴에 체결된 봇 주문만 참가자 순서대로 전달하며, 빈 목록(첫 턴·체결 없음)이면 출력하지 않음 |
| showStanding | 턴 요약의 자산 요약 아래·메뉴 위 한 줄 경쟁 현황: `[경쟁 현황] 현재 n위 · Momentum보다 34,500원 뒤처짐 · 수익률 +0.82%`. 격차가 양수면 '앞섬', 음수면 '뒤처짐', 0이면 '동일'. 순위·격차는 Game이 계산한 `StandingSummary` 값 그대로이며, 수익률만 표시용으로 산출하고 초기 자금 0이면 '-' |
| showOrderGuide | 수량 입력 전 안내: 종목 표시명·현재가와 매수 MAX 가능 수량 또는 매도 보유 수량. 수량은 게임이 `Turn.maxQuantity()`로 계산해 전달하며 콘솔은 계산하지 않음 |
| showTransactions | 전달된 체결 순서 그대로 매수/매도·종목 표시명·수량·가격·수수료. 실패 주문을 기록에 임의 추가하지 않음 |
| showTradeResult | result.message()와 필요 시 status. 체결·거절 결과를 새로 판정하지 않음 |
| showRanking | 전달된 순서대로 순위·ID/이름·totalAssets |
| showMessage/showError | 일반 안내·오류 안내. 오류 문자열을 보고 재입력 흐름을 결정하지 않음 |

- 기존 record 필드명은 실제 코드 그대로 사용한다. AccountState(cash, holdings, marketValue, totalAssets), HoldingState(code, quantity, averagePrice, currentPrice, marketValue, profit, totalCost), Transaction(type, code, quantity, price, fee). Transaction은 유효한 주문 종류와 종목 코드, 양수 수량·가격, 0원 이상 거래대금 이하 수수료를 담는다. 거래대금과 매수 총액은 long 범위 안이다.
- `QuoteSnapshot`은 종목 코드와 시세를 제공한다. `Main`은 `StockCatalog`의 회사 이름을 코드별 표로 만들어 `ConsoleView`에 넘긴다. 종목 표시명은 표에 이름이 있으면 `DEF01 한빛생활`, 없으면 `DEF01`이다. 두 인자 생성자를 쓰면 종목 코드만 표시한다. `showTradeResult()`는 전달받은 결과 문구를 그대로 사용한다.
- 표시용 가격 변동률은 이전 가격이 있을 때 `(currentPrice / (double) previousPrice - 1) * 100`으로 산출할 수 있다. 이는 표시 계산이며 전략 판단·가격 갱신에 사용하지 않는다.
- 원 단위·수량은 long 그대로 표시한다. 천 단위 구분·증감 부호·한글 문구는 허용하되 환경 locale에 따라 테스트가 흔들리지 않게 명시한다.
- 손익·총자산·수수료·원가·가능 수량을 다시 계산하지 않는다. Transaction.amount()/cashChange()처럼 기존 도메인 메소드로 제공되는 값을 표시하는 것은 가능하다.
- 빈 보유 목록·빈 거래 목록·빈 순위는 정상 안내한다. 입력 컬렉션은 변경하지 않는다. 보유 코드순 표시가 필요하면 복사·정렬한다.
- null 인자는 호출 오류로 구분하고 fail-fast한다. 계좌 잔액 부족 등 비즈니스 실패와 혼동하지 않는다.

## 6. 연결 흐름 — 진태님 책임

1. Main이 ConsoleView와 ConsoleDecisionSource를 조립해 Game.standard()를 호출한다. Game은 턴 시작마다 GameClock을 전달하고 Main은 view.showTurn()으로 표시한다. 이어서 Game이 그 턴 시세로 최종 순위 규칙대로 계산한 사람 참가자의 경쟁 현황(Game.HumanStanding)을 ConsoleDecisionSource.updateStanding()에 전달하고, ConsoleDecisionSource가 StandingSummary로 변환해 턴 요약에서 view.showStanding()으로 한 번 표시한다. 직전 턴 봇 체결(Game.BotTrade 목록)은 ConsoleDecisionSource.updateBotTrades()에 전달되고, OpponentTrade로 변환해 [지난 턴] 다음에 view.showOpponentTrades()로 한 번 표시한다.
2. Game이 시세·계좌 조회·체결 기록·MAX 조회가 가능한 읽기 전용 Player.Turn을 만든다. HumanPlayer가 이를 ConsoleDecisionSource에 전달한다. QUOTES/ACCOUNT/HISTORY는 데이터를 표시하고 같은 턴에서 메뉴를 다시 선택한다.
3. BUY/SELL이면 ConsoleDecisionSource가 view.readSymbol()과 view.readQuantity()를 호출한다. 메뉴·종목·수량 중간 EOF는 주문 없이 종료한다.
4. EXACT면 입력 수량을 사용하고, 미등록 종목은 TradeService.execute()가 UNKNOWN_SYMBOL로 거절한다. MAX면 Player.Turn.maxQuantity()가 턴 스냅샷에서 등록 여부를 먼저 확인한다. 매수 MAX는 주문에 쓰는 FeePolicy의 maxBuyableQuantity()를, 매도 MAX는 현재 보유량을 사용한다. 종목이 미등록이거나 결과가 0이면 안내 후 다시 메뉴를 표시한다.
5. ConsoleDecisionSource가 TradeDecision을 반환하면 Game이 계좌를 TradeService에 전달해 주문을 실행하고 HumanPlayer가 showTradeResult() 호출을 연결한다. Game은 첫 체결 또는 HOLD에서 참가자의 행동을 완료한다. 사람은 거래 거절일 때 같은 턴에서 다시 입력한다.
6. 같은 턴에 세 참가자가 끝나면 시장이 가격을 한 번 갱신한다. 마지막 갱신 후 Game이 정렬한 순위를 Main이 RankingEntry로 변환해 전달한다.

Game은 경쟁 현황 콜백이 있고 사람과 봇이 모두 참가한 경우 턴별 경쟁 현황을 계산한다. `Game.run(showTurn)`은 이 중간 순위 계산을 생략한다. 완주 시에는 마지막 갱신 후 시세로 최종 순위를 구한다.

ConsoleView는 스트림을 주입해 입력·출력을 독립 테스트할 수 있다. 게임 연결 검증은 MainTest와 GameTest에서 수행한다.

## 7. 최소 테스트·완료 기준

| 검증 | 기대 결과 |
| --- | --- |
| 메뉴 1~6 | 각각 올바른 MenuAction |
| 잘못된 메뉴→정상 입력 | 오류 안내 후 정상 값 반환, 무한 루프 없음 |
| 종목 앞뒤 공백·소문자 | 대문자 코드 반환. 존재 여부는 임의 판정하지 않음 |
| 회사 이름 입력 (`한 빛 생활`) | 이름 표에 있는 경우 `DEF01` 반환 |
| 정수 1·Long.MAX_VALUE·선행 0 | EXACT 정상 반환 |
| MAX/mAx | Kind.MAX·quantity=0 |
| 0·음수·+기호·문자·소수·쉼표·%·long 초과→정상 입력 | 형식 오류 후 재입력 |
| 세 입력 메소드의 즉시 EOF·오류 뒤 EOF | Optional.empty(), 빠른 종료 |
| Reader가 IOException 발생 | EOF로 위장하지 않고 예외 전달 |
| Writer의 쓰기 또는 flush 실패 | UncheckedIOException 전달. 프롬프트 출력 실패 시 입력을 읽기 전에 중단 |
| 출력 데이터·빈 목록·최초 이전 가격 없음 | 필수 값 표시, 입력 데이터 불변 |
| 순위 목록이 미리 정렬돼 전달됨 | 순서를 그대로 표시, UI에서 동점 규칙 재계산 안 함 |
| 주입된 스트림 수명 | UI가 임의로 close하지 않음 |

- JUnit 5와 StringReader/StringWriter를 사용한다. 테스트를 위해 System.setIn/setOut을 바꾸지 않는다.
- 화면 전체 공백까지 고정하는 테스트 대신 반환 타입·필수 내용·재입력/EOF·데이터 불변을 검증한다.
- 테스트 개수 맞추기가 목표가 아니다. 기존 테스트를 삭제하거나 고쳐서 통과시키지 않는다.
- `mvn clean verify` 전체 성공, 실제 실행 JDK/Maven 버전·테스트 수·결과·변경 파일·AI 도구/사용/검토를 PR에 기재한다. 실제 호출 시연은 핵심 게임 연결 후 별도 통합 확인한다.
- MAX 계산·거래·턴·정렬 코드를 UI에 넣거나 제외 기능을 추가하면 완료로 보지 않는다.

## 8. 현영님 작업 시작 방법

이 파일을 현영님 컴퓨터에 전달한다. 아래 준비 명령은 GitHub 저장소의 로컬 clone에서 실행한다. 먼저 git status로 기존 작업을 확인하고 보존한다. 변경을 지우거나 강제 checkout/reset/pull하지 않는다.

```sh
git status
git fetch origin
git switch main
git merge --ff-only origin/main
git switch -c feature/console-view
```

기존 DTO만으로 콘솔을 독립 구현할 수 있다. 이미 같은 브랜치가 있거나 로컬 변경·분기 때문에 명령이 실패하면 기존 작업을 보존하고 상태를 먼저 확인한다.

Claude CLI를 평소 방법대로 실행한 뒤 **아래 텍스트 전체를 대화 입력에 붙여 넣는다.** 특정 Claude CLI 플래그·설치 방식에 의존하지 않는 작업 프롬프트다. 문서를 첨부하거나 실제 저장 경로를 함께 전달한다.

## 9. Claude CLI에 붙여 넣을 작업 프롬프트

```text
이 저장소는 Java 21·Maven·JUnit 5 기반 콘솔 모의투자 게임입니다.
나는 최현영이고, 프로젝트 총괄 이진태가 핵심 시장/전략/게임 로직을 담당합니다.
내 작업은 콘솔 입출력과 관련 테스트입니다. 다른 담당자의 코드와 작업을 존중하고
기존 변경을 되돌리거나 덮어쓰지 마세요.

먼저 다음을 읽으세요.
1. 전달받은 CONSOLE_CONTRACT.md (저장소에 있으면 docs/CONSOLE_CONTRACT.md)
2. README.md, PROJECT_STATUS.md, docs/CODE_GUIDE.md
3. 실제 MarketSnapshot·QuoteSnapshot·AccountState·HoldingState·Transaction·TradeResult
4. pom.xml과 기존 테스트 패턴

문서와 실제 코드가 다르면 해당 차이와 호출 영향부터 알려주세요.
없는 메소드를 추측해서 호출하거나 기존 도메인 API를 콘솔 편의에 맞춰 바꾸지 마세요.
이 콘솔 계약의 현재 소유권 배정이 과거 ConsoleView 담당표보다 우선합니다.

구현 소유 범위:
- src/main/java/investment/ui/ConsoleView.java
- src/main/java/investment/ui/MenuAction.java
- src/main/java/investment/ui/QuantityInput.java
- src/main/java/investment/ui/RankingEntry.java
- src/test/java/investment/ui/*Test.java
- docs/CODE_GUIDE.md의 콘솔 관련 설명

위 파일만 구현/수정하세요. 핵심 game/market/trading/config/player/strategy,
Main, pom.xml, 기존 테스트는 수정하지 마세요. 계약 변경이 꼭 필요하면
사유와 제안을 먼저 보고하고 다른 담당 영역에 대한 임의 수정은 멈추세요.

공개 API는 전달 문서의 4절을 정확히 따르세요.
ConsoleView(Reader, PrintWriter)를 사용하고 입력은 Optional로 EOF를 전달하세요.
readMenu()는 QUOTES/ACCOUNT/HISTORY/BUY/SELL/HOLD를 1~6에 대응합니다.
readSymbol()은 String.strip()으로 앞뒤 공백을 제거하고 Locale.ROOT 대문자로 변환합니다.
종목 존재 확인은 직접 수량 주문에서 TradeService가, MAX 선택에서 게임이 담당합니다.
readQuantity()는 양의 long 정수 또는 MAX 선택을 QuantityInput으로 반환합니다.
MAX는 Kind.MAX, quantity=0이며 실제 주문 0주가 아닙니다.
입력 형식 오류는 안내 후 같은 입력을 반복하되, EOF는 즉시 Optional.empty()입니다.
읽기와 출력 실패는 UncheckedIOException으로 전달하세요. EOF는 읽기 실패와 구분하세요.
주입받은 스트림은 닫지 말고, PrintWriter.checkError()로 프롬프트를 flush하고 입력 전에 출력 오류를 확인하세요.

출력은 기존 불변 DTO와 전달된 값을 사용하세요.
직전 가격 없음·빈 보유/거래/순위 목록을 정상 처리하세요.
순위는 Game이 정렬한 전달 순서 그대로 표시하고 재계산하지 마세요.
손익·총자산·원가·수수료·MAX 수량을 직접 계산하지 마세요.
표시용 가격 변동률만 계약에 정한 방식으로 계산할 수 있습니다.

절대 하지 않을 작업:
- Account나 Market 원본을 UI에 주입해 수정
- TradeService.execute 호출, Order 생성, 턴/일수 진행, 봇 판단
- MAX 실제 수량 계산, 잔액/보유 부족 같은 거래 검증
- GUI·ETF·뉴스·비율 주문 메뉴·추가 전략·외부 API
- System.exit, System.in/out 전역 고정, 기존 코드 삭제/강제 복구

현재 DTO와 수수료/거래 API는 이미 구현돼 있습니다.
게임 루프/Player가 없더라도 스냅샷·기록 fixture와 StringReader/StringWriter로
콘솔을 독립 테스트하세요. 임시 Game이나 중복 Account 클래스를 만들지 마세요.

문서 7절의 정상/오류/EOF/IO 실패/long 경계/출력 불변 테스트를 작성하고
전체 mvn clean verify를 실행하세요. Maven이 없으면 환경 문제를 명시하고
IntelliJ에 설정된 Maven 경로를 확인하세요. 실행하지 않은 테스트를 통과로 표시하지 마세요.

완료 보고에 다음을 포함하세요.
- 변경 파일과 공개 메소드
- 실행한 JDK/Maven 버전·명령·테스트 결과
- 핵심 로직을 변경하지 않았다는 diff 근거
- 입력/출력 예시와 EOF 처리
- 실제 AI 활용 도구·내용·검토/수정 부분
- 남은 통합 항목 및 계약 변경 제안(있다면)

브랜치는 feature/console-view를 사용하고 main에 직접 쓰거나 자동 병합하지 마세요.
커밋/PR 설명은 실제 변경과 검증을 반영하고, 원격 push/PR 생성 여부는 내 지시에 따르세요.
이진태가 최종 Game/HumanPlayer 연결과 병합을 담당합니다.
```

## 10. 전달·통합 확인

현영님은 이 계약 기준의 콘솔 구현·테스트를 PR로 전달하고, 진태님은 실제 타입/메소드/EOF 규칙과 Game 호출부를 대조한다. 화면 문구 변경만으로 핵심 로직을 바꾸지 않는다.
서로 다른 AI가 같은 ConsoleView/공통 DTO를 동시에 만들지 않도록 소유권을 지킨다. 실제 구현·검증·병합 상태는 [PROJECT_STATUS](../PROJECT_STATUS.md)에 기록한다.
