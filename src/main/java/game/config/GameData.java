package game.config;

import game.util.GameFiles;
import game.util.Log;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;

public class GameData {
    private static String version = "Unknown";
    private static int build = -1;

    static {
        loadVersion();
    }

    private static void loadVersion() {
        try (InputStream input = GameFiles.open("/version.txt")) {
            if (input != null) {
                BufferedReader reader = new BufferedReader(new InputStreamReader(input));
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("version=")) {
                        version = line.substring(8).trim();
                    } else if (line.startsWith("build=")) {
                        build = Integer.parseInt(line.substring(6).trim());
                    }
                }
                Log.info("Loaded version: " + version + " (build " + build + ")");
            } else {
                Log.warn("Warning: version.txt not found in JAR. Defaulting to 'Unknown'.");
            }
        } catch (Exception e) {
            Log.warn("Failed to load version info: " + e.getMessage());
        }
    }


    public static String getVersion() {
        return version;
    }

    public static int getBuild() {
        return build;
    }
}
