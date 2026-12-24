package fr.nagarack.quiz;

import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Transmet au PC de la maison les demandes de la page : un site en https ne peut pas joindre une adresse en http. */
final class Relais {
    private Relais() {}

    /** Seulement le réseau de la maison ou Tailscale, jamais une adresse d'internet. */
    static boolean chezSoi(String h) {
        if (h == null) return false;
        h = h.toLowerCase(java.util.Locale.ROOT);
        String[] p = h.split("\\.", -1);
        if (h.matches("\\d{1,3}(\\.\\d{1,3}){3}")) {
            int a = Integer.parseInt(p[0]), b = Integer.parseInt(p[1]);
            return a == 10 || a == 192 && b == 168 || a == 172 && b >= 16 && b < 32 || a == 100 && b >= 64 && b < 128;
        }
        if (!h.matches("[a-z0-9.-]+") || h.matches("[0-9.]+") || h.startsWith("0x") || h.equals("localhost")) return false;
        return p.length == 1 || h.endsWith(".ts.net") || h.endsWith(".local") || h.endsWith(".lan") || h.endsWith(".home");
    }

    static HttpURLConnection ouvrir(String adresse, String methode, String autorisation, byte[] corps) throws IOException {
        URL u = new URL(adresse);
        if (!u.getProtocol().equals("http") && !u.getProtocol().equals("https") || u.getUserInfo() != null || !chezSoi(u.getHost())) throw new IOException("adresse refusee");
        if (methode == null) methode = "GET";
        if (!methode.equals("GET") && !methode.equals("POST") && !methode.equals("DELETE")) throw new IOException("methode refusee");
        HttpURLConnection c = (HttpURLConnection) u.openConnection();
        c.setConnectTimeout(6000); c.setReadTimeout(30000);
        c.setInstanceFollowRedirects(false); c.setUseCaches(false);
        c.setRequestMethod(methode);
        c.setRequestProperty("Accept-Encoding", "identity");
        if (autorisation != null) c.setRequestProperty("Authorization", autorisation);
        if (corps != null) {
            c.setRequestProperty("Content-Type", "application/json");
            c.setDoOutput(true); c.setFixedLengthStreamingMode(corps.length);
            OutputStream o = c.getOutputStream(); o.write(corps); o.close();
        }
        c.getResponseCode();
        return c;
    }
}
