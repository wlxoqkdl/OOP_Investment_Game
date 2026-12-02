# 협업 규칙

협업 저장소는 [wlxoqkdl/OOP_Investment_Game](https://github.com/wlxoqkdl/OOP_Investment_Game)이다. 최현영의 GitHub 계정은 [laflora8482-art](https://github.com/laflora8482-art)다. 프로젝트 총괄과 최종 검토·병합 책임자는 이진태다.

## 담당

| 팀원 | 주 담당 |
| --- | --- |
| 이진태 | Maven·Main, Game·GameClock·GameConfig, Market·종목·가격 모델·스냅샷, Player·HumanPlayer·BotPlayer, 전략 공통 계약·Random·Momentum, 거래 실행·MAX·결산·핵심 통합과 최종 검토 |
| 최현영 | 기존 계좌·거래 원본 구현 기여. 추가 담당은 investment.ui의 ConsoleView·MenuAction·QuantityInput·RankingEntry와 해당 테스트. 입력 파싱·표시를 맡고 거래·턴 로직을 변경하지 않음 |

공유 타입은 소유자가 구현하고 두 사람이 공개 서명, DTO 필드와 타입, 실패 처리, 변경 권한을 검토한다. 각 파일의 주 담당자는 한 명이다. 다른 담당 영역을 수정할 때 변경 이유와 테스트 결과를 PR에 기록하고 소유자의 리뷰를 받는다. 거래 계산과 계좌 상태 변경은 이진태가 리뷰한다.

## 브랜치와 PR

1. 통합 브랜치는 `main`이다. 기능은 `feature/*`, 오류 수정은 `fix/*`에서 진행한다.
2. 작업 범위와 영향받는 클래스를 확인한다. 공개 메서드를 바꾸면 양쪽 호출부를 검토하고 관련 테스트를 실행한다.
3. 작업 브랜치에서 `mvn clean test`로 정상·예외 경로를 확인한다. 문서 PR은 링크와 내용을 확인하고, 골격 PR은 해당 단계에서 실행할 수 있는 빌드·스모크 테스트를 실행한다.
4. `main`을 대상으로 PR을 열고 변경 요약, 공개 계약 변경 여부, 검증 근거와 AI 사용 내역을 남긴다.
5. 이진태가 최종 검토와 통합 결과를 확인해 병합한다. 사용자 지시에 따라 작성자 외 팀원 리뷰를 필수 병합 조건으로 두지 않는다. AI의 검증 결과를 팀원 승인으로 기록하지 않으며, 실패한 테스트는 병합 전에 해결한다.

## 공통 메소드 규약

현재 구현과 소유자 지시에 따른 공개 계약은 [공통 계약 v2](docs/SHARED_CONTRACTS.md)를 따른다. 현영님의 AccountState·execute(Account, Order)·Order 생성자 검증을 유지하면서 Notion의 원가·수수료·턴 시세 규칙을 적용한다.

콘솔 담당 배정·입출력 API·EOF·테스트와 Claude CLI 전달 프롬프트는 [콘솔 계약](docs/CONSOLE_CONTRACT.md)을 따른다. Conservative·Aggressive는 제외 범위이며 새 담당 태스크가 아니다. 기존 거래 결함 수정·통합과 새 콘솔 작업의 실제 기여를 구분해 기록한다.

## 코드 이해 문서 갱신

[CODE_GUIDE.md](docs/CODE_GUIDE.md)는 클래스·메소드·호출 흐름·실제 OOP·개선 이유·수정 연습의 기준 문서다. 코드 구조·생성자/메소드·자료형·접근 범위·예외/상태 변경·상속/인터페이스 관계가 바뀌면 같은 PR에서 해당 설명을 갱신한다. 진행 상태는 PROJECT_STATUS에 별도로 기록한다. 코드 설명은 실제/예정과 main/후보를 구분하며 record 접근자는 필드 묶음으로 설명할 수 있다.

기능 PR 검토 시 소스·CODE_GUIDE·공개 계약·README/UML의 관련 부분이 일치하는지 확인한다. 구조 영향이 없으면 PR에 해당 없음과 이유를 적고 불필요한 문서 복제를 하지 않는다.

## AI 생성 코드

사용 도구와 활용 수준, 생성·수정한 범위, 검토 결과를 남긴다. 작성자가 코드를 설명할 수 있고 컴파일·테스트에 통과한 후 병합한다. API 키와 개인 IDE 설정은 저장소에 올리지 않는다.
