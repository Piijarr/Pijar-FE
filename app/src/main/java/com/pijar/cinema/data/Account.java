package com.pijar.cinema.data;

import android.app.Activity;
import android.content.Context;

import androidx.credentials.ClearCredentialStateRequest;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.ClearCredentialException;
import androidx.credentials.exceptions.GetCredentialException;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.TaskCompletionSource;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.pijar.cinema.R;

public final class Account {
    private final FirebaseAuth auth = FirebaseAuth.getInstance();

    public FirebaseUser user() {
        return auth.getCurrentUser();
    }

    public String name() {
        FirebaseUser u = user();
        if (u == null) return "";
        return u.getDisplayName() != null && !u.getDisplayName().trim().isEmpty()
                ? u.getDisplayName().trim()
                : String.valueOf(u.getEmail()).split("@")[0];
    }

    public boolean googleUser() {
        return user() != null
                && user().getProviderData().stream()
                        .anyMatch(
                                info ->
                                        GoogleAuthProvider.PROVIDER_ID.equals(
                                                info.getProviderId()));
    }

    public Task<AuthResult> signIn(String email, String password) {
        return auth.signInWithEmailAndPassword(email, password);
    }

    public Task<AuthResult> register(String name, String email, String password) {
        return auth.createUserWithEmailAndPassword(email, password)
                .onSuccessTask(
                        result ->
                                result.getUser()
                                        .updateProfile(
                                                new UserProfileChangeRequest.Builder()
                                                        .setDisplayName(name)
                                                        .build())
                                        .onSuccessTask(ignored -> result.getUser().getIdToken(true))
                                        .continueWith(task -> result));
    }

    public Task<AuthResult> google(Activity activity) {
        GetSignInWithGoogleOption option =
                new GetSignInWithGoogleOption.Builder(
                                activity.getString(R.string.default_web_client_id))
                        .build();
        GetCredentialRequest request =
                new GetCredentialRequest.Builder().addCredentialOption(option).build();
        TaskCompletionSource<String> source = new TaskCompletionSource<>();
        CredentialManager.create(activity)
                .getCredentialAsync(
                        activity,
                        request,
                        null,
                        activity.getMainExecutor(),
                        new CredentialManagerCallback<
                                GetCredentialResponse, GetCredentialException>() {
                            @Override
                            public void onResult(GetCredentialResponse result) {
                                Credential credential = result.getCredential();
                                try {
                                    if (!(credential instanceof CustomCredential)
                                            || !GoogleIdTokenCredential
                                                    .TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                                                    .equals(credential.getType())) {
                                        throw new IllegalArgumentException("Pilih akun Google.");
                                    }
                                    source.setResult(
                                            GoogleIdTokenCredential.createFrom(credential.getData())
                                                    .getIdToken());
                                } catch (Exception error) {
                                    source.setException(error);
                                }
                            }

                            @Override
                            public void onError(GetCredentialException error) {
                                source.setException(error);
                            }
                        });
        return source.getTask()
                .onSuccessTask(
                        token ->
                                auth.signInWithCredential(
                                        GoogleAuthProvider.getCredential(token, null)));
    }

    public void signOut(Context context) {
        auth.signOut();
        CredentialManager.create(context)
                .clearCredentialStateAsync(
                        new ClearCredentialStateRequest(),
                        null,
                        context.getMainExecutor(),
                        new CredentialManagerCallback<Void, ClearCredentialException>() {
                            @Override
                            public void onResult(Void ignored) {}

                            @Override
                            public void onError(ClearCredentialException ignored) {}
                        });
    }
}
