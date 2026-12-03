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
        var charset = terminal == null ? StandardCharsets.UTF_8 : terminal.charset();
        run(new InputStreamReader(System.in, charset), new PrintWriter(System.out, false, charset));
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
