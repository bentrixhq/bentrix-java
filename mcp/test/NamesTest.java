// The Java client's names: one exception tree under BentrixException (top-level classes named ...Exception, none nested in a client class), every tool callable by its required arguments
// positionally beside its arguments object (`b.strategy.envClose(env)`, `b.workspace.getState()`), the positional call is the arguments-object call, and the client is in the package a Java
// user imports (`net.bentrix`). Reflection reads the compiled classes, so the census cannot disagree with the code.
//
//   mvn test        (or: javac the library and this file, then java NamesTest)
//
// Mutations, each red: one exception class made to extend RuntimeException; a positional overload sending another tool's arguments; an exception nested back into Client.
import com.sun.net.httpserver.HttpServer;
import net.bentrix.Bentrix;
import net.bentrix.BentrixException;
import net.bentrix.Json;
import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public final class NamesTest {
    static int failed = 0;

    static void check(boolean c, String what) {
        if (!c) {
            System.out.println("FAIL: " + what);
            failed++;
        }
    }

    /** What the server was asked, answered back: the tool's name and its arguments. */
    static HttpServer echo(List<String> asked) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            Map<?, ?> rpc = (Map<?, ?>) Json.parse(body);
            Map<?, ?> params = (Map<?, ?>) rpc.get("params");
            String out;
            if ("resources/read".equals(rpc.get("method"))) {
                asked.add("read " + params.get("uri"));
                String text = Json.write(Map.of("read", params.get("uri")));
                out = "{\"jsonrpc\":\"2.0\",\"id\":" + Json.write(rpc.get("id")) + ",\"result\":{\"contents\":[{\"text\":" + Json.write(text) + "}]}}";
            } else {
                Object name = params.get("name");
                Object arguments = params.get("arguments");
                asked.add(name + " " + Json.write(arguments == null ? Map.of() : arguments));
                out = "{\"jsonrpc\":\"2.0\",\"id\":" + Json.write(rpc.get("id")) + ",\"result\":{\"structuredContent\":{\"tool\":" + Json.write(name) + ",\"arguments\":" + Json.write(arguments == null ? Map.of() : arguments) + "}}}";
            }
            byte[] bytes = out.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        return server;
    }

    static List<Class<?>> library() throws URISyntaxException, ClassNotFoundException {
        File root = new File(Bentrix.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        File[] files = new File(root, "net/bentrix").listFiles((d, n) -> n.endsWith(".class"));
        List<Class<?>> classes = new ArrayList<>();
        for (File f : files) {
            String n = f.getName().replace(".class", "");
            classes.add(Class.forName("net.bentrix." + n, false, Bentrix.class.getClassLoader()));
        }
        return classes;
    }

    public static void main(String[] args) throws Exception {
        List<Class<?>> classes = library();
        // ---- one exception tree ----
        int exceptions = 0;
        for (Class<?> c : classes) {
            boolean runtime = RuntimeException.class.isAssignableFrom(c);
            if (c.getSimpleName().endsWith("Exception") || runtime) {
                exceptions++;
                check(c.getSimpleName().endsWith("Exception"), c.getName() + " extends RuntimeException and is not named ...Exception");
                check(c == BentrixException.class || BentrixException.class.isAssignableFrom(c), c.getName() + " is an exception that does not extend BentrixException");
                check(c.getEnclosingClass() == null, c.getName() + " is nested in a class");
            }
        }
        check(exceptions == 11, exceptions + " exception classes in net.bentrix; the tree has 11 (the root and ten kinds)");
        for (String old : new String[] {"Client$McpException", "Client$ToolException", "Client$RpcException", "Bench$Refused", "Forecast$EvalFailed", "Output$Refused"}) {
            boolean gone = false;
            try {
                Class.forName("net.bentrix." + old);
            } catch (ClassNotFoundException e) {
                gone = true;
            }
            check(gone, "the old nested " + old + " is still there");
        }

        // ---- positional overloads: the census ----
        int tools = 0;
        for (Class<?> api : Bentrix.class.getDeclaredClasses()) {
            if (!api.getSimpleName().endsWith("Api")) {
                continue;
            }
            for (Method m : api.getDeclaredMethods()) {
                if (m.getParameterCount() != 1 || !m.getParameterTypes()[0].getSimpleName().endsWith("Args")) {
                    continue;
                }
                tools++;
                Class<?> a = m.getParameterTypes()[0];
                int k = Arrays.stream(a.getConstructors()).mapToInt(Constructor::getParameterCount).max().orElse(0);
                boolean has = Arrays.stream(api.getDeclaredMethods()).anyMatch(o -> o.getName().equals(m.getName()) && o.getParameterCount() == k && o.getReturnType() == m.getReturnType());
                check(has, api.getSimpleName() + "." + m.getName() + " has no overload taking its " + k + " required arguments");
            }
        }
        check(tools == 341, tools + " tools with an arguments object; the census pins 341");

        // ---- the positional call is the arguments-object call ----
        List<String> asked = new ArrayList<>();
        HttpServer server = echo(asked);
        try (Bentrix b = new Bentrix("http://127.0.0.1:" + server.getAddress().getPort() + "/", "tok")) {
            Object positional = b.strategy.envClose("e1");
            Object byArgs = b.strategy.envClose(new Bentrix.StrategyApi.EnvCloseArgs("e1"));
            check(Json.write(positional).equals(Json.write(byArgs)) && Json.write(positional).contains("\"env\":\"e1\""), "envClose by its argument and by its arguments object: " + Json.write(positional));
            Object state = b.workspace.getState();
            check(Json.write(state).contains("\"tool\":\"get_state\"") && Json.write(state).equals(Json.write(b.workspace.getState(new Bentrix.WorkspaceApi.GetStateArgs()))), "getState with no argument and with an empty arguments object: " + Json.write(state));
            Object book = b.trade.book("lab", "me", "wb");
            Object bookBy = b.trade.book(new Bentrix.TradeApi.BookArgs("lab", "me", "wb"));
            check(Json.write(book).equals(Json.write(bookBy)) && Json.write(book).contains("lab") && Json.write(book).contains("wb"), "book by three parts, positionally: " + Json.write(book));
        } finally {
            server.stop(0);
        }
        check(asked.size() == 6, "the server was asked " + asked.size() + " times: " + asked);

        System.out.println(failed == 0 ? "names: every check passed" : "names: " + failed + " failed");
        System.exit(failed == 0 ? 0 : 1);
    }
}
