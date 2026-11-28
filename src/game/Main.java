package game;

import game.config.LaunchOptions;
import game.core.Game;
import game.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        Log.init();
        LaunchOptions options = LaunchOptions.parse(args);
        if (options.help) {
            LaunchOptions.printHelp();
            return;
        }
        String nativePath = extractNativeLibraries();
        System.setProperty("org.lwjgl.librarypath", nativePath);

        Game game = new Game(options);
        game.run();
    }

    private static String extractNativeLibraries() {
        String os = System.getProperty("os.name").toLowerCase();

        List<String> files;
        if (os.contains("win")) {
            files = Arrays.asList(
                    "lwjgl.dll",
                    "glfw.dll",
                    "lwjgl_opengl.dll",
                    "lwjgl_stb.dll",
                    "OpenAL.dll"
            );
        } else if (os.contains("linux")) {
            files = Arrays.asList(
                    "liblwjgl.so",
                    "libglfw.so",
                    "liblwjgl_opengl.so",
                    "liblwjgl_stb.so",
                    "libopenal.so"
            );
        } else if (os.contains("mac")) {
            files = Arrays.asList(
                    "liblwjgl.dylib",
                    "libglfw.dylib",
                    "liblwjgl_opengl.dylib",
                    "liblwjgl_stb.dylib",
                    "libopenal.dylib"
            );
        } else {
            throw new UnsupportedOperationException("Unsupported OS: " + os);
        }

        String base = "/libs/native/";

        File tempDir = new File(System.getProperty("java.io.tmpdir"), "lwjgl-natives-" + System.nanoTime());
        if (!tempDir.mkdirs()) throw new RuntimeException("Failed to create temp dir: " + tempDir);

        for (String name : files) {
            extractFile(base + name, new File(tempDir, name));
        }

        return tempDir.getAbsolutePath();
    }

    private static void extractFile(String resourcePath, File destination) {
        try (InputStream in = Main.class.getResourceAsStream(resourcePath);
             FileOutputStream out = new FileOutputStream(destination)) {

            if (in == null) throw new IOException("Resource not found: " + resourcePath);

            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                out.write(buffer, 0, bytesRead);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to extract native library: " + resourcePath, e);
        }
    }
}
