package com.thurein.codebase.service;

import com.thurein.codebase.model.GitHubTreeResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Decides which files of a repository are worth indexing (design section 7.2):
 * source/text files only, no generated or vendored directories, size-capped.
 */
@Service
public class CodeIngestionService {

    private static final Map<String, String> LANGUAGE_BY_EXTENSION = Map.ofEntries(
            Map.entry("java", "Java"),
            Map.entry("kt", "Kotlin"),
            Map.entry("js", "JavaScript"),
            Map.entry("ts", "TypeScript"),
            Map.entry("tsx", "TypeScript"),
            Map.entry("jsx", "JavaScript"),
            Map.entry("py", "Python"),
            Map.entry("go", "Go"),
            Map.entry("rb", "Ruby"),
            Map.entry("php", "PHP"),
            Map.entry("c", "C"),
            Map.entry("h", "C"),
            Map.entry("cpp", "C++"),
            Map.entry("sql", "SQL"),
            Map.entry("yml", "YAML"),
            Map.entry("yaml", "YAML"),
            Map.entry("json", "JSON"),
            Map.entry("xml", "XML"),
            Map.entry("md", "Markdown"),
            Map.entry("properties", "Properties"),
            Map.entry("html", "HTML"),
            Map.entry("css", "CSS"),
            Map.entry("sh", "Shell")
    );

    private static final Set<String> EXCLUDED_DIRS = Set.of(
            ".git", "node_modules", "vendor", "target", "build", "dist",
            "out", ".idea", ".gradle", "__pycache__", "generated"
    );

    private final long maxFileSizeBytes;
    private final int maxFiles;

    public CodeIngestionService(
            @Value("${app.indexing.max-file-size-bytes:100000}") long maxFileSizeBytes,
            @Value("${app.indexing.max-files:500}") int maxFiles) {
        this.maxFileSizeBytes = maxFileSizeBytes;
        this.maxFiles = maxFiles;
    }

    /** Filters a recursive GitHub tree down to the files that will be fetched and indexed. */
    public List<GitHubTreeResponse.TreeEntry> selectFiles(GitHubTreeResponse tree) {
        if (tree == null || tree.tree() == null) {
            return List.of();
        }
        return tree.tree().stream()
                .filter(entry -> "blob".equals(entry.type()))
                .filter(entry -> entry.size() != null && entry.size() <= maxFileSizeBytes)
                .filter(entry -> isSupported(entry.path()))
                .limit(maxFiles)
                .toList();
    }

    public boolean isSupported(String path) {
        if (path == null) {
            return false;
        }
        for (String segment : path.split("/")) {
            if (EXCLUDED_DIRS.contains(segment) || segment.startsWith(".")) {
                return false;
            }
        }
        return LANGUAGE_BY_EXTENSION.containsKey(extensionOf(path));
    }

    public String languageOf(String path) {
        return LANGUAGE_BY_EXTENSION.getOrDefault(extensionOf(path), "Text");
    }

    private String extensionOf(String path) {
        int dot = path.lastIndexOf('.');
        int slash = path.lastIndexOf('/');
        if (dot < 0 || dot < slash || dot == path.length() - 1) {
            return "";
        }
        return path.substring(dot + 1).toLowerCase();
    }
}
