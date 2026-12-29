package io.github.steaf23.bingoreloaded.data.core.tag;

import io.github.steaf23.bingoreloaded.data.core.DataAccessor;
import io.github.steaf23.playerdisplay.util.ConsoleMessenger;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import org.bukkit.plugin.java.JavaPlugin;

public class TagDataAccessor extends TagDataStorage implements DataAccessor {
    private final JavaPlugin plugin;
    private final String filepath;

    public TagDataAccessor(JavaPlugin plugin, String filepath) {
        this.plugin = plugin;
        this.filepath = filepath;
    }

    @Override
    public String getLocation() {
        return this.filepath;
    }

    @Override
    public String getFileExtension() {
        return ".nbt";
    }

    @Override
    public void load() {
        File file = new File(this.plugin.getDataFolder(), this.getLocation() + this.getFileExtension());
        if (!file.exists()) {
            this.plugin.saveResource(this.getLocation() + this.getFileExtension(), false);
        }

        readTagDataFromFile(this, file);
    }

    @Override
    public void saveChanges() {
        writeTagDataToFile(this, new File(this.plugin.getDataFolder(), this.getLocation() + this.getFileExtension()));
    }

    public static void writeTagDataToFile(TagDataStorage dataStorage, File file) {
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        stream.write(TagDataType.COMPOUND.getId());
        ByteHelper.writeString("", stream);
        TagDataType.COMPOUND.writeBytes(dataStorage.getTree(), stream);
        byte[] bytes = stream.toByteArray();

        try {
            Files.createDirectories(file.getParentFile().toPath());
        } catch (IOException var13) {
            ConsoleMessenger.error(var13.getMessage());
        }

        try (
            FileOutputStream fileStream = new FileOutputStream(file);
            GZIPOutputStream zipStream = new GZIPOutputStream(fileStream);
        ) {
            zipStream.write(bytes);
        } catch (IOException var12) {
            ConsoleMessenger.bug("Could not write nbt data to file " + file.getAbsolutePath(), dataStorage);
            ConsoleMessenger.error(var12.getMessage());
        }
    }

    public static void readTagDataFromFile(TagDataStorage dataStorage, File file) {
        byte[] bytes = new byte[0];

        try (
            FileInputStream fileStream = new FileInputStream(file);
            GZIPInputStream zipStream = new GZIPInputStream(fileStream);
        ) {
            bytes = zipStream.readAllBytes();
        } catch (IOException var11) {
            ConsoleMessenger.bug("Could not read nbt data from file " + file.getAbsolutePath(), dataStorage);
        }

        ByteArrayInputStream stream = new ByteArrayInputStream(bytes);
        int ignored = stream.read();
        String ignored2 = ByteHelper.readString(stream);
        TagTree deserialized = TagDataType.COMPOUND.readBytes(stream);
        dataStorage.setTree(deserialized);
    }
}
