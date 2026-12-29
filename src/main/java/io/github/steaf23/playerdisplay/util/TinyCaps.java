package io.github.steaf23.playerdisplay.util;

import java.util.HashMap;
import java.util.Map;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

public class TinyCaps {
    public static final TagResolver TAG_RESOLVER = tagResolver();
    private static final Map<Character, Character> charTable = new HashMap<Character, Character>() {
        {
            this.put(Character.valueOf('a'), Character.valueOf('ᴀ'));
            this.put(Character.valueOf('b'), Character.valueOf('ʙ'));
            this.put(Character.valueOf('c'), Character.valueOf('ᴄ'));
            this.put(Character.valueOf('d'), Character.valueOf('ᴅ'));
            this.put(Character.valueOf('e'), Character.valueOf('ᴇ'));
            this.put(Character.valueOf('f'), Character.valueOf('ꜰ'));
            this.put(Character.valueOf('g'), Character.valueOf('ɢ'));
            this.put(Character.valueOf('h'), Character.valueOf('ʜ'));
            this.put(Character.valueOf('i'), Character.valueOf('ɪ'));
            this.put(Character.valueOf('j'), Character.valueOf('ᴊ'));
            this.put(Character.valueOf('k'), Character.valueOf('ᴋ'));
            this.put(Character.valueOf('l'), Character.valueOf('ʟ'));
            this.put(Character.valueOf('m'), Character.valueOf('ᴍ'));
            this.put(Character.valueOf('n'), Character.valueOf('ɴ'));
            this.put(Character.valueOf('o'), Character.valueOf('ᴏ'));
            this.put(Character.valueOf('p'), Character.valueOf('ᴘ'));
            this.put(Character.valueOf('q'), Character.valueOf('ꞯ'));
            this.put(Character.valueOf('r'), Character.valueOf('ʀ'));
            this.put(Character.valueOf('s'), Character.valueOf('s'));
            this.put(Character.valueOf('t'), Character.valueOf('ᴛ'));
            this.put(Character.valueOf('u'), Character.valueOf('ᴜ'));
            this.put(Character.valueOf('v'), Character.valueOf('ᴠ'));
            this.put(Character.valueOf('w'), Character.valueOf('ᴡ'));
            this.put(Character.valueOf('x'), Character.valueOf('х'));
            this.put(Character.valueOf('y'), Character.valueOf('ʏ'));
            this.put(Character.valueOf('z'), Character.valueOf('ᴢ'));
            this.put(Character.valueOf('A'), Character.valueOf('ᴀ'));
            this.put(Character.valueOf('B'), Character.valueOf('ʙ'));
            this.put(Character.valueOf('C'), Character.valueOf('ᴄ'));
            this.put(Character.valueOf('D'), Character.valueOf('ᴅ'));
            this.put(Character.valueOf('E'), Character.valueOf('ᴇ'));
            this.put(Character.valueOf('F'), Character.valueOf('ꜰ'));
            this.put(Character.valueOf('G'), Character.valueOf('ɢ'));
            this.put(Character.valueOf('H'), Character.valueOf('ʜ'));
            this.put(Character.valueOf('I'), Character.valueOf('ɪ'));
            this.put(Character.valueOf('J'), Character.valueOf('ᴊ'));
            this.put(Character.valueOf('K'), Character.valueOf('ᴋ'));
            this.put(Character.valueOf('L'), Character.valueOf('ʟ'));
            this.put(Character.valueOf('M'), Character.valueOf('ᴍ'));
            this.put(Character.valueOf('N'), Character.valueOf('ɴ'));
            this.put(Character.valueOf('O'), Character.valueOf('ᴏ'));
            this.put(Character.valueOf('P'), Character.valueOf('ᴘ'));
            this.put(Character.valueOf('Q'), Character.valueOf('ꞯ'));
            this.put(Character.valueOf('R'), Character.valueOf('ʀ'));
            this.put(Character.valueOf('S'), Character.valueOf('s'));
            this.put(Character.valueOf('T'), Character.valueOf('ᴛ'));
            this.put(Character.valueOf('U'), Character.valueOf('ᴜ'));
            this.put(Character.valueOf('V'), Character.valueOf('ᴠ'));
            this.put(Character.valueOf('W'), Character.valueOf('ᴡ'));
            this.put(Character.valueOf('X'), Character.valueOf('х'));
            this.put(Character.valueOf('Y'), Character.valueOf('ʏ'));
            this.put(Character.valueOf('Z'), Character.valueOf('ᴢ'));
        }
    };

    public static String toTinyCaps(String input) {
        StringBuilder result = new StringBuilder();

        for (char c : input.toCharArray()) {
            result.append(charTable.getOrDefault(c, c));
        }

        return result.toString();
    }

    private static TagResolver tagResolver() {
        return TagResolver.resolver("tiny", (args, ctx) -> args.hasNext() ? Tag.preProcessParsed(toTinyCaps(args.pop().value())) : Tag.preProcessParsed(""));
    }
}
