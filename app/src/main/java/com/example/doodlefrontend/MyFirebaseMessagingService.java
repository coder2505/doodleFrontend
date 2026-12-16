package com.example.doodlefrontend;

import android.util.Log;

import androidx.annotation.NonNull;

import com.example.doodlefrontend.repository.FcmTokenRepository;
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
        FcmTokenRepository fcmTokenRepository();
    }

    @Override
    public void onRegistered(@NonNull String installationId) {
        super.onRegistered(installationId);
        handleRegisteredToken(installationId);
    }

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        handleRegisteredToken(token);
    }

    private void handleRegisteredToken(@NonNull String token) {
        Log.d("FCM", "FCM registration token received");
        MessagingServiceEntryPoint entryPoint = EntryPoints.get(
                getApplicationContext(),
                MessagingServiceEntryPoint.class
        );
        FcmTokenRepository repo = entryPoint.fcmTokenRepository();
        repo.onTokenRegistered(token);
        repo.syncIfNeededBlocking(token);
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        super.onMessageReceived(message);

        Map<String, String> data = message.getData();
        boolean updated = Boolean.parseBoolean(data.get("updated"));
        Long roomCode = parseRoomCode(data);

        Log.d("hi", "onMessageReceived: " + message + " message " + data);

        if (updated) {
            MessagingServiceEntryPoint entryPoint = EntryPoints.get(
                    getApplicationContext(),
                    MessagingServiceEntryPoint.class
            );

            entryPoint.roomRepository().syncRoomFromFcmBlocking(
                    roomCode,
                    data.get("backgroundColor"),
                    data.get("bitmapHash"),
                    data.get("updatedByUser")
            );
        }
    }

    private Long parseRoomCode(Map<String, String> data) {
        String raw = data.get("roomCode");
        if (raw == null || raw.isBlank()) {
            raw = data.get("roomId");
        }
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
