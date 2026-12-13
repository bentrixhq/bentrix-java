import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The test programs of {@code mcp/test}, each a plain {@code main} class of the default package that ends with an exit status, run in a process of its own with this build's class path - what
 * {@code java RecordsTest} does by hand - so {@code mvn test} is the one command that runs them all.
 */
class ProgramsTest {
    @ParameterizedTest
    @ValueSource(strings = {"RecordsTest", "ScenarioTest", "CopyTest", "ForecastTest", "OutputTest", "DiscoveryTest", "NamesTest"})
    void aProgramPasses(String program) throws Exception {
        String java = System.getProperty("java.home") + File.separator + "bin" + File.separator + "java";
        Process p = new ProcessBuilder(java, "-cp", System.getProperty("java.class.path"), program).redirectErrorStream(true).start();
        String out = new String(p.getInputStream().readAllBytes());
        assertTrue(p.waitFor(120, TimeUnit.SECONDS), program + " did not end");
        assertEquals(0, p.exitValue(), program + " failed:\n" + out);
    }
}
