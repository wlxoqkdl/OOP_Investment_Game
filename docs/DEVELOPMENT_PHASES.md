# 이진태 개발 Phase와 통합 계획

> 2026-12-01 현재: PR #1 병합 완료. 작업 브랜치에서 Phase 0 공통 타입과 현영님 거래 모듈 호환·결함 수정 완료, 테스트 62개 통과. 실제 계약은 [공통 계약 v2](SHARED_CONTRACTS.md)가 우선하며 아래 표는 최초 계획 시점 기록이다. 다음 구현은 Phase 1의 Market·종목 계층·가격 모델이다. 원격 PR #3 자체는 아직 미병합이다.

> 2026-11-30 재분석: [규약 비교 및 최종 권장안](CONTRACT_COMPARISON.md)을 우선 참고한다. 아래 Phase 순서와 기능 수용 기준은 유지하되, Phase 0에서 Notion의 이름·API·내부 상태 구조 전체를 강제로 이식하는 것은 권장하지 않는다. 동작 규칙을 지키면서 기존 API를 재사용하는 안을 공동 검토한다. 실제 계약 변경은 아직 미적용이다.

기준일: 2026-11-30. 분석 대상: `main@84c87a0`, 골격 PR #1 `9c74434`, 거래 PR #3 `5f4b58e`.
이 문서는 실행 계획이다. 아래 미구현 코드나 계약 수정이 이미 적용됐다는 의미는 아니다.

## 기준과 현재 상태

- [기획서](https://app.notion.com/p/416d3bc4b08581b7b8d8c8a0b076f58a)
- [협업규칙·소유권](https://app.notion.com/p/416d3bc4b08581b28373f1c943fc4fa6)
- [UML·공개 계약](https://app.notion.com/p/418d3bc4b0858186a777d4ba96276452)
- [개발 기준안 v1](https://app.notion.com/p/418d3bc4b0858101a21bc1286872a1f0)
- [요구사항](https://app.notion.com/p/418d3bc4b08581ea85f6d95e2537fe8f), [테스트 계획](https://app.notion.com/p/418d3bc4b08581db9e28ff9c9e2e5fb6)
- [PR #1](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/1): Maven·Main·Game 골격·스모크 테스트. OPEN, base main.
- [PR #3](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/3): 계좌·거래 코드와 테스트. OPEN, base feature/project-bootstrap.
- [PR #2](https://github.com/wlxoqkdl/OOP_Investment_Game/pull/2): 이전 Gradle 거래 모듈. #3과 중복이므로 별도 병합 대상으로 삼지 않는다.

Notion의 수치·동작·공개 계약을 기준으로 삼고, 기존 pom.xml의 구체 도구 버전을 유지한다.
PR에 코드가 존재하는 것과 계약 준수·실행 검증·main 반영은 별도 상태다.
PR #3의 48개 테스트 통과는 작성자 보고이며 이번 분석에서는 재실행하지 않았다.

## Phase별 실행 순서

| Phase | 이진태 작업 | 최현영 연계 작업 | 종료 조건 | 상태 |
| --- | --- | --- | --- | --- |
| 0. 골격·계약 정렬 | #1 검토 결과 확인, 공통 DTO·전략 인터페이스·GameConfig 정의, #3 계약 차이 검토 | trading 공개 API·원가·수수료 수정, 공통 타입 리뷰 | 같은 버전에서 빌드·회귀 테스트 성공, 공유 호출부 컴파일, #3 계약 차이 해소 | 골격 존재, 정렬 미완료 |
| 1. 시장·가격 | 6개 일반 주식, Market·종목 계층·PriceModel·시장 스냅샷 구현 | 확정 MarketSnapshot을 TradeService·계좌 조회에 연결 | 가격 모델·불변 스냅샷·난수 재현 테스트 통과 | 미구현 |
| 2. 투자 전략 | Random·Momentum 구현, BotPlayer 전략 위임 | Conservative·Aggressive와 해당 테스트 | 동일 decide 계약으로 4종 동작, 미래 가격·가변 계좌 접근 없음 | 미구현 |
| 3. 게임·콘솔 | GameClock·게임 루프·HumanPlayer·ConsoleView·조회·주문·결산 | 거래 오류·계좌 조회 연결 지원 | 기본 35턴 게임 실행, 잘못된 입력과 거래 거절 후 정상 진행 | 미구현 |
| 4. 통합·회귀 | 5명·175회 행동 기회·35회 가격 갱신 검증, 순위·오류 수정 | 원가·수수료·상태 보존 회귀 검증, 상호 리뷰 | 기본 게임 수용 기준·기존 테스트 모두 통과, 양쪽 PC 실행 | 미실시 |
| 5. 확장 | 일반 주식 10개+ETF 2개, ETFPriceModel, days=10 지원 | ETF 거래·평가 및 전략 회귀 | ETF +10%/-4%→+3%, 70턴·350회 행동 기회·70회 갱신 검증 | 미구현 |
| 6. 제출 준비 | UML·README·실행 안내·시연·발표 통합 | 담당 코드 설명·공동 검토·발표 준비 | 깨끗한 checkout에서 빌드·JAR 실행, 두 사람이 흐름 설명 | 미완료 |

Phase 2의 전략 계약 합의·개별 구현은 Phase 1과 병행할 수 있다. 시장·계좌 연결 검증은 Phase 1 완료 뒤 한다.
Phase 3의 필수 게임 완료는 4종 전략을 포함한다. Phase 5는 기본 게임 검증 후 진행한다.
12종목과 10일은 채택된 확장 방향이다. 2X ETF·Gemini·GUI는 이 계획의 필수 완료 범위 밖이며 안정화 후 별도 계획으로 다룬다.

## Phase 0 — 다른 작업보다 먼저 고정할 것

1. [통합 규약](INTEGRATION_CONTRACT.md)의 버전·패키지·공개 API를 두 담당 영역의 기준으로 사용한다.
2. 이진태: `MarketSnapshot`, `QuoteSnapshot`, `PriceContext`, `TradingStrategy`, `TradeDecision`, `Action`, `GameConfig`를 작은 공통 계약 PR로 준비한다. 필요한 종목 분류·위험 등급 타입도 이 PR에 포함한다.
3. 최현영: `AccountSnapshot`, `HoldingSnapshot`, `OrderSide`, 표준 `TradeStatus`와 거래 API를 정렬한다. 각 소유자가 본인 파일을 수정한다.
4. 임시 `PriceSource`와 현재 `AccountState`를 새 코드의 공통 계약으로 확대하지 않는다. 기존 API를 잠시 유지한다면 내부 어댑터로만 사용하고, 호출부 전환·테스트 통과 후 제거한다.
5. 원가 절삭 손실, 수수료 주입, 이진 탐색, 실패 결과 처리, 원자적 상태 교체 회귀를 확인한다. 이 항목은 이름 변경만으로 해결되지 않는다.

완료 근거: TEST-API-001, TEST-OOP-001/002, TEST-FEE-001~006, TEST-TRADE-001/002와 기존 테스트.

## Phase 1 — 시장과 가격

- `TradableAsset` 추상 부모에 공통 코드·현재가·이력, `CommonStock`·`ETF`에 종목 정보만 둔다. 가격 계산은 `PriceModel`이 담당한다. ETF 계산과 실제 도입은 Phase 5에서 완성한다.
- 초기 6종목: 방어형 2·일반형 2·성장형 2. 실제 코드·이름·시작가는 Notion에 확정 목록이 없으므로 데이터 PR에 명시한다.
- 턴 수익률: `0.0005 / 7 + (dailySigma / sqrt(7)) * Z`. dailySigma는 0.01/0.02/0.03, 턴 수익률은 [-0.08, 0.08], 다음 가격은 `max(1, round(price * (1+r)))`.
- 시장 seed=20261114. 종목 코드 오름차순 계산. `PriceContext`의 미래 계산 정보는 전략에 주지 않는다.
- `snapshot()`은 방어적 복사, `advancePrices()`만 가격·이력 갱신. 첫 시세에는 직전 가격이 없다.

완료 근거: TEST-008, TEST-MKT-002(10,000원·2%·Z=1 → 10,076원), TEST-014/015, TEST-OOP-001.

## Phase 2 — 본인 전략과 봇

- Random: BUY/SELL/HOLD 각각 1/3, 현금 10% 예산 매수, 보유량 25% 올림 매도, 불가능하면 HOLD.
- Momentum: 직전 수익률 -1% 이하 보유 종목 50% 올림 매도 우선. 매도 없으면 +1% 이상 후보 중 최고 상승 종목에 현금 최대 20% 투자. 매수 후 단일 종목 비중 40% 이하. 직전 가격 없으면 HOLD.
- 후보 동률은 코드 오름차순. 봇의 난수는 시장과 분리하고 seedBase=20261115에서 고유 시드를 정한다. 구체 시드 배정은 생성 코드와 테스트에 고정한다.
- 공통 `decide(MarketSnapshot, AccountSnapshot)`를 사용한다. 전략은 원본 Market·Account 또는 TradeService의 실행 메소드에 접근하지 않는다. 수수료 포함 예산 계산은 FeePolicy를 재사용한다.
- Conservative·Aggressive는 최현영 담당이다. 이진태가 중복 구현하지 않고 4종을 같은 BotPlayer에 주입한다.

완료 근거: TEST-013, TEST-BOT-001~003, TEST-REPRO-001. 본인 전략 정상·HOLD·경계·시드 테스트와 상대 전략 연결 검증.

## Phase 3 — 게임과 콘솔

- GameConfig: initialCashWon=10_000_000, days=5, turnsPerDay=7, feeBasisPoints=10, 시장·봇 시드, newsEnabled=false. 10일은 설정값 교체로 지원한다.
- Main은 조립, Game은 진행, GameClock은 시간, ConsoleView는 입출력, Player는 공통 참가자 상태, HumanPlayer는 입력 판단, BotPlayer는 전략 위임을 맡는다.
- 턴 시작 스냅샷 하나로 사람→고정 순서 봇 4명을 처리한다. 각 계좌는 분리한다. 성공 BUY/SELL/HOLD만 행동 소모, 조회는 소모하지 않는다.
- 사람 입력·거래 실패는 같은 턴 재입력, 봇 실패는 HOLD와 사유 기록. HOLD는 Order로 만들지 않는다.
- 메뉴: 시세·자산·거래 내역·매수·매도·관망. 정수/MAX/25%·50%·100% 지원. 비율 매수는 수수료 포함 현금 예산, 매도는 보유량 기준 올림(보유량 상한).
- 모든 참가자 처리 뒤 가격을 한 번 갱신한다. 마지막 턴도 갱신 후 총자산 결산, 동점은 참가자 ID 오름차순.

완료 근거: TEST-005~007, TEST-010/012, TEST-TURN-001~003, TEST-APP-001/003. EOF 입력 시 반복 루프가 끝나는 동작도 구현 PR에서 정의·검증한다.

## Phase 4~6 — 완료와 제출

1. 같은 설정·입력·시드로 자동 35턴 검증과 실제 콘솔 시연을 한다. 같은 턴 체결가는 동일, 175회는 성공 거래 수가 아니라 행동 기회다.
2. 실패 거래에서 현금·수량·원가·기록 전부 불변인지 상대 담당 영역과 함께 확인한다.
3. 일반 주식 10종을 먼저 갱신하고 2개 ETF를 구성 종목 수익률 50:50으로 계산한다. ETF 가격 자체의 평균이나 별도 뉴스 중복 적용을 하지 않는다.
4. 70턴 확장은 같은 엔진으로 검증한다(TEST-APP-002). 기본 게임 통과 전에 확장 완료로 표시하지 않는다.
5. UML을 실제 코드와 맞추고 실행 명령·정상/오류 시연·AI 사용 내역·미완료 사항을 README와 발표 자료에 반영한다.

## 다음 실행 작업

첫 구현 작업은 Phase 0의 공통 계약 PR이다. 상세 병합 순서와 PR #3 수정 목록은 [통합 규약](INTEGRATION_CONTRACT.md)을 따른다. 이 문서 작성은 PR 병합·상대 담당 코드 수정·팀원 승인 완료를 의미하지 않는다.
