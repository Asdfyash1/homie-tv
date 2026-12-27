import android.os.SystemClock;
import android.view.*;
import java.io.*;
import java.lang.reflect.Method;

/** Runs on the TV while Homie is connected and presses keys at once. Each line: gap-in-ms then key codes. Not an app; lives in the temporary folder. */
public final class Keys {
    public static void main(String[] a) throws Exception {
        Class<?> c; Object im;
        try { c = Class.forName("android.hardware.input.InputManagerGlobal"); im = c.getMethod("getInstance").invoke(null); }
        catch (ReflectiveOperationException e) { c = Class.forName("android.hardware.input.InputManager"); im = c.getMethod("getInstance").invoke(null); }
        Method put = c.getMethod("injectInputEvent", InputEvent.class, int.class);
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
        System.out.println("ready"); System.out.flush();
        for (String l; (l = in.readLine()) != null; ) {
            String[] w = l.trim().split(" ");
            for (int i = 1; i < w.length; i++) {
                if (i > 1) Thread.sleep(Integer.parseInt(w[0]));
                long t = SystemClock.uptimeMillis();
                for (int up = 0; up < 2; up++) put.invoke(im, new KeyEvent(t, SystemClock.uptimeMillis(), up, Integer.parseInt(w[i]), 0, 0, -1, 0, 0, InputDevice.SOURCE_KEYBOARD), 0);
            }
            System.out.println("ok"); System.out.flush();
        }
    }
}
