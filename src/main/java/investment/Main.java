package investment;

import investment.config.GameConfig;
import investment.game.ConsoleDecisionSource;
import investment.game.Game;
import investment.market.CommonStock;
import investment.market.StockCatalog;
import investment.ui.ConsoleView;
import investment.ui.RankingEntry;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        var terminal = System.console();
        var inputCharset = terminal == null ? StandardCharsets.UTF_8 : terminal.charset();
        // JDK 21의 System.console()은 입력만 리다이렉트돼도 null이다. 출력은 JVM이 stdout에 맞춰 정한
        // stdout.encoding(콘솔이면 콘솔 코드 페이지)을 따라야 Windows CP949 콘솔에서 한글이 깨지지 않는다.
        var output = new PrintWriter(System.out, false, System.out.charset());
        // 사람이 콘솔에서 직접 입력할 때만 턴마다 화면을 지운다. 리다이렉트·IDE 실행 창에서는 지우지 않는다.
        Runnable clearScreen = terminal == null ? () -> { } : () -> clearTerminal(output);
        run(new InputStreamReader(System.in, inputCharset), output, clearScreen);
    }

    static void run(Reader input, PrintWriter output) {
        run(input, output, () -> { });
    }

    /** clearScreen은 각 턴 헤더를 표시하기 직전에 호출된다. */
    static void run(Reader input, PrintWriter output, Runnable clearScreen) {
        Objects.requireNonNull(clearScreen, "clearScreen");
        var names = StockCatalog.standardStocks().stream()
                .collect(Collectors.toMap(CommonStock::code, CommonStock::name));
        var view = new ConsoleView(input, output, names);
        view.showMessage("OOP 모의투자 게임");

        var game = Game.standard(GameConfig.defaults(), new ConsoleDecisionSource(view));
        var standings = game.run(clock -> {
            clearScreen.run();
            view.showTurn(clock.day(), clock.turnInDay(), clock.turnsPerDay());
        });
        if (standings.isEmpty()) {
            view.showMessage("입력이 종료되었습니다.");
            return;
        }

        var ranking = standings.orElseThrow().stream()
                .map(standing -> new RankingEntry(standing.playerId(), standing.playerName(), standing.totalAssets()))
                .toList();
        view.showRanking(ranking);
    }

    /**
     * 콘솔 화면을 지운다. 기본 Windows 콘솔은 Java가 쓴 ANSI 제어 문자를 처리하지 않으므로 cls를 실행한다.
     * 지우기에 실패해도 게임 진행에는 영향이 없으므로 그대로 계속한다.
     */
    private static void clearTerminal(PrintWriter output) {
        output.flush();
        if (System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows")) {
            try {
                new ProcessBuilder("cmd", "/c", "cls").inheritIO().start().waitFor();
            } catch (IOException e) {
                // 화면을 지우지 못하면 이어서 출력한다.
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        } else {
            output.print("\u001b[H\u001b[2J");
            output.flush();
        }
    }
}
