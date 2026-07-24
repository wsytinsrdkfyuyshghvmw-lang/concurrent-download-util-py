package cat.download.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class LogUtils {

    public static void info(String msg, Object... args) {
        println(msg, "-info-", args);
    }

    public static void error(String msg, Object... args) {
        println(msg, "-ERROR-", args);
    }

    public static void notOneLineInfo(String msg, Object... args) {
        print(msg, "-info-", args);
    }

    public static void notOneLineError(String msg, Object... args) {
        print(msg, "-ERROR-", args);
    }



    private static void print(String msg, String level, Object... args) {
        if (args != null && args.length > 0) {
            msg = String.format(msg.replace("{}", "%s"), args);

        }
        String threadName = Thread.currentThread().getName();

        System.out.print(LocalDateTime.now().format(DateTimeFormatter.ofPattern("hh:mm:ss")) + " " +  threadName + level + msg);


    }

    private static void println(String msg, String level, Object... args) {
        if (args != null && args.length > 0) {
            msg = String.format(msg.replace("{}", "%s"), args);

        }
        String threadName = Thread.currentThread().getName();

        System.out.println(LocalDateTime.now().format(DateTimeFormatter.ofPattern("hh:mm:ss")) + " " +  threadName + level + msg);


    }
}
