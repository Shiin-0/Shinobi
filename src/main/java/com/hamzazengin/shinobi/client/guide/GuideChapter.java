package com.hamzazengin.shinobi.client.guide;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

/**
 * Immutable representation of a parsed in-game Shinobi Mod Guide chapter.
 */
public record GuideChapter(
        String id,
        String title,
        String fileName,
        List<GuideBlock> blocks,
        String searchableText
) {

    public record FormattedSpan(
            String text,
            boolean bold,
            boolean italic,
            boolean code,
            @Nullable String linkTarget
    ) {
        public static FormattedSpan plain(String text) {
            return new FormattedSpan(text != null ? text : "", false, false, false, null);
        }
    }

    public sealed interface GuideBlock permits
            HeadingBlock,
            ParagraphBlock,
            ListItemBlock,
            TableBlock,
            CalloutBlock,
            CodeBlock,
            DividerBlock {
    }

    public record HeadingBlock(int level, List<FormattedSpan> spans) implements GuideBlock {
    }

    public record ParagraphBlock(List<FormattedSpan> spans) implements GuideBlock {
    }

    public record ListItemBlock(int indent, String bullet, List<FormattedSpan> spans) implements GuideBlock {
    }

    public record TableBlock(
            List<List<FormattedSpan>> headers,
            List<List<List<FormattedSpan>>> rows
    ) implements GuideBlock {
    }

    public record CalloutBlock(String type, List<FormattedSpan> spans) implements GuideBlock {
    }

    public record CodeBlock(String language, List<String> lines) implements GuideBlock {
    }

    public record DividerBlock() implements GuideBlock {
    }

    /**
     * Counts case-insensitive occurrences of {@code query} in the chapter title and searchable body.
     */
    public int countMatches(@Nullable String query) {
        if (query == null || query.isBlank()) {
            return 0;
        }
        String needle = query.trim().toLowerCase(Locale.ROOT);
        if (needle.isEmpty()) {
            return 0;
        }
        String haystack = (this.title + "\n" + this.searchableText).toLowerCase(Locale.ROOT);
        int count = 0;
        int idx = 0;
        while ((idx = haystack.indexOf(needle, idx)) >= 0) {
            count++;
            idx += needle.length();
        }
        return count;
    }

    public static String plainText(List<FormattedSpan> spans) {
        if (spans == null || spans.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (FormattedSpan span : spans) {
            if (span != null && span.text() != null) {
                sb.append(span.text());
            }
        }
        return sb.toString();
    }
}
