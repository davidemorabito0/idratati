package it.davidemorabito.r1;

import android.Manifest;
import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.webkit.WebViewAssetLoader;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

/** Una sola schermata: la pagina dell'app (dentro l'APK) in una WebView a tutto schermo, schermo sempre acceso. */
public class Principale extends Activity {
    private static final String BASE = "https://appassets.androidplatform.net/assets/";
    private static final int RICHIESTA_CAMERA = 7;
    private WebView web;
    private PermissionRequest inAttesa;

    @Override
    protected void onCreate(Bundle stato) {
        super.onCreate(stato);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setStatusBarColor(Color.rgb(10, 22, 48));
        getWindow().setNavigationBarColor(Color.rgb(10, 22, 48));

        final WebViewAssetLoader caricatore = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        web = new WebView(this);
        web.setBackgroundColor(Color.rgb(10, 22, 48));
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setSupportMultipleWindows(false);
        s.setTextZoom(100);
        s.setUserAgentString(s.getUserAgentString() + " ScrivaniaR1/1.0");

        web.addJavascriptInterface(new Ponte(), "R1Nativo");

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                return caricatore.shouldInterceptRequest(r.getUrl());
            }
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if ("appassets.androidplatform.net".equals(u.getHost())) return false;
                apriFuori(u);
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(final PermissionRequest richiesta) {
                runOnUiThread(() -> {
                    if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                        richiesta.grant(richiesta.getResources());
                    } else {
                        inAttesa = richiesta;
                        requestPermissions(new String[]{Manifest.permission.CAMERA}, RICHIESTA_CAMERA);
                    }
                });
            }
        });

        setContentView(web);
        web.setFocusable(true);
        web.setFocusableInTouchMode(true);
        web.requestFocus(View.FOCUS_DOWN);
        if (stato != null) web.restoreState(stato);
        else web.loadUrl(BASE + BuildConfig.PAGINA);
    }

    private void apriFuori(Uri u) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, u)); }
        catch (Exception e) { Toast.makeText(this, "Nessuna app per aprire il link", Toast.LENGTH_SHORT).show(); }
    }

    @Override
    public void onRequestPermissionsResult(int codice, String[] permessi, int[] esiti) {
        super.onRequestPermissionsResult(codice, permessi, esiti);
        if (codice == RICHIESTA_CAMERA && inAttesa != null) {
            if (esiti.length > 0 && esiti[0] == PackageManager.PERMISSION_GRANTED) inAttesa.grant(inAttesa.getResources());
            else inAttesa.deny();
            inAttesa = null;
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        // il tasto laterale dell'R1 a volte arriva come tasto fotocamera o "push to talk": lo giro alla pagina come Invio
        int k = e.getKeyCode();
        if (k == KeyEvent.KEYCODE_CAMERA || k == KeyEvent.KEYCODE_HEADSETHOOK || k == KeyEvent.KEYCODE_BUTTON_A || k == KeyEvent.KEYCODE_DPAD_CENTER) {
            if (e.getAction() == KeyEvent.ACTION_UP) web.evaluateJavascript("window.R1&&R1.premi&&R1.premi()", null);
            return true;
        }
        return super.dispatchKeyEvent(e);
    }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript("(window.R1&&R1.indietroNativo)?R1.indietroNativo():false", valore -> {
            if (!"true".equals(valore)) {
                if (web.canGoBack()) web.goBack(); else Principale.super.onBackPressed();
            }
        });
    }

    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); web.saveState(b); }
    @Override protected void onPause() { super.onPause(); web.onPause(); }
    @Override protected void onResume() { super.onResume(); web.onResume(); }

    /** Funzioni che la pagina chiama con window.R1Nativo.* */
    private class Ponte {
        @JavascriptInterface
        public String salva(String nome, String base64, String mime) {
            try {
                byte[] dati = Base64.decode(base64, Base64.DEFAULT);
                if (Build.VERSION.SDK_INT >= 29) {
                    ContentValues cv = new ContentValues();
                    cv.put(MediaStore.MediaColumns.DISPLAY_NAME, nome);
                    cv.put(MediaStore.MediaColumns.MIME_TYPE, mime);
                    cv.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                    Uri u = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                    if (u == null) return "errore";
                    try (OutputStream o = getContentResolver().openOutputStream(u)) { o.write(dati); }
                } else {
                    File d = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                    d.mkdirs();
                    try (FileOutputStream o = new FileOutputStream(new File(d, nome))) { o.write(dati); }
                }
                return "ok";
            } catch (Exception e) { return "errore: " + e.getMessage(); }
        }

        @JavascriptInterface
        public String condividi(String nome, String base64, String mime) {
            try {
                File cartella = new File(getCacheDir(), "condivisi");
                cartella.mkdirs();
                File[] vecchi = cartella.listFiles();
                if (vecchi != null) for (File f : vecchi) f.delete();
                File f = new File(cartella, nome.replaceAll("[\\\\/:*?\"<>|]", "_"));
                try (FileOutputStream o = new FileOutputStream(f)) { o.write(Base64.decode(base64, Base64.DEFAULT)); }
                Uri u = Uri.parse("content://" + getPackageName() + ".file/" + Uri.encode(f.getName()));
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType(mime);
                i.putExtra(Intent.EXTRA_STREAM, u);
                i.putExtra(Intent.EXTRA_SUBJECT, nome);
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                runOnUiThread(() -> startActivity(Intent.createChooser(i, nome)));
                return "ok";
            } catch (Exception e) { return "errore: " + e.getMessage(); }
        }

        @JavascriptInterface
        public void vibra(int ms) {
            Vibrator v = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (v == null) return;
            if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createOneShot(Math.max(10, ms), VibrationEffect.DEFAULT_AMPLITUDE));
        }

        @JavascriptInterface
        public void apri(String url) { apriFuori(Uri.parse(url)); }

        @JavascriptInterface
        public void avviso(String testo) { runOnUiThread(() -> Toast.makeText(Principale.this, testo, Toast.LENGTH_SHORT).show()); }
    }
}
