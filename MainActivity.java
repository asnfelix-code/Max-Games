package ci.maxgames.boutique;
import java.io.File;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.webkit.CookieManager;
import android.webkit.HttpAuthHandler;
import android.webkit.JsPromptResult;
import android.webkit.PermissionRequest;
import android.webkit.SslErrorHandler;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
 private static final String START=UrlPolicy.HOME+"?app=1.21.0";
 private WebView web;
 private AppUpdater updater;
 private ProgressBar progress;
 private LinearLayout errorPanel;
 private TextView errorText;
 private final Handler handler=new Handler(Looper.getMainLooper());
 private final ExecutorService worker=Executors.newSingleThreadExecutor();
 private ValueCallback<Uri[]> chooser;
 private Uri captureUri;
 private File captureFile;
 private byte[] pendingExport;
 private String exportMime;
 private boolean failed,loading,compatMode;
 private String bridge;
 private static final int PICK_FILE=31,SAVE_FILE=32;
 private final Runnable timeout=()->{if(loading){web.stopLoading();showError("Le chargement prend trop de temps. Vérifie ta connexion puis réessaie.");}};

 @Override public void onCreate(Bundle state){
  super.onCreate(state);
  getWindow().setStatusBarColor(Color.rgb(252,250,252));
  getWindow().setNavigationBarColor(Color.rgb(252,250,252));
  int bars=0;if(Build.VERSION.SDK_INT>=23)bars|=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;if(Build.VERSION.SDK_INT>=26)bars|=View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;getWindow().getDecorView().setSystemUiVisibility(bars);
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(Color.rgb(252,250,252));
  root.setOnApplyWindowInsetsListener((v,insets)->{if(Build.VERSION.SDK_INT>=30){Api30.apply(v,insets);}else{v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());}return insets;});
  progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(100);progress.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.rgb(121,41,170)));root.addView(progress,new LinearLayout.LayoutParams(-1,dp(3)));
  FrameLayout content=new FrameLayout(this);root.addView(content,new LinearLayout.LayoutParams(-1,0,1));
  web=new WebView(this);web.setBackgroundColor(Color.rgb(252,250,252));content.addView(web,new FrameLayout.LayoutParams(-1,-1));
  WebView.setWebContentsDebuggingEnabled(false);
  WebSettings settings=web.getSettings();settings.setJavaScriptEnabled(true);settings.setDomStorageEnabled(true);settings.setDatabaseEnabled(true);settings.setAllowFileAccess(false);settings.setAllowContentAccess(true);settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);if(Build.VERSION.SDK_INT>=26)Api26.safe(settings);settings.setSupportMultipleWindows(true);settings.setJavaScriptCanOpenWindowsAutomatically(false);settings.setMediaPlaybackRequiresUserGesture(true);settings.setCacheMode(WebSettings.LOAD_DEFAULT);
  // Invalidate web resources once per APK upgrade, preserving cookies and DOM storage.
  android.content.SharedPreferences cacheVersion=getSharedPreferences("web_resources",MODE_PRIVATE);
  if(cacheVersion.getInt("version",0)!=60){web.clearCache(true);cacheVersion.edit().putInt("version",60).apply();}
  CookieManager.getInstance().setAcceptCookie(true);CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
  errorPanel=new LinearLayout(this);errorPanel.setOrientation(LinearLayout.VERTICAL);errorPanel.setGravity(Gravity.CENTER);errorPanel.setPadding(dp(28),dp(25),dp(28),dp(25));errorPanel.setBackgroundColor(Color.rgb(252,250,252));errorPanel.setVisibility(View.GONE);content.addView(errorPanel,new FrameLayout.LayoutParams(-1,-1));
  TextView errorTitle=new TextView(this);errorTitle.setText("Retrouvons votre boutique");errorTitle.setTextSize(22);errorTitle.setTypeface(Typeface.DEFAULT,Typeface.BOLD);errorTitle.setTextColor(Color.rgb(98,38,131));errorTitle.setGravity(Gravity.CENTER);errorPanel.addView(errorTitle);
  errorText=new TextView(this);errorText.setTextSize(14);errorText.setGravity(Gravity.CENTER);errorText.setTextColor(Color.rgb(126,103,138));errorText.setPadding(0,dp(20),0,dp(20));errorPanel.addView(errorText);
  Button retry=new Button(this);retry.setText("Réessayer");retry.setOnClickListener(v->reload());errorPanel.addView(retry);

  setContentView(root);root.requestApplyInsets();
  updater=new AppUpdater(this);updater.check();
  try(InputStream in=getAssets().open("android-export.js")){bridge=new String(readAll(in),StandardCharsets.UTF_8);}catch(Exception e){bridge="";}
  int engine=CompatPolicy.chromiumVersion(settings.getUserAgentString());compatMode=engine>0&&engine<107;
  web.setWebViewClient(Build.VERSION.SDK_INT>=23?new ModernClient():new BaseClient());
  web.setWebChromeClient(new WebChromeClient(){
   @Override public void onProgressChanged(WebView view,int value){progress.setProgress(value);}
   @Override public void onPermissionRequest(PermissionRequest request){request.deny();}
   @Override public boolean onShowFileChooser(WebView view,ValueCallback<Uri[]> callback,FileChooserParams params){
    if(!UrlPolicy.internal(view.getUrl()))return false;if(chooser!=null)chooser.onReceiveValue(null);chooser=callback;
    try{
     if(params.isCaptureEnabled()){
      File dir=new File(getCacheDir(),"deposit-camera");dir.mkdirs();File[] old=dir.listFiles();if(old!=null)for(File f:old)if(f.lastModified()<System.currentTimeMillis()-86400000L)f.delete();
      captureFile=new File(dir,java.util.UUID.randomUUID().toString()+".jpg");captureFile.createNewFile();captureUri=Uri.parse("content://ci.maxgames.boutique.deposits/"+captureFile.getName());
      Intent camera=new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE);camera.putExtra(android.provider.MediaStore.EXTRA_OUTPUT,captureUri);camera.setClipData(android.content.ClipData.newRawUri("Photo MAX GAMES",captureUri));camera.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);startActivityForResult(camera,PICK_FILE);
     }else startActivityForResult(params.createIntent(),PICK_FILE);
    }catch(Exception e){if(captureFile!=null)captureFile.delete();captureFile=null;captureUri=null;chooser.onReceiveValue(null);chooser=null;toast("Ouverture impossible. Essaie Choisir une image.");}return true;
   }
   @Override public boolean onJsPrompt(WebView view,String origin,String message,String value,JsPromptResult result){
    if("__MAX_GAMES_CHECK_UPDATE__".equals(message)){boolean trusted=UrlPolicy.internal(origin)&&UrlPolicy.internal(view.getUrl());result.confirm(trusted?"ok":"error");if(trusted&&updater!=null)updater.check(true);return true;}
    if("__MAX_GAMES_PRINT__".equals(message)){result.confirm("");if(UrlPolicy.internal(origin)&&UrlPolicy.internal(view.getUrl()))printReceipt("payroll".equals(value));return true;}
    if("__MAX_GAMES_NOTIFICATIONS__".equals(message)){String reply="null";if(UrlPolicy.internal(origin)&&UrlPolicy.internal(view.getUrl())){try{org.json.JSONObject input=new org.json.JSONObject(value);String action=input.optString("action");if("check".equals(action))reply=NotificationJob.check(MainActivity.this).toString();else if("test".equals(action))reply=NotificationJob.test(MainActivity.this).toString();else if("settings".equals(action)){NotificationJob.settings(MainActivity.this);reply="{\"ok\":true}";}else if("status".equals(action))reply=NotificationJob.status(MainActivity.this).toString();else if("disable".equals(action)){NotificationJob.disable(MainActivity.this);reply="{\"ok\":true}";}else if("enable".equals(action))reply=NotificationJob.enable(MainActivity.this,input.getJSONObject("value")).toString();}catch(Exception ignored){reply="{\"ok\":false}";}}result.confirm(reply);return true;}
    if("__MAX_GAMES_SHARE_APP__".equals(message)){boolean ok=false;if(UrlPolicy.internal(origin)&&UrlPolicy.internal(view.getUrl())){try{Intent send=new Intent(Intent.ACTION_SEND);send.setType("text/plain");send.putExtra(Intent.EXTRA_SUBJECT,"MAX GAMES");send.putExtra(Intent.EXTRA_TEXT,"Découvre MAX GAMES : gaming, boutique et services. Installe l’application Android ou ouvre la boutique : https://asnfelix-code.github.io/Max-Games/application.html");startActivity(Intent.createChooser(send,"Partager notre application"));ok=true;}catch(Exception e){toast("Utilise WhatsApp ou copie le lien.");}}result.confirm(ok?"ok":"error");return true;}
    if("__MAX_GAMES_SHARE_PRODUCT__".equals(message)){boolean ok=UrlPolicy.internal(origin)&&UrlPolicy.internal(view.getUrl())&&shareProduct(value);result.confirm(ok?"ok":"error");return true;}
    if(!"__MAX_GAMES_SAVE__".equals(message))return super.onJsPrompt(view,origin,message,value,result);
    result.confirm("");if(UrlPolicy.internal(origin)&&UrlPolicy.internal(view.getUrl()))prepareExport(value);return true;
   }
   @Override public boolean onCreateWindow(WebView view,boolean dialog,boolean gesture,Message resultMsg){
    if(!gesture)return false;final WebView child=new WebView(MainActivity.this);
    child.setWebViewClient(new WebViewClient(){private boolean done;private boolean open(String url){if(done)return true;done=true;route(Uri.parse(url));if(UrlPolicy.internal(url))web.loadUrl(url);handler.post(child::destroy);return true;}@Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest request){return open(request.getUrl().toString());}@Override public boolean shouldOverrideUrlLoading(WebView v,String url){return open(url);}});
    WebView.WebViewTransport transport=(WebView.WebViewTransport)resultMsg.obj;transport.setWebView(child);resultMsg.sendToTarget();handler.postDelayed(()->{try{child.destroy();}catch(Exception ignored){}},15000);return true;
   }
  });
  web.setDownloadListener((url,userAgent,disposition,mime,length)->{if(UrlPolicy.external(url))external(Uri.parse(url));else if(!url.startsWith("blob:")&&!url.startsWith("data:"))toast("Cet export n’est pas pris en charge. Utilise le navigateur.");});
  if(Build.VERSION.SDK_INT>=33)Api33.back(this,this::back);
  if(engine<74){showError("Le composant Android System WebView ou Chrome est trop ancien. Mets-le à jour depuis le Play Store, puis rouvre MAX GAMES.");return;}
  if(state==null||state.getInt("native_version",0)!=60||web.restoreState(state)==null)web.loadUrl(START);
 }
 private class BaseClient extends WebViewClient {
  @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest request){return route(request.getUrl());}
  @Override public boolean shouldOverrideUrlLoading(WebView view,String url){return route(Uri.parse(url));}
  @Override public WebResourceResponse shouldInterceptRequest(WebView view,WebResourceRequest request){return "GET".equals(request.getMethod())?compatAsset(request.getUrl().toString()):null;}
  @Override public WebResourceResponse shouldInterceptRequest(WebView view,String url){return compatAsset(url);}
  @Override public void onPageStarted(WebView view,String url,android.graphics.Bitmap icon){if(!UrlPolicy.internal(url)){view.stopLoading();return;}failed=false;loading=true;errorPanel.setVisibility(View.GONE);progress.setVisibility(View.VISIBLE);handler.removeCallbacks(timeout);handler.postDelayed(timeout,30000);}
  @Override public void onPageFinished(WebView view,String url){loading=false;handler.removeCallbacks(timeout);progress.setVisibility(View.GONE);if(!failed&&UrlPolicy.internal(url)){errorPanel.setVisibility(View.GONE);view.evaluateJavascript(bridge,null);openNotifications();}}
  @Override public void onReceivedError(WebView view,int code,String description,String failingUrl){showError("MAX GAMES est momentanément inaccessible. Vérifie ta connexion puis réessaie.");}
  @Override public void onReceivedSslError(WebView view,SslErrorHandler ssl,SslError error){ssl.cancel();showError("La connexion sécurisée n’a pas pu être vérifiée. Vérifie la date du téléphone ou réessaie plus tard.");}
  @Override public void onReceivedHttpAuthRequest(WebView view,HttpAuthHandler auth,String host,String realm){auth.cancel();}
 }
 private class ModernClient extends BaseClient {
  @Override public void onReceivedError(WebView view,WebResourceRequest request,WebResourceError error){if(request.isForMainFrame())showError("MAX GAMES est momentanément inaccessible. Vérifie ta connexion puis réessaie.");}
  @Override public void onReceivedHttpError(WebView view,WebResourceRequest request,WebResourceResponse response){if(request.isForMainFrame())showError("Le site MAX GAMES ne répond pas pour le moment ("+response.getStatusCode()+"). Réessaie dans un instant.");}
 }
 private WebResourceResponse compatAsset(String url){
  String name=CompatPolicy.assetForMode(url,compatMode);if(name==null)return null;
  try{String mime=name.endsWith(".js")?"application/javascript":name.endsWith(".css")?"text/css":name.endsWith(".html")?"text/html":name.endsWith(".png")?"image/png":name.endsWith(".jpg")?"image/jpeg":"image/svg+xml";
   return new WebResourceResponse(mime,"UTF-8",getAssets().open("compat/"+name));
  }catch(Exception e){return null;}
 }
 private static final class Api26 {static void safe(WebSettings settings){settings.setSafeBrowsingEnabled(true);}}
 private static final class Api30 {static void apply(View view,WindowInsets insets){android.graphics.Insets b=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());view.setPadding(b.left,b.top,b.right,b.bottom);}}
 private static final class Api33 {static void back(Activity activity,Runnable callback){activity.getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,callback::run);}}
 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}

 private boolean route(Uri uri){if(UrlPolicy.internal(uri.toString()))return false;if(UrlPolicy.external(uri.toString()))external(uri);else toast("Ce type de lien n’est pas autorisé dans l’application.");return true;}
 private void external(Uri uri){try{startActivity(new Intent(Intent.ACTION_VIEW,uri).addCategory(Intent.CATEGORY_BROWSABLE));}catch(ActivityNotFoundException e){toast("Aucune application ne peut ouvrir ce lien. Installe WhatsApp ou un navigateur compatible.");}}
 private void showError(String text){failed=true;loading=false;handler.removeCallbacks(timeout);progress.setVisibility(View.GONE);errorText.setText(text);errorPanel.setVisibility(View.VISIBLE);}
 private void reload(){String u=web.getUrl();errorPanel.setVisibility(View.GONE);if(UrlPolicy.internal(u))web.reload();else web.loadUrl(START);}
 private static byte[] readAll(InputStream in)throws Exception{ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buffer=new byte[8192];int n;while((n=in.read(buffer))!=-1)out.write(buffer,0,n);return out.toByteArray();}
 private void printReceipt(boolean payroll){try{android.print.PrintManager manager=(android.print.PrintManager)getSystemService(PRINT_SERVICE);if(manager==null)throw new Exception();manager.print(payroll?"MAX_GAMES_Bulletin_Salaire":"MAX_GAMES_Recu_Atelier",web.createPrintDocumentAdapter(payroll?"MAX_GAMES_Bulletin_Salaire":"MAX_GAMES_Recu_Atelier"),new android.print.PrintAttributes.Builder().build());}catch(Exception e){toast("Le service d’impression Android n’est pas disponible.");}}
 private boolean shareProduct(String raw){try{
  if(raw==null||raw.length()>4500000)return false;JSONObject data=new JSONObject(raw);String image=data.getString("data"),url=data.getString("url"),name=data.optString("name","Article MAX GAMES");
  if(!url.matches("https://asnfelix-code\\.github\\.io/Max-Games/\\?article=[A-Za-z0-9][A-Za-z0-9_-]{0,99}")||!image.startsWith("data:image/png;base64,"))return false;
  byte[] bytes=android.util.Base64.decode(image.substring(22),android.util.Base64.DEFAULT);if(bytes.length>3000000||bytes.length<8||bytes[0]!=(byte)137||bytes[1]!=80||bytes[2]!=78||bytes[3]!=71||bytes[4]!=13||bytes[5]!=10||bytes[6]!=26||bytes[7]!=10)return false;
  java.io.File dir=new java.io.File(getCacheDir(),"product-shares");if(!dir.exists()&&!dir.mkdirs())return false;java.io.File[] old=dir.listFiles();if(old!=null)for(java.io.File f:old)if(System.currentTimeMillis()-f.lastModified()>86400000L)f.delete();
  java.io.File file=new java.io.File(dir,java.util.UUID.randomUUID().toString()+".png");try(java.io.FileOutputStream out=new java.io.FileOutputStream(file)){out.write(bytes);}
  Uri uri=Uri.parse("content://ci.maxgames.boutique.images/"+file.getName());Intent send=new Intent(Intent.ACTION_SEND);send.setType("image/png");send.putExtra(Intent.EXTRA_STREAM,uri);send.putExtra(Intent.EXTRA_TEXT,url);send.putExtra(Intent.EXTRA_SUBJECT,name.substring(0,Math.min(name.length(),200)));send.setClipData(android.content.ClipData.newUri(getContentResolver(),"Article MAX GAMES",uri));send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(send,"Partager l’article avec sa photo"));return true;
 }catch(Exception e){toast("Impossible de partager le visuel. Télécharge-le puis joins-le à la publication.");return false;}}
 private void prepareExport(String raw){
  if(pendingExport!=null){toast("Termine ou annule l’enregistrement en cours.");return;}
  try{if(raw==null||raw.length()>15*1024*1024)throw new Exception();JSONObject data=new JSONObject(raw);String name=data.optString("name","MAX_GAMES_export.txt").replaceAll("[^\\p{L}\\p{N}._ -]","_");if(name.length()>110)name=name.substring(name.length()-110);if(name.startsWith("."))name="MAX_GAMES"+name;String ext=name.substring(name.lastIndexOf('.')+1).toLowerCase(Locale.ROOT);
   switch(ext){case "csv":exportMime="text/csv";break;case "json":exportMime="application/json";break;case "pdf":exportMime="application/pdf";break;case "png":exportMime="image/png";break;case "jpg":case "jpeg":exportMime="image/jpeg";break;case "webp":exportMime="image/webp";break;case "xlsx":exportMime="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";break;case "txt":exportMime="text/plain";break;default:throw new Exception();}
   String encoded=data.getString("data");int comma=encoded.indexOf(',');if(!encoded.startsWith("data:")||comma<0||!encoded.substring(0,comma).endsWith(";base64"))throw new Exception();byte[] bytes=android.util.Base64.decode(encoded.substring(comma+1),android.util.Base64.DEFAULT);if(bytes.length>10*1024*1024)throw new Exception();pendingExport=bytes;
   Intent pick=new Intent(Intent.ACTION_CREATE_DOCUMENT);pick.addCategory(Intent.CATEGORY_OPENABLE);pick.setType(exportMime);pick.putExtra(Intent.EXTRA_TITLE,name);startActivityForResult(pick,SAVE_FILE);
  }catch(Exception e){pendingExport=null;toast("Impossible de préparer ce fichier (formats autorisés, maximum 10 Mo). Utilise le navigateur si nécessaire.");}
 }
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==PICK_FILE){if(chooser!=null){Uri[] selected=captureUri!=null?(result==RESULT_OK&&captureFile!=null&&captureFile.length()>0?new Uri[]{captureUri}:null):WebChromeClient.FileChooserParams.parseResult(result,data);
 if(UrlPolicy.internal(web.getUrl()))chooser.onReceiveValue(selected);else chooser.onReceiveValue(null);chooser=null;
 if(captureUri!=null){revokeUriPermission(captureUri,Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);if(selected==null&&captureFile!=null)captureFile.delete();captureUri=null;captureFile=null;}}return;}if(request==SAVE_FILE){byte[] bytes=pendingExport;pendingExport=null;if(result!=RESULT_OK||data==null||data.getData()==null||bytes==null)return;Uri uri=data.getData();worker.execute(()->{try(OutputStream out=getContentResolver().openOutputStream(uri,"w")){if(out==null)throw new Exception();out.write(bytes);handler.post(()->toast("Fichier enregistré."));}catch(Exception e){handler.post(()->toast("L’enregistrement a échoué. Réessaie."));}});}}
 @Override public void onBackPressed(){back();}
 private void back(){if(errorPanel.getVisibility()==View.VISIBLE){quit();return;}if(!UrlPolicy.internal(web.getUrl())){quit();return;}String script="(function(){var modal=document.querySelector('.shop-dialog,[role=dialog]');if(modal){var close=modal.querySelector('button[aria-label^=Fermer]:not([disabled])');if(close)close.click();return true}var shade=document.querySelector('.scrim');if(shade){shade.click();return true}var edit=document.querySelector('.store-edit button[aria-label=\"Fermer la fiche\"]');if(edit&&!edit.disabled){edit.click();return true}var active=document.querySelector('.sidebar nav button.active'),first=document.querySelector('.sidebar nav button');if(active&&first&&active!==first){first.click();return true}return false})()";web.evaluateJavascript(script,handled->{if("true".equals(handled))return;if(web.canGoBack())web.goBack();else quit();});}
 private void quit(){
  new AlertDialog.Builder(this)
    .setTitle("Voulez-vous quitter MAX GAMES ?")
    .setNegativeButton("Non", null)
    .setPositiveButton("Oui", (dialog, which) -> finish())
    .show();
 }
 private void toast(String message){Toast.makeText(this,message,Toast.LENGTH_LONG).show();}
 private void openNotifications(){if(web!=null&&UrlPolicy.internal(web.getUrl())&&getIntent().getBooleanExtra("open_notifications",false)){getIntent().removeExtra("open_notifications");web.evaluateJavascript("window.maxGamesOpenNotifications=true;window.dispatchEvent(new Event('max-games-notification-center'));",null);}}
 @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);openNotifications();}
 @Override protected void onSaveInstanceState(Bundle state){state.putInt("native_version",60);web.saveState(state);super.onSaveInstanceState(state);}
 @Override protected void onPause(){web.onPause();CookieManager.getInstance().flush();super.onPause();}
 @Override protected void onResume(){super.onResume();if(updater!=null)updater.resume();if(web!=null)web.onResume();}
 @Override protected void onDestroy(){if(updater!=null)updater.destroy();handler.removeCallbacksAndMessages(null);if(chooser!=null){chooser.onReceiveValue(null);chooser=null;}pendingExport=null;if(web!=null){web.stopLoading();web.setWebChromeClient(null);web.setWebViewClient(new WebViewClient());web.destroy();}worker.shutdown();super.onDestroy();}
}
