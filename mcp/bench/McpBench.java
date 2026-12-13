// The Java Bench's walk against a running Bentrix (bentrix --serve over a practice tape): the common tasks - a
// refusal read as an answer, a step, a buy with a stop and a target, a modify, a part closed, closeAll, the account
// and the deals - through Bench.java, the layer generated from the Bench table. What it saw is printed as JSON for
// sdk/python/tests/test_bench.py, which holds it to the engine's own walk over the same tape.
//
//   javac -d out sdk/java/mcp/src/net/bentrix/*.java sdk/java/mcp/bench/McpBench.java
//   LOCALAPPDATA=<the serve's> java -cp out McpBench                                  (a running Bentrix)
//   BENTRIX_PRACTICE=<a practice folder> java --enable-native-access=ALL-UNNAMED -cp out McpBench   (the engine)
import net.bentrix.BentrixException;
import net.bentrix.Json;
import net.bentrix.Account;
import net.bentrix.Bench;
import net.bentrix.Bentrix;
import net.bentrix.Candle;
import net.bentrix.Client;
import net.bentrix.Deal;
import net.bentrix.DealEntry;
import net.bentrix.Position;
import net.bentrix.Quote;
import net.bentrix.Side;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class McpBench {
    private static void check(boolean held, String what) {
        if (!held) {
            throw new BentrixException("FAILED: " + what);
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object v) {
        return (Map<String, Object>) v;
    }

    private static double num(Object v) {
        return ((Number) v).doubleValue();
    }

    public static void main(String[] argv) {
        // One walk, either door: the engine in this process over a practice folder, or the running Bentrix.
        String practice = System.getenv("BENTRIX_PRACTICE");
        if (practice != null && !practice.isEmpty()) {
            try (net.bentrix.engine.Local local = new net.bentrix.engine.Local(practice + "/ws", practice + "/store")) {
                walk(Bench.open(local::call));
            }
            return;
        }
        try (Bentrix b = Bentrix.connect("java-bench")) {
            Bench bench = Bench.open(b);
            // A workbench resource by its address: the same book as by its three parts.
            String[] p = bench.uri.substring("bentrix://".length()).split("/");
            String byParts = Json.write(b.trade.book(new Bentrix.TradeApi.BookArgs(p[0], p[1], p[3])));
            if (!Json.write(b.trade.book(new Bentrix.TradeApi.BookArgs(bench.uri))).equals(byParts)) {
                throw new IllegalStateException("FAILED: the book by its address");
            }
            walk(bench);
        }
    }

    private static void walk(Bench bench) {
        {
            List<String> markets = bench.markets();
            check(markets.equals(List.of("XAUUSD")), "the markets: " + markets);
            Bench.Answer refused = bench.buy(0.001);
            check(!refused.ok() && "volume_out_of_range".equals(refused.kind), "the refusal: " + refused.raw);
            check(refused.reason != null && refused.remedy.contains("volume_min") && refused.docs.endsWith("go/concept.volume/"), "the refusal's words: " + refused.raw);
            Candle first = bench.step(new Bench.StepOptions().interval("H1"));
            check(first != null && first.time() > 0 && first.close() > 0, "the first step: " + first);
            Object group = bench.group("walk");
            check(group instanceof Number g && g.longValue() == 1, "a group's number: " + group);
            List<Candle> closed = bench.bars(new Bench.BarsOptions().interval("H1").limit(5));
            check(closed.size() == 1 && closed.get(0).time() == first.time(), "the closed candles: " + closed);
            Quote q = bench.quote();
            check(q != null && q.ask() > q.bid(), "the quote: " + q);
            double sl = Math.rint(q.ask() - 30.0);
            double tp = Math.rint(q.ask() + 30.0);
            check(bench.buy(0.1, new Bench.BuyOptions().sl(sl).tp(tp)).ok(), "the buy");
            bench.step(new Bench.StepOptions().interval("H1"));
            List<Position> positions = bench.positions();
            check(positions.size() == 1, "the positions: " + positions);
            Position p = positions.get(0);
            check(p.side() == Side.BUY && p.volume() == 0.1 && p.sl() == sl && p.tp() == tp, "the position: " + p);
            check(bench.modify(p, new Bench.ModifyOptions().sl(sl + 5.0)).ok(), "the modify");
            Position moved = bench.positions().get(0);
            check(moved.sl() == sl + 5.0 && moved.tp() == tp, "only what was named changes: " + moved);
            check(bench.close(moved, new Bench.CloseOptions().lots(0.04)).ok(), "the part closed");
            bench.step(new Bench.StepOptions().interval("H1"));
            Position rest = bench.positions().get(0);
            check(rest.volume() == 0.06, "the rest: " + rest);
            check(bench.closeAll().ok(), "closeAll");
            bench.step(new Bench.StepOptions().interval("H1"));
            check(bench.positions().isEmpty(), "a position stayed");
            // A resting order, read typed, then cancelled: the book is empty again.
            check(bench.pending("buy_limit", Math.rint(q.bid() - 20), 0.1).ok(), "the pending order");
            List<net.bentrix.Order> resting = bench.orders();
            check(resting.size() == 1 && resting.get(0).kind() == net.bentrix.OrderKind.BUY_LIMIT && resting.get(0).volume() == 0.1 && resting.get(0).price() == Math.rint(q.bid() - 20) && resting.get(0).ticket() > 0, "the resting order: " + resting);
            check(bench.cancel(resting.get(0)).ok() && bench.orders().isEmpty(), "the order cancelled");
            Bench.Answer nothing = bench.closeAll();
            check(nothing.ok() && nothing.raw.get("closed") != null && num(nothing.raw.get("closed")) == 0, "closeAll with nothing open: " + nothing.raw);
            Account account = bench.account();
            check(account.equity() == account.balance() && account.balance() != 10000.0, "the account: " + account);
            List<Deal> deals = bench.deals();
            // Every record kind read typed: no field the walk's own state fills is missing (absent reads as NaN, or a boxed none).
            check(!Double.isNaN(account.balance()) && !Double.isNaN(account.equity()) && !Double.isNaN(account.margin()) && !Double.isNaN(account.freeMargin()), "the account's numbers: " + account);
            check(!deals.isEmpty(), "the deals");
            for (Deal d : deals) {
                check(d.ticket() > 0 && d.price() > 0 && d.volume() > 0 && d.timeMs() > 0 && !Double.isNaN(d.profit()) && !Double.isNaN(d.commission()) && !Double.isNaN(d.swap()) && "XAUUSD".equals(d.symbol()) && d.side() != Side.UNKNOWN && d.entry() != DealEntry.UNKNOWN, "the deal's fields: " + d);
            }
            List<net.bentrix.Event> log = bench.events();
            check(!log.isEmpty() && log.stream().allMatch(e -> e.seq() >= 0 && e.timeMs() > 0 && !e.type().isEmpty()), "the events' fields: " + log);
            check(p.ticket() > 0 && p.priceOpen() > 0 && p.priceCurrent() > 0 && p.openedMs() > 0 && !Double.isNaN(p.commission()) && !Double.isNaN(p.swap()) && !Double.isNaN(p.profit()) && "XAUUSD".equals(p.symbol()), "the position's fields: " + p);
            check(q.bid() > 0 && q.ask() > 0 && q.digits() > 0 && q.atMs() != null && q.atMs() > 0 && first.open() > 0 && first.high() > 0 && first.low() > 0, "the quote's and the candle's fields: " + q + first);
            int ins = 0;
            int outs = 0;
            List<Object> seenDeals = new ArrayList<>();
            for (Deal d : deals) {
                if (d.entry() == DealEntry.IN) {
                    ins++;
                }
                if (d.entry() == DealEntry.OUT) {
                    outs++;
                }
                seenDeals.add(List.of(d.entry().wire(), d.side().wire(), d.volume()));
            }
            check(ins == 1 && outs == 2, "the deals: " + deals);
            Bench kept = bench.keep("kept");
            check(kept.positions().isEmpty(), "the kept workbench reads");
            // Past the days' end, advance stands at their last moment, by either door.
            Long end = bench.advance(4102444800000L);
            check(end != null && end > 0 && end < 4102444800000L, "the days' end: " + end);
            Map<String, Object> seen = new LinkedHashMap<>();
            List<Object> said = new ArrayList<>();
            said.add(refused.outcome);
            said.add(refused.kind);
            said.add(refused.reason);
            seen.put("refused", said);
            Map<String, Object> firstSeen = new LinkedHashMap<>();
            firstSeen.put("time", first.time());
            firstSeen.put("open", first.open());
            firstSeen.put("high", first.high());
            firstSeen.put("low", first.low());
            firstSeen.put("close", first.close());
            firstSeen.put("volume", first.volume());
            seen.put("first", firstSeen);
            seen.put("group", group);
            seen.put("bars", List.of(closed.get(0).time()));
            seen.put("deals", seenDeals);
            seen.put("balance", account.balance());
            seen.put("end", end);
            System.out.println(Json.write(seen));
            System.out.println("PASS");
        }
    }
}
