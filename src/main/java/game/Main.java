package game;

import game.config.LaunchOptions;
import game.core.Game;
import game.util.GameFiles;
import game.util.Log;

public class Main {
    public static void main(String[] args) {
        Log.init();
        LaunchOptions options = LaunchOptions.parse(args);
        if (options.help) {
            LaunchOptions.printHelp();
            return;
        }

        if (options.data != null) GameFiles.setDataFolder(options.data);
        
        Game game = new Game(options);
        game.run();
        System.exit(game.exitCode);
    }
}
