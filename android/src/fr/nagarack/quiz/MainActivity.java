package fr.nagarack.quiz;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.WindowManager;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

/** Affiche le quiz en ligne et ouvre les autres liens (Spotify) dans leur appli. */
public class MainActivity extends Activity {
    static final String SITE = "https://nagarack.github.io/quiz/";
    static final int FICHIER = 1;
    WebView web;
    ValueCallback<Uri[]> choix;

    @Override protected void onCreate(Bundle etat) {
        super.onCreate(etat);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        web = new WebView(this);
        web.setBackgroundColor(0xFFFFCF1A);
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        s.setUserAgentString(s.getUserAgentString() + " QuizApp/1");
        web.setWebViewClient(new WebViewClient() {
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
                try { startActivityForResult(i, FICHIER); }
                catch (Exception e) { choix = null; return false; }
                return true;
            }
        });
        if (etat == null || web.restoreState(etat) == null) web.loadUrl(SITE);
    }

    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); web.saveState(b); }

    @Override protected void onActivityResult(int code, int res, Intent d) {
        if (code != FICHIER || choix == null) return;
        choix.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, d));
        choix = null;
    }

    @Override public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else moveTaskToBack(true);
    }

    @Override protected void onDestroy() { web.destroy(); super.onDestroy(); }
}
