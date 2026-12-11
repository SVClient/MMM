package dev.artur;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies that no Java source file uses Fully Qualified Names (FQNs) inline in code.
 */
class NoFqnConventionTest {

    private static final Pattern FQN_PATTERN = Pattern.compile(
            "\\b(?:java|javax|org|com|dev)\\.(?:[a-z_][a-z0-9_]*\\.)+[A-Z][A-Za-z0-9_]*"
    );

    @Test
    void noFullyQualifiedNamesInSourceFiles() throws IOException {
        Path root = Path.of("src");
        List<String> violations = new ArrayList<>();

        try (Stream<Path> paths = Files.walk(root)) {
            List<Path> javaFiles = paths
                    .filter(p -> p.toString().endsWith(".java"))
                    .toList();

            for (Path file : javaFiles) {
                List<String> lines = Files.readAllLines(file);
                boolean inBlockComment = false;
                boolean inTextBlock = false;

                for (int i = 0; i < lines.size(); i++) {
                    String line = lines.get(i);
                    String trimmed = line.trim();

                    if (trimmed.contains("\"\"\"")) {
                        int count = countOccurrences(trimmed, "\"\"\"");
                        if (count % 2 == 1) {
                            inTextBlock = !inTextBlock;
                        }
                        continue;
                    }
                    if (inTextBlock) {
                        continue;
                    }
                    if (trimmed.startsWith("/*")) {
                        inBlockComment = true;
                    }
                    if (inBlockComment) {
                        if (trimmed.contains("*/")) {
                            inBlockComment = false;
                        }
                        continue;
                    }
                    if (trimmed.startsWith("//")
                            || trimmed.startsWith("*")
                            || trimmed.startsWith("package ")
                            || trimmed.startsWith("import ")) {
                        continue;
                    }

                    String withoutStrings = trimmed.replaceAll("\"([^\"\\\\]|\\\\.)*\"", "\"\"");
                    Matcher matcher = FQN_PATTERN.matcher(withoutStrings);
                    if (matcher.find()) {
                        violations.add(file + ":" + (i + 1) + " -> " + matcher.group());
                    }
                }
            }
        }

        assertTrue(violations.isEmpty(), "Found FQN violations:\n" + String.join("\n", violations));
    }

    private int countOccurrences(String text, String token) {
        int count = 0;
        int idx = 0;
        while ((idx = text.indexOf(token, idx)) != -1) {
            count++;
            idx += token.length();
        }
        return count;
    }
}
