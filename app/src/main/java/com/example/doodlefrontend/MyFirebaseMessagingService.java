package com.example.doodlefrontend;

import android.util.Log;

import androidx.annotation.NonNull;

import com.example.doodlefrontend.repository.RoomRepository;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

import dagger.hilt.EntryPoint;
import dagger.hilt.EntryPoints;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;

public class MyFirebaseMessagingService extends FirebaseMessagingService {

    @EntryPoint
    @InstallIn(SingletonComponent.class)
    public interface MessagingServiceEntryPoint {
        RoomRepository roomRepository();
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        super.onMessageReceived(message);

        Map<String, String> data = message.getData();
        String text = data.get("text");
        String color = data.get("color");
        String font = data.get("font");
        String size = data.get("size");
        Long roomCode = parseRoomCode(data);

        Log.d("hi", "onMessageReceived: " + message + " message " + data);

        if (text != null) {
            MessagingServiceEntryPoint entryPoint = EntryPoints.get(
                    getApplicationContext(),
                    MessagingServiceEntryPoint.class
            );

            entryPoint.roomRepository().applyFcmUpdateBlocking(
                    roomCode,
                    text,
                    color,
                    font,
                    size
            );
        }
    }

    private Long parseRoomCode(Map<String, String> data) {
        String raw = data.get("roomCode");
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
