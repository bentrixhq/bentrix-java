// Where Bentrix's engine library (libbentrix) is found, for the engine binding and for a key for another computer alike: the file BENTRIX_FFI names, the folder BENTRIX_FFI_DIR
// names, Bentrix's own folder on Windows (%LOCALAPPDATA%\Programs\BENTRIX, where the installer puts it), else java.library.path.
package net.bentrix.engine;

import java.lang.foreign.Arena;
import java.lang.foreign.SymbolLookup;
import java.nio.file.Path;

final class Library {
    private Library() {}

    static SymbolLookup lookup() {
        String file = System.getenv("BENTRIX_FFI");
        if (file != null && !file.isEmpty()) {
            return SymbolLookup.libraryLookup(Path.of(file), Arena.global());
        }
        boolean windows = System.getProperty("os.name").startsWith("Windows");
        String name = windows ? "libbentrix.dll" : System.getProperty("os.name").startsWith("Mac") ? "libbentrix.dylib" : "libbentrix.so";
        String dir = System.getenv("BENTRIX_FFI_DIR");
        if (dir != null && !dir.isEmpty() && Path.of(dir, name).toFile().isFile()) {
            return SymbolLookup.libraryLookup(Path.of(dir, name), Arena.global());
        }
        String local = System.getenv("LOCALAPPDATA");
        if (windows && local != null && !local.isEmpty() && Path.of(local, "Programs", "BENTRIX", name).toFile().isFile()) {
            return SymbolLookup.libraryLookup(Path.of(local, "Programs", "BENTRIX", name), Arena.global());
        }
        // `libbentrix` on every platform: Java adds `lib` on Linux and macOS and nothing on Windows.
        System.loadLibrary(windows ? "libbentrix" : "bentrix");
        return SymbolLookup.loaderLookup();
    }
}
