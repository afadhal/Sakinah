package com.fadhalu.duacollection;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        Alarms.notify(c, i.getStringExtra("kind"), i.getStringExtra("sound"), i.getIntExtra("id", 1), i.getStringExtra("title"), i.getStringExtra("text"));
    }
}
