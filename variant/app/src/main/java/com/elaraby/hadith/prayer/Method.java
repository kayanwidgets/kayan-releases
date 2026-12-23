package com.elaraby.hadith.prayer;

/**
 * Calculation methods. Each is a published convention: the two angles are the
 * sun's depression below the horizon for fajr and isha, and a non-zero
 * ishaMinutes means isha is counted from maghrib instead of by angle.
 * The asr shadow factor is 1 (the majority, Shafi'i/Maliki/Hanbali) for all.
 */
public enum Method {
    EGYPT("الهيئة المصرية العامة للمساحة", 19.5, 17.5, 0),
    MWL("رابطة العالم الإسلامي", 18.0, 17.0, 0),
    UMM_AL_QURA("أم القرى — مكة المكرمة", 18.5, 0, 90),
    ISNA("أمريكا الشمالية — ISNA", 15.0, 15.0, 0),
    KARACHI("جامعة العلوم الإسلامية — كراتشي", 18.0, 18.0, 0),
    DUBAI("دبي", 18.2, 18.2, 0),
    KUWAIT("الكويت", 18.0, 17.5, 0),
    TURKEY("تركيا — ديانت", 18.0, 17.0, 0);

    public final String label;
    public final double fajrAngle;
    public final double ishaAngle;
    public final int ishaMinutes;

    Method(String label, double fajrAngle, double ishaAngle, int ishaMinutes) {
        this.label = label;
        this.fajrAngle = fajrAngle;
        this.ishaAngle = ishaAngle;
        this.ishaMinutes = ishaMinutes;
    }

    public static Method of(String name) {
        for (Method m : values()) if (m.name().equals(name)) return m;
        return EGYPT;
    }
}
