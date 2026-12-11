package game.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public final class GameFiles {
    private static final String PREFIX = "/data/";
    private static Path dataFolder;

    public static void setDataFolder(String folder) {
        Path path = Path.of(folder).toAbsolutePath().normalize();
        if (!Files.isDirectory(path)) {
            Log.warn("-data folder not found: " + path + ", using the game's files");
            return;
        }
        dataFolder = path;
        Log.info("Loading game files from " + path + " first");
    }

    public static InputStream open(String path) {
        Path file = inDataFolder(path);
        if(file != null) {
            try {
                return Files.newInputStream(file);
            } catch (IOException e) {
                Log.warn("Couldn't read " + file + ", using the game's own copy", e);
            }
        }
        return GameFiles.class.getResourceAsStream(path);
    }

    public static boolean exists(String path) {
        return inDataFolder(path) != null || GameFiles.class.getResourceAsStream(path) != null;
    }

    private static Path inDataFolder(String path) {
        if (dataFolder == null || !path.startsWith(PREFIX)) return null;
        Path file = dataFolder.resolve(path.substring(PREFIX.length())).normalize();
        if (!file.startsWith(dataFolder) || !Files.isRegularFile(file)) return null;
        return file;
    }
}
