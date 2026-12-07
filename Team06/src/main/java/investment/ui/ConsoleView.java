package investment.ui;

import investment.market.MarketSnapshot;
import investment.market.QuoteSnapshot;
import investment.market.RiskLevel;
import investment.trading.AccountState;
import investment.trading.HoldingState;
import investment.trading.OrderType;
import investment.trading.TradeResult;
import investment.trading.Transaction;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * 콘솔 입출력. 형식 검증과 표시만 담당하며 거래·턴·MAX 수량·순위를 판단하지 않는다.
 *
 * <p>입력 메소드는 형식이 잘못된 줄이면 안내 후 다시 읽고, EOF(readLine()이 null)이면
 * 즉시 {@link Optional#empty()}를 반환한다. 읽기와 출력 오류는 {@link UncheckedIOException}으로 전달한다.
 * 주입받은 Reader·PrintWriter는 닫지 않는다.
 */
public class ConsoleView {

    /** 메뉴 앞 구분선. */
    private static final String LINE = "----------------------------------------";
    /** 턴 머리글을 감싸는 굵은 구분선. 턴이 바뀌는 지점을 메뉴 구분선과 구별한다. */
    private static final String TURN_LINE = "========================================";
    /** 입력을 기다리는 프롬프트 앞 표시. */
    private static final String PROMPT_MARK = "▶ ";

    private final BufferedReader input;
    private final PrintWriter output;
    /** 종목 코드 → 회사 이름. 표시와 이름 입력에만 쓰며 비어 있으면 코드만 표시한다. */
    private final Map<String, String> names;

    public ConsoleView(Reader input, PrintWriter output) {
        this(input, output, Map.of());
    }

    /**
     * names는 종목 코드 → 회사 이름. 화면에 코드와 이름을 함께 표시하고, 종목 입력에서 이름도 받는다.
     */
    public ConsoleView(Reader input, PrintWriter output, Map<String, String> names) {
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(output, "output");
        this.input = input instanceof BufferedReader buffered ? buffered : new BufferedReader(input);
        this.output = output;
        this.names = Map.copyOf(names);
    }

    // ---------------------------------------------------------------- 입력

    public Optional<MenuAction> readMenu() {
        output.println();
        output.println(LINE);
        // 조회·재입력마다 다시 출력되므로 화면이 길어지지 않게 한 줄로 표시한다.
        StringBuilder menu = new StringBuilder("[메뉴]");
        for (MenuAction action : MenuAction.values()) {
            menu.append(action.number() == 1 ? " " : " | ").append(action.number()).append(' ').append(action.label());
        }
        output.println(menu);
        while (true) {
            Optional<String> line = prompt("메뉴 번호를 입력하세요 (1-6): ");
            if (line.isEmpty()) {
                return Optional.empty();
            }
            Optional<MenuAction> action = parseMenu(line.get().strip());
            if (action.isPresent()) {
                return action;
            }
            showError("1부터 6 사이의 메뉴 번호를 입력하세요.");
        }
    }

    public Optional<String> readSymbol() {
        while (true) {
            Optional<String> line = prompt(names.isEmpty() ? "종목 코드를 입력하세요: " : "종목 코드 또는 회사 이름을 입력하세요: ");
            if (line.isEmpty()) {
                return Optional.empty();
            }
            String symbol = line.get().strip();
            if (!symbol.isEmpty()) {
                return Optional.of(codeOf(symbol));
            }
            showError("종목 코드를 입력하세요.");
        }
    }

    public Optional<QuantityInput> readQuantity() {
        while (true) {
            Optional<String> line = prompt("수량을 입력하세요 (1 이상의 정수 또는 MAX): ");
            if (line.isEmpty()) {
                return Optional.empty();
            }
            String text = line.get().strip();
            if (text.equalsIgnoreCase("MAX")) {
                return Optional.of(QuantityInput.max());
            }
            if (!isAsciiDigits(text)) {
                showError("수량은 숫자만 입력하세요. 부호·소수점·쉼표·%는 사용할 수 없습니다.");
                continue;
            }
            long quantity;
            try {
                quantity = Long.parseLong(text);
            } catch (NumberFormatException e) {
                // 숫자만 확인했으므로 실패 원인은 long 범위 초과뿐이다.
                showError("수량이 너무 큽니다. 최대 " + Long.MAX_VALUE + "까지 입력할 수 있습니다.");
                continue;
            }
            if (quantity < 1) {
                showError("수량은 1 이상이어야 합니다.");
                continue;
            }
            return Optional.of(QuantityInput.exact(quantity));
        }
    }

    // ---------------------------------------------------------------- 출력

    public void showTurn(int day, int turnInDay, int turnsPerDay) {
        if (turnsPerDay < 1 || day < 1 || turnInDay < 1 || turnInDay > turnsPerDay) {
            throw new IllegalArgumentException(
                    "잘못된 턴 정보: day=" + day + ", turnInDay=" + turnInDay + ", turnsPerDay=" + turnsPerDay);
        }
        output.println();
        output.println(TURN_LINE);
        output.println("[" + day + "일차 " + turnInDay + "/" + turnsPerDay + "턴]");
        output.println(TURN_LINE);
        flushOutput();
    }

    public void showMarket(MarketSnapshot market) {
        Objects.requireNonNull(market, "market");
        section("[시세]");
        output.println("종목 | 현재가 | 직전가 | 변동률 | 위험군");
        // MarketSnapshot이 코드순 정렬을 보장한다.
        for (QuoteSnapshot quote : market.quotes().values()) {
            String previous = quote.previousPrice().isPresent()
                    ? won(quote.previousPrice().getAsLong()) : "-";
            String change = quote.previousPrice().isPresent()
                    ? changeRate(quote.currentPrice(), quote.previousPrice().getAsLong()) : "-";
            output.println(label(quote.code()) + " | " + won(quote.currentPrice()) + " | " + previous
                    + " | " + change + " | " + riskLabel(quote.riskLevel()));
        }
        flushOutput();
    }

    public void showAccount(AccountState account) {
        Objects.requireNonNull(account, "account");
        section("[자산]");
        output.println("현금: " + won(account.cash()));
        output.println("평가액: " + won(account.marketValue()));
        output.println("총자산: " + won(account.totalAssets()));
        if (account.holdings().isEmpty()) {
            output.println("보유 종목이 없습니다.");
        } else {
            output.println("종목 | 수량 | 평균단가 | 매입원가 | 현재가 | 평가액 | 평가손익");
            List<HoldingState> holdings = new ArrayList<>(account.holdings());
            holdings.sort(Comparator.comparing(HoldingState::code));
            for (HoldingState h : holdings) {
                output.println(label(h.code()) + " | " + shares(h.quantity()) + " | " + won(h.averagePrice())
                        + " | " + won(h.totalCost()) + " | " + won(h.currentPrice())
                        + " | " + won(h.marketValue()) + " | " + signedWon(h.profit()));
            }
        }
        flushOutput();
    }

    /** 턴 시작 시 한 줄 자산 요약. 값은 전달된 스냅샷을 그대로 표시하며 다시 계산하지 않는다. */
    public void showStatus(AccountState account) {
        Objects.requireNonNull(account, "account");
        String held;
        if (account.holdings().isEmpty()) {
            held = "없음";
        } else {
            List<HoldingState> holdings = new ArrayList<>(account.holdings());
            holdings.sort(Comparator.comparing(HoldingState::code));
            StringBuilder sb = new StringBuilder();
            for (HoldingState h : holdings) {
                if (!sb.isEmpty()) {
                    sb.append(", ");
                }
                sb.append(label(h.code())).append(' ').append(shares(h.quantity()));
            }
            held = sb.toString();
        }
        output.println();
        output.println("[내 자산] 현금 " + won(account.cash()) + " · 평가액 " + won(account.marketValue())
                + " · 총자산 " + won(account.totalAssets()) + " · 보유 " + held);
        flushOutput();
    }

    /**
     * 직전 턴 상대 체결을 한 줄로 표시한다. 전달 순서 그대로 '이름 코드 수량 매수/매도'를 ' · '로 잇는다.
     * 목록이 비어 있으면(첫 턴·체결 없음) 아무것도 출력하지 않는다.
     */
    public void showOpponentTrades(List<OpponentTrade> trades) {
        Objects.requireNonNull(trades, "trades");
        List<OpponentTrade> copy = List.copyOf(trades); // null 원소를 출력 전에 거절한다
        if (copy.isEmpty()) {
            return;
        }
        StringBuilder line = new StringBuilder("[지난 턴 상대 거래]");
        for (int i = 0; i < copy.size(); i++) {
            Transaction t = copy.get(i).transaction();
            line.append(i == 0 ? " " : " · ").append(copy.get(i).playerName()).append(' ').append(t.code())
                    .append(' ').append(shares(t.quantity())).append(' ').append(typeLabel(t.type()));
        }
        output.println(line);
        flushOutput();
    }

    /**
     * 턴 시작 시 한 줄 경쟁 현황. 순위와 봇과의 격차는 전달된 값을 그대로 표시하고,
     * 수익률(총자산 ÷ 초기 자금 − 1)만 표시용으로 산출한다. 초기 자금이 0이면 수익률은 '-'로 표시한다.
     * '—'(U+2014)는 Windows 한글 콘솔 코드 페이지(CP949)에 없어 '?'로 깨지므로 시세 표의 빈 값과 같은 '-'를 쓴다.
     */
    public void showStanding(StandingSummary standing) {
        Objects.requireNonNull(standing, "standing");
        String bot = standing.leadingBotName();
        long gap = standing.gapToLeadingBot();
        String versus = gap > 0 ? bot + "보다 " + won(gap) + " 앞섬"
                : gap < 0 ? bot + "보다 " + won(-gap) + " 뒤처짐"
                : bot + "과 동일";
        String returnRate = standing.initialCash() == 0 ? "-"
                : changeRate(standing.totalAssets(), standing.initialCash());
        output.println("[경쟁 현황] 현재 " + standing.rank() + "위 · " + versus + " · 수익률 " + returnRate);
        flushOutput();
    }

    /**
     * 수량 입력 전 주문 기준 안내. 매수는 MAX로 살 수 있는 수량, 매도는 보유 수량을 표시한다.
     * 수량은 호출자(게임)가 계산해 전달하며 콘솔은 계산하지 않는다.
     */
    public void showOrderGuide(OrderType type, String code, long currentPrice, long maxQuantity) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(code, "code");
        if (currentPrice <= 0 || maxQuantity < 0) {
            throw new IllegalArgumentException(
                    "잘못된 주문 안내 값: currentPrice=" + currentPrice + ", maxQuantity=" + maxQuantity);
        }
        String limit = type == OrderType.BUY
                ? "최대 매수 가능 " + shares(maxQuantity)
                : "보유 " + shares(maxQuantity);
        output.println("[주문 정보] " + label(code) + " 현재가 " + won(currentPrice) + " · " + limit);
        flushOutput();
    }

    public void showTransactions(List<Transaction> transactions) {
        Objects.requireNonNull(transactions, "transactions");
        List<Transaction> copy = List.copyOf(transactions); // null 원소를 출력 전에 거절한다
        section("[거래 내역]");
        if (copy.isEmpty()) {
            output.println("거래 내역이 없습니다.");
        }
        int index = 1;
        for (Transaction t : copy) {
            output.println(index++ + ". " + typeLabel(t.type()) + " " + label(t.code()) + " " + shares(t.quantity())
                    + " @ " + won(t.price()) + " (수수료 " + won(t.fee()) + ")");
        }
        flushOutput();
    }

    public void showTradeResult(TradeResult result) {
        Objects.requireNonNull(result, "result");
        output.println();
        if (result.isFilled()) {
            output.println("[체결] " + result.message());
        } else {
            output.println("[거절: " + result.status() + "] " + result.message());
        }
        flushOutput();
    }

    public void showRanking(List<RankingEntry> ranking) {
        Objects.requireNonNull(ranking, "ranking");
        List<RankingEntry> copy = List.copyOf(ranking);
        section("[최종 순위]");
        if (copy.isEmpty()) {
            output.println("순위 정보가 없습니다.");
        }
        int rank = 1;
        for (RankingEntry entry : copy) {
            output.println(rank++ + "위 " + entry.playerName() + " (" + entry.playerId() + ") "
                    + won(entry.totalAssets()));
        }
        flushOutput();
    }

    public void showMessage(String message) {
        Objects.requireNonNull(message, "message");
        output.println(message);
        flushOutput();
    }

    public void showError(String message) {
        Objects.requireNonNull(message, "message");
        output.println("[오류] " + message);
        flushOutput();
    }

    // ---------------------------------------------------------------- 내부

    /** 빈 줄로 앞 내용과 띄운 뒤 구역 제목을 출력한다. */
    private void section(String title) {
        output.println();
        output.println(title);
    }

    /**
     * 프롬프트를 출력·flush하고 한 줄을 읽는다. EOF면 비어 있다.
     * 입력을 기다리는 줄임을 표시 출력과 구별하도록 앞에 {@value #PROMPT_MARK}를 붙인다.
     */
    private Optional<String> prompt(String text) {
        output.print(PROMPT_MARK + text);
        flushOutput();
        try {
            return Optional.ofNullable(input.readLine());
        } catch (IOException e) {
            throw new UncheckedIOException("콘솔 입력을 읽지 못했습니다", e);
        }
    }

    private void flushOutput() {
        // checkError는 출력도 flush하며, PrintWriter는 원래 IOException을 제공하지 않는다.
        if (output.checkError()) {
            throw new UncheckedIOException(new IOException("콘솔 출력에 실패했습니다"));
        }
    }

    private static Optional<MenuAction> parseMenu(String text) {
        if (text.length() != 1 || text.charAt(0) < '1' || text.charAt(0) > '6') {
            return Optional.empty();
        }
        return MenuAction.fromNumber(text.charAt(0) - '0');
    }

    /** ASCII 숫자 0-9로만 이루어졌는지. 전각·기타 유니코드 숫자는 허용하지 않는다. */
    private static boolean isAsciiDigits(String text) {
        if (text.isEmpty()) {
            return false;
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
        }
        return true;
    }

    /** 화면 표시용 종목 이름표. 이름을 알면 "DEF01 한빛생활", 모르면 코드만. */
    private String label(String code) {
        String name = names.get(code);
        return name == null ? code : code + " " + name;
    }

    /** 입력이 회사 이름과 같으면(공백 무시) 그 종목 코드, 아니면 대문자로 바꾼 입력을 코드로 본다. */
    private String codeOf(String text) {
        String compact = text.replace(" ", "");
        for (Map.Entry<String, String> entry : names.entrySet()) {
            if (entry.getValue().replace(" ", "").equals(compact)) {
                return entry.getKey();
            }
        }
        return text.toUpperCase(Locale.ROOT);
    }

    /**
     * 표시용 변동률·수익률. 전략·가격 계산에는 사용하지 않는다.
     * 소수 둘째 자리로 반올림해 0이 되는 아주 작은 음수가 '-0.00%'로 보이지 않도록 '+0.00%'로 맞춘다.
     */
    private static String changeRate(long current, long previous) {
        double rate = (current / (double) previous - 1) * 100;
        String text = String.format(Locale.ROOT, "%+.2f%%", rate);
        return text.equals("-0.00%") ? "+0.00%" : text;
    }

    private static String won(long amount) {
        return String.format(Locale.ROOT, "%,d원", amount);
    }

    private static String signedWon(long amount) {
        return String.format(Locale.ROOT, "%+,d원", amount);
    }

    private static String shares(long quantity) {
        return String.format(Locale.ROOT, "%,d주", quantity);
    }

    private static String riskLabel(RiskLevel level) {
        return switch (level) {
            case DEFENSIVE -> "방어";
            case NORMAL -> "일반";
            case GROWTH -> "성장";
        };
    }

    private static String typeLabel(OrderType type) {
        return switch (type) {
            case BUY -> "매수";
            case SELL -> "매도";
        };
    }
}
