package utility;

import java.util.logging.ConsoleHandler;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class AppLogger {
    private AppLogger() {
    }

    public static Logger getLogger(String name) {
        Logger logger = Logger.getLogger(name);
        if (logger.getHandlers().length == 0) {
            ConsoleHandler ch = new ConsoleHandler();
            ch.setLevel(Level.ALL);
            logger.addHandler(ch);
            logger.setLevel(Level.ALL);
            logger.setUseParentHandlers(false);
        }
        return logger;
    }
}
