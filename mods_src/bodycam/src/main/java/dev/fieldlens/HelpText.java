package dev.fieldlens;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public final class HelpText {
    private static final Pattern EMPHASIS = Pattern.compile("\\*\\*([^*]+)\\*\\*|\\[\\[([^\\]]+)\\]\\]");

    private HelpText() {
    }

    public static MutableComponent format(String text) {
        MutableComponent result = Component.empty();
        Matcher match = EMPHASIS.matcher(text);

        int end;
        for (end = 0; match.find(); end = match.end()) {
            if (match.start() > end) {
                result.append(Component.literal(text.substring(end, match.start())));
            }

            boolean heading = match.group(1) != null;
            result.append(
                Component.literal(heading ? match.group(1) : match.group(2)).withStyle(s -> s.withBold(heading).withColor(heading ? 15856888 : 14993798))
            );
        }

        if (end < text.length()) {
            result.append(Component.literal(text.substring(end)));
        }

        return result;
    }
}
