package com.codex.xhsweb;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.os.Debug;
import android.util.Base64;
import android.webkit.WebView;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.zip.GZIPInputStream;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Release hardening helpers. Kept deliberately small so R8 can inline them into callers.
 * Blobs are AES-256-GCM sealed (iv[12] || ciphertext || tag[16]); keys are derived per salt.
 * None of this is meant to run in debuggable builds.
 */
final class Armor {
    private static final byte[] SALT = {0x42, 0x61, 0x74, 0x61, 0x72, 0x65, 0x64};
    private static final int IV = 12, TAG = 16;

    private Armor() {
    }

    private static byte[] key(int salt) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        md.update(SALT);
        md.update((byte) (salt & 0xff));
        md.update((byte) ((salt >>> 8) & 0xff));
        md.update((byte) 0x7f);
        return md.digest();
    }

    private static byte[] open(byte[] blob, int salt) throws Exception {
        if (blob == null || blob.length < IV + TAG + 1) throw new IllegalArgumentException();
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key(salt), "AES"),
                new GCMParameterSpec(TAG * 8, blob, 0, IV));
        return cipher.doFinal(blob, IV, blob.length - IV);
    }

    /** Restores a runtime string sealed by tools/seal-text.mjs's logic. */
    static String recover(String packed, int salt) {
        try {
            byte[] plain = open(Base64.decode(packed, Base64.NO_WRAP), salt);
            Vault.mix(plain, salt);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (Throwable ignored) {
            return "";
        }
    }

    /** Opens the gzip-compressed, double-sealed injected script (salt 41). */
    static String unpack(byte[] data) {
        try {
            byte[] plain = open(data, 41);
            Vault.mix(plain, 41);
            try (GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(plain));
                 ByteArrayOutputStream out = new ByteArrayOutputStream(131072)) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = gzip.read(buf)) > 0) out.write(buf, 0, n);
                return new String(out.toByteArray(), StandardCharsets.UTF_8);
            }
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean releaseBuild(Context context) {
        return (context.getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) == 0;
    }

    static void boot(Context context) {
        if (!releaseBuild(context)) return;
        try {
            WebView.setWebContentsDebuggingEnabled(false);
        } catch (Throwable ignored) {
        }
        check();
    }

    static void watch(Context context) {
        if (releaseBuild(context)) check();
    }

    private static boolean traced() {
        try (BufferedReader r = new BufferedReader(new FileReader("/proc/self/status"))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.startsWith("TracerPid:")) {
                    String value = line.substring(10).trim();
                    return !value.isEmpty() && !"0".equals(value);
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static void check() {
        try {
            boolean instrumented = Vault.READY && Vault.guard() != 0;
            if (Debug.isDebuggerConnected() || Debug.waitingForDebugger() || traced() || instrumented) {
                // Exit silently so an attached debugger gets no hints.
                android.os.Process.killProcess(android.os.Process.myPid());
                Runtime.getRuntime().halt(0);
            }
        } catch (Throwable ignored) {
        }
    }
}
