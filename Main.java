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
 private boolean ready,returned;
 private String draft;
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
   if(p.getLong("t"+id,0)>System.currentTimeMillis()){schedule(c,id,p.getLong("t"+id,0));return;}
   NotificationManager m=c.getSystemService(NotificationManager.class);
   m.createNotificationChannel(new NotificationChannel("rem","تذكيراتي",4));
   m.notify(id,new Notification.Builder(c,"rem").setSmallIcon(android.R.drawable.ic_popup_reminder)
    .setContentTitle("مساعدي").setContentText(name).setStyle(new Notification.BigTextStyle().bigText(name)).setAutoCancel(true)
    .setContentIntent(PendingIntent.getActivity(c,0,new Intent(c,Main.class),PendingIntent.FLAG_IMMUTABLE)).build());
   p.edit().remove("t"+id).remove("n"+id).apply();
  }
 }
 static class Dwell {
  long start=-1,last=-1;
  boolean sample(long ms,float distance,int minutes){
   if(ms<=last)return false;
   if(ms-last>45000)start=-1;
   last=ms;
   if(distance>5000){start=-1;return false;}
   if(start<0)start=ms;
   return ms-start>=minutes*60000L;
  }
 }
 static boolean pending(Context c){
  for(String key:prefs(c).getAll().keySet())if(key.startsWith("g"))return true;
  return false;
 }
 static boolean syncNearby(Context c){
  Intent i=new Intent(c,Nearby.class);
  if(!pending(c)){c.stopService(i);return true;}
  try{c.startForegroundService(i);return true;}catch(RuntimeException e){return false;}
 }
 protected void onResume(){
  super.onResume();
  if(pending(this)&&granted(android.Manifest.permission.ACCESS_FINE_LOCATION))syncNearby(this);
 }
 public static class Nearby extends Service implements LocationListener{
  final java.util.Map<String,Dwell> timers=new java.util.HashMap<>();
  static Nearby current;
  boolean listening;
  public IBinder onBind(Intent i){return null;}
  public int onStartCommand(Intent in,int flags,int startId){
   NotificationManager nm=getSystemService(NotificationManager.class);
   nm.createNotificationChannel(new NotificationChannel("watch","مراقبة القرب",2));
   PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE);
   try{
    startForeground(2147483647,new Notification.Builder(this,"watch").setSmallIcon(android.R.drawable.ic_popup_reminder)
     .setContentTitle("مساعدي · تنبيهات القرب").setContentText("متابعة موقعك للتذكير عند الاقتراب").setContentIntent(open).setOngoing(true).build());
   }catch(RuntimeException ex){stopSelf();return START_NOT_STICKY;}
   if(!pending(this)){stopSelf();return START_NOT_STICKY;}
   current=this;
   timers.keySet().retainAll(prefs(this).getAll().keySet());
   if(!listening){
    LocationManager lm=getSystemService(LocationManager.class);
    for(String provider:new String[]{"gps","network","fused"}){
     try{lm.requestLocationUpdates(provider,5000,0,this);listening=true;}
     catch(IllegalArgumentException|SecurityException ignored){}
    }
   }
   if(!listening){stopSelf();return START_NOT_STICKY;}
   return START_STICKY;
  }
  public void onLocationChanged(Location l){
   long ms=l.getElapsedRealtimeNanos()/1000000;
   if(SystemClock.elapsedRealtime()-ms>15000||!l.hasAccuracy()||l.getAccuracy()>200)return;
   SharedPreferences p=prefs(this);
   NotificationManager nm=getSystemService(NotificationManager.class);
   for(String key:p.getAll().keySet()){
    if(!key.startsWith("g"))continue;
    String[] a=p.getString(key,"").split(":",5);
    if(a.length!=5||l.getTime()<Long.parseLong(a[3]))continue;
    float[] dist=new float[1];
    Location.distanceBetween(l.getLatitude(),l.getLongitude(),Double.parseDouble(a[0]),Double.parseDouble(a[1]),dist);
    Dwell d=timers.get(key);
    if(d==null){d=new Dwell();timers.put(key,d);}
    if(!d.sample(ms,dist[0],Integer.parseInt(a[2]))||!nm.areNotificationsEnabled())continue;
    nm.createNotificationChannel(new NotificationChannel("rem","تذكيراتي",4));
    if(nm.getNotificationChannel("rem").getImportance()==0)continue;
    int id=Integer.parseInt(key.substring(1));
    nm.notify("near",id,new Notification.Builder(this,"rem").setSmallIcon(android.R.drawable.ic_popup_reminder)
     .setContentTitle("مساعدي · تذكير بالقرب منك").setContentText(a[4]).setStyle(new Notification.BigTextStyle().bigText(a[4]))
     .setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE)).setAutoCancel(true).build());
    p.edit().remove(key).apply();timers.remove(key);
   }
   if(!pending(this))stopSelf();
  }
  public void onProviderDisabled(String s){timers.clear();}
  public void onProviderEnabled(String s){}
  public void onStatusChanged(String s,int i,Bundle b){}
  public void onDestroy(){current=null;getSystemService(LocationManager.class).removeUpdates(this);super.onDestroy();}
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
 // Only an explicitly granted, temporary receipt file is accessible.
 public static class PhotoProvider extends ContentProvider{
  public boolean onCreate(){return true;}
  public String getType(Uri u){return "image/jpeg";}
  private File target(Uri u){
   String name=u.getLastPathSegment();
   if(name==null||!name.matches("receipt-[a-f0-9-]{36}[.]jpg"))throw new IllegalArgumentException();
   return new File(getContext().getCacheDir(),name);
  }
  public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{
   File f=target(u);
   if(!f.isFile())throw new FileNotFoundException();
   return ParcelFileDescriptor.open(f,ParcelFileDescriptor.parseMode(mode));
  }
  public android.database.Cursor query(Uri u,String[] cols,String sel,String[] args,String order){
   File f=target(u);
   if(cols==null)cols=new String[]{"_display_name","_size"};
   android.database.MatrixCursor c=new android.database.MatrixCursor(cols);
   android.database.MatrixCursor.RowBuilder row=c.newRow();
   for(String col:cols){
    if("_size".equals(col))row.add(f.length());
    else if("_display_name".equals(col))row.add(f.getName());
    else row.add(null);
   }
   return c;
  }
  public int delete(Uri u,String s,String[] a){return 0;}
  public int update(Uri u,ContentValues v,String s,String[] a){return 0;}
  public Uri insert(Uri u,ContentValues v){return null;}
 }
 private Uri output;
 private volatile File shot;
 private void clearShot(){
  if(output!=null)revokeUriPermission(output,3);
  output=null;
  File f=shot;shot=null;
  if(f!=null)f.delete();
 }
 private void launchCamera(){
  if(shot!=null)return;
  try{
   File f=new File(getCacheDir(),"receipt-"+java.util.UUID.randomUUID()+".jpg");
   if(!f.createNewFile())throw new IOException();
   shot=f;
   output=Uri.parse("content://"+getPackageName()+".photos/"+f.getName());
   Intent i=new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE);
   i.putExtra(android.provider.MediaStore.EXTRA_OUTPUT,output);
   i.setClipData(ClipData.newRawUri("receipt",output));
   i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
   startActivityForResult(i,55);
  }catch(IOException|RuntimeException ex){
   clearShot();web.evaluateJavascript("msg('تعذّر فتح كاميرا الجهاز')",null);
  }
 }
 protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(request!=55)return;
  if(output!=null)revokeUriPermission(output,3);
  output=null;
  if(result!=RESULT_OK)clearShot();
  returned=true;
  deliverPhoto();
 }
 private void deliverPhoto(){
  if(!ready||!returned)return;
  returned=false;
  String file=shot!=null&&shot.length()>0?shot.getName():"";
  web.evaluateJavascript("receivePhoto("+org.json.JSONObject.quote(file)+","+org.json.JSONObject.quote(draft==null?"":draft)+")",null);
  draft=null;
 }
 protected void onSaveInstanceState(Bundle state){
  super.onSaveInstanceState(state);
  if(output!=null){
   state.putString("capture",output.getLastPathSegment());
   state.putString("draft",draft);
  }
 }
 public class Bridge{
  @JavascriptInterface public void loaded(){runOnUiThread(()->{ready=true;deliverPhoto();});}
  @JavascriptInterface public void systemCamera(String json){runOnUiThread(()->{
   if(shot==null){draft=json;launchCamera();}
  });}
  @JavascriptInterface public void clearPhoto(){runOnUiThread(()->clearShot());}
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
  @JavascriptInterface public boolean active(int id){return prefs(Main.this).contains("g"+id);}
  @JavascriptInterface public boolean canWatch(){
   LocationManager lm=getSystemService(LocationManager.class);
   if(granted(android.Manifest.permission.ACCESS_FINE_LOCATION)&&lm.isProviderEnabled("gps"))return true;
   runOnUiThread(()->{
    if(!granted(android.Manifest.permission.ACCESS_FINE_LOCATION))
     startActivity(new Intent("android.settings.APPLICATION_DETAILS_SETTINGS",Uri.parse("package:"+getPackageName())));
    else startActivity(new Intent("android.settings.LOCATION_SOURCE_SETTINGS"));
   });
   return false;
  }
  @JavascriptInterface public void watch(int id,String name,double lat,double lon,int minutes){
   runOnUiThread(()->{
    SharedPreferences p=prefs(Main.this);
    String k="g"+id;
    if(Nearby.current!=null)Nearby.current.timers.remove(k);
    if(minutes>0&&minutes<=10&&Math.abs(lat)<=90&&Math.abs(lon)<=180){
     p.edit().putString(k,lat+":"+lon+":"+minutes+":"+System.currentTimeMillis()+":"+name).apply();
    }else p.edit().remove(k).apply();
    getSystemService(NotificationManager.class).cancel("near",id);
    if(!syncNearby(Main.this))web.evaluateJavascript("msg('تعذّر بدء مراقبة الموقع، أعد فتح التطبيق')",null);
   });
  }
  @JavascriptInterface public void set(int id,String name,long time){
   prefs(Main.this).edit().putString("n"+id,name).putLong("t"+id,time).commit();
   if(time>System.currentTimeMillis())schedule(Main.this,id,time);else cancel(id);
  }
  @JavascriptInterface public void cancel(int id){
   prefs(Main.this).edit().remove("n"+id).remove("t"+id).commit();
   getSystemService(AlarmManager.class).cancel(intent(Main.this,id));
   getSystemService(NotificationManager.class).cancel(id);
  }
 }
 public void onCreate(Bundle state){
  super.onCreate(state);
  String name=state==null?null:state.getString("capture");
  if(name!=null&&name.matches("receipt-[a-f0-9-]{36}[.]jpg")){
   shot=new File(getCacheDir(),name);
   output=Uri.parse("content://"+getPackageName()+".photos/"+name);
   draft=state.getString("draft");
  }
  File[] tmp=getCacheDir().listFiles();
  if(tmp!=null)for(File f:tmp)if(f.getName().startsWith("receipt-")&&!f.equals(shot)&&f.lastModified()<System.currentTimeMillis()-86400000L)f.delete();
  web=new WebView(this);
  android.widget.FrameLayout root=new android.widget.FrameLayout(this);
  root.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
  root.setBackgroundColor(0xfff3f9ff);
  web.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
  web.setHorizontalScrollBarEnabled(false);
  root.addView(web,new android.widget.FrameLayout.LayoutParams(-1,-1));
  setContentView(root);
  if(Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener((v,i)->{
   android.graphics.Insets s=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.ime()|WindowInsets.Type.displayCutout());
   v.setPadding(s.left,s.top,s.right,s.bottom);return WindowInsets.CONSUMED;});
  getWindow().getDecorView().setSystemUiVisibility(8192 | 16);
  getWindow().setStatusBarColor(0xfff3f9ff);
  WebSettings w=web.getSettings();
  w.setUserAgentString(w.getUserAgentString()+" Mosaedi/7.0 (sa.alsalhi.mosaedi.personal)");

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
     for(String asset:new String[]{"ui.css","store.js","places.js","ui.js"}){
      if(("https://appassets.androidplatform.net/"+asset).equals(uri.toString()))
       return new WebResourceResponse(asset.endsWith("css")?"text/css":"application/javascript","UTF-8",getAssets().open(asset));
     }
     File f=shot;
     if(f!=null&&("https://appassets.androidplatform.net/"+f.getName()).equals(uri.toString())){
      WebResourceResponse res=new WebResourceResponse("image/jpeg",null,new FileInputStream(f));
      res.setResponseHeaders(java.util.Collections.singletonMap("Cache-Control","no-store"));
      return res;
     }
     if("https://appassets.androidplatform.net/leaf.js".equals(uri.toString()))return new WebResourceResponse("application/javascript","UTF-8",getAssets().open("leaf.js"));
     if("https://appassets.androidplatform.net/leaf.css".equals(uri.toString()))return new WebResourceResponse("text/css","UTF-8",getAssets().open("leaf.css"));
     if(URL.equals(r.getUrl().toString()))return new WebResourceResponse("text/html","UTF-8",getAssets().open("index.html"));}catch(IOException e){}
    return new WebResourceResponse("text/plain","UTF-8",null);
   }
  });
  web.loadUrl(URL);
 }
 public void onRequestPermissionsResult(int n,String[] p,int[] result){
  if(n==3)locate();
  if(n==2)web.evaluateJavascript("notifyState()",null);
 }
 public void onBackPressed(){web.evaluateJavascript("back()",null);}
 protected void onStop(){if(listener!=null)finishFix(best==null?1:0);super.onStop();}
 protected void onDestroy(){if(isFinishing())clearShot();stopFix();web.destroy();super.onDestroy();}
}
