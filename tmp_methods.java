    // ------------------------------------------------------------------
    // Notifications: the five prayer alerts, the extra hadith reminders,
    // the calculation method and the place they are computed for.
    // ------------------------------------------------------------------

    private void notificationsSection(LinearLayout parent) {
        parent.addView(sectionLabel(getString(R.string.notifications)));
        notifBody = Ui.column(this);
        parent.addView(notifBody);
        rebuildNotifications();
    }

    private void rebuildNotifications() {
        if (notifBody == null) return;
        notifBody.removeAllViews();

        LinearLayout master = card();
        LinearLayout mrow = Ui.row(this);
        Ui.pad(mrow, this, 14, 6, 14, 6);
        mrow.addView(Ui.text(this, getString(R.string.notif_master), 14, R.color.text_primary, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Switch msw = new Switch(this);
        msw.setChecked(Plan.master(this));
        msw.setOnCheckedChangeListener((b, on) -> {
            Plan.setMaster(this, on);
            Scheduler.rescheduleAll(this);
            if (on) askNotificationPermission();
            rebuildNotifications();
        });
        mrow.addView(msw);
        master.addView(mrow);
        LinearLayout hintRow = Ui.row(this);
        Ui.pad(hintRow, this, 14, 0, 14, 10);
        hintRow.addView(Ui.caption(this, getString(R.string.notif_master_hint)));
        master.addView(hintRow);
        notifBody.addView(master);

        if (!Plan.master(this)) return;

        // ---- prayer alerts
        TextView pt = sectionLabel(getString(R.string.prayer_times_section));
        Ui.margin(pt, this, 4, 18, 0, 4);
        notifBody.addView(pt);
        LinearLayout phint = Ui.row(this);
        Ui.pad(phint, this, 4, 0, 4, 8);
        phint.addView(Ui.caption(this, getString(R.string.prayer_section_hint)));
        notifBody.addView(phint);

        LinearLayout prayers = card();
        int[] times = Scheduler.today(this);
        for (int i = 0; i < 5; i++) {
            final int idx = i;
            LinearLayout row = Ui.row(this);
            Ui.pad(row, this, 14, 8, 14, 8);
            row.addView(Ui.text(this, PrayerTimes.NAMES[i], 14.5f, R.color.text_primary, false),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView clock = Ui.text(this, PrayerTimes.clock(times[i]), 13, R.color.brand, true);
            row.addView(clock);
            Switch sw = new Switch(this);
            sw.setChecked(Plan.prayerOn(this, i));
            sw.setOnCheckedChangeListener((b, on) -> {
                Plan.setPrayerOn(this, idx, on);
                Scheduler.schedule(this, Plan.KIND_PRAYER, idx);
                Scheduler.schedule(this, Plan.KIND_PRE, idx);
            });
            LinearLayout.LayoutParams slp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            slp.setMarginStart(Ui.dp(this, 12));
            row.addView(sw, slp);
            prayers.addView(row);
            prayers.addView(Ui.divider(this));
        }

        LinearLayout pre = Ui.row(this);
        Ui.pad(pre, this, 14, 10, 14, 10);
        pre.addView(Ui.text(this, getString(R.string.pre_adhan), 14, R.color.text_primary, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        int[] options = {0, 5, 10, 15};
        for (int m : options) {
            String label = m == 0 ? getString(R.string.pre_adhan_none) : PrayerTimes.digits(m);
            TextView pill = Bars.pill(this, label, Plan.preAdhan(this) == m);
            pill.setOnClickListener(v -> {
                Plan.setPreAdhan(this, m);
                Scheduler.rescheduleAll(this);
                rebuildNotifications();
            });
            LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginStart(Ui.dp(this, 6));
            pre.addView(pill, lp);
        }
        prayers.addView(pre);
        prayers.addView(Ui.divider(this));

        prayers.addView(settingRow(getString(R.string.calc_method), Plan.method(this).label,
                v -> pickMethod()));
        prayers.addView(Ui.divider(this));
        String place = Plan.useLocation(this) && Plan.hasFix(this)
                ? getString(R.string.my_location) : Plan.cityName(this);
        prayers.addView(settingRow(getString(R.string.place), place, v -> pickPlace()));
        notifBody.addView(prayers);

        // ---- extra hadith reminders
        TextView rt = sectionLabel(getString(R.string.reminders_section));
        Ui.margin(rt, this, 4, 18, 0, 4);
        notifBody.addView(rt);
        LinearLayout rhint = Ui.row(this);
        Ui.pad(rhint, this, 4, 0, 4, 8);
        rhint.addView(Ui.caption(this, getString(R.string.reminders_section_hint)));
        notifBody.addView(rhint);

        LinearLayout extras = card();
        LinearLayout countRow = Ui.row(this);
        Ui.pad(countRow, this, 14, 8, 14, 8);
        countRow.addView(Ui.text(this, getString(R.string.reminder_count), 14, R.color.text_primary, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView minus = Bars.pill(this, "−", false);
        minus.setOnClickListener(v -> {
            Plan.setExtraCount(this, Plan.extraCount(this) - 1);
            Scheduler.rescheduleAll(this);
            rebuildNotifications();
        });
        TextView count = Ui.text(this, PrayerTimes.digits(Plan.extraCount(this)), 15, R.color.brand, true);
        Ui.margin(count, this, 10, 0, 10, 0);
        TextView plus = Bars.pill(this, "+", false);
        plus.setOnClickListener(v -> {
            Plan.setExtraCount(this, Plan.extraCount(this) + 1);
            Scheduler.rescheduleAll(this);
            rebuildNotifications();
        });
        countRow.addView(minus);
        countRow.addView(count);
        countRow.addView(plus);
        extras.addView(countRow);

        for (int i = 0; i < Plan.extraCount(this); i++) {
            final int idx = i;
            extras.addView(Ui.divider(this));
            LinearLayout row = Ui.row(this);
            Ui.pad(row, this, 14, 8, 14, 8);

            LinearLayout col = Ui.column(this);
            TextView name = Ui.text(this, getString(R.string.reminder_n, PrayerTimes.digits(i + 1)),
                    13.5f, R.color.text_primary, false);
            TextView time = Ui.text(this, clockText(Plan.extraHour(this, i), Plan.extraMinute(this, i)),
                    12.5f, R.color.brand, true);
            col.addView(name);
            col.addView(time);
            col.setOnClickListener(v -> new TimePickerDialog(this, (view, h, m) -> {
                Plan.setExtraTime(this, idx, h, m);
                Scheduler.schedule(this, Plan.KIND_EXTRA, idx);
                rebuildNotifications();
            }, Plan.extraHour(this, idx), Plan.extraMinute(this, idx), false).show());
            row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView type = Bars.pill(this, typeLabel(Plan.extraType(this, i)), false);
            type.setOnClickListener(v -> {
                String[] order = {Plan.TYPE_RANDOM, Plan.TYPE_DAILY, Plan.TYPE_FAV};
                String cur = Plan.extraType(this, idx);
                int at = 0;
                for (int k = 0; k < order.length; k++) if (order[k].equals(cur)) at = k;
                Plan.setExtraType(this, idx, order[(at + 1) % order.length]);
                rebuildNotifications();
            });
            row.addView(type);

            Switch sw = new Switch(this);
            sw.setChecked(Plan.extraOn(this, i));
            sw.setOnCheckedChangeListener((b, on) -> {
                Plan.setExtraOn(this, idx, on);
                Scheduler.schedule(this, Plan.KIND_EXTRA, idx);
            });
            LinearLayout.LayoutParams slp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            slp.setMarginStart(Ui.dp(this, 10));
            row.addView(sw, slp);
            extras.addView(row);
        }
        notifBody.addView(extras);
    }

    private String typeLabel(String type) {
        if (Plan.TYPE_DAILY.equals(type)) return getString(R.string.type_daily);
        if (Plan.TYPE_FAV.equals(type)) return getString(R.string.type_fav);
        return getString(R.string.type_random);
    }

    private String clockText(int h, int m) {
        int h12 = h % 12 == 0 ? 12 : h % 12;
        String suffix = h < 12 ? "ص" : "م";
        return PrayerTimes.digits(h12) + ":" + PrayerTimes.digits(m < 10 ? "0" + m : String.valueOf(m)) + " " + suffix;
    }

    private void pickMethod() {
        Method[] all = Method.values();
        String[] labels = new String[all.length];
        for (int i = 0; i < all.length; i++) labels[i] = all[i].label;
        new AlertDialog.Builder(this)
                .setTitle(R.string.calc_method)
                .setItems(labels, (d, which) -> {
                    Plan.setMethod(this, all[which]);
                    Scheduler.rescheduleAll(this);
                    rebuildNotifications();
                })
                .show();
    }

    private static final String[][] CITIES = {
            {"القاهرة", "30.0444", "31.2357"},
            {"الجيزة", "30.0131", "31.2089"},
            {"الإسكندرية", "31.2001", "29.9187"},
            {"المنصورة", "31.0409", "31.3785"},
            {"طنطا", "30.7865", "31.0004"},
            {"الزقازيق", "30.5877", "31.5020"},
            {"بنها", "30.4660", "31.1848"},
            {"كفر الشيخ", "31.1117", "30.9398"},
            {"دمنهور", "31.0341", "30.4682"},
            {"بورسعيد", "31.2653", "32.3019"},
            {"السويس", "29.9668", "32.5498"},
            {"الإسماعيلية", "30.6043", "32.2715"},
            {"الفيوم", "29.3084", "30.8428"},
            {"بني سويف", "29.0661", "31.0994"},
            {"المنيا", "28.1099", "30.7503"},
            {"أسيوط", "27.1809", "31.1837"},
            {"سوهاج", "26.5591", "31.6957"},
            {"قنا", "26.1551", "32.7160"},
            {"الأقصر", "25.6872", "32.6396"},
            {"أسوان", "24.0889", "32.8998"},
            {"الغردقة", "27.2579", "33.8116"},
            {"شرم الشيخ", "27.9158", "34.3300"},
            {"مرسى مطروح", "31.3543", "27.2373"},
            {"العريش", "31.1316", "33.7984"},
    };

    private void pickPlace() {
        String[] labels = new String[CITIES.length + 1];
        labels[0] = getString(R.string.my_location);
        for (int i = 0; i < CITIES.length; i++) labels[i + 1] = CITIES[i][0];
        new AlertDialog.Builder(this)
                .setTitle(R.string.place)
                .setItems(labels, (d, which) -> {
                    if (which == 0) {
                        useMyLocation();
                    } else {
                        String[] city = CITIES[which - 1];
                        Plan.setUseLocation(this, false);
                        Plan.setCity(this, city[0], Double.parseDouble(city[1]), Double.parseDouble(city[2]));
                        Scheduler.rescheduleAll(this);
                        rebuildNotifications();
                    }
                })
                .show();
    }

    private void useMyLocation() {
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION}, 77);
            return;
        }
        LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
        Location best = null;
        try {
            for (String provider : new String[]{LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER}) {
                Location l = lm.getLastKnownLocation(provider);
                if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
            }
        } catch (SecurityException ignored) {
        }
        if (best != null) {
            Plan.setUseLocation(this, true);
            Plan.setFix(this, best.getLatitude(), best.getLongitude());
            Scheduler.rescheduleAll(this);
            rebuildNotifications();
        } else {
            Toast.makeText(this, R.string.location_denied, Toast.LENGTH_LONG).show();
        }
    }

    private void askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 91);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == 77) {
            if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
                useMyLocation();
            } else {
                Toast.makeText(this, R.string.location_denied, Toast.LENGTH_LONG).show();
            }
        } else if (requestCode == 91) {
            rebuildNotifications();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        rebuildNotifications();
    }
