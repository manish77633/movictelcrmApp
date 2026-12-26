package com.movictel.crm;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.CookieManager;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

public final class MainActivity extends Activity {
    private static final String HOST = "crm.movictel.com";
    private static final int FILE_CHOOSER = 1;
    private WebView crm;
    private ValueCallback<Uri[]> fileSelection;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        crm = new WebView(this);
        setContentView(crm);
        crm.getSettings().setJavaScriptEnabled(true);
        crm.getSettings().setDomStorageEnabled(true);
        crm.getSettings().setAllowFileAccess(false);
        CookieManager.getInstance().setAcceptCookie(true);
        crm.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri url = request.getUrl();
                if ("https".equalsIgnoreCase(url.getScheme())
                        && HOST.equalsIgnoreCase(url.getHost())
                        && (url.getPort() == -1 || url.getPort() == 443)) {
                    return false;
                }
                if (request.isForMainFrame()) {
                    openExternal(url);
                }
                return true;
            }
        });
        crm.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                    FileChooserParams options) {
                if (fileSelection != null) {
                    fileSelection.onReceiveValue(null);
                }
                fileSelection = callback;
                try {
                    startActivityForResult(options.createIntent(), FILE_CHOOSER);
                } catch (ActivityNotFoundException error) {
                    fileSelection = null;
                    callback.onReceiveValue(null);
                }
                return true;
            }
        });
        crm.setDownloadListener((url, agent, disposition, mime, length) -> openExternal(Uri.parse(url)));
        if (state == null || crm.restoreState(state) == null) {
            crm.loadUrl("https://" + HOST + "/workspace");
        }
    }

    private void openExternal(Uri url) {
        String scheme = url.getScheme();
        if (!"https".equalsIgnoreCase(scheme) && !"tel".equalsIgnoreCase(scheme)
                && !"mailto".equalsIgnoreCase(scheme)) {
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, url));
        } catch (ActivityNotFoundException error) {
            Toast.makeText(this, "No app can open this link.", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == FILE_CHOOSER && fileSelection != null) {
            ValueCallback<Uri[]> callback = fileSelection;
            fileSelection = null;
            callback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result, data));
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        crm.saveState(state);
        super.onSaveInstanceState(state);
    }

    @Override
    public void onBackPressed() {
        if (crm.canGoBack()) {
            crm.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
