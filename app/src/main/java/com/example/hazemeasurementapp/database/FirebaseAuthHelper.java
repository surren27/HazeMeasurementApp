
package com.example.hazemeasurementapp.database;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class FirebaseAuthHelper {

    public interface AuthCallback {
        void onSuccess();
        void onFailure(Exception exception);
    }

    public static void ensureSignedIn(AuthCallback callback) {

        FirebaseAuth auth = FirebaseAuth.getInstance();

        FirebaseUser currentUser = auth.getCurrentUser();

        if (currentUser != null) {
            callback.onSuccess();
            return;
        }

        auth.signInAnonymously()
                .addOnCompleteListener(task -> {

                    if (task.isSuccessful()) {
                        callback.onSuccess();
                    } else {
                        Exception exception = task.getException();

                        callback.onFailure(
                                exception != null
                                        ? exception
                                        : new Exception(
                                        "Firebase sign-in failed."
                                )
                        );
                    }
                });
    }
}
