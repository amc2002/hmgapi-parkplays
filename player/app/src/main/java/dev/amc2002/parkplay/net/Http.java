package dev.amc2002.parkplay.net;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Map;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLSocketFactory;

/** Small HTTP client for the probe: no response cache, fixed timeouts, two TLS modes. */
public final class Http {
    public enum Mode { SYSTEM, TLS12_BUNDLED }

    public static final class Response {
        public final int code;
        public final String body;
        public final long millis;

        Response(int code, String body, long millis) {
            this.code = code;
            this.body = body;
            this.millis = millis;
        }
    }

    private static SSLSocketFactory systemFactory;
    private static SSLSocketFactory bundledFactory;
    private static Context appContext;

    private Http() {}

    /** Remembers the app context (for the bundled CA set) and sets the factory Media3 will also use. */
    public static synchronized void installDefault(Mode m, Context c) throws Exception {
        appContext = c.getApplicationContext();
        HttpsURLConnection.setDefaultSSLSocketFactory(factory(m));
    }

    static synchronized SSLSocketFactory factory(Mode m) throws Exception {
        if (systemFactory == null) systemFactory = HttpsURLConnection.getDefaultSSLSocketFactory();
        if (m == Mode.SYSTEM) return systemFactory;
        if (bundledFactory == null) {
            if (appContext == null) throw new IllegalStateException("Http.installDefault not called");
            InputStream in = appContext.getAssets().open("cacert.pem");
            try {
                bundledFactory = new Tls12SocketFactory(in);
            } finally {
                in.close();
            }
        }
        return bundledFactory;
    }

    /** Sets the context without changing the default factory, so request(..., TLS12_BUNDLED) can load the CA set. */
    public static synchronized void init(Context c) {
        appContext = c.getApplicationContext();
        if (systemFactory == null) systemFactory = HttpsURLConnection.getDefaultSSLSocketFactory();
    }

    public static Response request(String method, String url, Map<String, String> headers, Mode m) throws Exception {
        long t0 = System.currentTimeMillis();
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        try {
            if (c instanceof HttpsURLConnection) ((HttpsURLConnection) c).setSSLSocketFactory(factory(m));
            c.setRequestMethod(method);
            c.setUseCaches(false);
            c.setConnectTimeout(10_000);
            c.setReadTimeout(20_000);
            for (Map.Entry<String, String> h : headers.entrySet()) c.setRequestProperty(h.getKey(), h.getValue());
            if ("POST".equals(method) || "PUT".equals(method)) {
                c.setDoOutput(true);
                c.setFixedLengthStreamingMode(0);
                c.getOutputStream().close();
            }
            int code = c.getResponseCode();
            InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
            String body = in == null ? "" : readAll(in);
            return new Response(code, body, System.currentTimeMillis() - t0);
        } finally {
            c.disconnect();
        }
    }

    /** GET returning the raw body (posters); throws on a non-2xx answer. Nothing is cached on disk. */
    public static byte[] bytes(String url, Map<String, String> headers, Mode m) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        try {
            if (c instanceof HttpsURLConnection) ((HttpsURLConnection) c).setSSLSocketFactory(factory(m));
            c.setUseCaches(false);
            c.setConnectTimeout(10_000);
            c.setReadTimeout(20_000);
            for (Map.Entry<String, String> h : headers.entrySet()) c.setRequestProperty(h.getKey(), h.getValue());
            int code = c.getResponseCode();
            if (code / 100 != 2) throw new IOException("HTTP " + code);
            InputStream in = c.getInputStream();
            try {
                ByteArrayOutputStream b = new ByteArrayOutputStream();
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
                return b.toByteArray();
            } finally {
                in.close();
            }
        } finally {
            c.disconnect();
        }
    }

    private static String readAll(InputStream in) throws IOException {
        try {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
            return b.toString("UTF-8");
        } finally {
            in.close();
        }
    }
}
