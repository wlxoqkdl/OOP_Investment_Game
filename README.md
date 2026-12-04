# OOP 모의투자 게임

## 1. 프로젝트 개요

가상 주식 시장에서 사람 한 명과 Random·Momentum 봇이 경쟁하는 Java 21 콘솔 게임입니다. 매매와 자산 평가를 구현하면서 객체지향 설계의 네 가지 원리를 실제 코드에서 적용하고 검증하는 것이 개발 목적입니다.

- 참가자 3명은 각각 1,000만 원으로 시작합니다. 5일간 하루 7턴에 걸쳐 일반 주식 6종을 거래합니다.
- 시세·자산·거래 기록을 조회하고, 직접 수량 또는 MAX로 매수·매도하거나 관망합니다. 양방향 기본 수수료는 10bp이며 원 단위로 올립니다.
- 같은 턴의 세 참가자는 같은 시세를 씁니다. 세 참가자가 행동을 끝내면 가격을 한 번 갱신합니다. 완주 기준은 35턴·105회 행동 기회·35회 갱신입니다. 마지막 시세로 평가한 총자산 내림차순, 동점은 참가자 ID 오름차순으로 순위를 정합니다.
- 조회와 잘못된 입력은 턴을 소비하지 않습니다. 사람은 거래 거절 후 재입력하고, 봇의 예상 거래 거절은 관망으로 처리합니다. 입력 종료(EOF) 시 입력 중인 주문을 실행하지 않고 종료합니다.

콘솔과 게임 루프를 연결한 소스에서는 JAR를 실행하면 첫 턴의 메뉴가 열립니다. 검증과 병합 상태는 [PROJECT_STATUS.md](PROJECT_STATUS.md)에 기록합니다.

이번 범위에서는 ETF·레버리지·인버스, 12종목·10일 모드, 추가 전략·비율 주문 메뉴, 뉴스·차트, GUI·Gemini·외부 시세, 저장·불러오기, 지정가·호가 매칭·소수주식·별도 세금, 선물·증거금·강제청산을 제외합니다. 기존 호환 설정과 계산 함수의 동작은 유지합니다.

## 2. 팀 구성

### 최현영 · 계좌·거래 원본, 콘솔 구현과 테스트

- 초기 거래 PR에서 현물 매매·보유 평가·거래 기록과 테스트를 구현했습니다. Maven 전환 후에도 계좌·포트폴리오, 주문·체결, 수수료와 거래 기록의 원본 및 거래 테스트를 작성했습니다. 현영님이 개설한 PR #3이 이 구현과 후속 보완을 담아 `main`에 병합됐습니다. [초기 거래 PR #2](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/2) · [거래 PR #3](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/3) · [원본 커밋 `5f4b58e`](https://github.com/wlxoqkdl/OOP_Investment_Game/commit/5f4b58e988c56166db4ffd2b11a54270fa90ad7a)
- 콘솔 메뉴·종목·직접 수량·MAX 입력과 재입력·EOF 처리, 조회·거래 결과·순위 출력, 콘솔 DTO 및 단위 테스트를 구현했습니다. 프롬프트 flush와 `BufferedReader` 재사용 테스트도 보강했습니다. [콘솔 PR #13](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/13) · 커밋 `b63fef4`, `7153bfd`

### 이진태 · 프로젝트 구조, 시장·전략, 코드 검토와 통합

- Java 21·Maven 실행 골격과 공통 설정·시세·전략 인터페이스를 작성했습니다. PR #3에서 현영님의 원본을 보존하면서 총 매입 원가와 부분 매도 계산, 수수료 주입과 MAX 경계, 미등록 종목 구분을 보완하고 회귀 테스트를 추가했습니다. [골격 PR #1](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/1) · [거래 보완 커밋 `112f95f`](https://github.com/wlxoqkdl/OOP_Investment_Game/commit/112f95f998295830a3bb29f5264ab0c67eff1559)
- 가상 주식 6종 시장·가격 모델과 Random·Momentum 전략, 관련 테스트를 구현했습니다. 콘솔 계약과 코드 가이드도 정리했습니다. [시장 PR #6](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/6) · [콘솔 계약 PR #7](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/7) · [Random PR #8](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/8) · [Momentum PR #9](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/9) · [문서 통합 PR #11](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/11)
- 로컬 커밋 `d5b3199`에서 참가자 계층·게임 시계·턴 진행·결산과 게임 루프 테스트를 구현했습니다. 콘솔 검토에서 발견한 출력 오류를 보완하고 회귀 테스트를 추가했습니다. 이후 `Main`에서 콘솔과 게임 루프를 연결하고, 첫 턴 및 35턴 완주를 JAR에서 검증했습니다. [콘솔 PR #13](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/13) · [게임 통합 현황](PROJECT_STATUS.md#로컬-게임-통합)

`main`을 대상으로 PR을 열고 변경 범위·공개 API·실행한 검증·AI 활용을 기록합니다. 담당 영역을 넘는 변경은 영향을 확인하고 담당자와 조율합니다. 작성자 외 리뷰는 필수 병합 조건으로 두지 않습니다.

## 3. 개발 환경

| 항목 | 사용 환경 |
| --- | --- |
| 언어·런타임 | Java 21. `pom.xml`에서 `maven.compiler.release`를 21로 지정합니다. |
| 개발·협업 도구 | IntelliJ IDEA, Apache Maven, Git, GitHub |
| 테스트 라이브러리 | JUnit Jupiter 5.13.4. Maven Surefire 3.5.4로 실행합니다. |
| 실행 의존성 | JDK 표준 라이브러리. 외부 API 키나 별도 환경 변수 설정 없이 빌드·실행합니다. |
| 검증 환경 | macOS의 Oracle JDK 21.0.12.1, IntelliJ 내장 Maven 3.9.9에서 실행했습니다. Windows 11 Pro 23H2(빌드 22631.6199, 한국어·ANSI 코드 페이지 949)의 OpenJDK 21.0.2, IntelliJ 2026.2.3 내장 Maven 3.9.16에서도 빌드·JAR 실행을 검증했습니다. [8. 기능 테스트 결과](#8-기능-테스트-결과) |

## 4. 프로젝트 폴더 구조

```text
OOP_Investment_Game/
├── pom.xml                      Maven 빌드·테스트·JAR 진입점 설정
├── README.md                    게임 규칙, 개발·실행·제출 안내
├── PROJECT_STATUS.md            진행·검증·병합 기록
├── docs/
│   ├── CODE_GUIDE.md            클래스 역할·호출 흐름·설계 근거
│   └── CONSOLE_CONTRACT.md      메뉴·입력·출력·EOF 공개 계약
└── src/
    ├── main/java/investment/
    │   ├── Main.java            JAR 진입점
    │   ├── config/              초기 자금·턴·수수료·시드 설정
    │   ├── game/                턴 진행·게임 시계·결산·콘솔과 게임 연결
    │   ├── market/              가상 종목·가격 정책·턴 시세
    │   ├── player/              참가자 공통 계좌·사람과 봇의 행동 처리
    │   ├── trading/             계좌·주문·수수료·보유분·체결 기록
    │   ├── strategy/            Random·Momentum의 매매 판단
    │   └── ui/                  콘솔 입력 검증·출력·표시용 DTO
    └── test/java/investment/    진입점과 모듈별 JUnit 테스트
```

클래스 역할과 호출 흐름은 [코드 가이드](docs/CODE_GUIDE.md)에서 확인할 수 있습니다.

## 5. 실행 방법

1. JDK 21과 Maven을 설치합니다. `java -version`과 `mvn -version`에 표시되는 Java 버전이 모두 21인지 확인합니다.
2. [GitHub 저장소](https://github.com/wlxoqkdl/OOP_Investment_Game)를 내려받고 통합 코드가 포함된 소스의 루트에서 테스트·패키징을 실행한 뒤 JAR를 실행합니다.

```sh
mvn clean verify
java -jar target/oop-investment-game-0.1.0-SNAPSHOT.jar
```

IntelliJ에서는 `pom.xml`을 Maven 프로젝트로 열고 JDK 21을 선택한 뒤 `investment.Main`을 실행합니다. 시작하면 `[1일차 1/7턴]`, 현재 시세와 `[내 자산]` 한 줄 요약, 메뉴 1~6이 표시됩니다. 콘솔에서 직접 플레이하면 매 턴 화면을 지우고 새로 표시합니다(입력을 파일로 넣거나 IDE에서 실행하면 지우지 않습니다). 매 턴 시작마다 직전 턴 체결 결과(`[지난 턴]`), 시세(직전가·변동률 포함)와 자산 요약이 자동으로 한 번 표시되고, 매수·매도에서 종목을 입력하면 `[주문 정보]`로 현재가와 최대 매수 가능 수량 또는 보유 수량을 안내합니다.

- `1` 시세 조회, `2` 자산 조회, `3` 거래 내역은 같은 턴에서 확인합니다.
- `4` 매수 또는 `5` 매도 후 종목과 양의 정수 수량 또는 `MAX`를 입력합니다. 예를 들어 첫 턴에 `4`, `DEF01`, `1`을 차례로 입력하면 10,000원에 1주를 매수하고 수수료 10원을 냅니다.
- `6`은 관망입니다. 참가자 3명이 행동을 끝내면 다음 턴으로 넘어가고, 35턴을 완주하면 최종 순위를 표시합니다.

## 6. OOP 적용 내용

| 원리 | 클래스·메소드와 적용 이유 |
| --- | --- |
| 은닉성 | `Account`가 현금·`Portfolio`·`TransactionHistory`를 내부에 보관합니다. `snapshot()`과 `getTransactions()`는 조회용 값을 반환하고, 패키지 범위 `settle()`은 검증된 체결을 상태에 반영합니다. 계좌 상태와 기록이 함께 갱신되도록 변경 경로를 제한합니다. |
| 상속성 | `HumanPlayer`와 `BotPlayer`가 추상 클래스 `Player`를 상속합니다. ID·이름·계좌와 `snapshot()`·`execute()`는 공통으로 사용하고, `decide()`와 `handleTradeResult()`는 각 참가자에 맞게 재정의합니다. 동일한 계좌 조작을 참가자마다 구현하는 중복을 줄입니다. |
| 다형성 | `RandomStrategy`와 `MomentumStrategy`는 같은 `TradingStrategy.decide()` 계약에서 서로 다른 결정을 반환합니다. `Game`은 공통 `Player` 타입으로 사람·봇의 `decide()`를 호출합니다. 호출부가 참가자별 판단 방식에 의존하지 않도록 합니다. |
| 추상성 | `PriceModel.nextPrice()`가 다음 가격의 계산 계약을 정의하고 `Market`은 모델을 호출해 시장 상태를 갱신합니다. `PriceSource`는 거래 서비스에 가격·종목 조회를 제공하며 `MarketSnapshot.asPriceSource()`로 한 턴의 시세를 고정합니다. 가격 계산과 주문 검증을 분리할 수 있습니다. |

## 7. 객체지향 설계 개선 내용

| 초기 설계·구현 | 현재 설계와 변경 이유 |
| --- | --- |
| 기획에서는 봇 4종, ETF·12종목 및 10일 확장을 고려했습니다. | 일반 주식 6종과 Random·Momentum 전략, 35턴으로 범위를 확정했습니다. 참가자·시장·거래의 연결과 오류 복구를 완주 기준으로 검증하는 데 집중했습니다. [초기 README](https://github.com/wlxoqkdl/OOP_Investment_Game/blob/66f803d/README.md) · [범위 결정](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/5) |
| 초기 거래 구현은 표시용 평균 매입가에 의존해 반복 매수에서 원가가 손실될 수 있었습니다. | `Holding`이 수수료 제외 총 원가를 보존하고 표시 평균가를 계산합니다. 부분 매도는 비례 원가를 차감하며 잔여분의 원가를 유지합니다. [거래 통합 PR #3](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/3) |
| 초기 README에서는 가격 갱신과 전략 판단은 구조 계획으로만 정의했습니다. | `Market`이 `PriceModel`에 계산을 위임하고, 거래·전략은 동일한 불변 스냅샷을 사용하도록 구현했습니다. 시드 재현과 같은 턴의 동일 체결가를 테스트할 수 있습니다. [시장 PR #6](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/6) |
| 실행 골격은 시작 문구를 출력했습니다. | `Main`이 콘솔과 게임을 조립합니다. `ConsoleDecisionSource`는 입력을 조회 또는 행동으로 연결하고, `Game`은 주문·턴·결산을 처리합니다. `Reader`·`PrintWriter`를 주입해 실행 흐름을 테스트할 수 있습니다. [코드 가이드](docs/CODE_GUIDE.md#5-콘솔과-게임-연결-계약) |

## 8. 기능 테스트 결과

게임 통합 브랜치에서 실행한 `mvn clean verify`는 **192개 통과, 실패·오류·생략 0개**입니다.

| 기능 | 예상 결과 | 실제 결과와 수정 내용 |
| --- | --- | --- |
| 매수·매도·MAX | 수수료 포함 매수 가능량을 계산하고, 잔액·보유량 부족 시 계좌와 체결 기록을 보존합니다. | 거래·수수료 테스트 통과. 반복 매수·부분 매도 원가 보존과 큰 금액의 MAX를 회귀 테스트로 검증했습니다. |
| 가격과 동일 턴 체결가 | 6종목, 최초 직전가 없음, 시드 재현, 동일 턴의 참가자에게 같은 체결가를 적용합니다. | 시장 테스트 통과. 가격 계산이 실패하면 상태를 유지하고 재시도에서 같은 난수를 사용하는 것도 확인했습니다. |
| Random·Momentum | 전략별 조건에서 매매·관망을 선택하고 수수료 포함 예산과 Momentum 종목 비중을 지킵니다. | 두 전략의 조건, 경계값과 시장·거래 연계 테스트가 통과했습니다. |
| 콘솔 입력·조회·표시 | 메뉴·종목·수량을 읽고 잘못된 입력은 재시도합니다. EOF는 빈 결과로 반환하고 조회 데이터와 순위 순서를 보존합니다. | 메뉴 1~6, 대소문자 변환, 직접 수량·MAX·`long` 경계, EOF, 조회·순위 출력 단위 테스트 통과. |
| 콘솔 읽기·출력 오류 | 읽기와 출력 오류를 호출자에게 전달합니다. 프롬프트 출력이 실패하면 입력을 읽지 않습니다. | 수정 전 추가 테스트 8건에서 실패를 재현했습니다. `PrintWriter.checkError()` 적용 후 쓰기·flush 실패 8건과 기존 테스트가 통과했습니다. |
| 35턴 완주·결산 | 3명의 105회 행동 기회와 35회 가격 갱신 후 최종 순위를 반환합니다. | `GameTest`에서 행동 기회·갱신 횟수와 마지막 가격 기준 순위를 확인했습니다. 패키징한 JAR에는 테스트 입력을 넣어 35턴 후 참가자 3명의 최종 순위를 확인했습니다. |
| JAR 실행 | 시작 메뉴에서 조회·매매·관망을 처리하고, EOF가 오면 미완성 주문 없이 종료합니다. | `java -jar`에서 조회·직접 매수 후 다음 턴 진입, 잘못된 입력과 주문 거절 후 재시도, MAX 매수·매도, 메뉴·종목·수량 단계의 EOF를 확인했습니다. |

### Windows 실행 검증 (최현영)

Windows 11 Pro 23H2(빌드 22631.6199, ko-KR), OpenJDK 21.0.2, Maven 3.9.16에서 `mvn clean verify` **192개 통과, 실패·오류·생략 0개**였습니다. 셸은 Claude Code가 실행하는 Windows PowerShell 5.1이며, JAR 입력은 CRLF 줄바꿈 파일로 리다이렉트했습니다. 화면 표시는 코드 페이지 949 콘솔 창의 화면 버퍼를 읽어 확인했습니다.

| 시나리오 | 입력 | 실제 결과 |
| --- | --- | --- |
| 조회 후 같은 턴 | `1`, `2`, `3` | 시세 6종목(직전가 `-`), 자산 1,000만 원, 빈 거래 내역 표시 후 같은 `[1일차 1/7턴]` 메뉴로 돌아옴 |
| 첫 턴 직접 매수 | `4`, `def01`, `1` | `[체결] DEF01 1주 매수 완료 (수수료 10원)`, 거래 내역 `매수 DEF01 1주 @ 10,000원 (수수료 10원)` |
| 잘못된 입력 재입력 | 메뉴 `9`, 수량 `abc` | `[오류]` 안내 후 같은 단계에서 다시 입력 |
| 주문 거절 후 재입력 | 보유 없는 `GRO01` 매도, `NOPE9` 매수 | `INSUFFICIENT_SHARES`, `UNKNOWN_SYMBOL` 거절 후 같은 턴에서 메뉴 재입력 |
| 직접 매도·MAX 매수·MAX 매도 | `5 DEF01 1`, `4 DEF01 MAX`, `5 DEF01 MAX` | 1주 매도, 1,004주 매수(수수료 9,984원), 1,004주 매도 체결. 보유 0주에서 MAX 매도는 `[오류] 매도할 보유 수량이 없습니다.` 후 재입력 |
| EOF (각각 별도 실행) | 메뉴 / 종목 / 수량 단계에서 입력 종료 | 세 경우 모두 체결 0건, `입력이 종료되었습니다.` 1회 표시, 종료 코드 0 |
| 35턴 완주 | 첫 턴 MAX 매수, 둘째 턴 MAX 매도, 33턴 관망 | 턴 헤더 35개(`[1일차 1/7턴]`~`[5일차 7/7턴]`), 최종 순위 3명: 플레이어 9,990,998원, Random 9,898,828원, Momentum 9,826,649원 |

**발견한 Windows 문제와 수정**

- **재현:** 코드 페이지 949 콘솔에서 `java -jar target/oop-investment-game-0.1.0-SNAPSHOT.jar < input.txt`처럼 입력을 파일로 리다이렉트해 실행.
- **예상:** 제목·메뉴·오류·순위가 한글로 표시.
- **실제(수정 전):** `OOP 紐⑥쓽?ъ옄 寃뚯엫`, `1. ?쒖꽭 議고쉶`처럼 모든 한글이 깨짐. 코드 페이지 65001 콘솔과 파일 출력은 정상.
- **원인:** JDK 21의 `System.console()`은 입력만 리다이렉트돼도 `null`입니다. `Main`이 이때 출력을 UTF-8로 고정해, CP949로 해석하는 콘솔에 UTF-8 바이트를 썼습니다. 같은 조건에서 JVM의 `stdout.encoding`은 `ms949`로 콘솔과 일치했습니다.
- **수정:** 출력 문자셋을 `System.out.charset()`(`stdout.encoding`)으로 바꿨습니다. 입력 문자셋은 그대로입니다. 수정 후 같은 조건에서 한글이 정상 표시되고, 위 시나리오 전체를 949 콘솔 화면에서 다시 확인했습니다.
- **영향:** 한국어 Windows에서 출력을 파일로 리다이렉트하면 이제 UTF-8 대신 시스템 기본값 MS949로 저장됩니다(내용은 동일). UTF-8 파일이 필요하면 `java -Dstdout.encoding=UTF-8 -jar ...`로 실행합니다. macOS·Linux는 기본값이 UTF-8이라 변화가 없습니다.

개별 테스트와 커밋별 검증 근거는 [코드 가이드](docs/CODE_GUIDE.md)와 [프로젝트 진행 현황](PROJECT_STATUS.md)에 있습니다.

## 9. 생성형 AI 활용

과제는 활용 수준을 0~4단계로 기록하도록 요구합니다. 아래의 **3단계는 코드·테스트 초안 생성과 사람의 검토가 있었던 작업에 대한 잠정 분류**입니다. 교수자 공지의 단계별 정의를 확인한 뒤 제출용 수치를 확정합니다.

| 도구와 활용 수준 | 주요 프롬프트 요지 | 생성 코드 검토와 수정 |
| --- | --- | --- |
| Claude Code CLI, Claude Opus 5.5 · 잠정 3단계 | 현영님 담당 범위에서 콘솔 계약의 공개 메소드, 메뉴 1~6, 직접 수량/MAX, 재입력과 EOF를 구현하고 스트림 주입 테스트를 작성합니다. | 현영님이 구현 범위와 실행을 검토했습니다. `StringWriter`만 사용하면 flush 누락을 탐지하지 못하던 테스트에 `BufferedWriter`를 사용했고, Reader를 다시 감싸면 실패하는 테스트를 추가했습니다. PR #14에서는 Windows 빌드·JAR 시나리오 실행과 CP949 콘솔 한글 깨짐의 재현·원인 확인·출력 문자셋 수정을 맡겼고, 현영님이 검증 항목과 수정 범위를 지정했습니다. [콘솔 PR #13](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/13) · [작업 프롬프트](docs/CONSOLE_CONTRACT.md#9-claude-cli에-붙여-넣을-작업-프롬프트) |
| OpenAI Codex · 잠정 3단계 | PR #13과 콘솔 계약을 대조해 오류를 보완하고 팀원별 기여를 정리합니다. 기존 게임 루프를 `Main`과 콘솔에 연결하고 패키징한 JAR로 검증합니다. | 이진태가 검토·보완·통합 범위를 지정했습니다. 출력 오류 수정 전 회귀 테스트 8건의 실패와 PR #13의 184개 통과, 게임 통합 후 192개 통과와 실제 JAR의 35턴 완주를 확인했습니다. |

## 제출과 시연

- 사용자 제공 공지 기준 마감은 **2026-12-08 22:00 KST**입니다. 팀 대표가 교수자 `2026-OOP` 저장소에 Fork & PR로 제출합니다. 경로는 `Final-Project/<소속 분반>/<팀 폴더>/`이며 저장소 소유자 URL, 분반, 팀 폴더를 확인해야 합니다.
- 전체 Java 프로젝트, `pom.xml`, README, 최종 발표 PDF를 제출합니다. PDF의 UML과 클래스 관계는 제출 소스와 맞춥니다.
- 두 팀원이 실제 매수 흐름을 설명하고 간단한 변경 후 빌드·재실행을 연습합니다. 시연에는 정상 매매, 잘못된 입력 후 복구, 최종 순위를 포함합니다.

[Notion 요구사항](https://app.notion.com/p/418d3bc4b08581ea85f6d95e2537fe8f) · [범위 결정](https://app.notion.com/p/418d3bc4b085819ab8a2eccec6cb60a2) · [테스트 계획](https://app.notion.com/p/418d3bc4b08581db9e28ff9c9e2e5fb6)
