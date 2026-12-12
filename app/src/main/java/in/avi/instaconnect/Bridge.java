package in.avi.instaconnect;
import android.app.*;
import android.service.notification.*;
import android.os.*;
import android.content.*;
import org.json.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;
public class Bridge extends NotificationListenerService {
 static final String IG="com.instagram.android";
 ScheduledExecutorService pool;
 volatile boolean active;
 static volatile boolean connected;
 final Map<String,JSONObject> pending=new LinkedHashMap<>();
 long since;
 public void onListenerConnected(){
  if(active)return;connected=active=true;since=System.currentTimeMillis();
  pool=Executors.newSingleThreadScheduledExecutor();pool.scheduleWithFixedDelay(this::sync,0,20,TimeUnit.SECONDS);
 }
 public void onListenerDisconnected(){connected=active=false;if(pool!=null)pool.shutdownNow();}
 public void onDestroy(){onListenerDisconnected();super.onDestroy();}
 static Notification.Action action(Notification n){
  if(n.actions!=null)for(Notification.Action a:n.actions){
   RemoteInput[] r=a.getRemoteInputs();
   if(Policy.reply(a.actionIntent!=null&&IG.equals(a.actionIntent.getCreatorPackage()),
       r==null?0:r.length,r!=null&&r.length==1&&r[0].getAllowFreeFormInput(),a.getSemanticAction(),a.title))return a;
  }return null;
 }
 static String hash(String raw)throws Exception{
  StringBuilder id=new StringBuilder();
  for(byte b:MessageDigest.getInstance("SHA-256").digest(raw.getBytes("UTF-8")))id.append(String.format(Locale.ROOT,"%02x",b&255));
  return id.toString();
 }
 JSONObject event(StatusBarNotification s)throws Exception{
  Notification n=s.getNotification();
  if(!IG.equals(s.getPackageName())||!Notification.CATEGORY_MESSAGE.equals(n.category)||(n.flags&Notification.FLAG_GROUP_SUMMARY)!=0||s.getPostTime()<Math.max(since,Main.prefs(this).getLong("cutoff",0)))return null;
  String sender=String.valueOf(n.extras.getCharSequence(Notification.EXTRA_TITLE,"")),text=String.valueOf(n.extras.getCharSequence(Notification.EXTRA_TEXT,""));
  String person=null;
  long t=n.when>0?n.when:s.getPostTime();
  Parcelable[] history=n.extras.getParcelableArray(Notification.EXTRA_MESSAGES);
  if(history!=null&&history.length>0&&history[history.length-1] instanceof Bundle){
   Bundle m=(Bundle)history[history.length-1];
   if(m.get("sender_person")==null&&m.get("sender")==null)return null;
   if(m.get("sender_person") instanceof Person)person=((Person)m.get("sender_person")).getKey();
   text=String.valueOf(m.getCharSequence("text",""));t=m.getLong("time",t);
  }
  if(t<since-5000||t>System.currentTimeMillis()+60000||text.trim().isEmpty()||sender.trim().isEmpty()||text.length()>500||sender.length()>500)return null;
  String raw=new JSONArray().put(s.getKey()).put(t).put(sender).put(text).toString();
  JSONObject e=new JSONObject().put("message_id",hash(raw)).put("sender",sender).put("text",text).put("replyable",action(n)!=null);
  String shortcut=n.getShortcutId();
  if(Policy.canApprove(n.extras.getBoolean("android.isGroupConversation")||n.extras.getCharSequence("android.conversationTitle")!=null,shortcut,person)){
   e.put("contact",hash(new JSONArray().put(s.getUser().getIdentifier()).put(shortcut).put(person).put(sender).toString()));
  }
  return e;
 }
 public void onNotificationPosted(StatusBarNotification s){
  if(!active||Main.stopped(this)||!IG.equals(s.getPackageName())||!Main.prefs(this).contains("key"))return;
  try{JSONObject e=event(s);if(e==null)return;if(!e.optBoolean("replyable"))Main.failure(this,"Unsupported Instagram reply action");pool.execute(()->{pending.put(e.optString("message_id"),e);if(pending.size()>60)pending.remove(pending.keySet().iterator().next());sync();});}catch(Exception ignored){Main.failure(this,"Could not process notification");}
 }
 String deliver(JSONObject c,String bound)throws Exception{
  if(!active||!Main.prefs(this).contains("key")||System.currentTimeMillis()>=c.getLong("expires"))return "unavailable";
  for(StatusBarNotification s:getActiveNotifications()){
   JSONObject e=event(s);if(e==null||!e.getString("message_id").equals(c.getString("message_id")))continue;
   Notification.Action a=action(s.getNotification());if(a==null)return "unavailable";
   RemoteInput[] r=a.getRemoteInputs();Intent i=new Intent();Bundle b=new Bundle();b.putCharSequence(r[0].getResultKey(),c.getString("text"));RemoteInput.addResultsToIntent(r,i,b);
   synchronized(Main.lock){
    if(!Policy.canSend(active,Main.stopped(this),Main.prefs(this).contains("key")&&Main.vault(this,null).equals(bound),System.currentTimeMillis(),c.getLong("expires")))return "unavailable";
    try{a.actionIntent.send(this,0,i);return "submitted_to_android";}catch(PendingIntent.CanceledException|SecurityException ex){return "failed";}
   }
  }return "unavailable";
 }
 void sync(){
  if(!active||!Main.prefs(this).contains("key")||Main.stopped(this)){pending.clear();return;}
  String result=null;
  try{
   String bound=Main.vault(this,null);
   String[] auth=bound.split(":",3);JSONArray events=new JSONArray();
   for(JSONObject e:pending.values()){events.put(e);if(events.length()==4)break;}
   if(Main.stopped(this))return;
   JSONObject response=Main.post(auth,"sync",new JSONObject().put("access",true).put("events",events));
   for(int j=0;j<events.length();j++)pending.remove(events.getJSONObject(j).getString("message_id"));
   JSONObject c=response.optJSONObject("command");
   if(c==null)return;
   if(!active||Main.stopped(this)||!Main.prefs(this).contains("key")||!bound.equals(Main.vault(this,null)))return;
   boolean allowed=Main.manage(this,"check",c.getString("command_id")).optBoolean("allowed");
   if(!allowed)return;
   try{result=deliver(c,bound);}catch(Exception e){result="failed";}
   if(!"submitted_to_android".equals(result))Main.failure(this,"failed".equals(result)?"Reply failed":"Reply action no longer available");
   Main.post(auth,"ack",new JSONObject().put("command_id",c.getString("command_id")).put("result",result));
  }catch(Exception ex){
   Main.failure(this,result==null?"Sync or authorization failed":"Receipt failed · "+result+" · Delivery unconfirmed");
  }
 }
}
