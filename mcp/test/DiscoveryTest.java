// A signed-in Bentrix is found with no argument (F-1, 2026-12-03): the pointer at the well-known folder names the account's folder;
// currentAgentsDir follows it only while its process lives and the folder holds an endpoint file.
//
//   javac -d /tmp/dc sdk/java/mcp/src/net/bentrix/*.java sdk/java/mcp/test/DiscoveryTest.java && java -cp /tmp/dc DiscoveryTest
//
// Mutation: currentAgentsDir returning its argument -> the first check red.
import net.bentrix.BentrixException;
import net.bentrix.Discovery;
import java.nio.file.Files;
import java.nio.file.Path;

public final class DiscoveryTest {
    static int failed = 0;

    static void check(boolean c, String what) {
        if (!c) {
            System.out.println("FAIL: " + what);
            failed++;
        }
    }

    public static void main(String[] args) throws Exception {
        Path d = Files.createTempDirectory("bx-java-disc-");
        Path wellKnown = d.resolve("BENTRIX").resolve("agents");
        Path account = d.resolve("BENTRIX").resolve("workspace").resolve("accounts").resolve("c2474b6b928b71f5").resolve("agents");
        Files.createDirectories(wellKnown);
        Files.createDirectories(account);
        long me = ProcessHandle.current().pid();
        String pointer = "{\"folder\":\"" + account.toString().replace("\\", "\\\\") + "\",\"pid\":" + me + "}";
        Files.writeString(wellKnown.resolve(Discovery.POINTER_FILE), pointer);
        check(Discovery.currentAgentsDir(wellKnown).equals(wellKnown), "the folder holds no endpoint file");
        Files.writeString(account.resolve(Discovery.ENDPOINT_FILE), "{}");
        check(Discovery.currentAgentsDir(wellKnown).equals(account), "the pointer was not followed");
        Files.writeString(wellKnown.resolve(Discovery.POINTER_FILE), "not json");
        check(Discovery.currentAgentsDir(wellKnown).equals(wellKnown), "a pointer that does not read");
        Files.delete(wellKnown.resolve(Discovery.POINTER_FILE));
        check(Discovery.currentAgentsDir(wellKnown).equals(wellKnown), "no pointer");
        System.out.println(failed == 0 ? "ok" : failed + " failed");
        System.exit(failed == 0 ? 0 : 1);
    }
}
