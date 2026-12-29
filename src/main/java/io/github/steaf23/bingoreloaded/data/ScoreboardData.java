package io.github.steaf23.bingoreloaded.data;

import io.github.steaf23.bingoreloaded.BingoReloaded;
import io.github.steaf23.bingoreloaded.data.core.DataAccessor;
import io.github.steaf23.bingoreloaded.data.core.tag.TagDataType;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;

public class ScoreboardData {
    private final DataAccessor newData = BingoReloaded.getDataAccessor("scoreboards");

    public ScoreboardData.SidebarTemplate loadTemplate(String name, Map<String, Component[]> arguments) {
        String title = this.newData.getString(name + ".title", "");
        List<String> sidebar = this.newData.getList(name + ".sidebar", TagDataType.STRING);
        return new ScoreboardData.SidebarTemplate(title, arguments, sidebar.toArray(new String[0]));
    }

    public static record SidebarTemplate(String title, Map<String, Component[]> arguments, String... lines) {
    }
}
