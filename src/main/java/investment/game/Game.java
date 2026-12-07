package investment.game;

import investment.config.GameConfig;
import investment.market.Market;
import investment.market.MarketSnapshot;
import investment.player.BotPlayer;
import investment.player.HumanPlayer;
import investment.player.Player;
import investment.strategy.MomentumStrategy;
import investment.strategy.RandomStrategy;
import investment.trading.Account;
import investment.trading.AccountState;
import investment.trading.FeePolicy;
import investment.trading.PriceSource;
import investment.trading.TradeService;
import investment.trading.Transaction;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

public final class Game {
    private final GameConfig config;
    private final Market market;
    private final FeePolicy fees;
    private final List<Player> players;
    private final Map<String, Account> accounts;
    private boolean started;

    Game(GameConfig config, Market market, FeePolicy fees, List<Player> players) {
        this.config = Objects.requireNonNull(config, "config");
        this.market = Objects.requireNonNull(market, "market");
        this.fees = Objects.requireNonNull(fees, "fees");
        this.players = List.copyOf(players);
        var accountsById = new HashMap<String, Account>();
        for (Player player : this.players) {
            if (accountsById.putIfAbsent(player.id(), new Account(player.initialCash())) != null) {
                throw new IllegalArgumentException("참가자 ID가 중복됩니다: " + player.id());
            }
        }
        this.accounts = Map.copyOf(accountsById);
    }

    public static Game standard(GameConfig config, HumanPlayer.DecisionSource humanInput) {
        var fees = new FeePolicy(config.feeBasisPoints());
        long cash = config.initialCash();
        return new Game(config, Market.standard(config), fees, List.of(
                new HumanPlayer("human", "플레이어", cash, humanInput),
                new BotPlayer("random", "Random", cash, new RandomStrategy(config.botSeedBase(), fees)),
                new BotPlayer("momentum", "Momentum", cash, new MomentumStrategy(fees))));
    }

    /** 턴별 경쟁 현황 계산을 생략한다. 완료 시 최종 순위를 반환하고 사람 입력이 끝나면 현재 턴을 중단한다. */
    public Optional<List<Standing>> run(Consumer<GameClock> showTurn) {
        return runGame(showTurn, null, botTrades -> { });
    }

    /**
     * {@link #run(Consumer)}과 같고, 매 턴 showTurn 직후·참가자 행동 전에 사람 참가자의 경쟁 현황을
     * showStanding에 전달한다. 모든 참가자를 그 턴의 같은 시세로 평가하고 최종 순위와 같은 규칙으로 정렬한다.
     * 사람 참가자나 봇이 없는 구성에서는 showStanding을 호출하지 않는다.
     */
    public Optional<List<Standing>> run(Consumer<GameClock> showTurn, Consumer<HumanStanding> showStanding) {
        return run(showTurn, showStanding, botTrades -> { });
    }

    /**
     * {@link #run(Consumer, Consumer)}과 같고, 매 턴 경쟁 현황 다음에 직전 턴 봇들의 체결 내역을 showBotTrades에 전달한다.
     * 체결된 봇 주문만 참가자 순서대로 담고 관망·거절은 담지 않는다. 첫 턴이나 직전 턴에 봇 체결이 없으면 빈 목록이다.
     */
    public Optional<List<Standing>> run(Consumer<GameClock> showTurn, Consumer<HumanStanding> showStanding,
                                        Consumer<List<BotTrade>> showBotTrades) {
        return runGame(showTurn, Objects.requireNonNull(showStanding, "showStanding"), showBotTrades);
    }

    private Optional<List<Standing>> runGame(Consumer<GameClock> showTurn, Consumer<HumanStanding> showStanding,
                                            Consumer<List<BotTrade>> showBotTrades) {
        Objects.requireNonNull(showTurn, "showTurn");
        Objects.requireNonNull(showBotTrades, "showBotTrades");
        if (started) {
            throw new IllegalStateException("이미 시작한 게임입니다");
        }
        started = true;

        var marketView = market.snapshot();
        int totalTurns = config.totalTurns();
        List<BotTrade> previousBotTrades = List.of();
        while (marketView.turn() < totalTurns) {
            showTurn.accept(new GameClock(marketView.turn() + 1, config.turnsPerDay()));
            if (showStanding != null) {
                humanStanding(marketView.asPriceSource()).ifPresent(showStanding);
            }
            showBotTrades.accept(previousBotTrades);
            var botTrades = new ArrayList<BotTrade>();
            if (!playTurn(marketView, botTrades)) {
                return Optional.empty();
            }
            previousBotTrades = List.copyOf(botTrades);
            marketView = market.advancePrices();
        }
        return Optional.of(rankings(marketView.asPriceSource()));
    }

    /** 한 턴을 진행하고, 이번 턴에 체결된 봇 주문을 botTrades에 참가자 순서대로 담는다. */
    private boolean playTurn(MarketSnapshot marketView, List<BotTrade> botTrades) {
        PriceSource prices = marketView.asPriceSource();
        var trades = new TradeService(prices, fees);
        for (Player player : players) {
            Account account = accounts.get(player.id());
            while (true) {
                var turn = new Player.Turn(marketView, account.deferredSnapshot(prices), account.getTransactions(), fees);
                var decision = player.decide(turn);
                if (decision.isEmpty()) {
                    return false;
                }
                var order = decision.orElseThrow().toOrder();
                if (order.isEmpty()) {
                    break;
                }
                var result = trades.execute(account, order.orElseThrow());
                if (player instanceof BotPlayer) {
                    // 거절이면 filledTransaction()이 비어 있어 기록하지 않는다.
                    result.filledTransaction().ifPresent(fill -> botTrades.add(new BotTrade(player.name(), fill)));
                }
                boolean finished = player.handleTradeResult(result);
                if (result.isFilled() || finished) {
                    break;
                }
            }
        }
        return true;
    }

    AccountState accountState(String playerId, PriceSource prices) {
        return accounts.get(playerId).snapshot(prices);
    }

    List<Transaction> transactions(String playerId) {
        return accounts.get(playerId).getTransactions();
    }

    private List<Standing> rankings(PriceSource prices) {
        return players.stream()
                .map(player -> new Standing(player.id(), player.name(), accountState(player.id(), prices).totalAssets()))
                .sorted(Comparator.comparingLong(Standing::totalAssets).reversed().thenComparing(Standing::playerId))
                .toList();
    }

    /** 최종 순위와 같은 정렬 결과에서 사람 참가자의 순위와 총자산이 가장 높은 봇과의 격차를 구한다. */
    private Optional<HumanStanding> humanStanding(PriceSource prices) {
        Player human = null;
        for (Player player : players) {
            if (player instanceof HumanPlayer) {
                human = player;
                break;
            }
        }
        if (human == null) {
            return Optional.empty();
        }
        String humanId = human.id();
        var botIds = players.stream().filter(p -> p instanceof BotPlayer).map(Player::id).toList();
        if (botIds.isEmpty()) {
            return Optional.empty();
        }
        var standings = rankings(prices);
        Standing self = standings.stream().filter(s -> s.playerId().equals(humanId)).findFirst().orElseThrow();
        // standings는 총자산 내림차순·동점 ID순이므로 처음 만나는 봇이 가장 앞선 봇이다.
        Standing bot = standings.stream().filter(s -> botIds.contains(s.playerId())).findFirst().orElseThrow();
        int rank = standings.indexOf(self) + 1;
        return Optional.of(new HumanStanding(rank, bot.playerName(),
                self.totalAssets() - bot.totalAssets(), self.totalAssets(), config.initialCash()));
    }

    public record Standing(String playerId, String playerName, long totalAssets) {}

    /** 한 턴에 체결된 봇 주문(읽기 전용 값). transaction은 TradeResult.filledTransaction()의 체결 기록이다. */
    public record BotTrade(String botName, Transaction transaction) {
        public BotTrade {
            Objects.requireNonNull(botName, "botName");
            Objects.requireNonNull(transaction, "transaction");
        }
    }

    /**
     * 턴 시작 시점 사람 참가자의 경쟁 현황(읽기 전용 값). rank는 최종 순위 규칙으로 정렬한 위치(1부터)이고,
     * gapToLeadingBot은 사람 총자산 − 총자산이 가장 높은 봇의 총자산이다. 총자산은 현금 + 보유 주식 평가액이다.
     */
    public record HumanStanding(int rank, String leadingBotName, long gapToLeadingBot,
                                long totalAssets, long initialCash) {}
}
