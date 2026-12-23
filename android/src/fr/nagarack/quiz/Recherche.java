package fr.nagarack.quiz;

import android.content.Context;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import java.io.InputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/** Cherche les télés du Wi-Fi pendant quelques secondes. */
final class Recherche {
    interface Trouve { void tele(Tele t); }
    private final NsdManager nsd; private final Trouve sortie; private final Set<String> vues = new HashSet<String>();
    private final ArrayDeque<NsdServiceInfo> file = new ArrayDeque<NsdServiceInfo>();
    private boolean occupe; private volatile boolean fini; private NsdManager.DiscoveryListener ecoute;

    Recherche(Context c, Trouve t) { nsd = (NsdManager) c.getSystemService(Context.NSD_SERVICE); sortie = t; }

    private void ajouter(Tele t) { synchronized (vues) { if (fini || !vues.add(t.cle())) return; } sortie.tele(t); }

    void demarrer() {
        new Thread() { @Override public void run() { ssdp(); } }.start();
        ecoute = new NsdManager.DiscoveryListener() {
            public void onDiscoveryStarted(String s) {}
            public void onDiscoveryStopped(String s) {}
            public void onStartDiscoveryFailed(String s, int e) {}
            public void onStopDiscoveryFailed(String s, int e) {}
            public void onServiceLost(NsdServiceInfo i) {}
            public void onServiceFound(NsdServiceInfo i) { synchronized (file) { file.add(i); } suivant(); }
        };
        try { nsd.discoverServices("_googlecast._tcp", NsdManager.PROTOCOL_DNS_SD, ecoute); } catch (Exception e) { ecoute = null; }
    }

    private void suivant() {
        NsdServiceInfo i;
        synchronized (file) { if (occupe || fini) return; i = file.poll(); if (i == null) return; occupe = true; }
        try {
            nsd.resolveService(i, new NsdManager.ResolveListener() {
                public void onResolveFailed(NsdServiceInfo x, int e) { libre(); }
                public void onServiceResolved(NsdServiceInfo x) {
                    byte[] n = x.getAttributes().get("fn");
                    if (x.getHost() != null) ajouter(new Tele(Tele.CAST, x.getHost().getHostAddress(), x.getPort(), n == null ? "Chromecast" : new String(n)));
                    libre();
                }
            });
        } catch (Exception e) { libre(); }
    }
    private void libre() { synchronized (file) { occupe = false; } suivant(); }

    void arreter() {
        synchronized (vues) { fini = true; }
        if (ecoute != null) try { nsd.stopServiceDiscovery(ecoute); } catch (Exception e) { /* deja arretee */ }
        ecoute = null;
    }

    private void ssdp() {
        String[] types = {"urn:samsung.com:device:RemoteControlReceiver:1", "urn:lge-com:service:webos-second-screen:1", "urn:dial-multiscreen-org:service:dial:1"};
        try {
            DatagramSocket s = new DatagramSocket(); s.setSoTimeout(1200);
            InetAddress g = InetAddress.getByName("239.255.255.250"); final Set<String> ips = new HashSet<String>();
            for (int tour = 0; tour < 6 && !fini; tour++) {
                for (String t : types) {
                    byte[] d = ("M-SEARCH * HTTP/1.1\r\nHOST: 239.255.255.250:1900\r\nMAN: \"ssdp:discover\"\r\nMX: 1\r\nST: " + t + "\r\n\r\n").getBytes("UTF-8");
                    s.send(new DatagramPacket(d, d.length, g, 1900));
                }
                long fin = System.currentTimeMillis() + 2000;
                while (System.currentTimeMillis() < fin && !fini) {
                    DatagramPacket p = new DatagramPacket(new byte[2048], 2048);
                    try { s.receive(p); } catch (SocketTimeoutException e) { continue; }
                    final String ip = p.getAddress().getHostAddress(), r = new String(p.getData(), 0, p.getLength(), "UTF-8");
                    final boolean lg = r.contains("webos-second-screen") || r.contains("WebOS");
                    if (ips.add(ip + lg)) new Thread() { @Override public void run() { identifier(ip, lg); } }.start();
                }
            }
            s.close();
        } catch (Exception e) { /* pas de Wi-Fi */ }
    }

    private void identifier(String ip, boolean lg) {
        if (lg) { ajouter(new Tele(Tele.LG, ip, 3001, "Télé LG")); return; }
        try {
            String j = lirePage(ip, 8001, "/api/v2/");
            if (!j.contains("Samsung")) return;
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"name\"\\s*:\\s*\"([^\"]+)\"").matcher(j);
            ajouter(new Tele(Tele.SAMSUNG, ip, 8002, m.find() ? m.group(1) : "Télé Samsung"));
        } catch (Exception e) { /* autre appareil */ }
    }

    private static String lirePage(String ip, int port, String chemin) throws Exception {
        Socket s = new Socket();
        try {
            s.connect(new InetSocketAddress(ip, port), 2500); s.setSoTimeout(3000);
            s.getOutputStream().write(("GET " + chemin + " HTTP/1.1\r\nHost: " + ip + ":" + port + "\r\nConnection: close\r\n\r\n").getBytes("UTF-8"));
            InputStream in = s.getInputStream(); java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream(); byte[] t = new byte[4096]; int n;
            try { while ((n = in.read(t)) > 0 && b.size() < 65536) b.write(t, 0, n); } catch (SocketTimeoutException e) { /* page deja lue */ }
            return b.toString("UTF-8");
        } finally { s.close(); }
    }
}
