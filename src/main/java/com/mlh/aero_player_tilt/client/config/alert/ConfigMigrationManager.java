package com.mlh.aero_player_tilt.client.config.alert;

import com.mlh.aero_player_tilt.client.config.Config;

public class ConfigMigrationManager {
    private static final int UNVERSIONED_SCHEMA = 7;

    private static boolean promptShownThisSession = false;

    public static boolean needsResetPrompt() {
        int version = Config.CONFIG_SCHEMA_VERSION.get();
        if (version == 0) version = UNVERSIONED_SCHEMA;

        return version < Config.CURRENT_CONFIG_SCHEMA;
    }

    public static void markAccepted() {
        Config.CONFIG_SCHEMA_VERSION.set(Config.CURRENT_CONFIG_SCHEMA);
        Config.SPEC.save();
        promptShownThisSession = true;
    }

    public static boolean wasPromptShown() {
        return promptShownThisSession;
    }
}
