package com.example.ongtre;

import android.content.Context;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;

import com.facebook.AccessToken;
import com.facebook.CallbackManager;
import com.facebook.FacebookCallback;
import com.facebook.FacebookException;
import com.facebook.FacebookSdk;
import com.facebook.login.LoginManager;
import com.facebook.login.LoginResult;

import java.util.Arrays;
import java.util.Collection;

/** The Android SDK returns a short-lived access token. Only Firebase opens the ledger. */
final class FacebookSignIn {
    interface Listener {
        void success(String accessToken);
        void cancelled();
        void failed();
    }

    static boolean configured(Context context) {
        return !context.getString(R.string.facebook_app_id).isEmpty()
                && !context.getString(R.string.facebook_client_token).isEmpty();
    }

    // The manifest disables FacebookInitProvider so an unconfigured SDK cannot block other logins.
    @SuppressWarnings("deprecation")
    private static void initialize(Context context) {
        if (!FacebookSdk.isInitialized()) FacebookSdk.sdkInitialize(context.getApplicationContext());
    }

    static Runnable register(ComponentActivity activity, Listener listener) {
        initialize(activity);
        LoginManager login = LoginManager.getInstance();
        CallbackManager callbacks = CallbackManager.Factory.create();
        login.registerCallback(callbacks, new FacebookCallback<LoginResult>() {
            @Override public void onSuccess(LoginResult result) {
                AccessToken token = result.getAccessToken();
                if (token.isExpired() || token.getToken().isEmpty()) listener.failed();
                else listener.success(token.getToken());
            }

            @Override public void onCancel() { listener.cancelled(); }
            @Override public void onError(FacebookException ignored) { listener.failed(); }
        });
        // Register on every creation, before STARTED, so Android can redeliver after rotation.
        // The Facebook SDK contract forwards the result to callbacks itself.
        ActivityResultLauncher<Collection<? extends String>> launcher = activity.registerForActivityResult(
                login.createLogInActivityResultContract(callbacks), ignored -> {});
        return () -> launcher.launch(Arrays.asList("public_profile", "email"));
    }

    static void logOut(Context context) {
        if (!configured(context)) return;
        try {
            initialize(context);
            LoginManager.getInstance().logOut();
        } catch (FacebookException | IllegalStateException ignored) {
            // A provider failure must not prevent Firebase sign-out or credential clearing.
        }
    }

    private FacebookSignIn() {}
}
