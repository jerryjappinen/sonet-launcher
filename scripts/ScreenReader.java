import android.app.UiAutomation;
import android.graphics.Point;
import android.view.Display;
import android.view.accessibility.AccessibilityNodeInfo;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.TimeoutException;

/**
 * Tells what's on the emulator's screen, for device.py, which builds and runs it there. Does the same
 * as Android's own "uiautomator dump", with its code, but that starts anew each time and then waits
 * for a whole second in which nothing changes: two seconds in all. This stays running.
 *
 * For each line, with how many milliseconds nothing should have changed for, it answers with a line
 * with a number of bytes, and then that many bytes of XML. "0" and nothing after it if it couldn't be
 * read. It ends when there are no more lines, such as when device.py is stopped.
 */
public class ScreenReader {
    /** Something may never stand still, such as the seconds of a clock. Then it's read as it is. */
    private static final long LONGEST_WAIT = 5_000;

    public static void main(String[] args) throws Exception {
        // Not part of Android's SDK: what "uiautomator dump" is made of, in uiautomator.jar.
        Class<?> wrapperClass = Class.forName("com.android.uiautomator.core.UiAutomationShellWrapper");
        Object wrapper = wrapperClass.getDeclaredConstructor().newInstance();
        wrapperClass.getMethod("connect").invoke(wrapper);
        wrapperClass.getMethod("setCompressedLayoutHierarchy", boolean.class).invoke(wrapper, false);
        UiAutomation automation = (UiAutomation) wrapperClass.getMethod("getUiAutomation").invoke(wrapper);
        Method dump = Class.forName("com.android.uiautomator.core.AccessibilityNodeInfoDumper")
                .getMethod("dumpWindowToFile", AccessibilityNodeInfo.class, File.class, int.class, int.class, int.class);
        Class<?> displaysClass = Class.forName("android.hardware.display.DisplayManagerGlobal");
        Object displays = displaysClass.getMethod("getInstance").invoke(null);

        File file = new File(args[0]);
        PrintStream out = new PrintStream(System.out, false);
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
        for (String line; (line = in.readLine()) != null; ) {
            byte[] xml = {};
            try {
                automation.waitForIdle(Long.parseLong(line.trim()), LONGEST_WAIT);
            } catch (TimeoutException stillMoving) {
                // Read as it is.
            }
            // Otherwise it could answer with what it remembers, from before the last change.
            automation.clearCache();
            AccessibilityNodeInfo root = automation.getRootInActiveWindow();
            if (root != null) {
                Display display = (Display) displaysClass.getMethod("getRealDisplay", int.class).invoke(displays, Display.DEFAULT_DISPLAY);
                Point size = new Point();
                display.getRealSize(size);
                file.delete();
                // It only logs what goes wrong.
                dump.invoke(null, root, file, display.getRotation(), size.x, size.y);
                if (file.exists()) xml = Files.readAllBytes(file.toPath());
            }
            out.write((xml.length + "\n").getBytes(StandardCharsets.UTF_8));
            out.write(xml);
            out.flush();
        }
        file.delete();
        // It has threads of its own that would keep it running.
        System.exit(0);
    }
}
