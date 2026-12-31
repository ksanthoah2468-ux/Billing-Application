package com.martbilling.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.print.PrintAttributes;
import android.print.PrintManager;
import android.webkit.*;
import android.widget.Toast;
import java.io.OutputStream;

public class MainActivity extends Activity {
  private static final int PICK = 1, SAVE = 2;
  private WebView web;
  private ValueCallback<Uri[]> picker;
  private String pendingText;

  @Override protected void onCreate(Bundle state) {
    super.onCreate(state);
    getWindow().setStatusBarColor(0xff1c2654);
    web = new WebView(this);
    WebSettings s = web.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);
    web.addJavascriptInterface(new Bridge(), "MartAndroid");
    web.setWebViewClient(new WebViewClient() {
      @Override public boolean shouldOverrideUrlLoading(WebView v, String url) {
        return !url.startsWith("file:///android_asset/");
      }
    });
    web.setWebChromeClient(new WebChromeClient() {
      @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
        if (picker != null) picker.onReceiveValue(null);
        picker = cb;
        Intent i = new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
        try { startActivityForResult(i, PICK); }
        catch (ActivityNotFoundException e) { picker = null; return false; }
        return true;
      }
    });
    setContentView(web);
    web.loadUrl("file:///android_asset/index.html");
  }

  private class Bridge {
    @JavascriptInterface public void print(final String number) {
      runOnUiThread(new Runnable() { public void run() {
        PrintManager pm = (PrintManager) getSystemService(Context.PRINT_SERVICE);
        String job = "Mart Billing " + number;
        pm.print(job, web.createPrintDocumentAdapter(job),
            new PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build());
      }});
    }
    @JavascriptInterface public void save(final String name, final String type, final String text) {
      runOnUiThread(new Runnable() { public void run() {
        pendingText = text;
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType(type).putExtra(Intent.EXTRA_TITLE, name);
        try { startActivityForResult(i, SAVE); }
        catch (ActivityNotFoundException e) { say("No file app found to save with."); }
      }});
    }
  }

  private void say(String message) { Toast.makeText(this, message, Toast.LENGTH_LONG).show(); }

  @Override protected void onActivityResult(int code, int result, Intent data) {
    Uri uri = result == RESULT_OK && data != null ? data.getData() : null;
    if (code == PICK && picker != null) {
      picker.onReceiveValue(uri == null ? null : new Uri[] { uri });
      picker = null;
    } else if (code == SAVE && uri != null) {
      try {
        if (pendingText == null) throw new IllegalStateException();
        OutputStream out = getContentResolver().openOutputStream(uri, "wt");
        try { out.write(pendingText.getBytes("UTF-8")); } finally { out.close(); }
        say("File saved");
      } catch (Exception e) { say("Could not save the file. Please try again."); }
      pendingText = null;
    }
  }

  @Override public void onBackPressed() {
    web.evaluateJavascript("(()=>{if(!document.querySelector('#dash').hidden)return false;"
        + "document.querySelector('[data-tab=dash]').click();return true})()", new ValueCallback<String>() {
      public void onReceiveValue(String moved) {
        if ("true".equals(moved)) return;
        new AlertDialog.Builder(MainActivity.this).setMessage("Close Mart Billing? Unsaved bill changes will be lost.")
            .setNegativeButton("Stay", null)
            .setPositiveButton("Close", new DialogInterface.OnClickListener() {
              public void onClick(DialogInterface d, int w) { finish(); }
            }).show();
      }
    });
  }
}
