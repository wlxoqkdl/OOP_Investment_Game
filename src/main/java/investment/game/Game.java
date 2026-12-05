package investment.game;

import investment.config.GameConfig;
import investment.market.Market;
import investment.market.MarketSnapshot;
import investment.player.BotPlayer;
import investment.player.HumanPlayer;
import investment.player.Player;
import investment.strategy.MomentumStrategy;
import investment.strategy.RandomStrategy;
import investment.trading.FeePolicy;
import investment.trading.PriceSource;
import investment.trading.TradeService;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

public final class Game {
    private final GameConfig config;
    private final Market market;
    private final FeePolicy fees;
    private final List<Player> players;
    private boolean started;

    Game(GameConfig config, Market market, FeePolicy fees, List<Player> players) {
        this.config = Objects.requireNonNull(config, "config");
        this.market = Objects.requireNonNull(market, "market");
        this.fees = Objects.requireNonNull(fees, "fees");
        this.players = List.copyOf(players);
        var ids = new HashSet<String>();
        for (Player player : this.players) {
            if (!ids.add(player.id())) {
                throw new IllegalArgumentException("참가자 ID가 중복됩니다: " + player.id());
            }
        }
    }

    public static Game standard(GameConfig config, HumanPlayer.DecisionSource humanInput) {
        var fees = new FeePolicy(config.feeBasisPoints());
        long cash = config.initialCash();
        return new Game(config, Market.standard(config), fees, List.of(
                new HumanPlayer("human", "플레이어", cash, humanInput),
                new BotPlayer("random", "Random", cash, new RandomStrategy(config.botSeedBase(), fees)),
                new BotPlayer("momentum", "Momentum", cash, new MomentumStrategy(fees))));
    }

    /** 완료 시 최종 순위를 반환한다. 사람 입력이 끝나면 진행 중인 턴을 중단한다. */
    public Optional<List<Standing>> run(Consumer<GameClock> showTurn) {
        Objects.requireNonNull(showTurn, "showTurn");
        if (started) {
            throw new IllegalStateException("이미 시작한 게임입니다");
        }
        started = true;

        var marketView = market.snapshot();
        int totalTurns = config.totalTurns();
        while (marketView.turn() < totalTurns) {
            showTurn.accept(new GameClock(marketView.turn() + 1, config.turnsPerDay()));
            if (!playTurn(marketView)) {
                return Optional.empty();
            }
            marketView = market.advancePrices();
        }
        return Optional.of(rankings(marketView.asPriceSource()));
    }

    private boolean playTurn(MarketSnapshot marketView) {
        var trades = new TradeService(marketView.asPriceSource(), fees);
        for (Player player : players) {
            while (true) {
                var decision = player.decide(marketView, trades);
                if (decision.isEmpty()) {
                    return false;
                }
                var order = decision.orElseThrow().toOrder();
                if (order.isEmpty() || player.handleTradeResult(player.execute(trades, order.orElseThrow()))) {
                    break;
                }
            }
        }
        return true;
    }

    private List<Standing> rankings(PriceSource prices) {
        return players.stream()
                .map(player -> new Standing(player.id(), player.name(), player.snapshot(prices).totalAssets()))
                .sorted(Comparator.comparingLong(Standing::totalAssets).reversed().thenComparing(Standing::playerId))
                .toList();
    }

    public record Standing(String playerId, String playerName, long totalAssets) {}
}
