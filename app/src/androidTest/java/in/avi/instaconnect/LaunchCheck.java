package in.avi.instaconnect;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

/** Inspect the native view tree without capturing the protected pairing screen. */
public class LaunchCheck extends Instrumentation {
    @Override public void onCreate(Bundle arguments) {
        super.onCreate(arguments);
        start();
    }
    private boolean has(View view, String text) {
        if (view instanceof TextView && text.contentEquals(((TextView)view).getText())) return true;
        if (view instanceof ViewGroup) {
            ViewGroup g=(ViewGroup)view;
            for (int i=0;i<g.getChildCount();i++) if (has(g.getChildAt(i),text)) return true;
        }
        return false;
    }
    @Override public void onStart() {
        Bundle result=new Bundle();
        try {
            Intent launch=new Intent(getTargetContext(),Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            Activity activity=startActivitySync(launch);
            waitForIdleSync();
            runOnMainSync(()->{
                View root=activity.getWindow().getDecorView();
                result.putBoolean("title",has(root,"Pair this phone"));
                result.putBoolean("connect",has(root,"Connect securely"));
                result.putBoolean("site",has(root,"Open InstaConnect Site"));
            });
            boolean ok=result.getBoolean("title")&&result.getBoolean("connect")&&result.getBoolean("site");
            result.putString("launchCheck",ok?"passed":"failed");
            finish(ok?Activity.RESULT_OK:Activity.RESULT_CANCELED,result);
        } catch (Throwable error) {
            result.putString("failure",error.toString());
            finish(Activity.RESULT_CANCELED,result);
        }
    }
}
