package com.nexo.life;
import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.widget.RemoteViews;

public final class Shortcuts extends AppWidgetProvider {
    static final String NOTE="com.nexo.life.NEW_NOTE",REMIND="com.nexo.life.NEW_REMINDER";
    @Override public void onUpdate(Context c,AppWidgetManager manager,int[] ids){
        RemoteViews views=new RemoteViews(c.getPackageName(),R.layout.shortcuts);
        int[] buttons={R.id.home,R.id.note,R.id.remind};
        String[] actions={Intent.ACTION_MAIN,NOTE,REMIND};
        for(int i=0;i<buttons.length;i++){
            Intent intent=new Intent(c,MainActivity.class).setAction(actions[i])
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP|Intent.FLAG_ACTIVITY_CLEAR_TOP);
            views.setOnClickPendingIntent(buttons[i],PendingIntent.getActivity(c,900+i,intent,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
        }
        manager.updateAppWidget(ids,views);
    }
}
