// A key for another computer ("bxr_...") goes to the engine library's link and never becomes a bearer: there is no application on this computer here (no endpoint file), and the door
// the library answers is what comes back. Needs Java 22 or later and a libbentrix that answers the link's two doors (sdk/c/linkstub.c is a stand-in):
//
//   cc -fPIC -shared sdk/c/linkstub.c -o /tmp/bxstub/libbentrix.so
//   javac -d out sdk/java/mcp/src/net/bentrix/*.java sdk/java/src/net/bentrix/engine/Library.java sdk/java/src/net/bentrix/engine/Link.java sdk/java/walk/RemoteKeyWalk.java
//   BENTRIX_FFI_DIR=/tmp/bxstub BX_STUB_LOG=/tmp/bxstub/log java --enable-native-access=ALL-UNNAMED -cp out RemoteKeyWalk
//
// Mutation: Discovery.discover reading the endpoint before it looks at the key's kind -> "a key for another computer was not carried by the link" (NotRunningException).
import net.bentrix.Discovery;
import java.nio.file.Files;
import java.nio.file.Path;

public final class RemoteKeyWalk {
    static void fail(String what) {
        System.err.println("FAILED: " + what);
        System.exit(1);
    }

    public static void main(String[] args) throws Exception {
        Path nowhere = Files.createTempDirectory("bx-java-remote-").resolve("nowhere");
        String key = "bxr_" + "A".repeat(135);
        String[] door = Discovery.discover(nowhere, "k", "  " + key);
        if (!door[0].equals("http://127.0.0.1:9/mcp") || !door[1].equals("door-token")) {
            fail("a key for another computer was not carried by the link: " + String.join(" ", door));
        }
        String log = System.getenv("BX_STUB_LOG");
        if (log != null && !log.isEmpty()) {
            String text = Files.readString(Path.of(log));
            if (!text.contains("opened " + key + "\n")) {
                fail("the key did not reach the link whole");
            }
        }
        System.out.println("ok");
    }
}
