import net.bentrix.Account;
import net.bentrix.Candle;
import net.bentrix.Deal;
import net.bentrix.DealEntry;
import net.bentrix.DealReason;
import net.bentrix.Position;
import net.bentrix.Quote;
import net.bentrix.Side;
import java.util.List;
import java.util.Map;

/**
 * The workbench's records, read as a Java user reads them: record accessors, a boxed value that is null when the engine
 * answered none, NaN for a number it did not answer, enumerated words with UNKNOWN for one this SDK does not know, a candle from a
 * row of bars_get. Run: {@code java RecordsTest} (the classes on the class path).
 *
 * <p>Mutations, each red: Wire.num answering 0 for an absent number; Side.of mapping "sell" to BUY; a candle row's volume read
 * from index 4.
 */
public final class RecordsTest {
    private static int failed;

    private static void check(boolean ok, String what) {
        if (!ok) {
            System.out.println("FAIL: " + what);
            failed++;
        }
    }

    public static void main(String[] args) {
        Position p = Position.from(Map.of("ticket", 7, "symbol", "XAUUSD", "side", "buy", "volume", 0.5, "price_open", 2000.5, "sl", 0, "tp", 0, "tag", "t", "group", 3));
        check(p.ticket() == 7 && p.symbol().equals("XAUUSD") && p.side() == Side.BUY && p.volume() == 0.5 && p.priceOpen() == 2000.5, "a position's accessors");
        check(p.lots() == 0.5 && p.entry() == 2000.5, "the short names read the fields they name");
        check("t".equals(p.tag()) && p.group() == 3L && p.trail() == null && p.best() == null, "an answered field is read, an unanswered one is null");
        check(Double.isNaN(p.profit()), "a number the engine did not answer is NaN, never a made-up zero");
        Deal d = Deal.from(Map.of("ticket", 1, "side", "sell", "entry", "out_by", "reason", "stop_out"));
        check(d.side() == Side.SELL && d.entry() == DealEntry.OUT_BY && d.reason() == DealReason.STOP_OUT, "enumerated words");
        check(DealEntry.OUT_BY.wire().equals("out_by") && Side.BUY.wire().equals("buy"), "a word is written back as the engine writes it");
        Deal future = Deal.from(Map.of("side", "sideways", "entry", "in"));
        check(future.side() == Side.UNKNOWN && future.entry() == DealEntry.IN && future.reason() == null, "an unknown word is UNKNOWN, an absent one null");
        Candle c = Candle.fromRow(List.of(1700000000000L, 1.5, 2.5, 1.0, 2.0, 40));
        check(c.time() == 1700000000000L && c.open() == 1.5 && c.high() == 2.5 && c.low() == 1.0 && c.close() == 2.0 && c.volume() == 40 && c.timeMs() == c.time(), "a candle from a bars_get row");
        Quote q = Quote.from(Map.of("symbol", "EURUSD", "bid", 1.1, "ask", 1.2, "digits", 5));
        check(q.atMs() == null && q.time() == null && q.ask() > q.bid(), "a quote before the first tick has no moment");
        Account a = Account.from(Map.of("bench", "b", "balance", 10000, "equity", 10050.5, "free_margin", 9000, "leverage", 500));
        check(a.free() == 9000 && a.equity() == 10050.5 && a.leverage() == 500L && a.peak() == null, "the account");
        System.out.println(failed == 0 ? "PASS" : failed + " failed");
        System.exit(failed == 0 ? 0 : 1);
    }
}
