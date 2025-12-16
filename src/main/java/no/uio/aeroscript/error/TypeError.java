package no.uio.aeroscript.error;

// Unntak som kastes når en typefeil oppdages under typekontroll.

public class TypeError extends RuntimeException {
    public TypeError(String message) {
        super(message);
    }
}

