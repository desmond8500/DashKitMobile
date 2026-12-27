package sn.tytoservices.dashkits.mobile;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.*;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.Toast;
import androidx.core.content.FileProvider;
import com.getcapacitor.BridgeActivity;
import org.json.JSONObject;
import java.net.*;
import java.io.*;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import javax.net.ssl.HttpsURLConnection;

public class MainActivity extends BridgeActivity {
    private static final String ROOT = "https://dashkits.yonkou.info/updates/";
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private boolean running, foreground, waiting;
    private long lastAttempt;
    private File pending;
    private AlertDialog prompt;
    private final android.os.Handler timer = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable poll = new Runnable() {
        public void run() {
            if (!foreground) return;
            if (!running && android.os.SystemClock.elapsedRealtime()-lastAttempt >= 900000L) check();
            timer.postDelayed(this, 900000L);
        }
    };

    @Override public void onResume() {
        super.onResume();
        foreground = true;
        timer.removeCallbacks(poll);
        timer.postDelayed(poll, 900000L);
        if (waiting) {
            waiting = false;
            if (allowed()) install();
            else { pending=null; running = false; toast("Installation non autorisée. Mise à jour reportée."); }
        } else if (pending != null && !running) {
            offerInstall();
        } else if (!running && (lastAttempt == 0 || android.os.SystemClock.elapsedRealtime()-lastAttempt >= 900000L)) check();
    }
    @Override public void onPause() {
        foreground = false;
        timer.removeCallbacks(poll);
        super.onPause();
    }
    @Override public void onDestroy() {
        if (prompt != null) prompt.dismiss();
        worker.shutdownNow();
        super.onDestroy();
    }
    private void toast(String s) { Toast.makeText(this,s,Toast.LENGTH_LONG).show(); }
    private static String hex(byte[] bytes) {
        StringBuilder out = new StringBuilder();
        for (byte b:bytes) out.append(String.format(java.util.Locale.ROOT,"%02x",b & 255));
        return out.toString();
    }
    private String fetch(String path, OutputStream sink, int limit) throws Exception {
        URL url = new URL(ROOT+path);
        for (int hop=0; hop<5; hop++) {
            if (!"https".equals(url.getProtocol())) throw new IOException();
            HttpsURLConnection conn=(HttpsURLConnection)url.openConnection();
            conn.setConnectTimeout(12000); conn.setReadTimeout(30000);
            conn.setUseCaches(false); conn.setInstanceFollowRedirects(false);
            conn.setRequestProperty("Accept-Encoding","identity");
            try {
                int code=conn.getResponseCode();
                if (code>=300 && code<400) {
                    url=new URL(url,conn.getHeaderField("Location")); continue;
                }
                if (code!=200) throw new IOException("HTTP "+code);
                MessageDigest digest=MessageDigest.getInstance("SHA-256");
                try (InputStream in=conn.getInputStream()) {
                    byte[] block=new byte[32768]; int n,total=0;
                    while ((n=in.read(block))!=-1) {
                        if (Thread.currentThread().isInterrupted() || (total+=n)>limit) throw new IOException();
                        sink.write(block,0,n); digest.update(block,0,n);
                    }
                }
                return hex(digest.digest());
            } finally { conn.disconnect(); }
        }
        throw new IOException();
    }
    private void check() {
        running=true; lastAttempt=android.os.SystemClock.elapsedRealtime();
        worker.execute(()->{
            try {
                ByteArrayOutputStream data=new ByteArrayOutputStream();
                fetch("update.json",data,16384);
                JSONObject info=new JSONObject(data.toString("UTF-8"));
                int next=info.getInt("versionCode");
                String version=info.getString("versionName");
                String sha=info.getString("sha256");
                if (!getPackageName().equals(info.getString("applicationId")) ||
                    !version.matches("[0-9]+[.][0-9]+[.][0-9]+") || !sha.matches("[a-f0-9]{64}") ||
                    next<=getPackageManager().getPackageInfo(getPackageName(),0).versionCode) throw new IOException();
                runOnUiThread(()->{
                    if (!foreground || isFinishing()) { running=false; return; }
                    prompt=new AlertDialog.Builder(this).setTitle("DashKits "+version)
                      .setMessage("Une mise à jour est disponible. Télécharger et ouvrir l’installateur Android ?")
                      .setNegativeButton("Plus tard",(d,w)->running=false)
                      .setOnCancelListener(d->running=false)
                      .setPositiveButton("Mettre à jour",(d,w)->download(next,version,sha)).show();
                });
            } catch(Exception e) { runOnUiThread(()->running=false); }
        });
    }
    private void download(int next,String version,String sha) {
        toast("Téléchargement de DashKits…");
        worker.execute(()->{
            File dir=new File(getCacheDir(),"updates");
            File file=new File(dir,"DashKits.apk");
            try {
                dir.mkdirs();
                try (FileOutputStream out=new FileOutputStream(file)) {
                    if (!sha.equals(fetch("DashKits-"+version+".apk",out,150*1024*1024))) throw new IOException();
                }
                PackageManager pm=getPackageManager();
                int flags=Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES;
                PackageInfo installed=pm.getPackageInfo(getPackageName(),flags);
                PackageInfo candidate=pm.getPackageArchiveInfo(file.getAbsolutePath(),flags);
                if(candidate==null || !getPackageName().equals(candidate.packageName)
                    || candidate.versionCode!=next || next<=installed.versionCode
                    || !version.equals(candidate.versionName)) throw new IOException();
                Signature[] a=Build.VERSION.SDK_INT>=28?installed.signingInfo.getApkContentsSigners():installed.signatures;
                Signature[] b=Build.VERSION.SDK_INT>=28?candidate.signingInfo.getApkContentsSigners():candidate.signatures;
                if (a==null || a.length==0 || !Arrays.equals(a,b)) throw new IOException();
                runOnUiThread(()->{ pending=file; running=false; if(foreground)offerInstall(); });
            } catch(Exception e) {
                file.delete();
                runOnUiThread(()->{ running=false; toast("Échec du téléchargement ou de la vérification de la mise à jour."); });
            }
        });
    }
    private boolean allowed() {
        return Build.VERSION.SDK_INT<26 || getPackageManager().canRequestPackageInstalls();
    }
    private void offerInstall() {
        running=true;
        if(allowed()){install();return;}
        try {
            waiting=true;
            toast("Autorise DashKits à installer sa mise à jour, puis reviens dans l’application.");
            startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())));
        } catch(Exception e) {waiting=false; running=false; pending=null; toast("Installation indisponible sur cet appareil.");}
    }
    private void install() {
        try {
            Uri uri=FileProvider.getUriForFile(this,getPackageName()+".updates",pending);
            Intent intent=new Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(intent);
        } catch(Exception e){toast("Impossible d’ouvrir l’installateur Android.");}
        finally {pending=null;running=false;}
    }
}
