package rh.maparthelper.util;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Predicate;

public class FileUtils {

    /** The longest name (in characters) that is kept, so that the name with a suffix like " (12).png" fits any file system */
    private static final int MAX_FILENAME_LENGTH = 100;

    /**
     * Makes a name that is safe to use as a file name on any OS: the characters that file names can't contain
     * (\ / : * ? " < > | and control characters) become "_", dots and spaces around the name are removed,
     * names reserved by Windows (CON, NUL, COM1...) get a "_" prefix, a very long name is cut.
     *
     * @return the cleaned name, or the fallback if nothing is left of the given one (or it is null)
     */
    public static @NotNull String sanitizeFilename(@Nullable String name, @NotNull String fallback) {
        if (name == null)
            return fallback;

        String result = name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_");
        if (result.codePointCount(0, result.length()) > MAX_FILENAME_LENGTH)
            result = result.substring(0, result.offsetByCodePoints(0, MAX_FILENAME_LENGTH));
        // A name can't start or end with dots (hidden files, Windows) or end with a space (Windows)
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
