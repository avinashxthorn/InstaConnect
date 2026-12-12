package in.avi.instaconnect;
import android.app.*;
import android.os.*;
import android.content.*;
import android.widget.*;
import android.view.*;
import android.graphics.drawable.GradientDrawable;
import android.provider.Settings;
import android.security.keystore.*;
import android.util.Base64;
import java.security.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.io.*;
import java.net.*;
import org.json.*;
public class Main extends Activity {
 static final String base="https://instaconnect-avi-73.smokycomet1024.chatgpt.site/v1/";

 static SharedPreferences prefs(Context c){return c.getSharedPreferences("device",0);}
 static synchronized String vault(Context c,String input)throws Exception{
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
  if(!ks.containsAlias("ic")){
   KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");
   g.init(new KeyGenParameterSpec.Builder("ic",3).setBlockModes("GCM").setEncryptionPaddings("NoPadding").build());g.generateKey();
  }
  Key key=ks.getKey("ic",null);Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
  if(input!=null){
   cipher.init(Cipher.ENCRYPT_MODE,key);
   String value=Base64.encodeToString(cipher.getIV(),2)+":"+Base64.encodeToString(cipher.doFinal(input.getBytes("UTF-8")),2);
   if(!prefs(c).edit().putString("key",value).commit())throw new IOException();return "";
  }
  String[] data=prefs(c).getString("key","").split(":");
  cipher.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,Base64.decode(data[0],2)));
  return new String(cipher.doFinal(Base64.decode(data[1],2)),"UTF-8");
 }
 static JSONObject post(String[] auth,String route,JSONObject data)throws Exception{
  HttpURLConnection h=(HttpURLConnection)new URL(base+route).openConnection();
  try{
   h.setInstanceFollowRedirects(false);h.setConnectTimeout(9000);h.setReadTimeout(10000);
   h.setRequestMethod("POST");h.setDoOutput(true);h.setRequestProperty("Content-Type","application/json");
   h.setRequestProperty("X-Device-Token",auth[1]);h.setRequestProperty("OAI-Sites-Authorization","Bearer "+auth[2]);
   try(OutputStream os=h.getOutputStream()){os.write(data.put("owner",auth[0]).toString().getBytes("UTF-8"));}
   if(h.getResponseCode()!=200)throw new IOException("HTTP "+h.getResponseCode());
   try(BufferedReader r=new BufferedReader(new InputStreamReader(h.getInputStream(),"UTF-8"))){StringBuilder b=new StringBuilder();String line;while((line=r.readLine())!=null)b.append(line);return new JSONObject(b.toString());}
  }finally{h.disconnect();}
 }
 static final Object lock=new Object();
 static boolean stopped(Context c){return prefs(c).getBoolean("stop",false);}
 static JSONObject manage(Context c,String action,Object value)throws Exception{
  return post(vault(c,null).split(":",3),"manage",new JSONObject().put("action",action).put("value",value));
 }
 static void failure(Context c,String msg){
  prefs(c).edit().putString("issue",time(System.currentTimeMillis())+"  "+msg).apply();
 }
 static String time(long t){return java.text.DateFormat.getDateTimeInstance(3,3).format(new java.util.Date(t));}
 final int purple=0xff5642cb,ink=0xff201d3c,muted=0xff5e627a,red=0xffb52640,white=0xffffffff;
 final Handler ui=new Handler(Looper.getMainLooper());
 final java.util.concurrent.ExecutorService work=java.util.concurrent.Executors.newSingleThreadExecutor();
 LinearLayout root,body; ScrollView scroll;TextView note;
 JSONObject data=new JSONObject();int tab=0,generation=0;
 boolean busy=false,foreground;
 int dp(int n){return Math.round(getResources().getDisplayMetrics().density*n);}
 GradientDrawable shape(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}
 LinearLayout panel(LinearLayout parent,int color){
  LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(17),dp(14),dp(17),dp(16));l.setBackground(shape(color,20));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(12);parent.addView(l,lp);return l;
 }
 TextView txt(LinearLayout p,String s,int size,int color,boolean bold){
  TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,dp(3),0,dp(4));t.setLineSpacing(dp(2),1);
  if(bold)t.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));p.addView(t);return t;
 }
 Button btn(LinearLayout p,String label,int bg,int fg,View.OnClickListener click){
  Button b=new Button(this);b.setAllCaps(false);b.setText(label);b.setTextColor(fg);b.setTextSize(15);b.setBackground(shape(bg,14));b.setMinHeight(dp(48));b.setPadding(dp(9),dp(7),dp(9),dp(7));b.setOnClickListener(click);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(8);p.addView(b,lp);return b;
 }
 Button soft(LinearLayout p,String s,View.OnClickListener l){return btn(p,s,0xffefecff,purple,l);}
 EditText field(LinearLayout p,String hint,int max){
  EditText e=new EditText(this);e.setHint(hint);e.setTextSize(16);e.setTextColor(ink);e.setHintTextColor(muted);e.setPadding(dp(12),dp(12),dp(12),dp(12));e.setBackground(shape(0xfff4f4fa,12));e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(max)});e.setSaveEnabled(false);e.setImportantForAutofill(2);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(8);p.addView(e,lp);return e;
 }
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 boolean paired(){return prefs(this).contains("key");}
 void confirm(String title,String msg,Runnable action){
  new AlertDialog.Builder(this).setTitle(title).setMessage(msg).setNegativeButton("Cancel",null).setPositiveButton("Confirm",(d,i)->action.run()).show();
 }
 void request(String a,Object val){
  if(!paired())return;
  if(busy&&!a.equals("stop")){if(!a.equals("view"))toast("Please wait for the current request");return;}
  busy=true;int seq=++generation;note.setText(a.equals("stop")?"Stopped on phone · Contacting server…":"Syncing…");
  work.execute(()->{
   try{
    JSONObject response=manage(this,a,val);
    ui.post(()->{
     if(isDestroyed()||seq!=generation)return;
     busy=false;
     if(a.equals("resume"))prefs(this).edit().putBoolean("stop",false).commit();
     if(response.optBoolean("paused"))prefs(this).edit().putBoolean("stop",true).commit();
     boolean changed=!data.toString().equals(response.toString());data=response;
     note.setText(stopped(this)?"Stopped · No capture or replies":!Bridge.connected?"Listener inactive · Check notification access":data.optBoolean("online")?"Connected  •  "+time(data.optLong("last_seen")):"Waiting for phone sync");
     if(changed||!a.equals("view"))render();
     if(a.equals("reply"))toast("Reply queued. Check Activity for the outcome.");
    });
   }catch(Exception e){ui.post(()->{
    if(isDestroyed()||seq!=generation)return;busy=false;
    String message="HTTP 401".equals(e.getMessage())?"Pairing expired or revoked": "HTTP 409".equals(e.getMessage())?"Action expired or already used": "HTTP 400".equals(e.getMessage())?"Check connection, rules and approvals":"Could not reach the private Site";
    if(stopped(this))message="Stopped locally · Server sync pending";
    note.setText(message);if(!a.equals("view")){failure(this,message);toast(message);}
   });}
  });
 }
 void stopNow(){
  synchronized(lock){prefs(this).edit().putBoolean("stop",true).putLong("cutoff",System.currentTimeMillis()).commit();}
  render();request("stop",null);
 }
 protected void onCreate(Bundle b){
  super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  getWindow().setStatusBarColor(0xfff6f6fc);getWindow().setNavigationBarColor(0xfff6f6fc);
  getWindow().getDecorView().setSystemUiVisibility(0x2010);
  root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(0xfff6f6fc);
  root.setPadding(dp(16),dp(12),dp(16),dp(10));root.setOnApplyWindowInsetsListener((view,ins)->{view.setPadding(dp(16)+ins.getSystemWindowInsetLeft(),dp(12)+ins.getSystemWindowInsetTop(),dp(16)+ins.getSystemWindowInsetRight(),dp(10)+ins.getSystemWindowInsetBottom());return ins;});setContentView(root);
  txt(root,"InstaConnect",26,ink,true);
  note=txt(root,paired()?"Checking connection…":"Private Android companion",14,muted,false);
  scroll=new ScrollView(this);body=new LinearLayout(this);body.setOrientation(1);body.setPadding(0,dp(10),0,dp(6));scroll.addView(body);
  root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  if(!paired()){setup();return;}
  btn(root,"Emergency stop",0xffffe6ea,red,v->stopNow());
  LinearLayout nav=new LinearLayout(this);root.addView(nav);
  String[] names={"Home","Inbox","Rules","People","Logs"};
  for(int i=0;i<names.length;i++){
   int k=i;Button item=btn(nav,names[i],0,muted,v->{tab=k;render();scroll.scrollTo(0,0);request("view",null);});
   item.setTextSize(13);item.setPadding(0,0,0,0);item.setMinWidth(0);item.setLayoutParams(new LinearLayout.LayoutParams(0,dp(48),1));
  }
  render();
 }
 void setup(){
  LinearLayout hero=panel(body,ink);
  txt(hero,"Pair this phone",24,white,true);txt(hero,"Use your private Site to create a code. You never need to enter an Instagram password.",16,0xffe5e0ff,false);
  btn(hero,"Open InstaConnect Site",white,purple,v->startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(base.replace("/v1/","/")))));
  LinearLayout p=panel(body,white);txt(p,"Private pairing code",18,ink,true);txt(p,"Paste within five minutes. Keep it private and clear your clipboard history.",14,muted,false);
  EditText code=field(p,"Paste pairing code",12000);code.setInputType(129);
  btn(p,"Connect securely",purple,white,v->{
   String raw=code.getText().toString().trim();String[] a=raw.split(":",3);
   if(a.length!=3||!a[0].matches("[a-f0-9]{64}")||!a[1].matches("[a-f0-9]{48}")||a[2].isEmpty()){toast("Paste the full code from the Site");return;}
   code.setText("");v.setEnabled(false);note.setText("Pairing…");
   work.execute(()->{try{
    String token=post(a,"pair",new JSONObject()).getString("token");
    vault(this,a[0]+":"+token+":"+a[2]);runOnUiThread(()->{
     try{ClipboardManager m=getSystemService(ClipboardManager.class);ClipData clip=m.getPrimaryClip();if(clip!=null&&clip.getItemCount()>0&&raw.contentEquals(String.valueOf(clip.getItemAt(0).getText())))m.clearPrimaryClip();}catch(Exception ignored){}
     recreate();
    });
   }catch(Exception ex){runOnUiThread(()->{v.setEnabled(true);note.setText("Pairing failed · Check network or create a new code");});}});
  });
  txt(body,"Android grants access to notifications across apps. InstaConnect filters for Instagram messages and sends previews to your private Site. Any signed-in Instagram account may be included.",15,muted,false);
 }
 JSONArray array(String key){JSONArray a=data.optJSONArray(key);return a==null?new JSONArray():a;}
 boolean approved(String id){JSONArray c=array("contacts");for(int i=0;i<c.length();i++)if(c.optJSONObject(i).optString("contact").equals(id))return true;return false;}
 void render(){
  body.removeAllViews();LinearLayout nav=(LinearLayout)root.getChildAt(root.getChildCount()-1);
  for(int i=0;i<nav.getChildCount();i++){TextView t=(TextView)nav.getChildAt(i);t.setTextColor(i==tab?purple:muted);t.setBackground(shape(i==tab?0xffeae6ff:0,14));}
  boolean stopped=stopped(this),auto=data.optBoolean("auto_reply");
  if(stopped){
   LinearLayout p=panel(body,0xffffe6ea);txt(p,"Emergency stop active",18,red,true);txt(p,"Capture and replies are blocked on this phone. Already submitted actions cannot be recalled.",15,ink,false);
   btn(p,"Resume with auto-reply off",white,red,v->confirm("Resume?", "Allow notification sync again and discard pending replies.",()->request("resume",null)));
  }
  if(tab==0){
   LinearLayout p=panel(body,ink);
   txt(p,"INSTAGRAM   /   ANDROID",12,0xffc9bfff,true);
   txt(p,stopped?"Paused":!Bridge.connected?"Listener offline":data.optBoolean("online")?"Connected":"Awaiting sync",24,white,true);
   txt(p,"Auto-reply "+(auto&&!stopped?"on":"off")+"    •    "+array("contacts").length()+" approved",16,0xffe3ddff,false);
   txt(p,array("messages").length()+" previews    •    "+data.optInt("queued")+" queued",15,0xffe3ddff,false);
   btn(p,"Notification access",white,purple,v->startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
   LinearLayout guide=panel(body,white);txt(guide,"Getting started",18,ink,true);
   txt(guide,"Enable notification access, then wait for a new Instagram DM. Approve a conversation in People and add a rule before switching on automatic replies.",15,muted,false);
   soft(guide,"Refresh connection",v->request("view",null));
   txt(body,"Replies use active notification actions. Android submission cannot confirm Instagram delivery.",14,muted,false);
   soft(body,"Open private Site",v->startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(base.replace("/v1/","/")))));
   btn(body,"Forget this phone",white,red,v->confirm("Remove local pairing?","Also use Disconnect & clear on the Site to revoke credentials and erase history.",()->{
    synchronized(lock){prefs(this).edit().clear().commit();}generation++;recreate();
   }));
   return;
  }
  txt(body,new String[]{"","Message history","Automatic replies","Approved contacts","Activity"}[tab],22,ink,true);
  if(tab==2){
   LinearLayout p=panel(body,white);txt(p,"Exact match  •  "+(auto?"On":"Off"),18,ink,true);
   txt(p,"Only approved conversations. Matches ignore case and outer spaces. One automatic reply per minute. Saving rules turns automation off.",14,muted,false);
   if(auto)soft(p,"Disable auto-reply",v->request("disable",null));
   else if(!stopped)soft(p,"Enable auto-reply",v->confirm("Enable automation?","New matching messages from approved conversations can receive replies without confirmation.",()->request("enable",null)));
   if(array("rules").length()<10)btn(p,"Add a rule",purple,white,v->edit(null,-1));
  }
  if(tab==3)txt(body,"Approve only conversations you recognize. Groups and notifications without a stable conversation or person ID are excluded from automation.",15,muted,false);
  if(tab==4){String issue=prefs(this).getString("issue","");if(!issue.isEmpty())txt(body,"Last phone issue · "+issue,14,red,false);}
  JSONArray items=array(new String[]{"","messages","rules","contacts","logs"}[tab]);
  if(items.length()==0)txt(body,new String[]{"","Waiting for new Instagram notifications.","No saved rules.","No approved conversations yet.","No server events yet."}[tab],15,muted,false);
  for(int i=0;i<items.length();i++){
   JSONObject m=items.optJSONObject(i);int index=i;LinearLayout p=panel(body,white);
   if(tab==4){txt(p,display(m.optString("event")),16,ink,true);txt(p,time(m.optLong("at")),14,muted,false);}
   if(tab==2){txt(p,m.optString("match"),17,ink,true);txt(p,m.optString("reply"),16,muted,false);soft(p,"Edit rule",v->edit(m,index));soft(p,"Remove",v->save(index,null));}
   if(tab==3){txt(p,m.optString("sender"),17,ink,true);txt(p,"Conversation "+m.optString("contact").substring(0,8),14,muted,false);soft(p,"Remove approval",v->request("remove",m.optString("contact")));}
   if(tab==1)message(p,m,false);
  }
  if(tab==3){
   txt(body,"Recent conversations",18,ink,true);java.util.HashSet<String> shown=new java.util.HashSet<>();
   JSONArray messages=array("messages");
   for(int i=0;i<messages.length();i++){JSONObject m=messages.optJSONObject(i);String id=m.optString("contact");
    if(!approved(id)&&shown.add(id.isEmpty()?m.optString("sender"):id))message(panel(body,white),m,true);}
  }
 }
 String display(String s){
  switch(s){
   case "submitted_to_android":return "Submitted to Android · Delivery unconfirmed";
   case "failed":return "Reply failed";
   case "unavailable":return "Reply action unavailable";
   case "outcome_unknown":return "Outcome unknown · No automatic retry";
   case "claimed":return "Checking notification";
   case "new":return "Received";
   default:return s;
  }
 }
 void message(LinearLayout p,JSONObject m,boolean people){
  String who=m.optString("sender"),key=m.optString("contact"),id=m.optString("message_id");
  txt(p,who,17,ink,true);txt(p,time(m.optLong("at")),13,muted,false);txt(p,m.optString("text"),16,ink,false);
  if(people){
   if(key.isEmpty())txt(p,"No stable private conversation ID",14,muted,false);
   else if(m.optBoolean("supported"))soft(p,"Approve · "+key.substring(0,8),v->confirm("Approve "+who+"?","Matching rules may reply automatically to this conversation when enabled.",()->request("approve",id)));
   else txt(p,"Unsupported reply action",14,red,false);
  }else{
   String state=m.optString("state");boolean can=m.optBoolean("replyable")&&!stopped(this);
   String label=!m.optBoolean("supported")?"Unsupported reply action":state.equals("new")&&!can?"Reply unavailable · Offline or expired":display(state);
   txt(p,label,14,(!m.optBoolean("supported")||state.equals("failed")||state.equals("unavailable"))?red:muted,true);
   if(can)soft(p,"Reply",v->edit(m,-2));
  }
 }
 void edit(JSONObject m,int index){
  boolean reply=index==-2;LinearLayout p=new LinearLayout(this);p.setOrientation(1);p.setPadding(dp(20),0,dp(20),0);
  EditText match=reply?null:field(p,"When the message is…",500),out=field(p,"Reply text",500);
  if(m!=null&&!reply){match.setText(m.optString("match"));out.setText(m.optString("reply"));}
  AlertDialog d=new AlertDialog.Builder(this).setTitle(reply?"Reply to "+m.optString("sender"):"Exact match rule").setView(p).setNegativeButton("Cancel",null).setPositiveButton(reply?"Queue reply":"Save",null).create();
  d.show();d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  d.getButton(-1).setOnClickListener(v->{
   String text=out.getText().toString().trim();
   if(text.isEmpty()||(!reply&&match.getText().toString().trim().isEmpty())){toast("Complete the fields");return;}
   try{if(reply)request("reply",new JSONObject().put("message_id",m.getString("message_id")).put("text",text));
   else save(index,new JSONObject().put("match",match.getText().toString().trim()).put("reply",text));d.dismiss();}catch(Exception e){toast("Unable to save");}
  });
 }
 void save(int index,JSONObject value){
  JSONArray old=array("rules"),rules=new JSONArray();
  for(int i=0;i<old.length();i++){if(i!=index)rules.put(old.opt(i));else if(value!=null)rules.put(value);}
  if(index==-1)rules.put(value);request("rules",rules);
 }
 final Runnable refresh=new Runnable(){public void run(){if(foreground&&paired()){request(stopped(Main.this)&&!data.optBoolean("paused")?"stop":"view",null);ui.postDelayed(this,18000);}}};
 protected void onResume(){super.onResume();foreground=true;refresh.run();}
 protected void onPause(){foreground=false;ui.removeCallbacks(refresh);super.onPause();}
 protected void onDestroy(){work.shutdown();super.onDestroy();}
}
