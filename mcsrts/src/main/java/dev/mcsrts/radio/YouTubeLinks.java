package dev.mcsrts.radio;

import java.net.URI;
import java.util.Locale;
import java.util.regex.Pattern;

public final class YouTubeLinks {
    private static final Pattern VIDEO_ID_PATTERN = Pattern.compile("[A-Za-z0-9_-]{11}");
    public static final int MAX_URL_LENGTH = 300;

    private YouTubeLinks() {
    }

    public static boolean isVideoId(String value) {
        return value != null && VIDEO_ID_PATTERN.matcher(value).matches();
    }

    public static String extractVideoId(String rawInput) {
        if (rawInput == null) {
            return null;
        }
        String trimmed = rawInput.trim();
        if (trimmed.isEmpty() || trimmed.length() > MAX_URL_LENGTH || trimmed.indexOf(' ') >= 0) {
            return null;
        }
        if (!trimmed.contains("://")) {
            trimmed = "https://" + trimmed;
        }

        try {
            URI uri = new URI(trimmed);
            if (uri.getHost() == null || (!uri.getScheme().equalsIgnoreCase("https") && !uri.getScheme().equalsIgnoreCase("http"))) {
                return null;
            }
            String host = uri.getHost().toLowerCase(Locale.ROOT);
            String path = uri.getPath() == null ? "" : uri.getPath();
            String[] segments = path.split("/");
            String id = null;

            if (host.equals("youtu.be")) {
                if (segments.length > 1) {
                    id = segments[1];
                }
            } else if (host.equals("youtube.com")
                    || host.equals("www.youtube.com")
                    || host.equals("m.youtube.com")
                    || host.equals("music.youtube.com")) {
                if (path.equals("/watch") && uri.getRawQuery() != null) {
                    for (String param : uri.getRawQuery().split("&")) {
                        if (param.startsWith("v=")) {
                            id = param.substring(2);
                        }
                    }
                } else if (segments.length > 2
                        && (segments[1].equals("shorts") || segments[1].equals("live") || segments[1].equals("embed"))) {
                    id = segments[2];
                }
            }

            return isVideoId(id) ? id : null;
        } catch (Exception ignored) {
            return null;
        }
    }
}
