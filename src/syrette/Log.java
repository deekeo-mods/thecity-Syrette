package syrette;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

/** [syrette] 로그. debug()는 설정 debug=true 일 때만 */
public final class Log {
    private static final Logger L = LogUtils.getLogger();
    private Log() {}
    public static void info(String s) { L.info("[syrette] {}", s); }
    public static void error(String s) { L.error("[syrette] {}", s); }
    public static void debug(String s) { if (Cfg.bool("debug")) L.info("[syrette:debug] {}", s); }
}
