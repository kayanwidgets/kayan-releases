package com.elaraby.hadith.prayer;

import java.util.TimeZone;

/**
 * The five prayer times, computed on the device from the sun's position: no
 * network, no table. Standard solar equations (declination and equation of
 * time from the mean longitude), the usual hour-angle formula for each prayer,
 * and the shadow factor for asr.
 */
public final class PrayerTimes {

    public static final String[] NAMES = {"الفجر", "الظهر", "العصر", "المغرب", "العشاء"};
    public static final int FAJR = 0, DHUHR = 1, ASR = 2, MAGHRIB = 3, ISHA = 4;

    private PrayerTimes() {}

    /** Minutes after local midnight for the five prayers, in NAMES order. */
    public static int[] compute(double lat, double lon, TimeZone tz,
                                int year, int month, int day, Method m) {
        double jd = julian(year, month, day);
        double[] sun = sun(jd);
        double dec = sun[0];
        double eqt = sun[1];   // minutes

        long noonUtc = utcMillis(year, month, day, 12);
        double tzHours = tz.getOffset(noonUtc) / 3600000.0;
        double noon = 12.0 + tzHours - lon / 15.0 - eqt / 60.0;

        double sunrise = noon - hourAngle(-0.833, lat, dec);
        double sunset = noon + hourAngle(-0.833, lat, dec);

        double fajr = noon - hourAngle(-m.fajrAngle, lat, dec);
        double isha = m.ishaMinutes > 0
                ? sunset + m.ishaMinutes / 60.0
                : noon + hourAngle(-m.ishaAngle, lat, dec);

        double shadow = 1.0;
        double asrAlt = Math.toDegrees(Math.atan(1.0 / (shadow + Math.tan(Math.toRadians(Math.abs(lat - dec))))));
        double asr = noon + hourAngle(asrAlt, lat, dec);

        int[] out = new int[5];
        out[FAJR] = minutes(fajr);
        out[DHUHR] = minutes(noon) + 1;   // a minute after the sun's meridian
        out[ASR] = minutes(asr);
        out[MAGHRIB] = minutes(sunset);
        out[ISHA] = minutes(isha);
        return out;
    }

    private static int minutes(double hours) {
        double v = hours * 60.0;
        int min = (int) Math.round(v);
        return ((min % 1440) + 1440) % 1440;
    }

    /** Hour angle (hours) at which the sun sits {@code altitude} degrees up. */
    private static double hourAngle(double altitude, double lat, double dec) {
        double cosH = (Math.sin(Math.toRadians(altitude))
                - Math.sin(Math.toRadians(lat)) * Math.sin(Math.toRadians(dec)))
                / (Math.cos(Math.toRadians(lat)) * Math.cos(Math.toRadians(dec)));
        cosH = Math.max(-1.0, Math.min(1.0, cosH));
        return Math.toDegrees(Math.acos(cosH)) / 15.0;
    }

    /** {declination degrees, equation of time minutes} for 0h UT of the date. */
    private static double[] sun(double jd) {
        double d = jd - 2451545.0;
        double g = Math.toRadians((357.529 + 0.98560028 * d) % 360.0);
        double q = (280.459 + 0.98564736 * d) % 360.0;
        double l = Math.toRadians(q + 1.915 * Math.sin(g) + 0.020 * Math.sin(2 * g));
        double e = Math.toRadians(23.439 - 0.00000036 * d);
        double dec = Math.toDegrees(Math.asin(Math.sin(e) * Math.sin(l)));
        double ra = Math.toDegrees(Math.atan2(Math.cos(e) * Math.sin(l), Math.cos(l))) / 15.0;
        ra = (ra + 24.0) % 24.0;
        double eqt = (q / 15.0 - ra) * 60.0;
        if (eqt > 30) eqt -= 1440;
        if (eqt < -30) eqt += 1440;
        return new double[]{dec, eqt};
    }

    private static double julian(int y, int mo, int day) {
        if (mo <= 2) { y -= 1; mo += 12; }
        int a = y / 100;
        int b = 2 - a + a / 4;
        return Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (mo + 1)) + day + b - 1524.5;
    }

    private static long utcMillis(int y, int mo, int day, int hour) {
        java.util.Calendar c = java.util.Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        c.clear();
        c.set(y, mo - 1, day, hour, 0, 0);
        return c.getTimeInMillis();
    }

    /** "٥:١٢ ص" style clock text, Arabic-Indic digits. */
    public static String clock(int minutesOfDay) {
        int h = (minutesOfDay / 60) % 24;
        int m = minutesOfDay % 60;
        int h12 = h % 12 == 0 ? 12 : h % 12;
        String suffix = h < 12 ? "ص" : "م";
        return digits(h12) + ":" + digits(m < 10 ? "0" + m : String.valueOf(m)) + " " + suffix;
    }

    public static String digits(int n) {
        return digits(String.valueOf(n));
    }

    public static String digits(String s) {
        StringBuilder b = new StringBuilder();
        for (char ch : s.toCharArray()) {
            b.append(ch >= '0' && ch <= '9' ? (char) ('٠' + (ch - '0')) : ch);
        }
        return b.toString();
    }
}
