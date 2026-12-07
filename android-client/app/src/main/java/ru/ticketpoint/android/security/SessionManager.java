package ru.ticketpoint.android.security;

import ru.ticketpoint.android.model.ApiModels;

public final class SessionManager {
    private final EncryptedTokenStore store;
    private final Object refreshLock = new Object();
    private volatile String accessToken;
    private volatile ApiModels.User user;

    public SessionManager(EncryptedTokenStore store) {
        this.store = store;
    }

    public void apply(ApiModels.Tokens tokens) {
        accessToken = tokens.accessToken;
        user = tokens.user;
        store.save(tokens.refreshToken);
    }

    public String accessToken() {
        return accessToken;
    }

    public String refreshToken() {
        return store.load();
    }

    public ApiModels.User user() {
        return user;
    }

    public void setUser(ApiModels.User user) {
        this.user = user;
    }

    public Object refreshLock() {
        return refreshLock;
    }

    public boolean hasAccessToken() {
        return accessToken != null && !accessToken.isEmpty();
    }

    public boolean hasRefreshToken() {
        String token = refreshToken();

        return token != null && !token.isEmpty();
    }

    public void clear() {
        accessToken = null;
        user = null;
        store.clear();
    }
}
