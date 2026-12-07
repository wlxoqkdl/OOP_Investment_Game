package investment.game;

import investment.config.GameConfig;
import investment.market.CommonStock;
import investment.market.Market;
import investment.market.MarketSnapshot;
import investment.market.RiskLevel;
import investment.player.BotPlayer;
import investment.player.HumanPlayer;
import investment.player.Player;
import investment.strategy.MomentumStrategy;
import investment.strategy.RandomStrategy;
import investment.strategy.TradeDecision;
import investment.trading.FeePolicy;
import investment.trading.OrderType;
import investment.trading.TradeResult;
import investment.trading.TradeStatus;
import investment.trading.Transaction;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameTest {
    @Test
    void firstTurnRetriesHumanOrderAndRanksWithTheUpdatedPrice() {
        var config = new GameConfig(1_002, 1, 1, 20, 1L, 2L, false);
        var market = doublingMarket();
        var observedMarkets = new ArrayList<MarketSnapshot>();
        var outcomes = new ArrayList<TradeStatus>();
        var clocks = new ArrayList<GameClock>();
        var human = new HumanPlayer("human", "Human", config.initialCash(), new HumanPlayer.DecisionSource() {
            @Override
            public Optional<TradeDecision> decide(Player.Turn turn) {
                observedMarkets.add(turn.market());
                assertEquals(1_002, turn.account().cash());
                assertTrue(turn.account().holdings().isEmpty());
                assertTrue(turn.transactions().isEmpty());
                assertEquals(OptionalLong.empty(), turn.maxQuantity(OrderType.BUY, "MISSING"));
                assertEquals(OptionalLong.empty(), turn.maxQuantity(OrderType.SELL, "MISSING"));
                assertEquals(OptionalLong.of(0), turn.maxQuantity(OrderType.SELL, "AAA"));
                long max = turn.maxQuantity(OrderType.BUY, "AAA").orElseThrow();
                assertEquals(10, max);
                return Optional.of(TradeDecision.buy("AAA", outcomes.isEmpty() ? max + 1 : max));
            }

            @Override
            public void showTradeResult(TradeResult result) {
                outcomes.add(result.status());
            }
        });
        var first = new BotPlayer("bot-z", "First bot", config.initialCash(), (view, account) -> {
            observedMarkets.add(view);
            return TradeDecision.buy("AAA", 1);
        });
        var second = new BotPlayer("bot-a", "Second bot", config.initialCash(), (view, account) -> {
            observedMarkets.add(view);
            return TradeDecision.buy("AAA", 1);
        });
        var game = new Game(config, market, new FeePolicy(config.feeBasisPoints()), List.of(human, first, second));

        var ranking = game.run(clocks::add).orElseThrow();

        assertEquals(List.of(TradeStatus.INSUFFICIENT_FUNDS, TradeStatus.FILLED), outcomes);
        assertEquals(List.of(new GameClock(1, 1)), clocks);
        assertEquals(4, observedMarkets.size());
        assertTrue(observedMarkets.stream().allMatch(snapshot -> snapshot == observedMarkets.getFirst()));
        for (var player : List.of(human, first, second)) {
            assertEquals(1, game.transactions(player.id()).size());
            assertEquals(100, game.transactions(player.id()).getFirst().price());
        }
        assertEquals(2, game.transactions(human.id()).getFirst().fee());
        assertEquals(1, market.snapshot().turn());
        assertEquals(List.of(new Game.Standing("human", "Human", 2_000),
                new Game.Standing("bot-a", "Second bot", 1_101),
                new Game.Standing("bot-z", "First bot", 1_101)), ranking);
        assertThrows(IllegalStateException.class, () -> game.run(clocks::add));
    }

    @Test
    void rejectedBotOrderConsumesOnlyOneActionAndEofSkipsTheRestOfTheTurn() {
        var config = new GameConfig(1_000, 1, 2, 10, 1L, 2L, false);
        var market = doublingMarket();
        var clocks = new ArrayList<GameClock>();
        var rejectedBotTurns = new ArrayList<Integer>();
        var otherBotTurns = new ArrayList<Integer>();
        var human = new HumanPlayer("human", "Human", config.initialCash(), turn -> {
            if (turn.market().turn() == 0) {
                return Optional.of(TradeDecision.buy("AAA", 2));
            }
            assertEquals(200, turn.market().quotes().get("AAA").currentPrice());
            assertEquals(OptionalLong.of(2), turn.maxQuantity(OrderType.SELL, "AAA"));
            assertEquals(1, turn.transactions().size());
            return Optional.empty();
        });
        var first = new BotPlayer("first", "First", config.initialCash(), (view, account) -> {
            rejectedBotTurns.add(view.turn());
            return TradeDecision.buy("MISSING", 1);
        });
        var second = new BotPlayer("second", "Second", config.initialCash(), (view, account) -> {
            otherBotTurns.add(view.turn());
            return TradeDecision.hold();
        });
        var game = new Game(config, market, new FeePolicy(config.feeBasisPoints()), List.of(human, first, second));

        assertTrue(game.run(clocks::add).isEmpty());
        assertEquals(List.of(new GameClock(1, 2), new GameClock(2, 2)), clocks);
        assertEquals(List.of(0), rejectedBotTurns);
        assertEquals(List.of(0), otherBotTurns);
        assertEquals(1, market.snapshot().turn());
        assertEquals(1, game.transactions(human.id()).size());
        assertEquals(1_000, game.accountState(first.id(), market.snapshot().asPriceSource()).cash());
        assertTrue(game.transactions(first.id()).isEmpty());
    }

    @Test
    void runsThirtyFiveTurnsWithBothStrategiesAndOneHumanDecisionPerTurn() {
        var config = GameConfig.defaults();
        var fees = new FeePolicy(config.feeBasisPoints());
        var market = Market.standard(config);
        var random = new RandomStrategy(config.botSeedBase(), fees);
        var momentum = new MomentumStrategy(fees);
        var humanTurns = new ArrayList<Integer>();
        var randomTurns = new ArrayList<Integer>();
        var momentumTurns = new ArrayList<Integer>();
        var clocks = new ArrayList<GameClock>();
        var human = new HumanPlayer("human", "Human", config.initialCash(), turn -> {
            humanTurns.add(turn.market().turn());
            return Optional.of(TradeDecision.hold());
        });
        var first = new BotPlayer("random", "Random", config.initialCash(), (view, account) -> {
            randomTurns.add(view.turn());
            return random.decide(view, account);
        });
        var second = new BotPlayer("momentum", "Momentum", config.initialCash(), (view, account) -> {
            momentumTurns.add(view.turn());
            return momentum.decide(view, account);
        });
        var game = new Game(config, market, fees, List.of(human, first, second));

        assertEquals(3, game.run(clocks::add).orElseThrow().size());

        var expectedTurns = IntStream.range(0, 35).boxed().toList();
        assertEquals(expectedTurns, humanTurns);
        assertEquals(expectedTurns, randomTurns);
        assertEquals(expectedTurns, momentumTurns);
        assertEquals(105, humanTurns.size() + randomTurns.size() + momentumTurns.size());
        assertEquals(35, market.snapshot().turn());
        assertEquals(35, clocks.size());
        assertEquals(1, clocks.get(6).day());
        assertEquals(7, clocks.get(6).turnInDay());
        assertEquals(2, clocks.get(7).day());
        assertEquals(1, clocks.get(7).turnInDay());
        assertEquals(5, clocks.getLast().day());
        assertEquals(7, clocks.getLast().turnInDay());
    }

    @Test
    void standardGameUsesConfiguredCashForAllParticipants() {
        var config = new GameConfig(0, 1, 1, 0, 1L, 2L, false);
        var game = Game.standard(config, turn -> {
            assertEquals(0, turn.account().cash());
            assertEquals(6, turn.market().quotes().size());
            assertEquals(OptionalLong.of(0), turn.maxQuantity(OrderType.BUY,
                    turn.market().quotes().keySet().iterator().next()));
            return Optional.of(TradeDecision.hold());
        });

        assertEquals(List.of(new Game.Standing("human", "플레이어", 0),
                new Game.Standing("momentum", "Momentum", 0), new Game.Standing("random", "Random", 0)),
                game.run(clock -> {}).orElseThrow());
    }

    @Test
    void eachTurnReportsHumanStandingWithFinalRankingRulesBeforeAnyoneActs() {
        var config = new GameConfig(1_000, 1, 3, 0, 1L, 2L, false);
        var events = new ArrayList<Object>();
        var human = new HumanPlayer("human", "Human", config.initialCash(), turn -> Optional.of(
                turn.market().turn() == 0 ? TradeDecision.buy("AAA", 5) : TradeDecision.hold()));
        var buyer = new BotPlayer("bot-a", "Buyer", config.initialCash(), (view, account) -> switch (view.turn()) {
            case 0 -> TradeDecision.buy("AAA", 10);
            case 1 -> TradeDecision.sell("AAA", 10);
            default -> TradeDecision.hold();
        });
        var holder = new BotPlayer("bot-z", "Holder", config.initialCash(), (view, account) -> TradeDecision.hold());
        var game = new Game(config, doublingMarket(), new FeePolicy(config.feeBasisPoints()),
                List.of(human, buyer, holder));

        var ranking = game.run(events::add, events::add).orElseThrow();

        // 1턴(가격 100): 모두 1,000원 동점. 최종 순위 규칙대로 ID순이라 사람은 3위, 선두 봇은 Buyer와 동일.
        // 2턴(가격 200): Buyer 2,000원, 사람 500 + 5×200 = 1,500원, Holder 1,000원 → 2위, 500원 뒤처짐.
        // 3턴(가격 400): Buyer는 2턴에 매도해 2,000원, 사람 500 + 5×400 = 2,500원 → 1위, 500원 앞섬.
        assertEquals(List.of(
                new GameClock(1, 3), new Game.HumanStanding(3, "Buyer", 0, 1_000, 1_000),
                new GameClock(2, 3), new Game.HumanStanding(2, "Buyer", -500, 1_500, 1_000),
                new GameClock(3, 3), new Game.HumanStanding(1, "Buyer", 500, 2_500, 1_000)), events);
        // 턴 시작 현황은 관찰만 하며 최종 순위를 바꾸지 않는다.
        assertEquals(List.of(new Game.Standing("human", "Human", 4_500),
                new Game.Standing("bot-a", "Buyer", 2_000),
                new Game.Standing("bot-z", "Holder", 1_000)), ranking);
    }

    @Test
    void eachTurnReportsOnlyTheBotOrdersFilledInThePreviousTurn() {
        var config = new GameConfig(10_000, 1, 4, 0, 1L, 2L, false);
        var botTrades = new ArrayList<List<Game.BotTrade>>();
        // 사람의 체결은 상대 거래에 넣지 않는다.
        var human = new HumanPlayer("human", "Human", config.initialCash(), turn -> Optional.of(
                turn.market().turn() == 0 ? TradeDecision.buy("AAA", 1) : TradeDecision.hold()));
        var seller = new BotPlayer("bot-a", "Seller", config.initialCash(), (view, account) -> switch (view.turn()) {
            case 0 -> TradeDecision.buy("AAA", 10);
            case 1 -> TradeDecision.sell("AAA", 10);
            default -> TradeDecision.hold();
        });
        var greedy = new BotPlayer("bot-z", "Greedy", config.initialCash(), (view, account) -> switch (view.turn()) {
            case 0 -> TradeDecision.buy("AAA", 5);
            case 1 -> TradeDecision.buy("AAA", 1_000_000); // 잔액 부족으로 거절
            default -> TradeDecision.hold();
        });
        var game = new Game(config, doublingMarket(), new FeePolicy(config.feeBasisPoints()),
                List.of(human, seller, greedy));

        game.run(clock -> {}, standing -> {}, botTrades::add).orElseThrow();

        assertEquals(List.of(
                List.of(), // 첫 턴
                List.of(new Game.BotTrade("Seller", new Transaction(OrderType.BUY, "AAA", 10, 100, 0)),
                        new Game.BotTrade("Greedy", new Transaction(OrderType.BUY, "AAA", 5, 100, 0))),
                List.of(new Game.BotTrade("Seller", new Transaction(OrderType.SELL, "AAA", 10, 200, 0))), // 거절 제외
                List.of()), // 직전 턴은 모두 관망
                botTrades);
    }

    @Test
    void standingIsNotReportedWithoutBots() {
        var config = new GameConfig(1_000, 1, 1, 0, 1L, 2L, false);
        var human = new HumanPlayer("human", "Human", config.initialCash(),
                turn -> Optional.of(TradeDecision.hold()));
        var game = new Game(config, doublingMarket(), new FeePolicy(0), List.of(human));
        var standings = new ArrayList<Game.HumanStanding>();

        game.run(clock -> {}, standings::add).orElseThrow();

        assertTrue(standings.isEmpty());
    }

    @Test
    void runWithoutStandingsReachesEofBeforeValuingTheBot() {
        var config = new GameConfig(Long.MAX_VALUE, 1, 2, 0, 1L, 2L, false);
        var market = doublingMarket();
        var human = new HumanPlayer("human", "Human", config.initialCash(), turn ->
                turn.market().turn() == 0 ? Optional.of(TradeDecision.hold()) : Optional.empty());
        var bot = new BotPlayer("bot", "Bot", config.initialCash(), (view, account) ->
                TradeDecision.buy("AAA", Long.MAX_VALUE / 100));
        var game = new Game(config, market, new FeePolicy(0), List.of(human, bot));

        assertTrue(game.run(clock -> {}).isEmpty());

        assertEquals(1, market.snapshot().turn());
        assertEquals(1, game.transactions(bot.id()).size());
    }

    @Test
    void runWithoutAHumanOnlyValuesTheAccountAtTheFinalPrice() {
        var config = new GameConfig(Long.MAX_VALUE, 1, 2, 0, 1L, 2L, false);
        var market = new Market(List.of(new CommonStock("AAA", "Test stock", RiskLevel.NORMAL, 100)),
                (stock, context) -> stock.currentPrice() == 100 ? 200 : 100, 1L);
        var trader = new Player("trader", "Trader", config.initialCash()) {
            @Override
            public Optional<TradeDecision> decide(Turn turn) {
                return Optional.of(turn.market().turn() == 0
                        ? TradeDecision.buy("AAA", Long.MAX_VALUE / 100)
                        : TradeDecision.hold());
            }

            @Override
            public boolean handleTradeResult(TradeResult result) {
                assertTrue(result.isFilled());
                return true;
            }
        };
        var game = new Game(config, market, new FeePolicy(0), List.of(trader));
        var reportedStandings = new ArrayList<Game.HumanStanding>();

        var rankings = game.run(clock -> {}, reportedStandings::add).orElseThrow();

        assertTrue(reportedStandings.isEmpty());
        assertEquals(List.of(new Game.Standing("trader", "Trader", Long.MAX_VALUE)), rankings);
    }

    @Test
    void gameEndsAPlayersActionAfterTheFirstSuccessfulFill() {
        var config = new GameConfig(1_000, 1, 1, 0, 1L, 2L, false);
        var decisions = new ArrayList<Player.Turn>();
        var player = new Player("trader", "Trader", config.initialCash()) {
            @Override
            public Optional<TradeDecision> decide(Turn turn) {
                decisions.add(turn);
                assertEquals(1, decisions.size(), "체결 후 재결정");
                return Optional.of(TradeDecision.buy("AAA", 1));
            }

            @Override
            public boolean handleTradeResult(TradeResult result) {
                assertTrue(result.isFilled());
                return false;
            }
        };
        var game = new Game(config, doublingMarket(), new FeePolicy(0), List.of(player));

        assertEquals(List.of(new Game.Standing("trader", "Trader", 1_100)),
                game.run(clock -> {}).orElseThrow());
        assertEquals(1, decisions.size());
        assertEquals(1_000, decisions.getFirst().account().cash());
        assertTrue(decisions.getFirst().transactions().isEmpty());
        assertEquals(1, game.transactions(player.id()).size());
    }

    private Market doublingMarket() {
        return new Market(List.of(new CommonStock("AAA", "Test stock", RiskLevel.NORMAL, 100)),
                (stock, context) -> stock.currentPrice() * 2, 1L);
    }
}
