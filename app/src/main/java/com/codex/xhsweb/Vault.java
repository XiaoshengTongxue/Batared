package com.codex.xhsweb;

/** Native vault: second decryption stage + runtime instrumentation guard. */
final class Vault {
    static final boolean READY;

    static {
        boolean ok = false;
        try {
            System.loadLibrary("batared");
            ok = true;
        } catch (Throwable ignored) {
        }
        READY = ok;
    }

    private Vault() {
    }

    static native void mix(byte[] data, int salt);

    static native int guard();
}
