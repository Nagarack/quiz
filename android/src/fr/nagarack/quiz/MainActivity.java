package fr.nagarack.quiz;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.hardware.display.DisplayManager;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.Display;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Affiche le quiz en ligne et ouvre les autres liens (Spotify) dans leur appli. */
public class MainActivity extends Activity {
    static final String SITE = "https://nagarack.github.io/quiz/";
    static final int FICHIER = 1, PHOTO = 3;
    static final String NOTIF = "android.permission.POST_NOTIFICATIONS";
    WebView web;
    ValueCallback<Uri[]> choix;
    String urlTele;
    EcranTele ecran;
    Recherche recherche;
    DisplayManager ecrans;

    @Override protected void onCreate(Bundle etat) {
        super.onCreate(etat);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        web = new WebView(this);
        web.setBackgroundColor(0xFFFFCF1A);
        setContentView(web);
        // API 26 : ne pas affaiblir la page quand l'appli n'est plus à l'écran (2 = RENDERER_PRIORITY_IMPORTANT)
        try { WebView.class.getMethod("setRendererPriorityPolicy", int.class, boolean.class).invoke(web, 2, false); } catch (Exception e) { /* Android 7 */ }
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        s.setUserAgentString(s.getUserAgentString() + " QuizApp/7");
        web.addJavascriptInterface(new Pont(), "AppTele");
        ecrans = (DisplayManager) getSystemService(Context.DISPLAY_SERVICE);
        ecrans.registerDisplayListener(new DisplayManager.DisplayListener() {
            public void onDisplayAdded(int id) { deuxiemeEcran(); }
            public void onDisplayChanged(int id) {}
            public void onDisplayRemoved(int id) { if (ecran != null && ecran.getDisplay().getDisplayId() == id) { ecran.dismiss(); ecran = null; } }
        }, null);
        web.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                String a = r.getUrl().toString();
                if (!a.startsWith(SITE + "pc/")) return null;
                Map<String, String> t = new HashMap<String, String>();
                t.put("Cache-Control", "no-store");
                try {
                    String m = null, au = null, co = null;
                    for (Map.Entry<String, String> e : r.getRequestHeaders().entrySet()) {
                        if (e.getKey().equalsIgnoreCase("X-Methode")) m = e.getValue();
                        if (e.getKey().equalsIgnoreCase("X-Autorisation")) au = e.getValue();
                        if (e.getKey().equalsIgnoreCase("X-Corps")) co = e.getValue();
                    }
                    String u = new String(Base64.decode(a.substring((SITE + "pc/").length()), Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING), "UTF-8");
                    HttpURLConnection c = Relais.ouvrir(u, m, au, co == null ? null : Base64.decode(co, Base64.NO_WRAP));
                    int n = c.getResponseCode();
                    if (n >= 300 && n < 400) n = 502;
                    InputStream i = n >= 400 ? c.getErrorStream() : c.getInputStream();
                    if (i == null) i = new ByteArrayInputStream(new byte[0]);
                    String y = c.getContentType();
                    return new WebResourceResponse(y == null ? "application/octet-stream" : y.split(";")[0].trim(), "utf-8", n, "PC", t, i);
                } catch (Exception e) {
                    return new WebResourceResponse("text/plain", "utf-8", 504, "PC injoignable", t, new ByteArrayInputStream(new byte[0]));
                }
            }
            @Override public boolean shouldOverrideUrlLoading(WebView v, String adresse) {
                Uri u = Uri.parse(adresse);
                if (adresse.startsWith(SITE)) return false;
                String p = u.getScheme();
                if ("https".equals(p) || "http".equals(p)) {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, u)); }
                    catch (Exception e) { Toast.makeText(MainActivity.this, "Aucune appli ne peut ouvrir ce lien", Toast.LENGTH_LONG).show(); }
                }
                return true;
            }
            @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (r.isForMainFrame()) v.loadDataWithBaseURL(SITE, "<meta name=viewport content='width=device-width'><body style='background:#ffcf1a;font:20px sans-serif;text-align:center;padding:30vh 24px'><h2>Pas de connexion</h2><p>V\u00e9rifiez internet, puis r\u00e9essayez.</p><p><a href='" + SITE + "' style='display:inline-block;background:#17131f;color:#fff;padding:16px 28px;border-radius:12px;text-decoration:none'>R\u00e9essayer</a></p>", "text/html", "utf-8", null);
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (choix != null) choix.onReceiveValue(null);
                choix = cb;
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("audio/*");
                if (p.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE) i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                try { startActivityForResult(i, FICHIER); }
                catch (Exception e) { choix = null; return false; }
                return true;
            }
        });
        if (etat == null || web.restoreState(etat) == null) web.loadUrl(SITE);
    }

    /** Appelé par la page du quiz : « Envoyer sur la télé ». */
    final class Pont {
        /** Portrait du chef : ouvre l'appareil photo, la vignette revient à la page. */
        @JavascriptInterface public void photo() {
            runOnUiThread(new Runnable() { public void run() {
                try { startActivityForResult(new Intent(MediaStore.ACTION_IMAGE_CAPTURE).putExtra("android.intent.extras.CAMERA_FACING", 1), PHOTO); }
                catch (Exception e) { dire("Aucun appareil photo disponible"); }
            } });
        }
        /** La partie commence ou finit : on la garde active même si l'appli passe en arrière-plan. */
        @JavascriptInterface public void partie(final boolean enCours) {
            runOnUiThread(new Runnable() { public void run() {
                Intent i = new Intent(MainActivity.this, PartieService.class);
                if (!enCours) { stopService(i); return; }
                if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(NOTIF) != PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{NOTIF}, 2);
                PartieService.lancer(MainActivity.this, i);
            } });
        }
        @JavascriptInterface public void envoyer(final String code) {
            if (code == null || !code.matches("[A-Z0-9]{6}")) return;
            runOnUiThread(new Runnable() { public void run() { urlTele = SITE + "#tv" + code; if (deuxiemeEcran()) return;
                Tele t = derniere(); if (t != null) MainActivity.this.envoyer(t); else choisirTele(); } });
        }
    }

    void dire(String t) { if (!isFinishing()) Toast.makeText(this, t, Toast.LENGTH_LONG).show(); }

    /** Affiche le quiz sur un écran déjà relié au téléphone. */
    boolean deuxiemeEcran() {
        if (urlTele == null || isFinishing()) return false;
        if (ecran != null && ecran.isShowing()) { ecran.changer(urlTele); return true; }
        Display[] d = ecrans.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION);
        if (d.length == 0) return false;
        try { ecran = new EcranTele(this, d[0], urlTele); ecran.show(); dire("Le quiz est sur la télé"); return true; }
        catch (WindowManager.InvalidDisplayException e) { ecran = null; return false; }
    }

    /** La télé utilisée la dernière fois : on y retourne en un seul geste. */
    Tele derniere() {
        String[] v = getSharedPreferences("teles", 0).getString("derniere", "").split("\\|", 4);
        try { return new Tele(Integer.parseInt(v[0]), v[1], Integer.parseInt(v[2]), v[3]); } catch (Exception e) { return null; }
    }

    void choisirTele() {
        if (recherche != null) recherche.arreter();
        final List<Tele> teles = new ArrayList<Tele>();
        final ArrayAdapter<String> noms = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1);
        final String autre = "Autre télé : partager l'écran";
        noms.add(autre);
        final AlertDialog d = new AlertDialog.Builder(this).setTitle("Recherche des télés du Wi-Fi…")
            .setAdapter(noms, new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface x, int i) { if (i < teles.size()) envoyer(teles.get(i)); else partager(); }
            }).setNegativeButton("Annuler", null).create();
        final Recherche r = new Recherche(this, new Recherche.Trouve() {
            public void tele(final Tele t) { runOnUiThread(new Runnable() { public void run() {
                if (!d.isShowing()) return;
                d.setTitle("Choisissez la télé"); noms.insert(t.nom, teles.size()); teles.add(t);
            } }); }
        });
        recherche = r;
        d.setOnDismissListener(new DialogInterface.OnDismissListener() { public void onDismiss(DialogInterface x) { r.arreter(); } });
        d.show(); r.demarrer();
        web.postDelayed(new Runnable() { public void run() { if (d.isShowing() && teles.isEmpty()) d.setTitle("Aucune télé trouvée"); } }, 9000);
    }

    void envoyer(final Tele t) {
        final String url = urlTele; final SharedPreferences p = getSharedPreferences("teles", 0);
        final AlertDialog d = new AlertDialog.Builder(this).setTitle("Envoi vers " + t.nom)
            .setMessage(t.type == Tele.CAST ? "Le quiz s'ouvre sur la télé…" : "Si la télé demande une autorisation, acceptez-la avec sa télécommande.").setNegativeButton("Masquer", null)
            .setNeutralButton("Autre télé", new DialogInterface.OnClickListener() { public void onClick(DialogInterface x, int i) { choisirTele(); } }).show();
        new Thread() { @Override public void run() {
            String bilan; boolean ok = false;
            try {
                InputStream f = getAssets().open("lg.json"); java.util.Scanner lu = new java.util.Scanner(f, "UTF-8").useDelimiter("\\A"); String lg = lu.next(); lu.close();
                Envoi.ouvrir(t, url, lg, new Envoi.Memoire() {
                    public String lire(String c) { return p.getString(c, null); }
                    public void ecrire(String c, String v) { p.edit().putString(c, v).apply(); }
                });
                ok = true; p.edit().putString("derniere", t.type + "|" + t.ip + "|" + t.port + "|" + t.nom).apply(); bilan = "Demande envoyée. Si rien ne s'affiche sur la télé, touchez « Autre télé ».";
            } catch (SocketTimeoutException e) { bilan = "La télé n'a pas répondu. Elle est peut-être éteinte, ou attend votre accord. Touchez « Autre télé » pour chercher à nouveau."; }
            catch (Exception e) { bilan = "Envoi refusé. Touchez « Autre télé » pour chercher à nouveau ou partager l'écran."; }
            final String b = bilan; final boolean bon = ok;
            if (!ok) p.edit().remove("derniere").apply();
            runOnUiThread(new Runnable() { public void run() { if (isFinishing()) return; if (d.isShowing()) { d.setTitle(bon ? t.nom : "Envoi impossible"); d.setMessage(b); } else dire(b); } });
        } }.start();
    }

    /** Miracast, Smart View ou Google Cast : Android ouvre son propre choix de télé. */
    void partager() {
        String[] a = {"com.samsung.wfd.LAUNCH_WFD_PICKER_DLG", "android.settings.CAST_SETTINGS", "android.settings.WIFI_DISPLAY_SETTINGS"};
        for (String x : a) try { startActivity(new Intent(x)); dire("Choisissez la télé, puis revenez au quiz"); return; } catch (Exception e) { /* suivant */ }
        dire("Ouvrez le partage d'écran depuis les réglages rapides du téléphone");
    }

    @Override protected void onResume() { super.onResume(); deuxiemeEcran(); }

    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); web.saveState(b); }

    @Override protected void onActivityResult(int code, int res, Intent d) {
        if (code == PHOTO) {
            Object b = res == RESULT_OK && d != null && d.getExtras() != null ? d.getExtras().get("data") : null;
            if (b instanceof Bitmap) {
                java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
                ((Bitmap) b).compress(Bitmap.CompressFormat.JPEG, 90, o);
                web.evaluateJavascript("window.__photo&&__photo('data:image/jpeg;base64," + Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP) + "')", null);
            }
            return;
        }
        if (code != FICHIER || choix == null) return;
        Uri[] u = WebChromeClient.FileChooserParams.parseResult(res, d);
        if (res == RESULT_OK && d != null && d.getClipData() != null) {
            u = new Uri[d.getClipData().getItemCount()];
            for (int i = 0; i < u.length; i++) u[i] = d.getClipData().getItemAt(i).getUri();
        }
        choix.onReceiveValue(u);
        choix = null;
    }

    @Override public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else moveTaskToBack(true);
    }

    @Override protected void onDestroy() { stopService(new Intent(this, PartieService.class)); if (recherche != null) recherche.arreter(); if (ecran != null) ecran.dismiss(); web.destroy(); super.onDestroy(); }
}
