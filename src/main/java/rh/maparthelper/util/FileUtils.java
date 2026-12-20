package rh.maparthelper.util;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Predicate;

public class FileUtils {

    private static final int MAX_FILENAME_LENGTH = 100;

    /**
     * Makes a name that is safe as a file name on any OS: forbidden characters become "_", a long name is cut,
     * names reserved by Windows (CON, NUL...) get a "_" prefix.
     * Returns the fallback if nothing is left (or the name is null).
     */
    public static @NotNull String sanitizeFilename(@Nullable String name, @NotNull String fallback) {
        if (name == null)
            return fallback;

        String result = name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_");
        if (result.codePointCount(0, result.length()) > MAX_FILENAME_LENGTH)
            result = result.substring(0, result.offsetByCodePoints(0, MAX_FILENAME_LENGTH));
        // No leading dots (a hidden file) and no trailing dots or spaces (not allowed on Windows)
        result = result.replaceAll("^[.\\s]+|[.\\s]+$", "");

        if (result.matches("(?i)(CON|PRN|AUX|NUL|COM[0-9]|LPT[0-9])(\\..*)?"))
            result = "_" + result;
        return result.isEmpty() ? fallback : result;
    }

    public static @NotNull String makeUniqueName(@NotNull Predicate<String> existingTest, String filename, @Nullable String ext, String nameFormat) {
        String suf = ext == null ? "" : "." + ext;
        if (existingTest.test(filename + suf)) {
            int suffix = 1;
            while (existingTest.test(String.format(nameFormat, filename, suffix) + suf))
                suffix++;
            return String.format(nameFormat, filename, suffix) + suf;
        }
        return filename + suf;
    }

    public static @NotNull String makeUniqueFilename(Path dir, String filename, String ext, String nameFormat) {
        return makeUniqueName(f -> Files.exists(dir.resolve(f)), filename, ext, nameFormat);
    }

    public static @NotNull String makeUniqueFilename(Path dir, String filename, String ext) {
        return makeUniqueFilename(dir, filename, ext, "%s (%d)");
    }

    public static @NotNull String makeUniqueDirName(Path dirName) {
        return makeUniqueName(dir -> Files.exists(Path.of(dir)), dirName.toString(), null, "%s (%d)");
    }
}
