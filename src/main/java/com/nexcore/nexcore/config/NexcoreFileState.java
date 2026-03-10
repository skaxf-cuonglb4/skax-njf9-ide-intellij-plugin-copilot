package com.nexcore.nexcore.config;


import com.intellij.openapi.components.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

@State(
        name = "NexcoreFileState",
        storages = @Storage("nexcore_file_state.xml")
)
@Service(Service.Level.APP)
public final class NexcoreFileState implements PersistentStateComponent<NexcoreFileState.State> {

    public static class State {
        public String metadataDir = "";        // .../metadata/.nexcore_j2ee
        public String templatesDir = "";       // .../metadata/.nexcore_j2ee/template
        public String schemaDir = "";          // .../metadata/.nexcore_j2ee/schema
        public String databasesJsonPath = "";  // .../metadata/.nexcore_j2ee/databases.json

        public List<String> databaseIds = new ArrayList<>();

        public long lastUpdatedEpochMs = 0L;
        public String lastBaseUrl = "";
        public String lastUserId = "";
    }

    private State state = new State();

    public static NexcoreFileState getInstance() {
        return ServiceManager.getService(NexcoreFileState.class);
    }

    @Override public @Nullable State getState() { return state; }

    @Override public void loadState(@NotNull State s) { this.state = s; }

    public void setAll(String metadataDir, String templatesDir, String schemaDir,
                       String databasesJsonPath, List<String> dbIds,
                       String baseUrl, String userId) {
        state.metadataDir = metadataDir;
        state.templatesDir = templatesDir;
        state.schemaDir = schemaDir;
        state.databasesJsonPath = databasesJsonPath;
        state.databaseIds = new ArrayList<>(dbIds);
        state.lastUpdatedEpochMs = System.currentTimeMillis();
        state.lastBaseUrl = baseUrl;
        state.lastUserId = userId;
    }

    // Convenience getters
    public String getTemplatesDir() { return state.templatesDir; }
    public String getSchemaDir() { return state.schemaDir; }
    public String getDatabasesJsonPath() { return state.databasesJsonPath; }
    public List<String> getDatabaseIds() { return new ArrayList<>(state.databaseIds); }
}
