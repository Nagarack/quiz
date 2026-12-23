package fr.nagarack.quiz;

import android.app.Presentation;
import android.content.Context;
import android.os.Bundle;
import android.view.Display;
import android.view.WindowManager;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/** Deuxième écran (partage d'écran sans fil ou câble) : la télé y voit le quiz, le téléphone garde les commandes. */
final class EcranTele extends Presentation {
    private WebView web; private String url;
    EcranTele(Context c, Display d, String url) { super(c, d); this.url = url; }
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        web = new WebView(getContext());
        web.setBackgroundColor(0xFFFFCF1A);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setMediaPlaybackRequiresUserGesture(false);
        web.getSettings().setUseWideViewPort(true);
        web.setWebViewClient(new WebViewClient());
        setContentView(web); web.loadUrl(url);
    }
    void changer(String u) { if (!u.equals(url)) { url = u; web.loadUrl("about:blank"); web.loadUrl(u); } }
    @Override protected void onStop() { super.onStop(); if (web != null) { web.destroy(); web = null; } }
}
