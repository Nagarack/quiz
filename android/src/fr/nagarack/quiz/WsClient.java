package fr.nagarack.quiz;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

/** Petit client WebSocket pour les télés du réseau local. */
final class WsClient {
    private final Socket s; private final DataInputStream in; private final OutputStream out;
    private final SecureRandom hasard = new SecureRandom();

    /** Les télés ont un certificat fait maison : on l'accepte, uniquement pour ces connexions locales. */
    static Socket ouvrir(String ip, int port, boolean tls, int attente) throws Exception {
        Socket s = new Socket();
        try {
            s.connect(new InetSocketAddress(ip, port), 4000);
            s.setSoTimeout(attente);
            if (!tls) return s;
            SSLContext c = SSLContext.getInstance("TLS");
            c.init(null, new TrustManager[]{new X509TrustManager() {
                public void checkClientTrusted(X509Certificate[] a, String b) {}
                public void checkServerTrusted(X509Certificate[] a, String b) {}
                public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
            }}, null);
            return c.getSocketFactory().createSocket(s, ip, port, true);
        } catch (Exception e) { s.close(); throw e; }
    }

    WsClient(String ip, int port, boolean tls, String chemin, int attente) throws Exception {
        s = ouvrir(ip, port, tls, attente);
        in = new DataInputStream(s.getInputStream()); out = s.getOutputStream();
        out.write(("GET " + chemin + " HTTP/1.1\r\nHost: " + ip + ":" + port + "\r\nUpgrade: websocket\r\nConnection: Upgrade\r\n"
            + "Sec-WebSocket-Key: cXVpei1lbi1kaXJlY3QhIQ==\r\nSec-WebSocket-Version: 13\r\n\r\n").getBytes("UTF-8"));
        out.flush();
        StringBuilder r = new StringBuilder();
        while (r.indexOf("\r\n\r\n") < 0) { r.append((char) in.readUnsignedByte()); if (r.length() > 8192) throw new IOException("reponse"); }
        if (r.indexOf(" 101") < 0) { fermer(); throw new IOException("refus"); }
    }

    void envoyer(String t) throws IOException { trame(1, t.getBytes("UTF-8")); }

    private void trame(int code, byte[] d) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        b.write(0x80 | code);
        if (d.length < 126) b.write(0x80 | d.length);
        else { b.write(0x80 | 126); b.write(d.length >> 8); b.write(d.length); }
        byte[] m = new byte[4]; hasard.nextBytes(m); b.write(m);
        for (int i = 0; i < d.length; i++) b.write(d[i] ^ m[i & 3]);
        out.write(b.toByteArray()); out.flush();
    }

    String lire() throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        while (true) {
            int a = in.readUnsignedByte(), l = in.readUnsignedByte(), code = a & 15; long n = l & 127;
            if (n == 126) n = in.readUnsignedShort(); else if (n == 127) n = in.readLong();
            if (n < 0 || n > 4000000) throw new IOException("taille");
            byte[] m = null; if ((l & 128) != 0) { m = new byte[4]; in.readFully(m); }
            byte[] d = new byte[(int) n]; in.readFully(d);
            if (m != null) for (int i = 0; i < d.length; i++) d[i] ^= m[i & 3];
            if (code == 8) throw new IOException("ferme");
            if (code == 9) { trame(10, d); continue; }
            if (code == 10) continue;
            b.write(d);
            if ((a & 128) != 0) return b.toString("UTF-8");
        }
    }

    void fermer() { try { s.close(); } catch (IOException e) { /* deja ferme */ } }
}
