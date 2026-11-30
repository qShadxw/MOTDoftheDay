package uk.co.tmdavies.motdoftheday.util;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MotdFormatter {

    private static final char CODE_PREFIX = '&';
    private static final String RAINBOW_OPEN = "<rainbow>";
    private static final String RAINBOW_CLOSE = "</rainbow>";
    private static final Pattern GRADIENT_CLOSE = Pattern.compile("</#([0-9a-fA-F]{6})>");

    private MotdFormatter() {
    }

    /**
     * Turns text containing colour codes and tags into a real chat component.
     * <p>
     * Codes:
     * <ul>
     *     <li>{@code &0-&9, &a-&f} set a colour (and reset any formatting, like vanilla)</li>
     *     <li>{@code &k &l &m &n &o} add obfuscated / bold / strikethrough / underline / italic</li>
     *     <li>{@code &r} resets everything</li>
     *     <li>{@code &#RRGGBB} sets any 24-bit colour (and resets formatting, like a normal colour)</li>
     * </ul>
     * Tags (colour is worked out per character):
     * <ul>
     *     <li>{@code <#RRGGBB>text</#RRGGBB>} fades from the first colour to the second</li>
     *     <li>{@code <rainbow>text</rainbow>} cycles through the rainbow across the text</li>
     * </ul>
     * Format codes ({@code &l &o ...}) inside a tag apply to the text as normal. Colour codes inside a tag
     * only reset the formatting, since the tag decides the colour. Tags cannot be nested. Anything that is
     * not a valid code or a complete tag (a lone "&", "&z", "&#12345", a tag with no closing tag) is kept
     * as plain text.
     */
    public static MutableComponent parse(String text) {
        MutableComponent root = Component.empty();

        if (text == null || text.isEmpty()) {
            return root;
        }

        StringBuilder segment = new StringBuilder();
        Style style = Style.EMPTY;
        int length = text.length();
        int i = 0;

        while (i < length) {
            char current = text.charAt(i);

            if (current == '<') {
                Region region = readRegion(text, i);

                if (region != null) {
                    flush(root, segment, style);
                    appendRegion(root, text.substring(region.innerStart(), region.innerEnd()), style, region);

                    i = region.end();

                    continue;
                }
            } else if (current == CODE_PREFIX) {
                Code code = readCode(text, i, style);

                if (code != null) {
                    flush(root, segment, style);

                    style = code.style();
                    i += code.consumed();

                    continue;
                }
            }

            segment.append(current);
            i++;
        }

        flush(root, segment, style);

        return root;
    }

    /** Colours every character of a tag's contents and adds them to the root. */
    private static void appendRegion(MutableComponent root, String inner, Style base, Region region) {
        List<Glyph> glyphs = new ArrayList<>();
        Style style = base;
        int i = 0;

        while (i < inner.length()) {
            if (inner.charAt(i) == CODE_PREFIX) {
                Code code = readCode(inner, i, style);

                if (code != null) {
                    style = code.style();
                    i += code.consumed();

                    continue;
                }
            }

            int width = Character.charCount(inner.codePointAt(i)); // keeps emoji etc. in one piece

            glyphs.add(new Glyph(inner.substring(i, i + width), style));
            i += width;
        }

        int count = glyphs.size();

        for (int index = 0; index < count; index++) {
            Glyph glyph = glyphs.get(index);
            int rgb = region.colourAt(index, count);

            root.append(Component.literal(glyph.text()).withStyle(glyph.style().withColor(TextColor.fromRgb(rgb))));
        }
    }

    private static void flush(MutableComponent root, StringBuilder segment, Style style) {
        if (segment.isEmpty()) {
            return;
        }

        root.append(Component.literal(segment.toString()).withStyle(style));
        segment.setLength(0);
    }

    /** Reads a "&" code at {@code i}, or returns null if what is there is not a valid code. */
    private static Code readCode(String text, int i, Style style) {
        if (i + 1 >= text.length()) {
            return null;
        }

        if (text.charAt(i + 1) == '#') {
            Integer rgb = readHex(text, i + 2);

            if (rgb == null) {
                return null;
            }

            return new Code(Style.EMPTY.withColor(TextColor.fromRgb(rgb)), 8); // & # R R G G B B
        }

        ChatFormatting formatting = ChatFormatting.getByCode(text.charAt(i + 1));

        if (formatting == null) {
            return null;
        }

        return new Code(formatting == ChatFormatting.RESET ? Style.EMPTY : style.applyLegacyFormat(formatting), 2);
    }

    /** Reads a complete gradient or rainbow tag starting at {@code i}, or returns null if there isn't one. */
    private static Region readRegion(String text, int i) {
        if (text.startsWith(RAINBOW_OPEN, i)) {
            int innerStart = i + RAINBOW_OPEN.length();
            int close = text.indexOf(RAINBOW_CLOSE, innerStart);

            if (close < 0) {
                return null;
            }

            return new Region(Kind.RAINBOW, 0, 0, innerStart, close, close + RAINBOW_CLOSE.length());
        }

        // <#RRGGBB> is 9 characters: '<', '#', six hex digits, '>'
        if (text.startsWith("<#", i) && i + 9 <= text.length() && text.charAt(i + 8) == '>') {
            Integer from = readHex(text, i + 2);

            if (from == null) {
                return null;
            }

            int innerStart = i + 9;
            Matcher closing = GRADIENT_CLOSE.matcher(text);

            if (!closing.find(innerStart)) {
                return null;
            }

            int to = Integer.parseInt(closing.group(1), 16);

            return new Region(Kind.GRADIENT, from, to, innerStart, closing.start(), closing.end());
        }

        return null;
    }

    /** Reads exactly six hex digits starting at {@code start}, or returns null if they are not there. */
    private static Integer readHex(String text, int start) {
        if (start + 6 > text.length()) {
            return null;
        }

        int value = 0;

        for (int offset = 0; offset < 6; offset++) {
            int digit = Character.digit(text.charAt(start + offset), 16);

            if (digit < 0) {
                return null;
            }

            value = (value << 4) | digit;
        }

        return value;
    }

    private static int blend(int from, int to, float amount) {
        int red = channel(from >> 16, to >> 16, amount);
        int green = channel(from >> 8, to >> 8, amount);
        int blue = channel(from, to, amount);

        return (red << 16) | (green << 8) | blue;
    }

    private static int channel(int from, int to, float amount) {
        int start = from & 0xFF;
        int end = to & 0xFF;

        return Math.round(start + (end - start) * amount);
    }

    /** Fully saturated colour for a hue between 0 (inclusive) and 1 (exclusive). */
    private static int hueToRgb(float hue) {
        float scaled = (hue % 1f) * 6f;
        int sector = (int) scaled;
        float rising = scaled - sector;
        float falling = 1f - rising;

        return switch (sector) {
            case 0 -> pack(1f, rising, 0f);
            case 1 -> pack(falling, 1f, 0f);
            case 2 -> pack(0f, 1f, rising);
            case 3 -> pack(0f, falling, 1f);
            case 4 -> pack(rising, 0f, 1f);
            default -> pack(1f, 0f, falling);
        };
    }

    private static int pack(float red, float green, float blue) {
        return (Math.round(red * 255) << 16) | (Math.round(green * 255) << 8) | Math.round(blue * 255);
    }

    private record Code(Style style, int consumed) {
    }

    private record Glyph(String text, Style style) {
    }

    private enum Kind {
        GRADIENT,
        RAINBOW
    }

    private record Region(Kind kind, int startRgb, int endRgb, int innerStart, int innerEnd, int end) {

        int colourAt(int index, int count) {
            if (kind == Kind.RAINBOW) {
                return hueToRgb((float) index / count);
            }

            float amount = count <= 1 ? 0f : (float) index / (count - 1);

            return blend(startRgb, endRgb, amount);
        }

    }

}
