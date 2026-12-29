package io.github.steaf23.bingoreloaded.data.config;

import io.github.steaf23.bingoreloaded.data.core.DataStorage;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public abstract class ConfigurationOption<Data> {
    private final String configName;
    private ConfigurationOption.EditUpdateTime editUpdate = ConfigurationOption.EditUpdateTime.IMMEDIATE;

    public ConfigurationOption(String configName) {
        this.configName = configName;
    }

    public String getConfigName() {
        return this.configName;
    }

    public ConfigurationOption.EditUpdateTime getEditUpdateTime() {
        return this.editUpdate;
    }

    public ConfigurationOption<Data> withEditUpdate(ConfigurationOption.EditUpdateTime editUpdate) {
        this.editUpdate = editUpdate;
        return this;
    }

    public boolean canBeEdited() {
        return this.getEditUpdateTime() != ConfigurationOption.EditUpdateTime.IMPOSSIBLE;
    }

    public abstract Optional<Data> fromString(String var1);

    public abstract void toDataStorage(DataStorage var1, Data var2);

    public static enum EditUpdateTime {
        IMMEDIATE,
        AFTER_GAME,
        AFTER_SERVER_RESTART,
        AFTER_SESSION,
        IMPOSSIBLE;
    }

    public static class StringList extends ArrayList<String> {
        public StringList(List<String> in) {
            this.addAll(in);
        }
    }
}
