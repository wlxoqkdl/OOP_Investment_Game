# 프로젝트 진행 현황

기준일: 2026-12-01. 현재 작업 브랜치: `feature/shared-contracts`.

## 현재 상태

| 항목 | 구현·검증 상태 | 원격 반영 |
| --- | --- | --- |
| Java 21·Maven·Main·Game 골격 | 빌드·실행 검증 완료 | PR #1로 main 반영, fb6edd7 |
| 현영님 계좌·거래 기반 | PR #3의 5f4b58e 코드를 재사용 | PR #3은 미병합 |
| 원가·최대 매수량·매도 경계 오류 수정 | 현재 브랜치 구현, 기존 실패 회귀 4개 모두 통과 | 통합 후보 PR #3, main 미반영 |
| GameConfig | 1,000만 원·5일·7턴·10bp·고정 시드, 10일 설정 지원 | 통합 후보 PR #3 |
| 공통 시장 DTO·가격 문맥 | 방어적 복사·고정 가격 PriceSource·등록 종목 구분 | 통합 후보 PR #3 |
| 전략 공통 타입 | TradingStrategy·TradeDecision·Action, AccountState 재사용 | 통합 후보 PR #3 |
| 전체 테스트 | 62개 통과, 실패·오류·생략 0 | 로컬 검증 |
| 시장·종목·가격 모델 | 미구현 | — |
| 전략 4종·Player·콘솔 매매·게임 루프 | 미구현 | — |
| 35/70턴·순위·ETF·12종목 | 미구현·미검증 | — |

## 공통 계약

[공통 계약 v2](docs/SHARED_CONTRACTS.md)가 현재 구현 기준이다. 현영님의 AccountState·OrderType·FILLED·execute(Account, Order)를 유지한다.

- Holding은 총 원가를 보존하고 일부 매도 원가를 비례 배분 후 내림한다. 평균가를 곱해 원가를 복원하지 않는다.
- FeePolicy를 설정값으로 주입하며 수수료는 원 단위 올림이다. maxBuyQuantity는 이진 탐색과 오버플로 안전 비교를 사용한다.
- MarketSnapshot.asPriceSource()는 한 턴 시세를 고정한다. UNKNOWN_SYMBOL과 등록 종목의 INVALID_PRICE를 구분한다.
- Order 수량 오류는 기존 생성자 예외, HOLD는 주문 없음으로 유지한다. 실제 사람 재입력·봇 HOLD 경계는 게임 구현 시 연결한다.
- 계좌 구조 전면 재설계는 하지 않고 예상 실패 후 현금·수량·총 원가·거래 기록 보존을 검증한다.
- 프로젝트 총괄·최종 검토·병합 책임자는 이진태이며 작성자 외 팀원 리뷰는 사용자 지시에 따라 필수가 아니다.

## 실행 근거

Oracle Java 21.0.12.1, IntelliJ 내장 Maven 3.9.9에서 실행했다. pom.xml의 Java release 21, JUnit 5.13.4 및 기존 플러그인 버전은 유지했다. 기존 문서의 Maven 3.9.11은 이전 검증 환경이다.

```sh
"/Applications/IntelliJ IDEA CE.app/Contents/plugins/maven/lib/maven3/bin/mvn" -o -B -Dmaven.repo.local=/private/tmp/investment-review-m2 clean verify
java -jar target/oop-investment-game-0.1.0-SNAPSHOT.jar
```

테스트: 기존 48개(미등록 종목 기대값 1곳 갱신), 오류 회귀 6개, 공통 타입·시세·수수료 연결 8개. 합계 62개 통과. 실제 JAR 실행은 기존 제목·골격 메시지 출력이며 완성된 게임 시연은 아니다.

## 다음 작업

1. 통합 후보는 기존 PR #3 하나로 유지한다. 원본 5f4b58e를 조상으로 보존하고 Phase 0 수정본을 fast-forward로 반영한다. 별도 PR로 같은 거래 모듈을 중복 병합하지 않는다. main 병합은 별도 단계다.
2. Phase 1: Market·TradableAsset·CommonStock·가격 모델·초기 6종목을 구현한다.
3. 이후 전략 4종, Player·게임·콘솔 연결과 35턴 완주를 진행한다.
4. 기본 게임 검증 후 일반 주식 10종+ETF 2종, 70턴을 검증한다.
5. 양쪽 PC 실행·UML·발표 자료·정확한 발표일 및 제출 경로는 별도 확인한다.
