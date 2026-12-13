// A key is the bearer and pairs with nothing: with an endpoint file and NO local.secret, Discovery.discover answers BENTRIX_AGENT_KEY as the token. The key comes from the
// environment (Java cannot set its own), so the runner sets it:
//
//   javac -d out sdk/java/mcp/src/net/bentrix/*.java sdk/java/walk/KeyWalk.java
//   BENTRIX_AGENT_KEY=bxk_env java -cp out KeyWalk      (and with it unset: a blank key pairs and fails for the missing local.secret)
//
// Mutation: discover pairing though it holds a key -> "the environment's key was not the token".
import net.bentrix.Discovery;
import java.nio.file.Files;
import java.nio.file.Path;

public final class KeyWalk {
    public static void main(String[] args) throws Exception {
        Path d = Files.createTempDirectory("bx-java-key-");
        Files.writeString(d.resolve("endpoint.json"), "{\"url\":\"http://127.0.0.1:1/mcp\",\"pid\":" + ProcessHandle.current().pid() + "}");
        String key = System.getenv("BENTRIX_AGENT_KEY");
        if (key != null && !key.isBlank()) {
            String[] found = Discovery.discover(d, "k");
            if (!found[0].equals("http://127.0.0.1:1/mcp") || !found[1].equals(key.trim())) {
                System.err.println("FAILED: the environment's key was not the token: " + String.join(" ", found));
                System.exit(1);
            }
        } else {
            try {
                Discovery.discover(d, "k");
                System.err.println("FAILED: a missing key paired (it should have asked for the missing local.secret)");
                System.exit(1);
            } catch (RuntimeException expected) {
                // the missing local.secret
            }
        }
        // An explicit key is the bearer whatever the environment says.
        String[] given = Discovery.discover(d, "k", "bxk_7_given");
        if (!given[1].equals("bxk_7_given")) {
            System.err.println("FAILED: an explicit key was not the token: " + given[1]);
            System.exit(1);
        }
        System.out.println("ok");
    }
}
