package id.kasir.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;
import android.text.InputType;
import android.view.KeyEvent;
import android.webkit.CookieManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;

/**
 * Pembungkus Kasir: membuka server Kasir di komputer toko dan menyimpan salinan halaman Kasir
 * (/kasir...) serta file /static/ agar halaman kasir tetap terbuka saat HP tidak tersambung.
 * Transaksi offline diantrekan oleh offline.js di dalam halaman (IndexedDB), bukan oleh aplikasi ini.
 */
public class MainActivity extends Activity {
    private WebView web;
    private String server;              // contoh: http://192.168.1.5:5000
    private File cacheDir2;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        cacheDir2 = new File(getFilesDir(), "salinan");
        cacheDir2.mkdirs();
        web = new WebView(this);
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);        // IndexedDB/localStorage untuk antrean offline
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        CookieManager.getInstance().setAcceptCookie(true);
        web.setWebViewClient(new Klien());
        server = getSharedPreferences("kasir", MODE_PRIVATE).getString("server", "");
        if (server.isEmpty()) tanyaAlamat(); else buka();
    }

    private String mode() { return getSharedPreferences("kasir", MODE_PRIVATE).getString("mode", "penuh"); }
    private boolean penuh() { return "penuh".equals(mode()); }
    private String awal() { return penuh() ? "/" : "klasik".equals(mode()) ? "/kasir" : "/kasir/touch"; }
    private void buka() { web.loadUrl(server + awal()); }

    /** Hanya halaman kasir (dan yang dibutuhkannya) yang boleh dibuka; menu lain (laporan, stok, keuangan, dst.) diblokir. */
    private static boolean diizinkan(String p) {
        if (p == null || p.isEmpty()) return true;
        if (p.equals("/kasir") || p.startsWith("/kasir/")) return true;
        if (p.equals("/masuk") || p.equals("/keluar") || p.equals("/logo") || p.startsWith("/logo-kanal/")) return true;
        if (p.startsWith("/static/") || p.startsWith("/offline/") || p.equals("/sw.js") || p.equals("/manifest.webmanifest")) return true;
        if (p.equals("/pelanggan/cari")) return true;
        return p.matches("/penjualan/\\d+");            // nota/struk setelah transaksi
    }

    private void menuAplikasi() {
        final String[] pil = {"Ganti alamat server", "Mode: Kasir Sentuh saja", "Mode: Kasir Klasik saja", "Mode: Aplikasi lengkap", "Tutup aplikasi"};
        new AlertDialog.Builder(this).setTitle("Menu aplikasi kasir").setItems(pil, (d, i) -> {
            if (i == 0) tanyaAlamat();
            else if (i >= 1 && i <= 3) {
                getSharedPreferences("kasir", MODE_PRIVATE).edit().putString("mode", i == 1 ? "touch" : i == 2 ? "klasik" : "penuh").apply();
                buka();
            } else finish();
        }).setNegativeButton("Batal", null).show();
    }

    /** Tanpa awalan: alamat IP/port/.local dianggap http (jaringan toko), nama domain dianggap https (VPS). */
    private static String normalisasi(String v) {
        v = v.trim();
        if (!v.matches("(?i)^https?://.*")) {
            String host = v.split("/")[0];
            boolean lokal = host.matches("^[0-9.]+(:\\d+)?$") || host.contains(":") || host.endsWith(".local") || host.startsWith("localhost");
            v = (lokal ? "http://" : "https://") + v;
        }
        while (v.endsWith("/")) v = v.substring(0, v.length() - 1);
        return v;
    }

    /** Sama server bila nama host sama (http dialihkan ke https oleh server tetap diterima dan alamat tersimpan diperbarui). */
    private boolean serverSama(Uri u) {
        if (server.isEmpty() || u.getHost() == null) return false;
        Uri s = Uri.parse(server);
        if (s.getHost() == null || !s.getHost().equalsIgnoreCase(u.getHost())) return false;
        String baru = u.getScheme() + "://" + u.getHost() + (u.getPort() > 0 ? ":" + u.getPort() : "");
        if (!baru.equalsIgnoreCase(server)) {
            server = baru;
            getSharedPreferences("kasir", MODE_PRIVATE).edit().putString("server", server).apply();
        }
        return true;
    }

    private boolean dialogGalat;
    private void galat(String pesan) {
        if (dialogGalat) return;
        dialogGalat = true;
        new AlertDialog.Builder(this).setTitle("Tidak bisa tersambung")
            .setMessage("Alamat: " + server + "\n\n" + pesan + "\n\nPeriksa internet HP dan alamat server.")
            .setPositiveButton("Coba lagi", (d, w) -> { dialogGalat = false; buka(); })
            .setNeutralButton("Ganti alamat", (d, w) -> { dialogGalat = false; tanyaAlamat(); })
            .setOnCancelListener(d -> dialogGalat = false).show();
    }

    private void tanyaAlamat() {
        final EditText in = new EditText(this);
        in.setInputType(InputType.TYPE_TEXT_VARIATION_URI);
        in.setHint("192.168.1.5:5000 atau toko.contoh.com");
        in.setText(server.replace("http://", "").replace("https://", ""));
        new AlertDialog.Builder(this).setTitle("Alamat komputer toko").setMessage("Isi alamat dan port server Kasir.")
            .setView(in).setCancelable(server.length() > 0)
            .setPositiveButton("Simpan", (d, w) -> {
                String v = in.getText().toString().trim();
                if (v.isEmpty()) { tanyaAlamat(); return; }
                server = normalisasi(v);
                getSharedPreferences("kasir", MODE_PRIVATE).edit().putString("server", server).apply();
                buka();
            }).show();
    }

    @Override
    public boolean onKeyDown(int code, KeyEvent e) {
        if (code == KeyEvent.KEYCODE_BACK) {
            if (web.canGoBack()) { web.goBack(); return true; }
            menuAplikasi(); return true;                                    // di halaman awal: tampilkan menu aplikasi
        }
        if (code == KeyEvent.KEYCODE_MENU) { menuAplikasi(); return true; }
        return super.onKeyDown(code, e);
    }

    private boolean adaJaringan() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo n = cm == null ? null : cm.getActiveNetworkInfo();
        return n != null && n.isConnected();
    }

    private static String kunci(String url) {
        try {
            byte[] h = MessageDigest.getInstance("MD5").digest(url.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte x : h) sb.append(String.format("%02x", x));
            return sb.toString();
        } catch (Exception e) { return "x" + url.hashCode(); }
    }

    /** Hanya GET halaman kasir dan file statis yang disalin. Semua lainnya (login, kirim transaksi) ditangani WebView sendiri. */
    private boolean bolehDisalin(Uri_ u) {
        if (!"GET".equals(u.method)) return false;
        String p = u.path;
        return p.equals("/kasir") || p.startsWith("/kasir/") && !p.startsWith("/kasir/setujui") || p.startsWith("/static/") || p.startsWith("/offline/katalog");
    }

    private static class Uri_ { String method, path, url; }

    private class Klien extends WebViewClient {
        @Override
        public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
            Uri u = r.getUrl();
            if (!serverSama(u)) {
                Toast.makeText(MainActivity.this, "Alamat di luar server kasir diblokir.", Toast.LENGTH_SHORT).show();
                return true;
            }
            String p = u.getPath();
            if (penuh()) return false;                                                       // mode lengkap: semua halaman boleh
            if (p == null || p.equals("/")) { v.loadUrl(server + awal()); return true; }   // tombol "Menu" kembali ke kasir
            if (!diizinkan(p)) {
                Toast.makeText(MainActivity.this, "Aplikasi ini hanya untuk kasir.", Toast.LENGTH_SHORT).show();
                return true;
            }
            return false;
        }

        @Override
        public void onReceivedError(WebView v, WebResourceRequest r, android.webkit.WebResourceError e) {
            if (r.isForMainFrame()) galat(String.valueOf(e.getDescription()));
        }

        @Override
        public void onReceivedHttpError(WebView v, WebResourceRequest r, WebResourceResponse e) {
            if (r.isForMainFrame() && e.getStatusCode() >= 500) galat("Server membalas kesalahan " + e.getStatusCode() + ".");
        }

        @Override
        public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
            try {
                if (server.isEmpty() || !r.getUrl().toString().startsWith(server)) return null;
                Uri_ u = new Uri_();
                u.method = r.getMethod(); u.path = r.getUrl().getPath(); u.url = r.getUrl().toString();
                if (!bolehDisalin(u)) return null;
                File f = new File(cacheDir2, kunci(u.url));
                File m = new File(cacheDir2, kunci(u.url) + ".mime");
                if (adaJaringan()) {
                    try {
                        HttpURLConnection c = (HttpURLConnection) new URL(u.url).openConnection();
                        c.setInstanceFollowRedirects(false);
                        c.setConnectTimeout(4000); c.setReadTimeout(8000);
                        String ck = CookieManager.getInstance().getCookie(u.url);
                        if (ck != null) c.setRequestProperty("Cookie", ck);
                        c.setRequestProperty("User-Agent", r.getRequestHeaders().get("User-Agent"));
                        if (c.getResponseCode() == 200) {
                            ByteArrayOutputStream o = new ByteArrayOutputStream();
                            InputStream in = c.getInputStream(); byte[] buf = new byte[8192]; int n;
                            while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
                            in.close();
                            String ct = c.getContentType() == null ? "text/html" : c.getContentType();
                            String mime = ct.split(";")[0].trim();
                            try (FileOutputStream a = new FileOutputStream(f)) { a.write(o.toByteArray()); }
                            try (FileOutputStream a = new FileOutputStream(m)) { a.write(mime.getBytes("UTF-8")); }
                            return new WebResourceResponse(mime, "UTF-8", new ByteArrayInputStream(o.toByteArray()));
                        }
                        return null;     // 302 (belum masuk) dan lainnya: biarkan WebView menanganinya
                    } catch (Exception gagal) { /* jatuh ke salinan di bawah */ }
                }
                if (f.exists() && m.exists()) {
                    byte[] mb = new byte[(int) m.length()];
                    try (FileInputStream a = new FileInputStream(m)) { a.read(mb); }
                    return new WebResourceResponse(new String(mb, "UTF-8"), "UTF-8", new FileInputStream(f));
                }
            } catch (Exception e) { /* abaikan */ }
            return null;
        }
    }
}
