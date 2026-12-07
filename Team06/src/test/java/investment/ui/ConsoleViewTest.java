package investment.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import investment.market.AssetType;
import investment.market.MarketSnapshot;
import investment.market.QuoteSnapshot;
import investment.market.RiskLevel;
import investment.trading.AccountState;
import investment.trading.HoldingState;
import investment.trading.OrderType;
import investment.trading.TradeResult;
import investment.trading.TradeStatus;
import investment.trading.Transaction;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.Reader;
import java.io.StringReader;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ConsoleViewTest {

    private final StringWriter out = new StringWriter();

    private ConsoleView view(String input) {
        return new ConsoleView(new StringReader(input), new PrintWriter(out));
    }

    private int count(String text, String part) {
        int n = 0;
        for (int i = text.indexOf(part); i >= 0; i = text.indexOf(part, i + part.length())) {
            n++;
        }
        return n;
    }

    @Nested
    class 생성자 {

        @Test
        void null_인자는_즉시_거절() {
            assertThrows(NullPointerException.class, () -> new ConsoleView(null, new PrintWriter(out)));
            assertThrows(NullPointerException.class, () -> new ConsoleView(new StringReader(""), null));
        }

        @Test
        void 주입한_BufferedReader를_감싸지_않고_그대로_사용() throws IOException {
            BufferedReader shared = new BufferedReader(new StringReader("1\nnext\n"));
            ConsoleView view = new ConsoleView(shared, new PrintWriter(out));

            assertEquals(Optional.of(MenuAction.QUOTES), view.readMenu());
            // 한 겹 더 감쌌다면 그 버퍼가 다음 줄까지 미리 읽어 가서 null이 된다.
            assertEquals("next", shared.readLine());
        }

        @Test
        void 연속_입력에서_메소드마다_새로_버퍼링하지_않음() {
            BufferedReader shared = new BufferedReader(new StringReader("1\nabc\nMAX\n"));
            ConsoleView view = new ConsoleView(shared, new PrintWriter(out));

            assertEquals(Optional.of(MenuAction.QUOTES), view.readMenu());
            assertEquals(Optional.of("ABC"), view.readSymbol());
            assertEquals(Optional.of(QuantityInput.max()), view.readQuantity());
        }
    }

    @Nested
    class 메뉴_입력 {

        @ParameterizedTest
        @CsvSource({"1,QUOTES", "2,ACCOUNT", "3,HISTORY", "4,BUY", "5,SELL", "6,HOLD", "'  4  ',BUY"})
        void 번호_1부터_6은_해당_MenuAction(String line, MenuAction expected) {
            assertEquals(Optional.of(expected), view(line + "\n").readMenu());
        }

        @Test
        void 메뉴는_한_줄로_출력하고_프롬프트를_표시() {
            view("1\n").readMenu();
            String text = out.toString();
            assertTrue(text.contains("[메뉴] 1 시세 조회 | 2 자산 조회 | 3 거래 내역 | 4 매수 | 5 매도 | 6 관망"), text);
            assertEquals(1, text.lines().filter(line -> line.startsWith("[메뉴]")).count());
            assertTrue(text.contains("메뉴 번호"));
        }

        @Test
        void 잘못된_입력은_오류_안내_후_재입력() {
            assertEquals(Optional.of(MenuAction.HOLD), view("0\n7\nabc\n\n01\n-1\n6\n").readMenu());
            assertEquals(6, count(out.toString(), "[오류]"));
        }

        @Test
        void 즉시_EOF와_오류_뒤_EOF는_empty() {
            assertEquals(Optional.empty(), view("").readMenu());
            assertEquals(Optional.empty(), view("9\nx\n").readMenu());
        }

        @Test
        void 빈_줄은_EOF가_아니라_재입력() {
            assertEquals(Optional.of(MenuAction.BUY), view("\n4\n").readMenu());
        }
    }

    @Nested
    class 종목_입력 {

        @Test
        void 앞뒤_공백_제거_후_대문자로_반환() {
            assertEquals(Optional.of("DEF01"), view("  def01 \n").readSymbol());
        }

        @Test
        void 존재하지_않는_종목도_판정하지_않고_반환() {
            assertEquals(Optional.of("NOPE99"), view("nope99\n").readSymbol());
            assertFalse(out.toString().contains("[오류]"));
        }

        @Test
        void 빈_줄은_재입력() {
            assertEquals(Optional.of("GRO01"), view("\n   \ngro01\n").readSymbol());
            assertEquals(2, count(out.toString(), "[오류]"));
        }

        @Test
        void 즉시_EOF와_오류_뒤_EOF는_empty() {
            assertEquals(Optional.empty(), view("").readSymbol());
            assertEquals(Optional.empty(), view("  \n").readSymbol());
        }

        private ConsoleView named(String input) {
            return new ConsoleView(new StringReader(input), new PrintWriter(out),
                    java.util.Map.of("DEF01", "한빛생활", "GRO02", "도약바이오"));
        }

        @Test
        void 회사_이름을_입력하면_종목_코드로_반환() {
            assertEquals(Optional.of("DEF01"), named("  한빛생활 \n").readSymbol());
            assertEquals(Optional.of("GRO02"), named("도약 바이오\n").readSymbol());
            assertTrue(out.toString().contains("종목 코드 또는 회사 이름"), out.toString());
        }

        @Test
        void 이름표가_있어도_코드_입력과_미등록_입력은_기존대로() {
            assertEquals(Optional.of("DEF01"), named("def01\n").readSymbol());
            assertEquals(Optional.of("없는회사"), named("없는회사\n").readSymbol());
        }

        @Test
        void 이름표가_있으면_화면에_코드와_이름을_함께_표시() {
            named("").showOrderGuide(OrderType.BUY, "DEF01", 10_000, 3);
            named("").showOrderGuide(OrderType.SELL, "NOR01", 30_000, 0);
            String text = out.toString();
            assertTrue(text.contains("[주문 정보] DEF01 한빛생활 현재가 10,000원"), text);
            assertTrue(text.contains("[주문 정보] NOR01 현재가 30,000원"), text); // 이름이 없으면 코드만
        }
    }

    @Nested
    class 수량_입력 {

        @ParameterizedTest
        @CsvSource({"1,1", "9223372036854775807,9223372036854775807", "007,7", "'  12  ',12",
                "00000000000000000000000001,1"})
        void 십진_정수는_EXACT(String line, long expected) {
            assertEquals(Optional.of(QuantityInput.exact(expected)), view(line + "\n").readQuantity());
        }

        @ParameterizedTest
        @ValueSource(strings = {"MAX", "max", "mAx", "  Max  "})
        void MAX는_대소문자_무관(String line) {
            Optional<QuantityInput> result = view(line + "\n").readQuantity();
            assertEquals(QuantityInput.Kind.MAX, result.orElseThrow().kind());
            assertEquals(0, result.orElseThrow().quantity());
        }

        @ParameterizedTest
        @ValueSource(strings = {"0", "000", "-1", "+5", "abc", "1.5", "1,000", "50%",
                "9223372036854775808", "99999999999999999999", "", "１２", "1 2", "MAXX"})
        void 형식_오류는_안내_후_재입력(String bad) {
            assertEquals(Optional.of(QuantityInput.exact(3)), view(bad + "\n3\n").readQuantity());
            assertEquals(1, count(out.toString(), "[오류]"));
        }

        @Test
        void 즉시_EOF와_오류_뒤_EOF는_empty() {
            assertEquals(Optional.empty(), view("").readQuantity());
            assertEquals(Optional.empty(), view("-3\n").readQuantity());
        }
    }

    @Nested
    class 입출력_오류와_스트림_수명 {

        private Reader failingReader() {
            return new Reader() {
                @Override
                public int read(char[] buf, int off, int len) throws IOException {
                    throw new IOException("disk gone");
                }

                @Override
                public void close() {
                }
            };
        }

        @ParameterizedTest
        @ValueSource(strings = {"menu", "symbol", "quantity"})
        void IOException은_EOF로_위장하지_않고_전달(String method) {
            ConsoleView view = new ConsoleView(failingReader(), new PrintWriter(out));
            UncheckedIOException e = assertThrows(UncheckedIOException.class, () -> {
                switch (method) {
                    case "menu" -> view.readMenu();
                    case "symbol" -> view.readSymbol();
                    default -> view.readQuantity();
                }
            });
            assertEquals("disk gone", e.getCause().getMessage());
        }

        @ParameterizedTest
        @CsvSource({"menu,write", "menu,flush", "symbol,write", "symbol,flush",
                "quantity,write", "quantity,flush", "ranking,write", "ranking,flush"})
        void 출력_실패를_전달하고_입력을_읽지_않음(String method, String failureStage) {
            Writer failingOutput = new Writer() {
                @Override
                public void write(char[] chars, int start, int length) throws IOException {
                    if (failureStage.equals("write")) {
                        throw new IOException("write failed");
                    }
                }

                @Override
                public void flush() throws IOException {
                    if (failureStage.equals("flush")) {
                        throw new IOException("flush failed");
                    }
                }

                @Override
                public void close() {}
            };
            Reader unreadable = new StringReader("6\n") {
                @Override
                public int read(char[] chars, int start, int length) {
                    throw new AssertionError("출력 실패 후 입력을 읽었습니다");
                }
            };
            ConsoleView view = new ConsoleView(unreadable, new PrintWriter(failingOutput));

            assertThrows(UncheckedIOException.class, () -> {
                switch (method) {
                    case "menu" -> view.readMenu();
                    case "symbol" -> view.readSymbol();
                    case "quantity" -> view.readQuantity();
                    case "ranking" -> view.showRanking(List.of(new RankingEntry("human", "플레이어", 10_000_000)));
                    default -> throw new AssertionError(method);
                }
            });
        }

        @Test
        void 주입된_스트림을_닫지_않음() {
            boolean[] closed = {false, false};
            Reader reader = new StringReader("1\nabc\n5\n") {
                @Override
                public void close() {
                    closed[0] = true;
                }
            };
            Writer writer = new StringWriter() {
                @Override
                public void close() {
                    closed[1] = true;
                }
            };
            ConsoleView view = new ConsoleView(reader, new PrintWriter(writer));
            view.readMenu();
            view.readSymbol();
            view.readQuantity();
            view.readQuantity(); // EOF
            view.showMessage("안내");
            view.showRanking(List.of());

            assertFalse(closed[0]);
            assertFalse(closed[1]);
        }

        @ParameterizedTest
        @CsvSource({"menu,메뉴 번호", "symbol,종목 코드", "quantity,수량을"})
        void 프롬프트를_첫_입력_읽기_전에_flush(String method, String prompt) {
            // BufferedWriter를 끼워 flush하지 않으면 sink에 프롬프트가 보이지 않게 한다.
            StringWriter sink = new StringWriter();
            List<Boolean> promptVisibleAtRead = new ArrayList<>();
            Reader reader = new StringReader("1\n") {
                @Override
                public int read(char[] buf, int off, int len) throws IOException {
                    promptVisibleAtRead.add(sink.toString().contains(prompt));
                    return super.read(buf, off, len);
                }
            };
            ConsoleView view = new ConsoleView(reader, new PrintWriter(new BufferedWriter(sink)));

            switch (method) {
                case "menu" -> view.readMenu();
                case "symbol" -> view.readSymbol();
                default -> view.readQuantity();
            }

            assertTrue(promptVisibleAtRead.get(0));
        }
    }

    @Nested
    class 출력 {

        private QuoteSnapshot quote(String code, long current, OptionalLong previous, RiskLevel risk) {
            return new QuoteSnapshot(code, current, previous, AssetType.COMMON_STOCK, risk);
        }

        @Test
        void 턴_정보_표시와_범위_밖_거절() {
            view("").showTurn(2, 3, 7);
            assertTrue(out.toString().contains("2일차 3/7턴"));

            ConsoleView view = view("");
            assertThrows(IllegalArgumentException.class, () -> view.showTurn(0, 1, 7));
            assertThrows(IllegalArgumentException.class, () -> view.showTurn(1, 0, 7));
            assertThrows(IllegalArgumentException.class, () -> view.showTurn(1, 8, 7));
            assertThrows(IllegalArgumentException.class, () -> view.showTurn(1, 1, 0));
        }

        @Test
        void 턴_머리글은_굵은_선으로_감싸고_구역과_메뉴는_빈_줄로_띄움() {
            String turnLine = "========================================";
            ConsoleView view = view("6\n");
            view.showTurn(1, 1, 7);
            view.showTransactions(List.of());
            view.readMenu();

            List<String> lines = out.toString().lines().toList();
            int header = lines.indexOf("[1일차 1/7턴]");
            assertEquals(turnLine, lines.get(header - 1));
            assertEquals(turnLine, lines.get(header + 1));
            assertEquals("", lines.get(lines.indexOf("[거래 내역]") - 1));
            assertEquals("", lines.get(lines.indexOf("----------------------------------------") - 1));
        }

        @Test
        void 입력_프롬프트는_표시_출력과_구별되게_표시로_시작() {
            ConsoleView view = view("1\nDEF01\n1\n");
            view.readMenu();
            view.readSymbol();
            view.readQuantity();

            String text = out.toString();
            assertTrue(text.contains("▶ 메뉴 번호를 입력하세요"), text);
            assertTrue(text.contains("▶ 종목 코드를 입력하세요"), text);
            assertTrue(text.contains("▶ 수량을 입력하세요"), text);
        }

        @Test
        void 시세는_코드순으로_표시하고_최초_직전가는_대시() {
            MarketSnapshot market = new MarketSnapshot(1, Map.of(
                    "NOR01", quote("NOR01", 30_300, OptionalLong.of(30_000), RiskLevel.NORMAL),
                    "DEF01", quote("DEF01", 10_000, OptionalLong.empty(), RiskLevel.DEFENSIVE),
                    "GRO01", quote("GRO01", 49_000, OptionalLong.of(50_000), RiskLevel.GROWTH)));

            view("").showMarket(market);
            String text = out.toString();

            assertTrue(text.indexOf("DEF01") < text.indexOf("GRO01"));
            assertTrue(text.indexOf("GRO01") < text.indexOf("NOR01"));
            assertTrue(text.contains("DEF01 | 10,000원 | - | - | 방어"));
            assertTrue(text.contains("GRO01 | 49,000원 | 50,000원 | -2.00% | 성장"));
            assertTrue(text.contains("NOR01 | 30,300원 | 30,000원 | +1.00% | 일반"));
        }

        @Test
        void 자산은_요약과_보유_종목을_코드순으로_표시하고_입력을_바꾸지_않음() {
            List<HoldingState> holdings = new ArrayList<>(List.of(
                    new HoldingState("NOR01", 3, 30_000, 31_000, 93_000, 3_000, 90_000),
                    new HoldingState("DEF01", 10, 10_000, 9_500, 95_000, -5_000, 100_000)));
            AccountState account = new AccountState(9_814_810, holdings, 188_000, 10_002_810);
            List<HoldingState> before = List.copyOf(account.holdings());

            view("").showAccount(account);
            String text = out.toString();

            assertTrue(text.contains("현금: 9,814,810원"));
            assertTrue(text.contains("평가액: 188,000원"));
            assertTrue(text.contains("총자산: 10,002,810원"));
            assertTrue(text.contains("DEF01 | 10주 | 10,000원 | 100,000원 | 9,500원 | 95,000원 | -5,000원"));
            assertTrue(text.contains("NOR01 | 3주 | 30,000원 | 90,000원 | 31,000원 | 93,000원 | +3,000원"));
            assertTrue(text.indexOf("DEF01") < text.indexOf("NOR01"));
            assertEquals(before, account.holdings());
        }

        @Test
        void 보유_없음은_정상_안내() {
            view("").showAccount(new AccountState(10_000_000, List.of(), 0, 10_000_000));
            assertTrue(out.toString().contains("보유 종목이 없습니다."));
        }

        @Test
        void 자산_요약은_한_줄에_전달값과_코드순_보유를_표시() {
            List<HoldingState> holdings = new ArrayList<>(List.of(
                    new HoldingState("NOR01", 3, 30_000, 31_000, 93_000, 3_000, 90_000),
                    new HoldingState("DEF01", 1_000, 10_000, 9_500, 9_500_000, -500_000, 10_000_000)));
            AccountState account = new AccountState(1_000, holdings, 9_593_000, 9_594_000);
            List<HoldingState> before = List.copyOf(account.holdings());

            view("").showStatus(account);

            assertEquals("[내 자산] 현금 1,000원 · 평가액 9,593,000원 · 총자산 9,594,000원 · 보유 DEF01 1,000주, NOR01 3주",
                    out.toString().strip());
            assertEquals(before, account.holdings());
        }

        @Test
        void 자산_요약의_보유_없음() {
            view("").showStatus(new AccountState(10_000_000, List.of(), 0, 10_000_000));
            assertTrue(out.toString().contains("총자산 10,000,000원 · 보유 없음"));
        }

        @Test
        void 상대_거래는_전달_순서대로_한_줄에_표시하고_없으면_생략() {
            view("").showOpponentTrades(List.of());
            view("").showOpponentTrades(List.of(
                    new OpponentTrade("Random", new Transaction(OrderType.SELL, "DEF01", 5, 10_000, 50))));
            view("").showOpponentTrades(List.of(
                    new OpponentTrade("Random", new Transaction(OrderType.SELL, "DEF01", 5, 10_000, 50)),
                    new OpponentTrade("Momentum", new Transaction(OrderType.BUY, "GRO01", 12, 50_000, 600))));

            assertEquals(List.of(
                    "[지난 턴 상대 거래] Random DEF01 5주 매도",
                    "[지난 턴 상대 거래] Random DEF01 5주 매도 · Momentum GRO01 12주 매수"),
                    out.toString().lines().toList());
            assertThrows(NullPointerException.class, () -> view("").showOpponentTrades(null));
            assertThrows(NullPointerException.class,
                    () -> view("").showOpponentTrades(Arrays.asList((OpponentTrade) null)));
        }

        @Test
        void 경쟁_현황은_뒤처짐_앞섬_동일을_한_줄로_표시하고_수익률만_산출() {
            view("").showStanding(new StandingSummary(2, "Momentum", -34_500, 10_082_000, 10_000_000));
            view("").showStanding(new StandingSummary(1, "Random", 12_345, 9_950_000, 10_000_000));
            view("").showStanding(new StandingSummary(1, "Momentum", 0, 5, 0));
            // 9,999,999 / 10,000,000 - 1 = -0.00001% → 반올림하면 0이므로 '-0.00%'가 아닌 '+0.00%'
            view("").showStanding(new StandingSummary(1, "Random", 1, 9_999_999, 10_000_000));

            assertEquals(List.of(
                    "[경쟁 현황] 현재 2위 · Momentum보다 34,500원 뒤처짐 · 수익률 +0.82%",
                    "[경쟁 현황] 현재 1위 · Random보다 12,345원 앞섬 · 수익률 -0.50%",
                    "[경쟁 현황] 현재 1위 · Momentum과 동일 · 수익률 -",
                    "[경쟁 현황] 현재 1위 · Random보다 1원 앞섬 · 수익률 +0.00%"),
                    out.toString().lines().toList());
        }

        @Test
        void 주문_정보는_매수_최대_수량과_매도_보유_수량을_표시() {
            ConsoleView view = view("");
            view.showOrderGuide(OrderType.BUY, "DEF01", 10_000, 999);
            view.showOrderGuide(OrderType.SELL, "GRO01", 50_000, 0);
            String text = out.toString();

            assertTrue(text.contains("[주문 정보] DEF01 현재가 10,000원 · 최대 매수 가능 999주"));
            assertTrue(text.contains("[주문 정보] GRO01 현재가 50,000원 · 보유 0주"));
        }

        @Test
        void 주문_정보의_잘못된_값은_출력_없이_거절() {
            ConsoleView view = view("");
            assertThrows(NullPointerException.class, () -> view.showStatus(null));
            assertThrows(NullPointerException.class, () -> view.showOrderGuide(null, "DEF01", 1, 0));
            assertThrows(NullPointerException.class, () -> view.showOrderGuide(OrderType.BUY, null, 1, 0));
            assertThrows(IllegalArgumentException.class, () -> view.showOrderGuide(OrderType.BUY, "DEF01", 0, 0));
            assertThrows(IllegalArgumentException.class, () -> view.showOrderGuide(OrderType.SELL, "DEF01", 1, -1));
            assertEquals("", out.toString());
        }

        @Test
        void 거래_내역은_전달_순서대로_표시하고_목록을_바꾸지_않음() {
            List<Transaction> transactions = new ArrayList<>(List.of(
                    new Transaction(OrderType.SELL, "NOR01", 2, 31_000, 62),
                    new Transaction(OrderType.BUY, "DEF01", 10, 10_000, 100)));
            List<Transaction> before = List.copyOf(transactions);

            view("").showTransactions(transactions);
            String text = out.toString();

            assertTrue(text.contains("1. 매도 NOR01 2주 @ 31,000원 (수수료 62원)"));
            assertTrue(text.contains("2. 매수 DEF01 10주 @ 10,000원 (수수료 100원)"));
            assertEquals(before, transactions);
        }

        @Test
        void 빈_거래_내역은_정상_안내() {
            view("").showTransactions(List.of());
            assertTrue(out.toString().contains("거래 내역이 없습니다."));
        }

        @Test
        void 거래_결과는_메시지와_상태를_그대로_표시() {
            Transaction t = new Transaction(OrderType.BUY, "DEF01", 1, 10_000, 10);
            ConsoleView view = view("");
            view.showTradeResult(new TradeResult(TradeStatus.FILLED, t, "DEF01 1주 매수 완료"));
            view.showTradeResult(new TradeResult(TradeStatus.INSUFFICIENT_FUNDS, null, "현금이 부족합니다"));
            String text = out.toString();

            assertTrue(text.contains("[체결] DEF01 1주 매수 완료"));
            assertTrue(text.contains("[거절: INSUFFICIENT_FUNDS] 현금이 부족합니다"));
        }

        @Test
        void 순위는_전달_순서를_그대로_표시하고_재정렬하지_않음() {
            // 일부러 총자산 오름차순으로 전달해도 UI는 순서를 바꾸지 않는다.
            List<RankingEntry> ranking = new ArrayList<>(List.of(
                    new RankingEntry("B2", "봇2", 9_000_000),
                    new RankingEntry("P1", "현영", 10_500_000),
                    new RankingEntry("B1", "봇1", 10_500_000)));
            List<RankingEntry> before = List.copyOf(ranking);

            view("").showRanking(ranking);
            String text = out.toString();

            assertTrue(text.contains("1위 봇2 (B2) 9,000,000원"));
            assertTrue(text.contains("2위 현영 (P1) 10,500,000원"));
            assertTrue(text.contains("3위 봇1 (B1) 10,500,000원"));
            assertEquals(before, ranking);
        }

        @Test
        void 빈_순위는_정상_안내() {
            view("").showRanking(List.of());
            assertTrue(out.toString().contains("순위 정보가 없습니다."));
        }

        @Test
        void 안내와_오류_메시지() {
            ConsoleView view = view("");
            view.showMessage("입력이 종료되었습니다.");
            view.showError("잘못된 입력");
            assertTrue(out.toString().contains("입력이 종료되었습니다."));
            assertTrue(out.toString().contains("[오류] 잘못된 입력"));
        }

        @Test
        void null_인자는_호출_오류로_즉시_거절하고_부분_출력하지_않음() {
            ConsoleView view = view("");
            assertThrows(NullPointerException.class, () -> view.showMarket(null));
            assertThrows(NullPointerException.class, () -> view.showAccount(null));
            assertThrows(NullPointerException.class, () -> view.showTransactions(null));
            assertThrows(NullPointerException.class, () -> view.showTradeResult(null));
            assertThrows(NullPointerException.class, () -> view.showRanking(null));
            assertThrows(NullPointerException.class, () -> view.showMessage(null));
            assertThrows(NullPointerException.class, () -> view.showError(null));
            assertThrows(NullPointerException.class,
                    () -> view.showTransactions(Arrays.asList((Transaction) null)));
            assertThrows(NullPointerException.class,
                    () -> view.showRanking(Arrays.asList((RankingEntry) null)));
            assertEquals("", out.toString());
        }
    }

    @Test
    void 같은_뷰로_연속_입력() {
        ConsoleView view = view("4\ndef01\nmax\n");
        assertSame(MenuAction.BUY, view.readMenu().orElseThrow());
        assertEquals("DEF01", view.readSymbol().orElseThrow());
        assertEquals(QuantityInput.max(), view.readQuantity().orElseThrow());
        assertEquals(Optional.empty(), view.readMenu());
    }
}
