# OOP 모의투자 게임

사용자 1명과 규칙 기반 봇 2명(Random·Momentum)이 가상 시장에서 경쟁하는 Java 콘솔 게임이다. 모든 참가자는 1,000만 원으로 시작한다. 기본 게임은 5일간 하루 7턴으로 진행하며, 마지막 가격 갱신 후 현금과 보유 종목의 평가액을 합산해 순위를 정한다.

## 개발 환경

- JDK 21, Maven, JUnit 5, IntelliJ IDEA
- 협업 저장소 [wlxoqkdl/OOP_Investment_Game](https://github.com/wlxoqkdl/OOP_Investment_Game)

## 확정 목표 기능 (아래 전체가 구현 완료된 것은 아님)

- 일반 주식 6종부터 시작하여 시세 조회, 현물 매수·매도, 관망, 자산 조회와 거래 내역을 제공한다.
- 매수와 매도에 거래대금의 0.1%를 부과하고 원 단위로 올림한다.
- 참가자마다 턴당 유효 행동은 한 번이다. 한 턴의 참가자는 같은 시세를 사용하며, 모두 행동을 마친 뒤 시장 가격을 한 번 갱신한다.
- 봇은 Random·Momentum 전략으로 판단하도록 구현할 계획이다.
- 일반 주식 6종·5일·35턴으로 범위를 확정했다. ETF·12종목·70턴·추가 전략·비율 메뉴·뉴스·GUI·Gemini는 이번 프로젝트에서 제외한다. 이미 구현한 설정·계산 도우미는 호환용으로 유지한다.

## 빌드와 실행

Java 21과 Maven을 설치한 뒤 아래 절차로 골격을 빌드한다.

```sh
git clone https://github.com/wlxoqkdl/OOP_Investment_Game.git
cd OOP_Investment_Game
java -version
mvn -version
mvn clean package
java -jar target/oop-investment-game-0.1.0-SNAPSHOT.jar
```

JDK와 Maven이 사용하는 Java가 모두 21인지 확인한다. IntelliJ에서는 `pom.xml`을 Maven 프로젝트로 열고 `investment.Main`을 실행한다. 콘솔에 게임 제목과 골격 실행 완료 메시지가 표시된다. 현재 기능 브랜치는 계좌·거래·공통 계약과 시장·가격 엔진을 구현했다. Random 전략은 main에 반영했고 Momentum은 기능 브랜치에서 구현·검증했다. 참가자·콘솔 매매·35턴 게임은 후속 작업이다.

현재 메소드·DTO·수수료·시세 연결 규칙은 [공통 계약 v2](docs/SHARED_CONTRACTS.md)를 참고한다. 현영님 PR #3의 API를 재사용했고, 원가 보존·최대 수량·매도 경계 결함을 수정했다. `mvn clean verify`로 전체 회귀를 실행할 수 있다.

## 패키지 구성

Maven의 표준 구조인 `src/main/java`와 `src/test/java`를 사용한다. 실행 진입점은 `investment.Main`, 게임 진행은 `investment.game`에 둔다. `config`는 설정, `market`은 종목·시세·가격 정책, `trading`은 거래·계좌, `strategy`는 전략 계약·구현체다. `player`·`ui`와 실제 게임 연결은 후속 단계에서 추가한다.

## 객체지향 설계 계획

전체 클래스·주요 메소드·실제 호출 흐름·설계 이유·OOP 근거·발표 질문과 수정 연습은 [코드 이해 가이드](docs/CODE_GUIDE.md)를 읽는다. 구조 변경 시 가이드와 PROJECT_STATUS를 별도로 갱신한다. 미구현 상속 구조·게임 루프는 완료로 표시하지 않는다.

- Account가 계좌 상태를 캡슐화하고, TradeService는 스냅샷 시세로 주문을 검증한다.
- HumanPlayer와 BotPlayer는 Player 계층을 사용한다. 봇은 TradingStrategy의 구현체에 판단을 위임한다.
- PriceModel은 다음 가격을 계산하고, Market은 종목의 현재·직전 가격을 갱신한다.

[협업 규칙](CONTRIBUTING.md) · [프로젝트 진행 현황](PROJECT_STATUS.md)

## 개발 범위·제출 기준

[최종 범위와 축소 결정](docs/SCOPE.md) · [축소 개발 Phase](docs/DEVELOPMENT_PHASES.md)

최종 수용 기준은 참가자 3명·35턴·105회 행동 기회·가격 갱신 35회·직접 수량/MAX·정상/예외 거래·최종 순위다. 현재 계좌·거래·공통 타입·시장 엔진을 구현했고 Random은 main 반영, Momentum은 기능 브랜치 구현 상태다. 게임 완주는 아직 미검증이다. [시장 엔진 API·기본 종목·검증](docs/MARKET_ENGINE.md)을 참고한다.

사용자 제공 공지 기준 마감: **2026-12-08 22:00 KST**. 전체 실행 가능한 프로젝트·README·발표 PDF를 교수님 2026-OOP 저장소에 Fork & PR로 제출한다. 정확한 소유자 URL·분반·팀 번호는 미확인이다.

제출 전 이 README에 다음을 실제 결과로 완성한다: 팀원별 실제 역할, 폴더/파일 역할, 실제 OOP 적용 클래스·메소드와 이유, 설계 개선 전후, 기능별 예상/실제 테스트·오류 수정, AI 도구·활용 수준(0~4)·주요 프롬프트·검토/수정. 최종 UML·PDF는 소스와 일치시킨다. AI 활용 내역과 팀원 기여를 추측해 완료 처리하지 않는다.

전략 API와 구현 상태: [STRATEGIES.md](docs/STRATEGIES.md). Random은 88개 검증 후 main에 반영했고 Momentum 후보는 신규 20개를 포함해 108개 통과다. 실제 전체 게임 105회 행동 성공을 뜻하지 않는다.
