package co.mibolsillo.local;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Base64;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONObject;

public final class MainActivity extends Activity {
    private static final String HOST = "appassets.androidplatform.net";
    private static final String HOME_URL = "https://" + HOST + "/index.html";
    private static final String WEB_URL = "https://odanielgomez.github.io/MiBolsillo/";
    private static final String CONTENT_POLICY = "default-src 'none'; "
            + "script-src 'self' 'unsafe-inline'; style-src 'self' 'unsafe-inline'; "
            + "img-src 'self' blob: data:; manifest-src 'self'; base-uri 'none'; "
            + "form-action 'none'; frame-ancestors 'none'";
    private static final int OPEN_BACKUP = 10;
    private static final int SAVE_BACKUP = 11;
    private static final int BACKUP_LIMIT = 16 * 1024 * 1024;
    private static final int RECEIPT_LIMIT = 4 * 1024 * 1024;
    private static final byte[] PNG_HEADER = {(byte) 137, 80, 78, 71, 13, 10, 26, 10};
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private WebView webView;
    private File pendingBackup;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        String savedBackup = state == null ? null : state.getString("pendingBackup");
        if (savedBackup != null && savedBackup.matches("backup-[a-zA-Z0-9]+\\.json")) {
            pendingBackup = new File(getCacheDir(), savedBackup);
        }

        webView = new WebView(this);
        webView.setBackgroundColor(Color.rgb(242, 250, 246));
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        webView.addJavascriptInterface(new AndroidFiles(), "AndroidFiles");
        webView.setWebViewClient(new LocalPages());
        webView.setWebChromeClient(new WebChromeClient());

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(242, 250, 246));
        root.addView(webView, new FrameLayout.LayoutParams(-1, -1));
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                Insets space = insets.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                view.setPadding(space.left, space.top, space.right, space.bottom);
            } else {
                view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                        insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            }
            return WindowInsets.CONSUMED;
        });
        setContentView(root);
        webView.loadUrl(HOME_URL);
    }

    private final class LocalPages extends WebViewClient {
        @Override
        public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
            Uri url = request.getUrl();
            String mime = assetType(url.getPath());
            if (!"GET".equals(request.getMethod()) || !"https".equals(url.getScheme())
                    || !HOST.equals(url.getAuthority()) || mime == null) return missingAsset();

            try {
                InputStream content = getAssets().open(url.getPath().substring(1));
                Map<String, String> headers = new HashMap<>();
                headers.put("Content-Security-Policy", CONTENT_POLICY);
                headers.put("X-Content-Type-Options", "nosniff");
                headers.put("Cache-Control", "no-store");
                return new WebResourceResponse(mime, mime.equals("image/png") ? null : "UTF-8",
                        200, "OK", headers, content);
            } catch (IOException error) {
                return missingAsset();
            }
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            if (!request.isForMainFrame()) return true;
            Uri url = request.getUrl();
            if (HOME_URL.equals(url.toString())) return false;
            if (request.hasGesture() && WEB_URL.equals(url.toString())) {
                launch(new Intent(Intent.ACTION_VIEW, url), "No hay un navegador disponible.");
            } else if ("mailto".equals(url.getScheme())) {
                Intent mail = new Intent(Intent.ACTION_SENDTO, url);
                launch(mail, "No hay una aplicación de correo disponible.");
            }
            return true;
        }

        @Override
        public void onReceivedError(WebView view, WebResourceRequest request,
                android.webkit.WebResourceError error) {
            if (request.isForMainFrame()) {
                new AlertDialog.Builder(MainActivity.this)
                        .setMessage("No se pudo abrir Mi Bolsillo. Revisa Android System WebView.")
                        .setPositiveButton("Reintentar", (dialog, button) -> view.loadUrl(HOME_URL))
                        .setNegativeButton("Cerrar", (dialog, button) -> finish())
                        .show();
            }
        }
    }

    private static String assetType(String path) {
        if (path == null) return null;
        switch (path) {
            case "/index.html": return "text/html";
            case "/style.css":
            case "/sidebar-icon.css": return "text/css";
            case "/app.js":
            case "/account-form-fix.js":
            case "/android.js": return "text/javascript";
            case "/assets/wallet-icon.png":
            case "/assets/wallet-welcome.png": return "image/png";
            case "/manifest.webmanifest": return "application/manifest+json";
            default: return null;
        }
    }

    private static WebResourceResponse missingAsset() {
        return new WebResourceResponse("text/plain", "UTF-8", 404, "Not Found",
                null, new ByteArrayInputStream(new byte[0]));
    }

    private final class AndroidFiles {
        @JavascriptInterface
        public void openBackup() {
            runOnUiThread(() -> {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("*/*");
                try {
                    startActivityForResult(intent, OPEN_BACKUP);
                } catch (ActivityNotFoundException error) {
                    notifyUser("No hay un selector de archivos disponible.");
                }
            });
        }

        @JavascriptInterface
        public void saveBackup(String name, String json) {
            if (name == null || !name.matches("mi-bolsillo-copia-[0-9]{4}-[0-9]{2}-[0-9]{2}\\.json")
                    || json == null || json.length() > BACKUP_LIMIT) {
                notifyUser("La copia supera el límite o tiene un formato inválido.");
                return;
            }

            io.execute(() -> {
                byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
                if (bytes.length > BACKUP_LIMIT) {
                    notifyUser("La copia supera el límite de 16 MB.");
                    return;
                }
                try {
                    File file = File.createTempFile("backup-", ".json", getCacheDir());
                    try (FileOutputStream output = new FileOutputStream(file)) {
                        output.write(bytes);
                    } catch (IOException error) {
                        file.delete();
                        throw error;
                    }
                    runOnUiThread(() -> chooseBackupDestination(name, file));
                } catch (IOException error) {
                    notifyUser("No fue posible preparar la copia de seguridad.");
                }
            });
        }

        @JavascriptInterface
        public void shareReceipt(String name, String base64) {
            if (name == null || !name.matches(ReceiptProvider.NAME_PATTERN) || base64 == null
                    || base64.length() > (RECEIPT_LIMIT * 4 / 3) + 4) {
                notifyUser("No fue posible compartir el comprobante.");
                return;
            }

            io.execute(() -> {
                try {
                    byte[] png = Base64.decode(base64, Base64.DEFAULT);
                    if (png.length > RECEIPT_LIMIT || png.length < PNG_HEADER.length
                            || !Arrays.equals(PNG_HEADER, Arrays.copyOf(png, PNG_HEADER.length))) {
                        throw new IOException("Invalid PNG");
                    }
                    Uri uri = saveReceipt(name, png);
                    runOnUiThread(() -> {
                        Intent send = new Intent(Intent.ACTION_SEND).setType("image/png")
                                .putExtra(Intent.EXTRA_STREAM, uri)
                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        send.setClipData(ClipData.newRawUri(name, uri));
                        launch(Intent.createChooser(send, "Compartir comprobante"),
                                "No hay aplicaciones disponibles para compartir.");
                    });
                } catch (IOException | IllegalArgumentException error) {
                    notifyUser("No fue posible compartir el comprobante.");
                }
            });
        }

        @JavascriptInterface
        public void copyText(String text) {
            if (text == null || text.length() > 65536) return;
            runOnUiThread(() -> {
                ClipboardManager clipboard = getSystemService(ClipboardManager.class);
                clipboard.setPrimaryClip(ClipData.newPlainText("Mi Bolsillo", text));
                if (Build.VERSION.SDK_INT < 33) notifyUser("Comprobante copiado.");
            });
        }
    }

    private Uri saveReceipt(String name, byte[] png) throws IOException {
        File root = new File(getCacheDir(), ReceiptProvider.DIRECTORY);
        File[] directories = root.listFiles();
        long cutoff = System.currentTimeMillis() - 86400000L;
        if (directories != null) {
            for (File directory : directories) {
                if (directory.lastModified() >= cutoff) continue;
                File[] files = directory.listFiles();
                if (files != null) for (File file : files) file.delete();
                directory.delete();
            }
        }
        String id = UUID.randomUUID().toString();
        File directory = new File(root, id);
        if (!directory.mkdirs()) throw new IOException("Cannot create receipt directory");
        try (FileOutputStream output = new FileOutputStream(new File(directory, name))) {
            output.write(png);
        }
        return new Uri.Builder().scheme("content").authority(ReceiptProvider.AUTHORITY)
                .appendPath(id).appendPath(name).build();
    }

    private void chooseBackupDestination(String name, File file) {
        if (isFinishing() || isDestroyed() || pendingBackup != null) {
            file.delete();
            return;
        }
        pendingBackup = file;
        Intent create = new Intent(Intent.ACTION_CREATE_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType("application/json")
                .putExtra(Intent.EXTRA_TITLE, name);
        try {
            startActivityForResult(create, SAVE_BACKUP);
        } catch (ActivityNotFoundException error) {
            pendingBackup = null;
            file.delete();
            notifyUser("No hay un selector de archivos disponible.");
        }
    }

    @Override
    protected void onActivityResult(int request, int result, Intent response) {
        super.onActivityResult(request, result, response);
        Uri uri = result == RESULT_OK && response != null ? response.getData() : null;
        if (uri != null && !"content".equals(uri.getScheme())) uri = null;
        if (request == OPEN_BACKUP && uri != null) {
            readBackup(uri);
        } else if (request == SAVE_BACKUP && pendingBackup != null) {
            File file = pendingBackup;
            pendingBackup = null;
            if (uri == null) file.delete();
            else writeBackup(uri, file);
        }
    }

    private void readBackup(Uri uri) {
        io.execute(() -> {
            try (InputStream input = getContentResolver().openInputStream(uri);
                    ByteArrayOutputStream backup = new ByteArrayOutputStream()) {
                if (input == null) throw new IOException("Cannot open backup");
                byte[] buffer = new byte[16384];
                int count;
                while ((count = input.read(buffer)) != -1) {
                    if (backup.size() + count > BACKUP_LIMIT) {
                        notifyUser("La copia supera el límite de 16 MB.");
                        return;
                    }
                    backup.write(buffer, 0, count);
                }
                String json = new String(backup.toByteArray(), StandardCharsets.UTF_8);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        webView.evaluateJavascript("restoreAndroidBackup(" + JSONObject.quote(json)
                                + ")", null);
                    }
                });
            } catch (IOException | SecurityException error) {
                notifyUser("No fue posible leer la copia de seguridad.");
            }
        });
    }

    private void writeBackup(Uri uri, File file) {
        io.execute(() -> {
            try (OutputStream output = getContentResolver().openOutputStream(uri, "wt")) {
                if (output == null) throw new IOException("Cannot open backup destination");
                Files.copy(file.toPath(), output);
                notifyUser("Copia guardada.");
            } catch (IOException | SecurityException error) {
                notifyUser("No fue posible guardar la copia.");
            } finally {
                file.delete();
            }
        });
    }

    private void launch(Intent intent, String errorMessage) {
        if (isFinishing() || isDestroyed()) return;
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException error) {
            notifyUser(errorMessage);
        }
    }

    private void notifyUser(String message) {
        runOnUiThread(() -> {
            if (!isFinishing() && !isDestroyed()) {
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        if (pendingBackup != null) state.putString("pendingBackup", pendingBackup.getName());
        super.onSaveInstanceState(state);
    }

    @Override
    public void onBackPressed() {
        webView.evaluateJavascript("Boolean(window.closeAndroidDialog && closeAndroidDialog())",
                closed -> { if (!"true".equals(closed)) finish(); });
    }

    @Override
    protected void onDestroy() {
        ((FrameLayout) webView.getParent()).removeView(webView);
        webView.destroy();
        io.shutdown();
        super.onDestroy();
    }
}
