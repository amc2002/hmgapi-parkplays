package dev.amc2002.plexprobe.net;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.List;

/** Reads every certificate from a PEM bundle (curl's cacert.pem). */
public final class PemCerts {
    private PemCerts() {}

    public static List<X509Certificate> load(InputStream in) throws IOException, CertificateException {
        CertificateFactory cf = CertificateFactory.getInstance("X.509");
        BufferedReader r = new BufferedReader(new InputStreamReader(in, Charset.forName("US-ASCII")));
        List<X509Certificate> out = new ArrayList<>();
        StringBuilder block = null;
        String line;
        while ((line = r.readLine()) != null) {
            if (line.startsWith("-----BEGIN CERTIFICATE-----")) {
                block = new StringBuilder();
            }
            if (block != null) block.append(line).append('\n');
            if (line.startsWith("-----END CERTIFICATE-----") && block != null) {
                byte[] pem = block.toString().getBytes(Charset.forName("US-ASCII"));
                out.add((X509Certificate) cf.generateCertificate(new ByteArrayInputStream(pem)));
                block = null;
            }
        }
        return out;
    }
}
