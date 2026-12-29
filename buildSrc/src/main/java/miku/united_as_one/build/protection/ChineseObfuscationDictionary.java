package miku.united_as_one.build.protection;

import java.util.concurrent.atomic.AtomicInteger;

/** Deterministic per-build Chinese names for symbols proven safe to rename. */
public final class ChineseObfuscationDictionary {
    private static final String[] PHRASES = {"灭世的审判已经降临", "此刻万物皆为灰烬", "觉醒吧沉睡的魔眼", "无尽深渊回应我", "吾之魔力突破天际", "封印解除毁灭开始", "这就是终焉之力", "命运齿轮开始转动"};
    private final AtomicInteger sequence = new AtomicInteger();
    public String next(String original) {
        int n = sequence.getAndIncrement();
        return PHRASES[n % PHRASES.length] + (n / PHRASES.length == 0 ? "" : n / PHRASES.length);
    }
}
