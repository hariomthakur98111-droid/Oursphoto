package com.maya.box;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ComponentName;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;

public class MainActivity extends Activity {
    private static final int PICK = 1;
    private static final int CAMERA = 2;
    private WebView web;
    private ValueCallback<Uri[]> pending;
    private boolean away;
    private volatile String shot = "";

    // Lets the camera app write the new photo into this app's private folder.
    public static class Shots extends ContentProvider {
        @Override public boolean onCreate() { return true; }
        @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
            File f = new File(getContext().getFilesDir(), "shot.jpg");
            return ParcelFileDescriptor.open(f, ParcelFileDescriptor.parseMode(mode));
        }
        @Override public String getType(Uri uri) { return "image/jpeg"; }
        @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) { return null; }
        @Override public Uri insert(Uri u, ContentValues v) { return null; }
        @Override public int delete(Uri u, String s, String[] a) { return 0; }
        @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowUniversalAccessFromFileURLs(true);
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (pending != null) pending.onReceiveValue(null);
                pending = cb;
                away = true;
                try {
                    startActivityForResult(p.createIntent(), PICK);
                } catch (ActivityNotFoundException e) {
                    pending = null;
                    away = false;
                    return false;
                }
                return true;
            }
        });
        web.addJavascriptInterface(new Bridge(), "Android");
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }

    class Bridge {
        @JavascriptInterface
        public void setWidget(String base64) {
            try (FileOutputStream out = openFileOutput("widget.jpg", MODE_PRIVATE)) {
                out.write(Base64.decode(base64, Base64.DEFAULT));
            } catch (IOException e) {
                return;
            }
            PhotoWidget.refresh(MainActivity.this);
        }

        @JavascriptInterface
        public void takePhoto() {
            runOnUiThread(new Runnable() {
                @Override public void run() { openCamera(); }
            });
        }

        @JavascriptInterface
        public String getShot() {
            String s = shot;
            shot = "";
            return s;
        }

        @JavascriptInterface
        public void addWidget() {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    AppWidgetManager m = AppWidgetManager.getInstance(MainActivity.this);
                    ComponentName c = new ComponentName(MainActivity.this, PhotoWidget.class);
                    if (Build.VERSION.SDK_INT < 26 || !m.isRequestPinAppWidgetSupported()
                            || !m.requestPinAppWidget(c, null, null)) {
                        toast("Long-press your home screen, tap Widgets, then Photo Widget");
                    }
                }
            });
        }
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }

    private void openCamera() {
        Uri uri = Uri.parse("content://com.maya.box.shots/shot.jpg");
        new File(getFilesDir(), "shot.jpg").delete();
        Intent i = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        i.putExtra(MediaStore.EXTRA_OUTPUT, uri);
        i.setClipData(ClipData.newRawUri("photo", uri));
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        away = true;
        try {
            startActivityForResult(i, CAMERA);
        } catch (ActivityNotFoundException e) {
            away = false;
            toast("No camera app found");
        }
    }

    // Shrinks the photo, turns it upright and deletes the original file.
    private String readShot() {
        File f = new File(getFilesDir(), "shot.jpg");
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.getPath(), o);
        int sample = 1;
        while (Math.max(o.outWidth, o.outHeight) / sample > 1600) sample *= 2;
        o.inJustDecodeBounds = false;
        o.inSampleSize = sample;
        Bitmap b = BitmapFactory.decodeFile(f.getPath(), o);
        if (b == null) return "";
        Matrix turn = new Matrix();
        try {
            int r = new ExifInterface(f.getPath()).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1);
            if (r == ExifInterface.ORIENTATION_ROTATE_90) turn.postRotate(90);
            else if (r == ExifInterface.ORIENTATION_ROTATE_180) turn.postRotate(180);
            else if (r == ExifInterface.ORIENTATION_ROTATE_270) turn.postRotate(270);
        } catch (IOException ignored) {
        }
        b = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), turn, true);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        b.compress(Bitmap.CompressFormat.JPEG, 70, out);
        f.delete();
        return "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        away = false;
        if (request == PICK && pending != null) {
            pending.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result, data));
            pending = null;
        }
        if (request == CAMERA && result == RESULT_OK) {
            shot = readShot();
            web.evaluateJavascript("window.onShot && onShot()", null);
        }
    }

    // Lock again whenever the app is left, except for the camera or photo picker.
    @Override
    protected void onStop() {
        super.onStop();
        if (!away) web.reload();
    }
}
