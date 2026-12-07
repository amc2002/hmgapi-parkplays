package dev.amc2002.plexprobe.net;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.Socket;
import java.security.KeyStore;
import java.security.cert.X509Certificate;
import java.util.List;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManagerFactory;

/**
 * TLS 1.2 only, trusting the bundled Mozilla CA set instead of Android 4.4's 2013-era store.
 * Certificate and host-name checks stay on.
 */
public final class Tls12SocketFactory extends SSLSocketFactory {
    private final SSLSocketFactory inner;

    public Tls12SocketFactory(InputStream pemBundle) throws Exception {
        List<X509Certificate> certs = PemCerts.load(pemBundle);
        KeyStore ks = KeyStore.getInstance(KeyStore.getDefaultType());
        ks.load(null, null);
        for (int i = 0; i < certs.size(); i++) ks.setCertificateEntry("ca" + i, certs.get(i));
        TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        tmf.init(ks);
        SSLContext ctx = SSLContext.getInstance("TLSv1.2");
        ctx.init(null, tmf.getTrustManagers(), null);
        inner = ctx.getSocketFactory();
    }

    private static Socket tls12(Socket s) {
        if (s instanceof SSLSocket) ((SSLSocket) s).setEnabledProtocols(new String[] {"TLSv1.2"});
        return s;
    }

    @Override public String[] getDefaultCipherSuites() { return inner.getDefaultCipherSuites(); }
    @Override public String[] getSupportedCipherSuites() { return inner.getSupportedCipherSuites(); }
    @Override public Socket createSocket(Socket s, String host, int port, boolean autoClose) throws IOException {
        return tls12(inner.createSocket(s, host, port, autoClose));
    }
    @Override public Socket createSocket(String host, int port) throws IOException {
        return tls12(inner.createSocket(host, port));
    }
    @Override public Socket createSocket(String host, int port, InetAddress local, int localPort) throws IOException {
        return tls12(inner.createSocket(host, port, local, localPort));
    }
    @Override public Socket createSocket(InetAddress host, int port) throws IOException {
        return tls12(inner.createSocket(host, port));
    }
    @Override public Socket createSocket(InetAddress a, int port, InetAddress local, int localPort) throws IOException {
        return tls12(inner.createSocket(a, port, local, localPort));
    }
}
