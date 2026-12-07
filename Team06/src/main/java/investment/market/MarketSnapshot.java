package investment.market;

import investment.trading.PriceSource;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/** 한 턴의 모든 참가자에게 전달할 고정 시세. 종목은 코드 오름차순이다. */
public record MarketSnapshot(int turn, Map<String, QuoteSnapshot> quotes) {
    public MarketSnapshot {
        if (turn < 0) {
            throw new IllegalArgumentException("턴 번호는 0 이상이어야 합니다");
        }
        Objects.requireNonNull(quotes, "quotes");
        var sorted = new TreeMap<String, QuoteSnapshot>();
        quotes.forEach((code, quote) -> {
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(quote, "quote");
            if (!code.equals(quote.code())) {
                throw new IllegalArgumentException("목록 키와 종목 코드가 다릅니다");
            }
            sorted.put(code, quote);
        });
        quotes = Collections.unmodifiableMap(new LinkedHashMap<>(sorted));
    }

    /** live Market을 읽지 않으며 이 스냅샷의 가격과 등록 목록만 참조한다. */
    public PriceSource asPriceSource() {
        return new PriceSource() {
            @Override
            public long priceOf(String code) {
                var quote = quotes.get(code);
                return quote == null ? 0 : quote.currentPrice();
            }

            @Override
            public boolean containsSymbol(String code) {
                return quotes.containsKey(code);
            }
        };
    }
}
