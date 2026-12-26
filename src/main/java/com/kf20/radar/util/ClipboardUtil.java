package com.kf20.radar.util;

import java.awt.GraphicsEnvironment;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;

public final class ClipboardUtil {

    private ClipboardUtil() {}

    public static boolean copy(String text) {
        try {
            if (GraphicsEnvironment.isHeadless()) return false;
            Toolkit.getDefaultToolkit().getSystemClipboard()
                    .setContents(new StringSelection(text), null);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }
}
