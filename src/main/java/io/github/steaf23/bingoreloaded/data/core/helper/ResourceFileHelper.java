package io.github.steaf23.bingoreloaded.data.core.helper;

import java.io.File;
import java.io.IOException;
import org.apache.commons.io.FileUtils;

public class ResourceFileHelper {
    public static boolean deleteFolderRecurse(String folderPath) {
        File folder = FileUtils.getFile(folderPath);

        try {
            FileUtils.deleteDirectory(folder);
            return true;
        } catch (IOException var3) {
            var3.printStackTrace();
            return false;
        }
    }
}
