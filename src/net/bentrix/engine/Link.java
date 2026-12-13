// A key for another computer ("bxr_...") carried by Bentrix's engine library: the library opens the link (a sealed channel to the computer the key names) and answers a door on this
// computer's loopback, {id, url, token}. net.bentrix.Discovery finds this class by name (it is compiled only with Java 22 or later, where the Foreign Function & Memory API is final)
// and presents the door's url and token as it would a local application's.
package net.bentrix.engine;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_INT;
import static java.lang.foreign.ValueLayout.JAVA_LONG;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.invoke.MethodHandle;
import net.bentrix.BentrixException;
import net.bentrix.PairingRefusedException;

public final class Link {
    private Link() {}

    private static final Linker LINKER = Linker.nativeLinker();
    private static SymbolLookup lib;

    private static synchronized MethodHandle fn(String name, FunctionDescriptor d) {
        if (lib == null) {
            lib = Library.lookup();
        }
        var at = lib.find(name);
        if (at.isEmpty()) {
            throw new BentrixException("Bentrix's engine library does not hold keys for another computer (no " + name + "): update Bentrix");
        }
        return LINKER.downcallHandle(at.get(), d);
    }

    private static String string(MemorySegment p) {
        return p.reinterpret(Long.MAX_VALUE).getString(0);
    }

    /** Opens the link of {@code key} and answers the door as JSON text: {@code {"id":..,"url":..,"token":..}}. The link stays open until {@link #close} or the process ends. */
    public static String open(String key) {
        try (Arena a = Arena.ofConfined()) {
            MethodHandle open = fn("bx_link_open", FunctionDescriptor.of(ADDRESS, ADDRESS, ADDRESS));
            MemorySegment said = (MemorySegment) open.invoke(a.allocateFrom(key.trim()), MemorySegment.NULL);
            if (said.equals(MemorySegment.NULL)) {
                MethodHandle last = fn("bx_last_error", FunctionDescriptor.of(ADDRESS));
                throw new PairingRefusedException(string((MemorySegment) last.invoke()));
            }
            try {
                return string(said);
            } finally {
                fn("bx_free", FunctionDescriptor.ofVoid(ADDRESS)).invoke(said);
            }
        } catch (BentrixException e) {
            throw e;
        } catch (Throwable t) {
            throw new BentrixException(t.toString());
        }
    }

    /** Closes a link by the id its door answered. */
    public static void close(long id) {
        try {
            int ignored = (int) fn("bx_link_close", FunctionDescriptor.of(JAVA_INT, JAVA_LONG)).invoke(id);
        } catch (Throwable t) {
            throw new BentrixException(t.toString());
        }
    }
}
