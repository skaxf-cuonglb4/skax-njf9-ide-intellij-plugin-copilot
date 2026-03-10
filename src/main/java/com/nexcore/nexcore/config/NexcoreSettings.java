package com.nexcore.nexcore.config;

import com.intellij.openapi.components.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@State(
        name = "NexcoreSettings",
        storages = {
                @Storage("nexcore_settings.xml") // IDE config folder (application-level)
                // For project-level settings: @Storage(StoragePathMacros.WORKSPACE_FILE)
        }
)
@Service(Service.Level.APP) // application-level service; use PROJECT for project-level
public final class NexcoreSettings implements PersistentStateComponent<NexcoreSettings.State> {

    public static class State {
        public String baseUrl = "http://vm-nc-idevs-6:8091"; // default
        public String domain  = "";
        public boolean autoLogin = false;
        public int timeoutSeconds = 30;
    }

    private State state = new State();

    public static NexcoreSettings getInstance() {
        return ServiceManager.getService(NexcoreSettings.class);
    }

    @Override public @Nullable State getState() { return state; }

    @Override public void loadState(@NotNull State state) { this.state = state; }

    // Convenience getters/setters
    public String getBaseUrl() { return state.baseUrl; }
    public void setBaseUrl(String s) { state.baseUrl = s; }

    public String getDomain() { return state.domain; }
    public void setDomain(String d) { state.domain = d; }

    public boolean isAutoLogin() { return state.autoLogin; }
    public void setAutoLogin(boolean v) { state.autoLogin = v; }

    public int getTimeoutSeconds() { return state.timeoutSeconds; }
    public void setTimeoutSeconds(int v) { state.timeoutSeconds = v; }
}