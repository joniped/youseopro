package com.youseo.pro2;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.FileProvider;
import org.json.JSONObject;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class UpdateManager {

    private static final String UPDATE_CHECK_URL = "https://inapppupdate.joniped.workers.dev/api/check-update";

    public static void checkForUpdates(Activity activity) {
        new Thread(() -> {
            try {
                // Append timestamp to break Cloudflare edge and Android internal caches
                String noCacheUrl = UPDATE_CHECK_URL + "?t=" + System.currentTimeMillis();
                HttpURLConnection conn = (HttpURLConnection) new URL(noCacheUrl).openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                conn.setUseCaches(false);
                conn.setDefaultUseCaches(false);
                conn.setRequestProperty("Cache-Control", "no-cache, no-store, must-revalidate");
                conn.setRequestProperty("Pragma", "no-cache");
                conn.setInstanceFollowRedirects(true);

                int responseCode = conn.getResponseCode();
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    InputStream in = conn.getInputStream();
                    java.util.Scanner s = new java.util.Scanner(in).useDelimiter("\\A");
                    String response = s.hasNext() ? s.next() : "";
                    in.close();

                    JSONObject json = new JSONObject(response);
                    int remoteVersionCode = json.optInt("versionCode", 0);
                    String versionName = json.optString("versionName", "");
                    String apkUrl = json.optString("apkUrl", "");
                    String changelog = json.optString("changelog", "Bug fixes and performance improvements.");
                    boolean forceUpdate = json.optBoolean("forceUpdate", false);

                    int currentVersionCode = getCurrentVersionCode(activity);

                    // DIAGNOSTIC TOAST: Tells you in real time what the app sees
                    activity.runOnUiThread(() -> 
                        Toast.makeText(activity, "Installed: " + currentVersionCode + " | Server: " + remoteVersionCode, Toast.LENGTH_SHORT).show()
                    );

                    if (remoteVersionCode > currentVersionCode) {
                        activity.runOnUiThread(() -> showUpdateDialog(activity, versionName, changelog, apkUrl, forceUpdate));
                    }
                } else {
                    activity.runOnUiThread(() -> 
                        Toast.makeText(activity, "Update server status: " + responseCode, Toast.LENGTH_SHORT).show()
                    );
                }
            } catch (Exception e) {
                activity.runOnUiThread(() -> 
                    Toast.makeText(activity, "Update check failed: " + e.getLocalizedMessage(), Toast.LENGTH_SHORT).show()
                );
            }
        }).start();
    }

    private static int getCurrentVersionCode(Context context) {
        try {
            PackageInfo pInfo = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                return (int) pInfo.getLongVersionCode();
            } else {
                return pInfo.versionCode;
            }
        } catch (PackageManager.NameNotFoundException e) {
            return 1;
        }
    }

    private static void showUpdateDialog(Activity activity, String versionName, String changelog, String apkUrl, boolean force) {
        AlertDialog.Builder builder = new AlertDialog.Builder(activity)
                .setTitle("New Update Available (v" + versionName + ")")
                .setMessage(changelog)
                .setCancelable(!force)
                .setPositiveButton("Update Now", (d, w) -> {
                    checkInstallPermissionAndDownload(activity, apkUrl);
                });

        if (!force) {
            builder.setNegativeButton("Later", (d, w) -> d.dismiss());
        }

        builder.show();
    }

    private static void checkInstallPermissionAndDownload(Activity activity, String apkUrl) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (!activity.getPackageManager().canRequestPackageInstalls()) {
                Intent intent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + activity.getPackageName()));
                activity.startActivity(intent);
                Toast.makeText(activity, "Allow installation, then return to update.", Toast.LENGTH_LONG).show();
                return;
            }
        }
        downloadAndInstallApk(activity, apkUrl);
    }

    private static void downloadAndInstallApk(Activity activity, String apkUrl) {
        Toast.makeText(activity, "Starting download...", Toast.LENGTH_SHORT).show();

        new Thread(() -> {
            try {
                URL url = new URL(apkUrl);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setInstanceFollowRedirects(true);
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(15000);
                conn.connect();

                int status = conn.getResponseCode();
                if (status == HttpURLConnection.HTTP_MOVED_TEMP || status == HttpURLConnection.HTTP_MOVED_PERM || status == 307 || status == 308) {
                    String redirectUrl = conn.getHeaderField("Location");
                    conn.disconnect();
                    conn = (HttpURLConnection) new URL(redirectUrl).openConnection();
                    conn.setConnectTimeout(10000);
                    conn.setReadTimeout(15000);
                    conn.connect();
                }

                File cacheDir = activity.getExternalCacheDir();
                if (cacheDir == null) {
                    cacheDir = activity.getCacheDir();
                }

                File outputFile = new File(cacheDir, "update.apk");
                if (outputFile.exists()) {
                    outputFile.delete();
                }

                InputStream in = conn.getInputStream();
                FileOutputStream out = new FileOutputStream(outputFile);

                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = in.read(buffer)) != -1) {
                    out.write(buffer, 0, bytesRead);
                }

                out.flush();
                out.close();
                in.close();
                conn.disconnect();

                activity.runOnUiThread(() -> triggerInstall(activity, outputFile));
            } catch (Exception e) {
                activity.runOnUiThread(() -> 
                    Toast.makeText(activity, "Download failed: " + e.getLocalizedMessage(), Toast.LENGTH_LONG).show()
                );
            }
        }).start();
    }

    private static void triggerInstall(Context context, File apkFile) {
        try {
            Uri apkUri = FileProvider.getUriForFile(
                    context, 
                    context.getPackageName() + ".provider", 
                    apkFile
            );

            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(apkUri, "application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            context.startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(context, "Install trigger error: " + e.getLocalizedMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
