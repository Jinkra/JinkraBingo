package io.github.steaf23.bingoreloaded.data.config;

import io.github.steaf23.bingoreloaded.data.core.DataStorage;
import java.util.Optional;

public class NonSerializableOption<T> extends ConfigurationOption<T> {
    public NonSerializableOption(String configName) {
        super(configName);
        this.withEditUpdate(ConfigurationOption.EditUpdateTime.IMPOSSIBLE);
    }

    @Override
    public Optional<T> fromString(String value) {
        return Optional.empty();
    }

    @Override
    public void toDataStorage(DataStorage storage, T value) {
    }
}
