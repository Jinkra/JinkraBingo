package io.github.steaf23.bingoreloaded.data.config;

import io.github.steaf23.bingoreloaded.data.core.DataStorage;
import java.util.Locale;
import java.util.Optional;
import org.jetbrains.annotations.Nullable;

public class EnumOption<T extends Enum<T>> extends ConfigurationOption<T> {
    private final T defaultValue;
    private final Class<T> enumClass;

    public EnumOption(String configName, Class<T> enumClass, T defaultValue) {
        super(configName);
        this.enumClass = enumClass;
        this.defaultValue = defaultValue;
    }

    @Nullable
    @Override
    public Optional<T> fromString(String value) {
        try {
            return Optional.of(Enum.valueOf(this.enumClass, value.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException var3) {
            return Optional.of(this.defaultValue);
        }
    }

    public void toDataStorage(DataStorage storage, T value) {
        storage.setString(this.getConfigName(), value.name());
    }
}
