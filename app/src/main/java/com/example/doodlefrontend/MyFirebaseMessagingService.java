package com.example.doodlefrontend;

import android.util.Log;

import androidx.annotation.NonNull;

import com.example.doodlefrontend.model.DoodleFont;
import com.example.doodlefrontend.services.WidgetUpdater;
import com.example.doodlefrontend.utils.SharedPrefManager;
import com.example.doodlefrontend.views.widget.Widget;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import dagger.hilt.EntryPoint;
import dagger.hilt.EntryPoints;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;

public class MyFirebaseMessagingService extends FirebaseMessagingService {

    @EntryPoint
    @InstallIn(SingletonComponent.class)
    public interface MessagingServiceEntryPoint {
        Widget widget();
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        super.onMessageReceived(message);

        String text = message.getData().get("text");
        String color = message.getData().get("color");
        String font = message.getData().get("font");
        String size = message.getData().get("size");
        String resolvedSize = (size != null && !size.isBlank())
                ? size
                : SharedPrefManager.INSTANCE.getSize(SharedPrefManager.DEFAULT_SIZE);

        Log.d("hi", "onMessageReceived: " + message + " message " +message.getData());

        DoodleFont parsedFont = DoodleFont.fromKeyOrNull(font);
        String resolvedFont = (parsedFont != null)
                ? parsedFont.name()
                : SharedPrefManager.INSTANCE.getDoodleFont().name();

        if(color==null) color = "#77314d";
        else{
            color = String.format("#%06X", (0xFFFFFF & Integer.parseInt(color)));
        }

        if (text != null) {

            MessagingServiceEntryPoint entryPoint = EntryPoints.get(
                    getApplicationContext(),
                    MessagingServiceEntryPoint.class
            );

            Widget widget = entryPoint.widget();

            SharedPrefManager.INSTANCE.setText(text);
            if (parsedFont != null) {
                SharedPrefManager.INSTANCE.setFont(resolvedFont);
            }
            if (size != null && !size.isBlank()) {
                SharedPrefManager.INSTANCE.setSize(resolvedSize);
            }
            WidgetUpdater.update(getApplicationContext(), widget, text, color, resolvedFont, resolvedSize);
        }

    }
}
