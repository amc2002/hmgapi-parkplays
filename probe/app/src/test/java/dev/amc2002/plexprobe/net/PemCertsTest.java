package dev.amc2002.plexprobe.net;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.cert.X509Certificate;
import java.util.List;
import org.junit.Test;

public class PemCertsTest {
    @Test public void loadsTheBundledMozillaSet() throws Exception {
        List<X509Certificate> certs;
        try (InputStream in = new FileInputStream("src/main/assets/cacert.pem")) {
            certs = PemCerts.load(in);
        }
        assertEquals(118, certs.size());
        boolean isrg = false;
        for (X509Certificate c : certs) {
            if (c.getSubjectX500Principal().getName().contains("ISRG Root X1")) isrg = true;
        }
        assertTrue(isrg);
    }

    @Test public void emptyInputGivesNoCertificates() throws Exception {
        assertEquals(0, PemCerts.load(new ByteArrayInputStream("## comment only\n".getBytes(StandardCharsets.US_ASCII))).size());
    }
}
