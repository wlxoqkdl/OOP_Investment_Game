package investment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** 턴 시작 시 시세·자산 요약과 수량 입력 전 주문 정보 안내를 실제 게임 흐름에서 확인한다. */
class ConsoleTurnSummaryTest {

    @Test
    void 턴마다_시세와_자산_요약을_메뉴_전에_한_번만_자동_표시() {
        String output = run("""
                1
                9
                4
                NOPE9
                1
                4
                DEF01
                1
                6
                """);

        int second = output.indexOf("[1일차 2/7턴]");
        int third = output.indexOf("[1일차 3/7턴]");
        assertTrue(second > 0 && third > second, output);

        // 1턴: 조회·잘못된 입력·주문 거절로 메뉴를 여러 번 다시 열어도 요약은 한 번
        String first = output.substring(0, second);
        assertEquals(1, count(first, "[내 자산]"));
        assertEquals(2, count(first, "[시세]")); // 자동 표시 + 메뉴 1 조회
        assertTrue(first.indexOf("[내 자산]") < first.indexOf("메뉴 번호"));
        assertTrue(first.contains("[내 자산] 현금 10,000,000원 · 평가액 0원 · 총자산 10,000,000원 · 보유 없음"));

        // 2턴: 직전 턴 체결이 반영되고, 가격 갱신 후 직전가·변동률이 자동으로 보인다
        String secondTurn = output.substring(second, third);
        assertEquals(1, count(secondTurn, "[내 자산]"));
        assertTrue(secondTurn.contains("[내 자산] 현금 9,989,990원"), secondTurn);
        assertTrue(secondTurn.contains("· 보유 DEF01 한빛생활 1주"), secondTurn);
        assertTrue(Pattern.compile("DEF01 한빛생활 \\| [\\d,]+원 \\| 10,000원 \\| [+-]\\d+\\.\\d{2}%").matcher(secondTurn).find(),
                secondTurn);
        assertTrue(secondTurn.indexOf("[내 자산]") < secondTurn.indexOf("메뉴 번호"));
    }

    @Test
    void 매수_수량_입력_전에_현재가와_최대_매수_가능_수량을_안내() {
        String output = run("4\nDEF01\n");

        int guide = output.indexOf("[주문 정보] DEF01 한빛생활 현재가 10,000원 · 최대 매수 가능 999주");
        assertTrue(guide > 0, output);
        assertTrue(guide < output.indexOf("수량을 입력하세요"));
        assertFalse(output.contains("[체결]"));
    }

    @Test
    void 매도_수량_입력_전에_보유_수량을_안내() {
        String output = run("5\ndef01\n");

        assertTrue(output.contains("[주문 정보] DEF01 한빛생활 현재가 10,000원 · 보유 0주"), output);
    }

    @Test
    void 미등록_종목은_주문_정보_없이_기존_판정을_따름() {
        String output = run("4\nNOPE9\n1\n");

        assertFalse(output.contains("[주문 정보]"), output);
        assertTrue(output.contains("[거절: UNKNOWN_SYMBOL] 등록되지 않은 종목: NOPE9"));
    }

    @Test
    void 화면_지우기는_각_턴_헤더_직전에_한_번씩_호출() {
        var output = new StringWriter();
        Main.run(new StringReader("6\n6\n"), new PrintWriter(output), () -> output.write("<CLEAR>"));
        String text = output.toString();

        assertEquals(3, count(text, "<CLEAR>")); // 1·2턴 관망 후 3턴에서 EOF
        assertTrue(text.contains("<CLEAR>" + System.lineSeparator() + "========================================"), text);
        assertTrue(text.indexOf("<CLEAR>") > text.indexOf("OOP 모의투자 게임"));
        assertTrue(text.lastIndexOf("<CLEAR>") < text.indexOf("[1일차 3/7턴]"));
    }

    @Test
    void 체결_결과는_화면을_지운_다음_턴_요약에서_한_번_다시_표시() {
        String output = run("4\nDEF01\n1\n6\n6\n");

        int second = output.indexOf("[1일차 2/7턴]");
        int third = output.indexOf("[1일차 3/7턴]");
        String secondTurn = output.substring(second, third);
        assertTrue(secondTurn.contains("[지난 턴] DEF01 1주 매수 완료 (수수료 10원)"), secondTurn);
        assertTrue(secondTurn.indexOf("[지난 턴]") < secondTurn.indexOf("[내 자산]"));
        assertEquals(1, count(output, "[지난 턴]")); // 관망한 턴 다음에는 표시하지 않음
    }

    @Test
    void 거절된_주문은_지난_턴_결과로_다시_표시하지_않음() {
        String output = run("5\nDEF01\n1\n6\n6\n");

        assertTrue(output.contains("[거절: INSUFFICIENT_SHARES]"));
        assertFalse(output.contains("[지난 턴]"), output);
    }

    @Test
    void 경쟁_현황은_자산_요약_아래_메뉴_위에_턴마다_한_번_표시하고_조회해도_같은_턴() {
        String output = run("1\n2\n4\nDEF01\n1\n6\n");

        int second = output.indexOf("[1일차 2/7턴]");
        int third = output.indexOf("[1일차 3/7턴]");
        String first = output.substring(0, second);
        String secondTurn = output.substring(second, third);

        // 시작 시 세 참가자 모두 1,000만 원. 최종 순위 규칙(동점 ID순)대로 human이 1위.
        assertEquals(1, count(first, "[경쟁 현황]"));
        assertTrue(first.contains("[경쟁 현황] 현재 1위 · Momentum과 동일 · 수익률 +0.00%"), first);
        assertTrue(first.indexOf("[내 자산]") < first.indexOf("[경쟁 현황]")
                && first.indexOf("[경쟁 현황]") < first.indexOf("[메뉴]"), first);
        // 시세·자산 조회 후에도 같은 턴이며 메뉴만 다시 열린다.
        assertEquals(3, count(first, "[메뉴]"));
        assertEquals(1, count(secondTurn, "[경쟁 현황]"));
        assertTrue(Pattern.compile("\\[경쟁 현황\\] 현재 [1-3]위 · (Random|Momentum)(보다 [\\d,]+원 (앞섬|뒤처짐)|과 동일) · 수익률 [+-]\\d+\\.\\d{2}%")
                .matcher(secondTurn).find(), secondTurn);
    }

    @Test
    void 직전_턴_봇_체결을_지난_턴_다음에_턴마다_한_번_표시하고_없으면_생략() {
        // 3턴에서 시세·자산 조회와 잘못된 메뉴 입력 후 관망한다. 봇 행동은 사람 입력과 무관하게 시드로 정해진다.
        String output = run("6\n6\n1\n2\n9\n6\n6\n6\n");

        String turn1 = between(output, "[1일차 1/7턴]", "[1일차 2/7턴]");
        String turn2 = between(output, "[1일차 2/7턴]", "[1일차 3/7턴]");
        String turn3 = between(output, "[1일차 3/7턴]", "[1일차 4/7턴]");
        String turn5 = between(output, "[1일차 5/7턴]", "[1일차 6/7턴]");

        assertFalse(turn1.contains("[지난 턴 상대 거래]"), turn1); // 첫 턴
        assertFalse(turn2.contains("[지난 턴 상대 거래]"), turn2); // 1턴에 봇 체결 없음
        assertEquals(1, count(turn3, "[지난 턴 상대 거래]")); // 조회·재입력에도 한 번
        assertTrue(turn3.contains("[지난 턴 상대 거래] Random GRO01 19주 매수 · Momentum GRO01 39주 매수"), turn3);
        assertTrue(turn3.indexOf("[지난 턴 상대 거래]") < turn3.indexOf("[시세]"), turn3);
        assertTrue(turn5.lines().anyMatch("[지난 턴 상대 거래] Random GRO01 5주 매도"::equals), turn5); // 봇 한 명만 체결
    }

    @Test
    void 사람_체결이_있으면_지난_턴_요약_다음에_상대_거래를_표시() {
        String output = run("6\n4\nDEF01\n1\n6\n");
        String turn3 = between(output, "[1일차 3/7턴]", "▶");

        assertTrue(turn3.indexOf("[지난 턴] DEF01 1주 매수 완료") >= 0
                && turn3.indexOf("[지난 턴] DEF01 1주 매수 완료") < turn3.indexOf("[지난 턴 상대 거래]"), turn3);
    }

    private static String between(String text, String start, String end) {
        int from = text.indexOf(start);
        int to = text.indexOf(end, from + start.length());
        return text.substring(from, to < 0 ? text.length() : to);
    }

    private static int count(String text, String part) {
        int n = 0;
        for (int i = text.indexOf(part); i >= 0; i = text.indexOf(part, i + part.length())) {
            n++;
        }
        return n;
    }

    private static String run(String input) {
        var output = new StringWriter();
        Main.run(new StringReader(input), new PrintWriter(output));
        return output.toString();
    }
}
