package dev.retroclassic.tutorial;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/** Root shells fed through stdin. */
final class Root {
    private Root() {}

    static Process start(String script) throws IOException {
        Process p = new ProcessBuilder("su").redirectErrorStream(true).start();
        try (OutputStream out = p.getOutputStream()) {
            out.write((script + "\nexit\n").getBytes(StandardCharsets.UTF_8));
        }
        return p;
    }

    /** Short scripts only (little output). Returns null without root or on timeout. */
    static String run(String script) {
        Process p = null;
        try {
            p = start(script);
            if (!p.waitFor(15, TimeUnit.SECONDS)) return null;
            ByteArrayOutputStream all = new ByteArrayOutputStream();
            InputStream in = p.getInputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) all.write(buf, 0, n);
            return all.toString("UTF-8");
        } catch (Exception e) {
            return null;
        } finally {
            if (p != null) p.destroy();
        }
    }
}
