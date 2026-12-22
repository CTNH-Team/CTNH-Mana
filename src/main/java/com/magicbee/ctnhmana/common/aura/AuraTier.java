package com.magicbee.ctnhmana.common.aura;

/** 按强度从低到高排列。每档包含上限本身，强度 0 表示没有光环。 */
public enum AuraTier {

    ZERO("0", 999),
    I("I", 4_999),
    II("II", 49_999),
    III("III", 7_777_776),
    OMEGA("Ω", 8_888_888);

    public final String symbol;
    public final int maxStrength;

    AuraTier(String symbol, int maxStrength) {
        this.symbol = symbol;
        this.maxStrength = maxStrength;
    }

    /** 调用方先排除空列，服务端和指示终端共用同一套边界。 */
    public static AuraTier fromStrength(int strength) {
        if (strength <= ZERO.maxStrength) return ZERO;
        if (strength <= I.maxStrength) return I;
        if (strength <= II.maxStrength) return II;
        if (strength <= III.maxStrength) return III;
        return OMEGA;
    }
}
