package net.bentrix;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Finding the running application through Bentrix's agents folder, and pairing with it. */
public final class Discovery {
    public static final String ENDPOINT_FILE = "endpoint.json";
    public static final String SECRET_FILE = "local.secret";
    /** Where a signed-in Bentrix says, in the well-known folder, which folder holds its endpoint and secret. */
    public static final String POINTER_FILE = "agents-folder.json";

    private Discovery() {}

    /** The folder Bentrix writes its endpoint and secret into - user_dir(Data, "agents"), as the application has it. */
    public static Path agentsDir() {
        String lad = System.getenv("LOCALAPPDATA");
        if (lad != null && !lad.isEmpty()) {
            return Path.of(lad, "BENTRIX", "agents");
        }
        String home = System.getenv("HOME");
        return home == null || home.isEmpty() ? Path.of("bentrix-agents") : Path.of(home, ".local", "share", "bentrix", "agents");
    }

    /**
     * The agents folder of the running application: the folder its pointer names, else {@link #agentsDir()}. A signed-in
     * Bentrix keeps endpoint.json and local.secret in the account's own folder and writes agents-folder.json {folder, pid}
     * (no secret) at the well-known folder; the pointer is followed only while its process lives and the folder holds an
     * endpoint file.
     */
    public static Path currentAgentsDir() {
        return currentAgentsDir(agentsDir());
    }

    /** {@link #currentAgentsDir()} over a given well-known folder. */
    @SuppressWarnings("unchecked")
    public static Path currentAgentsDir(Path wellKnown) {
        try {
            Map<String, Object> doc = (Map<String, Object>) Json.parse(Files.readString(wellKnown.resolve(POINTER_FILE), StandardCharsets.UTF_8));
            if (doc.get("folder") instanceof String folder && !folder.isEmpty() && doc.get("pid") instanceof Double pid
                    && ProcessHandle.of(pid.longValue()).map(ProcessHandle::isAlive).orElse(false)
                    && Files.isRegularFile(Path.of(folder, ENDPOINT_FILE))) {
                return Path.of(folder);
            }
        } catch (Exception e) {
            // no pointer, or one that does not read: the well-known folder
        }
        return wellKnown;
    }

    @SuppressWarnings("unchecked")
    public static String readEndpoint(Path folder) {
        Path file = folder.resolve(ENDPOINT_FILE);
        Map<String, Object> doc;
        try {
            doc = (Map<String, Object>) Json.parse(Files.readString(file, StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new NotRunningException("Bentrix is not running: there is no readable " + ENDPOINT_FILE + " in " + folder);
        }
        if (!(doc.get("url") instanceof String url) || !url.startsWith("http://127.0.0.1:") || !(doc.get("pid") instanceof Double pid)) {
            throw new NotRunningException("Bentrix is not running: " + file + " is not an endpoint file");
        }
        if (ProcessHandle.of(pid.longValue()).map(ProcessHandle::isAlive).orElse(false) == false) {
            throw new NotRunningException("Bentrix is not running: " + file + " is stale (process " + pid.longValue() + " has ended)");
        }
        return url;
    }

    public static String readSecret(Path folder) {
        String secret;
        try {
            secret = Files.readString(folder.resolve(SECRET_FILE), StandardCharsets.UTF_8).strip();
        } catch (Exception e) {
            throw new PairingRefusedException("there is no readable " + SECRET_FILE + " in " + folder + ": Bentrix writes it at every start");
        }
        if (secret.isEmpty()) {
            throw new PairingRefusedException(SECRET_FILE + " is empty");
        }
        return secret;
    }

    /** The name this process pairs under: BENTRIX_AGENT_NAME, else the program's main class. */
    public static String defaultName() {
        String env = System.getenv("BENTRIX_AGENT_NAME");
        if (env != null && !env.isBlank()) {
            return env.strip();
        }
        String command = System.getProperty("sun.java.command", "");
        String main = command.isEmpty() ? "" : command.split(" ")[0];
        return main.isEmpty() ? Client.CLIENT_NAME : Client.CLIENT_NAME + " (" + main + ")";
    }

    /** Present the secret to url/pair and answer the token. The secret travels in this one body. */
    @SuppressWarnings("unchecked")
    public static String pair(String url, String secret, String name) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("secret", secret);
        body.put("client", Map.of("name", name));
        HttpResponse<String> resp;
        try (HttpClient http = HttpClient.newHttpClient()) {
            HttpRequest req = HttpRequest.newBuilder(URI.create(url.replaceAll("/$", "") + "/pair"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(Json.write(body), StandardCharsets.UTF_8))
                .build();
            resp = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (java.io.IOException e) {
            throw new PairingRefusedException("the pairing request failed: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new PairingRefusedException("the pairing request was interrupted");
        }
        Map<String, Object> doc;
        try {
            doc = (Map<String, Object>) Json.parse(resp.body());
        } catch (RuntimeException e) {
            doc = new LinkedHashMap<>();
        }
        if (resp.statusCode() < 200 || resp.statusCode() > 299) {
            Map<String, Object> err = doc.get("error") instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
            Object code = err.getOrDefault("code", "");
            if ("wrong_secret".equals(code)) {
                throw new PairingRefusedException("Bentrix refused the secret in the secret file: it writes a new secret at every start");
            }
            throw new PairingRefusedException("Bentrix answered the pairing request with HTTP " + resp.statusCode() + " " + code + ": " + err.getOrDefault("message", ""));
        }
        if (!(doc.get("token") instanceof String token) || token.isEmpty()) {
            throw new PairingRefusedException("Bentrix answered the pairing request with no token");
        }
        return token;
    }

    /** True for a key for another computer ("bxr_..."). */
    public static boolean isRemoteKey(String key) {
        return key != null && key.stripLeading().startsWith("bxr_");
    }

    /**
     * The door of the link of a key for another computer: {url, token}. Bentrix's engine library opens the link and answers a door on this computer's loopback; it is reached through
     * {@code net.bentrix.engine.Link}, which is compiled with Java 22 or later (the Foreign Function and Memory API), and the link stays open until the process ends.
     */
    public static String[] linkDoor(String key) {
        Object door;
        try {
            Class<?> link = Class.forName("net.bentrix.engine.Link");
            door = Json.parse((String) link.getMethod("open", String.class).invoke(null, key));
        } catch (ClassNotFoundException | NoClassDefFoundError | UnsupportedClassVersionError e) {
            throw new BentrixException("a key for another computer needs Bentrix's engine binding (net.bentrix.engine.Link, Java 22 or later, run with --enable-native-access=ALL-UNNAMED)");
        } catch (java.lang.reflect.InvocationTargetException e) {
            if (e.getCause() instanceof BentrixException b) {
                throw b;
            }
            throw new BentrixException(String.valueOf(e.getCause()));
        } catch (ReflectiveOperationException e) {
            throw new BentrixException(e.toString());
        }
        if (!(door instanceof Map<?, ?> m) || !(m.get("url") instanceof String url) || !(m.get("token") instanceof String token) || url.isEmpty() || token.isEmpty()) {
            throw new BentrixException("the engine library's link answered something that is not a door");
        }
        return new String[] {url, token};
    }

    /** Find the running application and get a token: {url, token}. Either argument may be null. */
    public static String[] discover(Path agentsFolder, String name) {
        return discover(agentsFolder, name, null);
    }

    /** Like {@link #discover(Path, String)}, presenting a key made on this computer: {@code key}, or BENTRIX_AGENT_KEY when it is null or blank. A key is the bearer itself: nothing is paired and local.secret is not read. */
    public static String[] discover(Path agentsFolder, String name, String key) {
        String presented = key == null || key.trim().isEmpty() ? System.getenv("BENTRIX_AGENT_KEY") : key;
        if (isRemoteKey(presented)) {
            return linkDoor(presented.trim());
        }
        Path folder = agentsFolder == null ? currentAgentsDir() : agentsFolder;
        String url = readEndpoint(folder);
        if (presented != null && !presented.trim().isEmpty()) {
            return new String[] {url, presented.trim()};
        }
        return new String[] {url, pair(url, readSecret(folder), name == null ? defaultName() : name)};
    }
}
