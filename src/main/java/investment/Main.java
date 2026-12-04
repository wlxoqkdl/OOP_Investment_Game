package investment;

import investment.config.GameConfig;
import investment.game.ConsoleDecisionSource;
import investment.game.Game;
import investment.ui.ConsoleView;
import investment.ui.RankingEntry;

import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        var terminal = System.console();
        var inputCharset = terminal == null ? StandardCharsets.UTF_8 : terminal.charset();
        // JDK 21의 System.console()은 입력만 리다이렉트돼도 null이다. 출력은 JVM이 stdout에 맞춰 정한
        // stdout.encoding(콘솔이면 콘솔 코드 페이지)을 따라야 Windows CP949 콘솔에서 한글이 깨지지 않는다.
        run(new InputStreamReader(System.in, inputCharset), new PrintWriter(System.out, false, System.out.charset()));
    }

    static void run(Reader input, PrintWriter output) {
        var view = new ConsoleView(input, output);
        view.showMessage("OOP 모의투자 게임");

        var game = Game.standard(GameConfig.defaults(), new ConsoleDecisionSource(view));
        var standings = game.run(clock -> view.showTurn(clock.day(), clock.turnInDay(), clock.turnsPerDay()));
        if (standings.isEmpty()) {
            view.showMessage("입력이 종료되었습니다.");
            return;
        }

        var ranking = standings.orElseThrow().stream()
                .map(standing -> new RankingEntry(standing.playerId(), standing.playerName(), standing.totalAssets()))
                .toList();
        view.showRanking(ranking);
    }
}
