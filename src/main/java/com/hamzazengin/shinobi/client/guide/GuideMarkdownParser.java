package com.hamzazengin.shinobi.client.guide;

import com.hamzazengin.shinobi.client.guide.GuideChapter.CalloutBlock;
import com.hamzazengin.shinobi.client.guide.GuideChapter.CodeBlock;
import com.hamzazengin.shinobi.client.guide.GuideChapter.DividerBlock;
import com.hamzazengin.shinobi.client.guide.GuideChapter.FormattedSpan;
import com.hamzazengin.shinobi.client.guide.GuideChapter.GuideBlock;
import com.hamzazengin.shinobi.client.guide.GuideChapter.HeadingBlock;
import com.hamzazengin.shinobi.client.guide.GuideChapter.ListItemBlock;
import com.hamzazengin.shinobi.client.guide.GuideChapter.ParagraphBlock;
import com.hamzazengin.shinobi.client.guide.GuideChapter.TableBlock;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure-Java Markdown parser tailored for {@code docs/guide/} chapters:
 * headings, lists, GitHub-style tables, callouts ({@code [!TIP]}, {@code [!NOTE]}, {@code [!WARNING]}),
 * fenced code / ASCII crafting grids, Mermaid flow simplification, dividers, and inline formatting/links.
 */
public final class GuideMarkdownParser {

    private static final Pattern ORDERED_LIST_PATTERN = Pattern.compile("^(\\s*)(\\d+\\.)\\s+(.*)$");
    private static final Pattern UNORDERED_LIST_PATTERN = Pattern.compile("^(\\s*)[-*+]\\s+(.*)$");
    private static final Pattern CALLOUT_HEADER_PATTERN = Pattern.compile("^\\[!([A-Z]+)\\]\\s*(.*)$");
    private static final Pattern MERMAID_NODE_LABEL_PATTERN = Pattern.compile("\\[\"([^\"]+)\"\\]");

    private GuideMarkdownParser() {
    }

    public static GuideChapter parseChapter(String id, String fallbackTitle, String fileName, @Nullable String markdown) {
        String source = markdown != null ? markdown.replace("\r\n", "\n").replace('\r', '\n') : "";
        List<GuideBlock> blocks = parseBlocks(source);
        String resolvedTitle = (fallbackTitle != null && !fallbackTitle.isBlank()) ? fallbackTitle : id;
        StringBuilder searchable = new StringBuilder();
        for (GuideBlock block : blocks) {
            appendSearchable(searchable, block);
        }
        return new GuideChapter(
                id != null ? id : "",
                resolvedTitle,
                fileName != null ? fileName : "",
                List.copyOf(blocks),
                searchable.toString()
        );
    }

    public static List<GuideBlock> parseBlocks(@Nullable String markdown) {
        if (markdown == null || markdown.isBlank()) {
            return List.of();
        }
        String[] lines = markdown.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1);
        List<GuideBlock> blocks = new ArrayList<>();
        int i = 0;
        while (i < lines.length) {
            String rawLine = lines[i];
            String trimmed = rawLine.trim();

            if (trimmed.isEmpty()) {
                i++;
                continue;
            }

            // Fenced code block (``` or ```mermaid)
            if (trimmed.startsWith("```")) {
                String lang = trimmed.substring(3).trim().toLowerCase(Locale.ROOT);
                List<String> codeLines = new ArrayList<>();
                i++;
                while (i < lines.length && !lines[i].trim().startsWith("```")) {
                    codeLines.add(lines[i]);
                    i++;
                }
                if (i < lines.length) {
                    i++; // skip closing fence
                }
                if ("mermaid".equals(lang)) {
                    blocks.addAll(convertMermaidToBlocks(codeLines));
                } else {
                    blocks.add(new CodeBlock(lang, List.copyOf(codeLines)));
                }
                continue;
            }

            // Horizontal divider
            if (isDivider(trimmed)) {
                blocks.add(new DividerBlock());
                i++;
                continue;
            }

            // Heading (#, ##, ###, ####)
            if (trimmed.startsWith("#")) {
                int level = 0;
                while (level < trimmed.length() && trimmed.charAt(level) == '#') {
                    level++;
                }
                if (level >= 1 && level <= 6 && (level == trimmed.length() || trimmed.charAt(level) == ' ')) {
                    String headingText = trimmed.substring(level).trim();
                    blocks.add(new HeadingBlock(level, parseInline(headingText)));
                    i++;
                    continue;
                }
            }

            // Blockquote / GitHub Callout (> [!TIP], > [!NOTE], > ...)
            if (trimmed.startsWith(">")) {
                String calloutType = "NOTE";
                StringBuilder calloutText = new StringBuilder();
                boolean firstLine = true;
                while (i < lines.length && lines[i].trim().startsWith(">")) {
                    String content = lines[i].trim().substring(1).trim();
                    if (firstLine) {
                        Matcher cm = CALLOUT_HEADER_PATTERN.matcher(content);
                        if (cm.matches()) {
                            calloutType = cm.group(1);
                            String rest = cm.group(2).trim();
                            if (!rest.isEmpty()) {
                                calloutText.append(rest);
                            }
                            firstLine = false;
                            i++;
                            continue;
                        }
                        firstLine = false;
                    }
                    if (!content.isEmpty()) {
                        if (!calloutText.isEmpty()) {
                            calloutText.append(' ');
                        }
                        calloutText.append(content);
                    }
                    i++;
                }
                if (!calloutText.isEmpty()) {
                    blocks.add(new CalloutBlock(calloutType, parseInline(calloutText.toString())));
                }
                continue;
            }

            // Markdown Table
            if (trimmed.startsWith("|") && i + 1 < lines.length && isTableSeparator(lines[i + 1].trim())) {
                List<List<FormattedSpan>> headers = parseTableRow(trimmed);
                i += 2; // skip header and separator
                List<List<List<FormattedSpan>>> rows = new ArrayList<>();
                while (i < lines.length) {
                    String rowTrimmed = lines[i].trim();
                    if (!rowTrimmed.startsWith("|")) {
                        break;
                    }
                    rows.add(parseTableRow(rowTrimmed));
                    i++;
                }
                blocks.add(new TableBlock(List.copyOf(headers), List.copyOf(rows)));
                continue;
            }

            // Unordered list item
            Matcher ulm = UNORDERED_LIST_PATTERN.matcher(rawLine);
            if (ulm.matches()) {
                int indent = ulm.group(1).length() / 2;
                blocks.add(new ListItemBlock(indent, "•", parseInline(ulm.group(2).trim())));
                i++;
                continue;
            }

            // Ordered list item
            Matcher olm = ORDERED_LIST_PATTERN.matcher(rawLine);
            if (olm.matches()) {
                int indent = olm.group(1).length() / 2;
                blocks.add(new ListItemBlock(indent, olm.group(2), parseInline(olm.group(3).trim())));
                i++;
                continue;
            }

            // Paragraph (merge consecutive plain text lines)
            StringBuilder para = new StringBuilder(trimmed);
            i++;
            while (i < lines.length) {
                String nextRaw = lines[i];
                String nextTrim = nextRaw.trim();
                if (nextTrim.isEmpty()
                        || nextTrim.startsWith("#")
                        || nextTrim.startsWith("```")
                        || nextTrim.startsWith(">")
                        || nextTrim.startsWith("|")
                        || isDivider(nextTrim)
                        || UNORDERED_LIST_PATTERN.matcher(nextRaw).matches()
                        || ORDERED_LIST_PATTERN.matcher(nextRaw).matches()) {
                    break;
                }
                para.append(' ').append(nextTrim);
                i++;
            }
            blocks.add(new ParagraphBlock(parseInline(para.toString())));
        }
        return blocks;
    }

    private static List<GuideBlock> convertMermaidToBlocks(List<String> lines) {
        List<GuideBlock> result = new ArrayList<>();
        int step = 1;
        java.util.Set<String> seen = new java.util.LinkedHashSet<>();
        for (String line : lines) {
            Matcher m = MERMAID_NODE_LABEL_PATTERN.matcher(line);
            while (m.find()) {
                String label = m.group(1).replace("<br/>", " — ").replace("<br>", " — ").trim();
                if (!label.isEmpty() && seen.add(label)) {
                    result.add(new ListItemBlock(0, step + ".", List.of(FormattedSpan.plain(label))));
                    step++;
                }
            }
        }
        if (result.isEmpty() && !lines.isEmpty()) {
            result.add(new CodeBlock("diagram", List.copyOf(lines)));
        }
        return result;
    }

    private static boolean isDivider(String trimmed) {
        return trimmed.equals("---") || trimmed.equals("***") || trimmed.equals("___");
    }

    private static boolean isTableSeparator(String trimmed) {
        if (!trimmed.startsWith("|")) {
            return false;
        }
        String inner = trimmed.replace("|", "").replace("-", "").replace(":", "").trim();
        return inner.isEmpty() && trimmed.contains("-");
    }

    private static List<List<FormattedSpan>> parseTableRow(String trimmed) {
        String inner = trimmed;
        if (inner.startsWith("|")) {
            inner = inner.substring(1);
        }
        if (inner.endsWith("|")) {
            inner = inner.substring(0, inner.length() - 1);
        }
        String[] cells = inner.split("\\|", -1);
        List<List<FormattedSpan>> parsed = new ArrayList<>(cells.length);
        for (String cell : cells) {
            parsed.add(parseInline(cell.trim()));
        }
        return parsed;
    }

    /**
     * Parses inline Markdown spans: {@code [label](target)}, {@code **bold**}, {@code *italic*}, {@code `code`}.
     */
    public static List<FormattedSpan> parseInline(@Nullable String text) {
        if (text == null || text.isEmpty()) {
            return List.of();
        }
        List<FormattedSpan> spans = new ArrayList<>();
        StringBuilder buf = new StringBuilder();
        int len = text.length();
        int i = 0;

        while (i < len) {
            char c = text.charAt(i);

            // Inline link: [label](target)
            if (c == '[') {
                int closeBracket = text.indexOf(']', i + 1);
                if (closeBracket > i + 1 && closeBracket + 1 < len && text.charAt(closeBracket + 1) == '(') {
                    int closeParen = text.indexOf(')', closeBracket + 2);
                    if (closeParen > closeBracket + 2) {
                        flushPlain(spans, buf);
                        String label = stripSimpleFormatting(text.substring(i + 1, closeBracket));
                        String target = text.substring(closeBracket + 2, closeParen).trim();
                        spans.add(new FormattedSpan(label, false, false, false, target));
                        i = closeParen + 1;
                        continue;
                    }
                }
            }

            // Inline code: `code`
            if (c == '`') {
                int closeTick = text.indexOf('`', i + 1);
                if (closeTick > i + 1) {
                    flushPlain(spans, buf);
                    spans.add(new FormattedSpan(text.substring(i + 1, closeTick), false, false, true, null));
                    i = closeTick + 1;
                    continue;
                }
            }

            // Bold: **text**
            if (c == '*' && i + 1 < len && text.charAt(i + 1) == '*') {
                int closeBold = text.indexOf("**", i + 2);
                if (closeBold > i + 2) {
                    flushPlain(spans, buf);
                    String inner = text.substring(i + 2, closeBold);
                    boolean isCode = inner.startsWith("`") && inner.endsWith("`") && inner.length() > 2;
                    if (isCode) {
                        inner = inner.substring(1, inner.length() - 1);
                    }
                    spans.add(new FormattedSpan(inner, true, false, isCode, null));
                    i = closeBold + 2;
                    continue;
                }
            }

            // Italic: *text*
            if (c == '*') {
                int closeItalic = text.indexOf('*', i + 1);
                if (closeItalic > i + 1) {
                    flushPlain(spans, buf);
                    spans.add(new FormattedSpan(text.substring(i + 1, closeItalic), false, true, false, null));
                    i = closeItalic + 1;
                    continue;
                }
            }

            buf.append(c);
            i++;
        }

        flushPlain(spans, buf);
        return spans;
    }

    private static String stripSimpleFormatting(String text) {
        return text.replace("**", "").replace("`", "").trim();
    }

    private static void flushPlain(List<FormattedSpan> spans, StringBuilder buf) {
        if (!buf.isEmpty()) {
            spans.add(FormattedSpan.plain(buf.toString()));
            buf.setLength(0);
        }
    }

    private static void appendSearchable(StringBuilder sb, GuideBlock block) {
        if (block instanceof HeadingBlock h) {
            sb.append(GuideChapter.plainText(h.spans())).append('\n');
        } else if (block instanceof ParagraphBlock p) {
            sb.append(GuideChapter.plainText(p.spans())).append('\n');
        } else if (block instanceof ListItemBlock l) {
            sb.append(GuideChapter.plainText(l.spans())).append('\n');
        } else if (block instanceof CalloutBlock c) {
            sb.append(GuideChapter.plainText(c.spans())).append('\n');
        } else if (block instanceof CodeBlock code) {
            for (String line : code.lines()) {
                sb.append(line).append('\n');
            }
        } else if (block instanceof TableBlock t) {
            for (List<FormattedSpan> header : t.headers()) {
                sb.append(GuideChapter.plainText(header)).append(' ');
            }
            sb.append('\n');
            for (List<List<FormattedSpan>> row : t.rows()) {
                for (List<FormattedSpan> cell : row) {
                    sb.append(GuideChapter.plainText(cell)).append(' ');
                }
                sb.append('\n');
            }
        }
    }
}
