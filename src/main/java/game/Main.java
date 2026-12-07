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
        
        Game game = new Game(options);
        game.run();
    }
}
