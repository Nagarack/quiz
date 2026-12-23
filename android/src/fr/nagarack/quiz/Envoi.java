package fr.nagarack.quiz;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Ouvre une page web sur une télé Samsung, LG ou Chromecast / Google TV. */
final class Envoi {
    /** Retient l'accord donné par chaque télé. */
    interface Memoire { String lire(String cle); void ecrire(String cle, String valeur); }
    static final String DASHCAST = "84912283";
    static final int ACCORD = 45000;

    static void ouvrir(Tele t, String url, String lg, Memoire m) throws Exception {
        if (t.type == Tele.SAMSUNG) samsung(t, url, m);
        else if (t.type == Tele.LG) lg(t, url, lg, m);
        else cast(t, url);
    }

    static String champ(String json, String nom) {
        Matcher x = Pattern.compile("\"" + nom + "\"\\s*:\\s*\"?([^\",}\\]]+)").matcher(json);
        return x.find() ? x.group(1).trim() : null;
    }

    private static void samsung(Tele t, String url, Memoire m) throws Exception {
        String jeton = m.lire(t.cle()), nom = "?name=UXVpeg==";
        WsClient w;
        try { w = new WsClient(t.ip, 8002, true, "/api/v2/channels/samsung.remote.control" + nom + (jeton == null ? "" : "&token=" + jeton), ACCORD); }
        catch (Exception e) { w = new WsClient(t.ip, 8001, false, "/api/v2/channels/samsung.remote.control" + nom, ACCORD); }
        try {
            while (true) {
                String r = w.lire();
                if (r.contains("ms.channel.unauthorized") || r.contains("ms.channel.timeOut")) { m.ecrire(t.cle(), null); throw new IOException("refus"); }
                if (r.contains("ms.channel.connect")) { String j = champ(r, "token"); if (j != null) m.ecrire(t.cle(), j); break; }
            }
            w.envoyer("{\"method\":\"ms.channel.emit\",\"params\":{\"event\":\"ed.apps.launch\",\"to\":\"host\",\"data\":{\"action_type\":\"NATIVE_LAUNCH\",\"appId\":\"org.tizen.browser\",\"metaTag\":\"" + url + "\"}}}");
            Thread.sleep(1500);
        } finally { w.fermer(); }
    }

    private static void lg(Tele t, String url, String demande, Memoire m) throws Exception {
        WsClient w;
        try { w = new WsClient(t.ip, 3001, true, "/", ACCORD); }
        catch (Exception e) { w = new WsClient(t.ip, 3000, false, "/", ACCORD); }
        try {
            String cle = m.lire(t.cle());
            w.envoyer(cle == null ? demande : demande.replaceFirst("\"payload\":\\{", "\"payload\":{\"client-key\":\"" + cle + "\","));
            while (true) {
                String r = w.lire(), type = champ(r, "type");
                if ("error".equals(type)) { m.ecrire(t.cle(), null); throw new IOException("refus"); }
                if ("registered".equals(type)) { String c = champ(r, "client-key"); if (c != null) m.ecrire(t.cle(), c); break; }
            }
            w.envoyer("{\"type\":\"request\",\"id\":\"ouvrir\",\"uri\":\"ssap://system.launcher/open\",\"payload\":{\"target\":\"" + url + "\"}}");
            while (true) {
                String r = w.lire();
                if (!"ouvrir".equals(champ(r, "id"))) continue;
                if ("error".equals(champ(r, "type"))) throw new IOException("refus");
                return;
            }
        } finally { w.fermer(); }
    }

    /* ---- Chromecast : messages CastMessage (protobuf) sur TLS ---- */
    private static void texte(ByteArrayOutputStream b, int champ, String v) throws IOException {
        byte[] d = v.getBytes("UTF-8"); b.write(champ << 3 | 2);
        int n = d.length; while (n > 127) { b.write(n & 127 | 128); n >>= 7; } b.write(n); b.write(d);
    }
    private static void dire(OutputStream o, String vers, String espace, String json) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        b.write(8); b.write(0); texte(b, 2, "sender-quiz"); texte(b, 3, vers); texte(b, 4, espace); b.write(40); b.write(0); texte(b, 6, json);
        int n = b.size(); ByteArrayOutputStream t = new ByteArrayOutputStream();
        t.write(n >> 24); t.write(n >> 16); t.write(n >> 8); t.write(n); b.writeTo(t);
        o.write(t.toByteArray()); o.flush();
    }
    private static long entier(byte[] d, int[] p) { long v = 0; int k = 0; while (true) { int x = d[p[0]++]; v |= (long) (x & 127) << k; if ((x & 128) == 0) return v; k += 7; } }
    /** Rend {source, espace, texte}. */
    private static String[] ecouter(DataInputStream in) throws IOException {
        int n = in.readInt(); if (n < 0 || n > 1000000) throw new IOException("taille");
        byte[] d = new byte[n]; in.readFully(d); String[] r = {"", "", ""}; int[] p = {0};
        while (p[0] < n) {
            int c = (int) entier(d, p); long v = entier(d, p);
            if ((c & 7) == 2) { String t = new String(d, p[0], (int) v, "UTF-8"); p[0] += v; if (c >> 3 == 2) r[0] = t; if (c >> 3 == 4) r[1] = t; if (c >> 3 == 6) r[2] = t; }
        }
        return r;
    }
    private static void cast(Tele t, String url) throws Exception {
        String co = "urn:x-cast:com.google.cast.tp.connection", re = "urn:x-cast:com.google.cast.receiver", ba = "urn:x-cast:com.google.cast.tp.heartbeat", da = "urn:x-cast:com.madmod.dashcast";
        Socket s = WsClient.ouvrir(t.ip, t.port, true, 20000);
        try {
            DataInputStream in = new DataInputStream(s.getInputStream()); OutputStream o = s.getOutputStream();
            dire(o, "receiver-0", co, "{\"type\":\"CONNECT\"}");
            dire(o, "receiver-0", re, "{\"type\":\"LAUNCH\",\"appId\":\"" + DASHCAST + "\",\"requestId\":1}");
            long fin = System.currentTimeMillis() + 30000; String ici = null;
            while (ici == null) {
                if (System.currentTimeMillis() > fin) throw new SocketTimeoutException();
                String[] r = ecouter(in);
                if (r[1].equals(ba)) { if (r[2].contains("PING")) dire(o, r[0], ba, "{\"type\":\"PONG\"}"); continue; }
                if (r[2].contains("LAUNCH_ERROR")) throw new IOException("refus");
                int i = r[2].indexOf("\"" + DASHCAST + "\"");
                if (r[1].equals(re) && i > 0 && r[2].contains(da)) ici = champ(r[2].substring(i), "transportId");
            }
            dire(o, ici, co, "{\"type\":\"CONNECT\"}");
            dire(o, ici, da, "{\"url\":\"" + url + "\",\"force\":false,\"reload\":false,\"reload_time\":0}");
            Thread.sleep(2500);
        } finally { s.close(); }
    }
}
