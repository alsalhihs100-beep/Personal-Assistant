package sa.alsalhi.mosaedi.personal;
import android.app.*;
import android.location.*;
import android.os.*;
import android.content.*;
import android.webkit.*;
import java.io.*;
import android.view.*;
import android.net.Uri;

public class Main extends Activity {
 WebView web;
 PermissionRequest pending;
 static final String URL="https://appassets.androidplatform.net/index.html";
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("alarms",0);}
 static PendingIntent intent(Context c,int id){
  return PendingIntent.getBroadcast(c,id,new Intent(c,Alarm.class).putExtra("id",id),PendingIntent.FLAG_IMMUTABLE);
 }
 static void schedule(Context c,int id,long t){
  c.getSystemService(AlarmManager.class).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,t,intent(c,id));
 }
 public static class Alarm extends BroadcastReceiver{
  public void onReceive(Context c, Intent i){
   SharedPreferences p=prefs(c);
   if(i.getAction()!=null){
    for(String k:p.getAll().keySet())if(k.startsWith("t"))schedule(c,Integer.parseInt(k.substring(1)),p.getLong(k,0));
    return;
   }
   int id=i.getIntExtra("id",0);
   String name=p.getString("n"+id,null);
   if(name==null)return;
   if(p.getLong("t"+id,0)>System.currentTimeMillis())return;
   NotificationManager m=c.getSystemService(NotificationManager.class);
   m.createNotificationChannel(new NotificationChannel("rem","تذكيراتي",4));
   m.notify(id,new Notification.Builder(c,"rem").setSmallIcon(android.R.drawable.ic_popup_reminder)
    .setContentTitle("مساعدي").setContentText(name).setStyle(new Notification.BigTextStyle().bigText(name)).setAutoCancel(true)
    .setContentIntent(PendingIntent.getActivity(c,0,new Intent(c,Main.class),PendingIntent.FLAG_IMMUTABLE)).build());
   p.edit().remove("t"+id).remove("n"+id).apply();
  }
 }
 private int token;
 private LocationListener listener;
 private Location best;
 private final Handler handler=new Handler(Looper.getMainLooper());
 private final Runnable timeout=()->finishFix(best==null?1:0);
 private void stopFix(){
  handler.removeCallbacks(timeout);
  if(listener!=null)getSystemService(LocationManager.class).removeUpdates(listener);
  listener=null;best=null;token=0;
 }
 private void finishFix(int error){
  if(token==0)return;
  String data=best==null?"null":"{lat:"+best.getLatitude()+",lon:"+best.getLongitude()+",accuracy:"+Math.round(best.getAccuracy())+"}";
  web.evaluateJavascript("gotFix("+token+","+data+","+error+")",null);
  stopFix();
 }
 private boolean granted(String perm){return checkSelfPermission(perm)==0;}
 private void locate(){
  if(token==0)return;
  boolean fine=granted(android.Manifest.permission.ACCESS_FINE_LOCATION);
  if(!fine&&!granted(android.Manifest.permission.ACCESS_COARSE_LOCATION)){finishFix(2);return;}
  LocationManager m=getSystemService(LocationManager.class);
  listener=new LocationListener(){
   public void onLocationChanged(Location l){
    if(listener!=this||SystemClock.elapsedRealtimeNanos()-l.getElapsedRealtimeNanos()>30000000000L)return;
    if(best==null||l.getAccuracy()<best.getAccuracy())best=l;
    if(!fine||best.getAccuracy()<=50)finishFix(0);
   }
   public void onProviderDisabled(String s){}
   public void onProviderEnabled(String s){}
   public void onStatusChanged(String s,int i,Bundle b){}
  };
  boolean active=false;
  for(String provider:new String[]{"gps","network","fused"}){
   try{
    if(m.isProviderEnabled(provider)){
     m.requestLocationUpdates(provider,1000,0,listener,Looper.getMainLooper());
     active=true;
    }
   }catch(SecurityException | IllegalArgumentException ignored){}
  }
  if(!active)finishFix(3);else handler.postDelayed(timeout,18000);
 }
 public class Bridge{
  @JavascriptInterface public void fix(int id){runOnUiThread(()->{
   stopFix();token=id;
   if(granted(android.Manifest.permission.ACCESS_COARSE_LOCATION))locate();
   else requestPermissions(new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION,android.Manifest.permission.ACCESS_COARSE_LOCATION},3);
  });}
  @JavascriptInterface public void cancelFix(){runOnUiThread(()->stopFix());}
  @JavascriptInterface public void map(double lat,double lon){
   if(!(Math.abs(lat)<=90&&Math.abs(lon)<=180))return;
   runOnUiThread(()->{
    String point=lat+","+lon;
    try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("geo:"+point+"?q="+point)));}
    catch(ActivityNotFoundException ex){
     try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.google.com/maps/search/?api=1&query="+point)));}
     catch(ActivityNotFoundException e){web.evaluateJavascript("msg('لا يوجد تطبيق خرائط أو متصفح')",null);}
    }
   });
  }

  @JavascriptInterface public void close(){runOnUiThread(()->finish());}
  @JavascriptInterface public boolean enabled(){return getSystemService(NotificationManager.class).areNotificationsEnabled();}
  @JavascriptInterface public void allow(){runOnUiThread(()->{
   if(Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0 && !prefs(Main.this).getBoolean("asked",false)){
    prefs(Main.this).edit().putBoolean("asked",true).apply();
    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},2);
   }else startActivity(new Intent("android.settings.APP_NOTIFICATION_SETTINGS").putExtra("android.provider.extra.APP_PACKAGE",getPackageName()));
  });}
  @JavascriptInterface public void set(int id,String name,long time){
   prefs(Main.this).edit().putString("n"+id,name).putLong("t"+id,time).commit();
   schedule(Main.this,id,time);
  }
  @JavascriptInterface public void cancel(int id){
   prefs(Main.this).edit().remove("n"+id).remove("t"+id).commit();
   getSystemService(AlarmManager.class).cancel(intent(Main.this,id));
   getSystemService(NotificationManager.class).cancel(id);
  }
 }
 public void onCreate(Bundle state){
  super.onCreate(state);
  web=new WebView(this);
  android.widget.FrameLayout root=new android.widget.FrameLayout(this);
  root.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
  root.setBackgroundColor(0xffedf4ff);
  web.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
  web.setHorizontalScrollBarEnabled(false);
  root.addView(web,new android.widget.FrameLayout.LayoutParams(-1,-1));
  setContentView(root);
  if(Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener((v,i)->{
   android.graphics.Insets s=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.ime()|WindowInsets.Type.displayCutout());
   v.setPadding(s.left,s.top,s.right,s.bottom);return WindowInsets.CONSUMED;});
  getWindow().getDecorView().setSystemUiVisibility(8192 | 16);
  getWindow().setStatusBarColor(0xffedf4ff);
  WebSettings w=web.getSettings();
  w.setUserAgentString(w.getUserAgentString()+" Mosaedi/4.0 (sa.alsalhi.mosaedi.personal)");
  w.setJavaScriptEnabled(true);w.setDomStorageEnabled(true);w.setAllowFileAccess(false);w.setAllowContentAccess(false);
  web.addJavascriptInterface(new Bridge(),"Phone");
  web.setWebViewClient(new WebViewClient(){
   public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){
    if("https://www.openstreetmap.org/copyright".equals(r.getUrl().toString())){
     try{startActivity(new Intent(Intent.ACTION_VIEW,r.getUrl()));}catch(ActivityNotFoundException ignored){}
    }
    return true;
   }
   public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){
    Uri uri=r.getUrl();
    if("https".equals(uri.getScheme())&&"tile.openstreetmap.org".equals(uri.getAuthority())
       &&uri.getPath().matches("/[0-9]+/[0-9]+/[0-9]+[.]png")&&!r.isForMainFrame())return null;
    try{
     if("https://appassets.androidplatform.net/leaf.js".equals(uri.toString()))return new WebResourceResponse("application/javascript","UTF-8",getAssets().open("leaf.js"));
     if("https://appassets.androidplatform.net/leaf.css".equals(uri.toString()))return new WebResourceResponse("text/css","UTF-8",getAssets().open("leaf.css"));
     if(URL.equals(r.getUrl().toString()))return new WebResourceResponse("text/html","UTF-8",getAssets().open("index.html"));}catch(IOException e){}
    return new WebResourceResponse("text/plain","UTF-8",null);
   }
  });
  web.setWebChromeClient(new WebChromeClient(){
   public void onPermissionRequest(PermissionRequest r){
    if(!"appassets.androidplatform.net".equals(r.getOrigin().getHost())){r.deny();return;}
    if(checkSelfPermission("android.permission.CAMERA")==0)r.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});
    else{pending=r;requestPermissions(new String[]{"android.permission.CAMERA"},1);}
   }
   public void onPermissionRequestCanceled(PermissionRequest r){if(pending==r)pending=null;}
  });
  web.loadUrl(URL);
 }
 public void onRequestPermissionsResult(int n,String[] p,int[] result){
  if(n==3)locate();
  if(n==1&&pending!=null){
   if(result.length>0&&result[0]==0)pending.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});else pending.deny();
   pending=null;
  }
 }
 public void onBackPressed(){web.evaluateJavascript("back()",null);}
 protected void onStop(){if(listener!=null)finishFix(best==null?1:0);web.evaluateJavascript("stopCam()",null);super.onStop();}
 protected void onDestroy(){stopFix();web.destroy();super.onDestroy();}
}
