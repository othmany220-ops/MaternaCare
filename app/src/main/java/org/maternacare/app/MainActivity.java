package org.maternacare.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.print.PrintManager;
import android.view.View;
import android.view.WindowInsets;
import android.webkit.*;
import android.widget.FrameLayout;
import android.widget.Toast;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class MainActivity extends Activity {
    private static final String HOST="appassets.androidplatform.net", HOME="https://"+HOST+"/index.html";
    private static final int PICK=100, SAVE=101;
    private static final Map<String,String> FILES=new HashMap<>();
    static { FILES.put("/index.html","text/html");FILES.put("/app.js","application/javascript");FILES.put("/style.css","text/css");FILES.put("/university.jpg","image/jpeg");FILES.put("/icon.png","image/png");FILES.put("/icon-192.png","image/png"); }
    private WebView web;
    private volatile String locale="ar";
    private String tr(String ar,String en){return "en".equals(locale)?en:ar;}
    private ValueCallback<Uri[]> picker;
    private byte[] pending;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        FrameLayout root=new FrameLayout(this); root.setBackgroundColor(Color.rgb(165,46,104));
        web=new WebView(this); web.setBackgroundColor(Color.WHITE);
        root.addView(web,new FrameLayout.LayoutParams(-1,-1)); setContentView(root);
        if(Build.VERSION.SDK_INT>=35){
            root.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets bars=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());v.setPadding(bars.left,bars.top,bars.right,bars.bottom);return i;});root.requestApplyInsets();
        }
        WebSettings s=web.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false); s.setAllowContentAccess(true); s.setAllowFileAccessFromFileURLs(false); s.setAllowUniversalAccessFromFileURLs(false); s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW); s.setSupportMultipleWindows(false); s.setJavaScriptCanOpenWindowsAutomatically(false);
        web.addJavascriptInterface(new NativeBridge(),"MaternaAndroid");
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}
            @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){
                Uri u=r.getUrl();String path=u.getPath();
                if(!"https".equals(u.getScheme())||!HOST.equals(u.getHost())||u.getPort()!=-1||!FILES.containsKey(path)||!"GET".equals(r.getMethod()))return blocked();
                try{return new WebResourceResponse(FILES.get(path),path.endsWith(".html")||path.endsWith(".css")||path.endsWith(".js")?"UTF-8":null,200,"OK",headers("default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data:; connect-src 'none'; object-src 'none'; frame-src 'none'; base-uri 'none'; form-action 'none'"),getAssets().open(path.substring(1)));}catch(IOException e){return blocked();}
            }
        });
        web.setWebChromeClient(new WebChromeClient(){
            @Override public boolean onShowFileChooser(WebView w,ValueCallback<Uri[]> cb,FileChooserParams params){
                if(picker!=null){picker.onReceiveValue(null);picker=null;}
                picker=cb; Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("application/json");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"application/json","text/plain","application/octet-stream"});
                try{startActivityForResult(i,PICK);}catch(Exception e){picker=null;cb.onReceiveValue(null);toast(tr("تعذر فتح مدير الملفات","Unable to open file manager"));}return true;
            }
        });
        web.loadUrl(HOME);
    }
    private static Map<String,String> headers(String csp){Map<String,String> h=new HashMap<>();h.put("Content-Security-Policy",csp);h.put("X-Content-Type-Options","nosniff");return h;}
    private WebResourceResponse blocked(){return new WebResourceResponse("text/plain","UTF-8",403,"Forbidden",Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));}
    private void toast(String t){Toast.makeText(this,t,Toast.LENGTH_SHORT).show();}
    private class NativeBridge {
        @JavascriptInterface public void setLocale(String lang){locale="en".equals(lang)?"en":"ar";}
        @JavascriptInterface public void reloadApp(){runOnUiThread(()->web.reload());}
        @JavascriptInterface public void save(String name,String text,String mime){
            if(name==null||text==null||mime==null||text.length()>5000000||!name.matches("[a-zA-Z0-9_.-]{1,120}")||!(mime.startsWith("text/csv")||mime.equals("application/json")))return;
            runOnUiThread(()->{if(pending!=null){toast(tr("أكمل عملية الحفظ السابقة","Finish the previous save first"));return;}pending=text.getBytes(StandardCharsets.UTF_8);Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(mime.startsWith("text/csv")?"text/csv":"application/json");i.putExtra(Intent.EXTRA_TITLE,name);try{startActivityForResult(i,SAVE);}catch(Exception e){pending=null;toast(tr("تعذر فتح نافذة الحفظ","Unable to open save dialog"));}});
        }
        @JavascriptInterface public void printReport(){runOnUiThread(()->{try{PrintManager pm=(PrintManager)getSystemService(PRINT_SERVICE);pm.print("Mama Care - Partogram",web.createPrintDocumentAdapter("Mama Care - Partogram"),null);}catch(Exception e){toast(tr("تعذرت الطباعة","Printing failed"));}});}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data); Uri uri=data==null?null:data.getData();
        if(request==PICK){if(picker!=null){ValueCallback<Uri[]> cb=picker;picker=null;cb.onReceiveValue(result==RESULT_OK&&uri!=null?new Uri[]{uri}:null);}return;}
        if(request==SAVE){byte[] bytes=pending;pending=null;if(result==RESULT_OK&&uri!=null&&bytes!=null){try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){if(out==null)throw new IOException();out.write(bytes);toast(tr("تم حفظ الملف","File saved"));}catch(Exception e){toast(tr("تعذر حفظ الملف","Unable to save file"));}}}
    }
    @Override public void onBackPressed(){web.evaluateJavascript("(function(){if(!document.getElementById('splash').hidden){document.getElementById('splash').hidden=true;return true;}if(activePage!=='home'){go('home');return true;}return false;})()",r->{if(!"true".equals(r))new AlertDialog.Builder(this).setMessage(tr("إغلاق التطبيق؟","Close app?")).setPositiveButton(tr("إغلاق","Close"),(d,w)->finish()).setNegativeButton(tr("إلغاء","Cancel"),null).show();});}
    @Override protected void onDestroy(){if(picker!=null){picker.onReceiveValue(null);picker=null;}if(web!=null){web.removeJavascriptInterface("MaternaAndroid");web.destroy();}super.onDestroy();}
}
