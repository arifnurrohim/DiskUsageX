package app.arifnurrohim.diskusage;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public enum Category {
    IMAGE(R.string.type_image, R.color.cat_image,
            "png", "jpg", "jpeg", "gif", "webp", "bmp", "svg", "heic", "heif", "tif", "tiff", "ico"),
    VIDEO(R.string.type_video, R.color.cat_video,
            "mp4", "m4v", "mkv", "avi", "mov", "divx", "wmv", "webm", "3gp", "flv", "ts", "m2ts", "mpg", "mpeg"),
    AUDIO(R.string.type_audio, R.color.cat_audio,
            "mp3", "ogg", "oga", "opus", "wav", "mid", "midi", "flac", "aac", "m4a", "wma", "amr"),
    DOCUMENT(R.string.type_document, R.color.cat_document,
            "doc", "docx", "odt", "rtf", "pdf", "txt", "md", "pages", "tex"),
    APPS(R.string.type_apps, R.color.cat_apps,
            "apk", "apks", "xapk", "apkm", "aab"),
    ARCHIVE(R.string.type_archive, R.color.cat_archive,
            "zip", "rar", "7z", "jar", "tar", "gz", "tgz", "bz2", "xz", "zst", "iso", "obb"),
    PRESENTATION(R.string.type_presentation, R.color.cat_presentation,
            "ppt", "pptx", "odp", "pps", "ppsx", "key"),
    SPREADSHEET(R.string.type_spreadsheet, R.color.cat_spreadsheet,
            "xls", "xlsx", "ods", "csv", "numbers"),
    EBOOK(R.string.type_ebook, R.color.cat_ebook,
            "epub", "lrf", "prc", "mobi", "azw", "azw3", "fb2", "djvu"),
    SOURCE(R.string.type_source, R.color.cat_source,
            "c", "cc", "cpp", "h", "hpp", "java", "kt", "kts", "py", "pyc", "php", "pl", "rb", "go", "rs",
            "swift", "cs", "sh", "bat", "ps1", "gradle", "mk", "make", "cmake", "toml", "yaml", "yml"),
    WEB(R.string.type_web, R.color.cat_web,
            "html", "htm", "xhtml", "css", "scss", "sass", "less", "js", "mjs", "cjs", "json", "xml", "wasm"),
    BINARY(R.string.type_binary, R.color.cat_binary,
            "lib", "dll", "so", "dylib", "ttf", "otf", "dat", "bin", "o", "a", "class", "dex", "elf", "exe", "msi"),
    DATABASE(R.string.type_database, R.color.cat_database,
            "bup", "pdb", "db", "db3", "sqlite", "sqlite3", "sql", "mdb", "realm"),
    CAD(R.string.type_cad, R.color.cat_cad,
            "dwg", "dxf", "dgn", "stl", "obj", "fbx", "3ds", "blend", "step", "stp", "iges", "igs"),
    UNKNOWN(R.string.type_unknown, R.color.cat_unknown);

    private static final Map<String, Category> BY_EXTENSION = new HashMap<>();

    static {
        for (Category category : values()) {
            for (String extension : category.extensions) {
                BY_EXTENSION.put(extension, category);
            }
        }
    }

    public final int labelRes;
    public final int colorRes;
    private final String[] extensions;

    Category(int labelRes, int colorRes, String... extensions) {
        this.labelRes = labelRes;
        this.colorRes = colorRes;
        this.extensions = extensions;
    }

    public static Category of(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return UNKNOWN;
        }
        String extension = fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
        Category category = BY_EXTENSION.get(extension);
        return category == null ? UNKNOWN : category;
    }
}
