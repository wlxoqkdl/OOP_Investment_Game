package investment;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MainTest {
    @Test
    void queriesAndRejectedOrdersKeepTheTurnOpenAndFilledOrdersAdvanceIt() {
        String output = run("""
                1
                2
                3
                4
                exact99
                1
                4
                max99
                MAX
                5
                DEF01
                MAX
                4
                def01
                1
                3
                5
                def01
                MAX
                3
                """);

        assertTrue(output.startsWith("OOP 모의투자 게임"));
        int secondTurn = output.indexOf("[1일차 2/7턴]");
        int thirdTurn = output.indexOf("[1일차 3/7턴]");
        assertTrue(secondTurn > 0 && thirdTurn > secondTurn, output);
        String first = output.substring(0, secondTurn);
        assertTrue(first.contains("[1일차 1/7턴]"));
        assertTrue(first.contains("DEF01 한빛생활 | 10,000원 | - | -"));
        assertTrue(first.contains("현금: 10,000,000원"));
        assertTrue(first.contains("거래 내역이 없습니다."));
        assertTrue(first.contains("[거절: UNKNOWN_SYMBOL] 등록되지 않은 종목: EXACT99"));
        assertTrue(first.contains("[오류] 등록되지 않은 종목: MAX99"));
        assertTrue(first.contains("[오류] 매도할 보유 수량이 없습니다."));
        assertTrue(first.contains("[체결] DEF01 1주 매수 완료 (수수료 10원)"));

        String second = output.substring(secondTurn, thirdTurn);
        assertTrue(second.contains("1. 매수 DEF01 한빛생활 1주 @ 10,000원 (수수료 10원)"));
        assertTrue(second.contains("[체결] DEF01 1주 매도 완료"));
        assertTrue(output.substring(thirdTurn).contains("2. 매도 DEF01 한빛생활 1주"));
        assertFalse(output.contains("[1일차 4/7턴]"));
        assertFalse(output.contains("[최종 순위]"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "4\n", "4\nDEF01\n"})
    void eofAtMenuSymbolOrQuantityStopsWithoutAnOrder(String input) {
        String output = run(input);

        assertEquals(1, output.lines().filter(line -> line.endsWith("입력이 종료되었습니다.")).count());
        assertTrue(output.contains("[1일차 1/7턴]"));
        assertFalse(output.contains("[1일차 2/7턴]"));
        assertFalse(output.contains("[체결]"));
        assertFalse(output.contains("[거절:"));
        assertFalse(output.contains("[최종 순위]"));
    }

    @Test
    void maxBuyAndThirtyFourHoldsFinishWithThreeRankedParticipants() {
        String output = run("4\nDEF01\nMAX\n" + "6\n".repeat(34));

        assertTrue(output.contains("[체결] DEF01 999주 매수 완료 (수수료 9990원)"));
        assertEquals(35, output.lines().filter(line -> line.matches("\\[\\d+일차 \\d+/7턴\\]")).count());
        int finalTurn = output.indexOf("[5일차 7/7턴]");
        int rankingStart = output.indexOf("[최종 순위]");
        assertTrue(finalTurn > 0 && rankingStart > finalTurn, output);
        String ranking = output.substring(rankingStart);
        assertEquals(3, ranking.lines().filter(line -> line.matches("[1-3]위 .*")).count());
        assertTrue(ranking.contains(" (human) "));
        assertTrue(ranking.contains(" (random) "));
        assertTrue(ranking.contains(" (momentum) "));
        assertFalse(output.contains("입력이 종료되었습니다."));
    }

    private String run(String input) {
        var output = new StringWriter();
        Main.run(new StringReader(input), new PrintWriter(output));
        return output.toString();
    }

    private static String runDemo(String input) {
        StringWriter output = new StringWriter();
        Main.run(new StringReader(input), new PrintWriter(output), () -> { }, true);
        return output.toString();
    }

    @Test
    void demoModeEndsWithRankingAfterOneDayOfSevenTurns() {
        String output = runDemo("6\n".repeat(7));

        assertTrue(output.contains("[데모 모드] 1일 7턴 후 최종 순위를 표시합니다."), output);
        assertTrue(output.contains("[1일차 7/7턴]"), output);
        assertFalse(output.contains("[2일차"), output);
        assertTrue(output.contains("[최종 순위]"), output);
        assertEquals(Main.demoConfig().turnsPerDay(), investment.config.GameConfig.defaults().turnsPerDay());
    }

    /** 콘솔은 턴마다 화면을 지우므로, 지운 뒤에도 데모 안내가 보여야 한다. */
    @Test
    void demoNoticeSurvivesEveryScreenClear() {
        StringWriter output = new StringWriter();
        Main.run(new StringReader("6\n".repeat(7)), new PrintWriter(output), () -> output.write("<CLEAR>"), true);
        String text = output.toString();

        String[] screens = text.split("<CLEAR>");
        assertEquals(8, screens.length, text); // 시작 화면 + 7턴
        for (int i = 1; i < screens.length; i++) {
            assertTrue(screens[i].contains("[데모 모드]"), screens[i]);
        }
    }

    @Test
    void normalModeDoesNotShowTheDemoNotice() {
        assertFalse(run("").contains("[데모 모드]"));
    }

    /** 발표 대본(demo/demo-input.txt)이 코드 변경 후에도 같은 장면으로 끝나는지 확인한다. */
    @Test
    void presentationScriptStillReplaysToTheExpectedFinish() throws java.io.IOException {
        String script = java.nio.file.Files.readString(java.nio.file.Path.of("demo", "demo-input.txt"));
        String output = runDemo(script);

        assertTrue(output.contains("[체결] DEF02 100주 매수 완료"), output);
        assertTrue(output.contains("[오류] 1부터 6 사이의 메뉴 번호를 입력하세요."), output);
        assertTrue(output.contains("[주문 정보] NOR01 중앙산업 현재가 29,507원 · 최대 매수 가능 270주"), output);
        assertTrue(output.contains("[체결] NOR01 270주 매도 완료"), output);
        assertTrue(output.contains("1위 플레이어 (human) 10,131,999원"), output);
        assertFalse(output.contains("입력이 종료되었습니다."), output);
    }
}
