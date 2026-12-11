package com.example.wallet;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// كل بيانات المحفظة بتتخزن على الموبايل نفسه (SharedPreferences) وبتفضل موجودة بعد ما تقفل التطبيق
public class Store {

    public static final String KIND_TRANSFER = "transfer";
    public static final String KIND_DEPOSIT = "deposit";

    private static final String PREF = "wallet_v2";
    private static final String K_ACCOUNTS = "accounts";
    private static final String K_TX = "transactions";
    private static final String K_SALT = "pin_salt";
    private static final String K_HASH = "pin_hash";

    private final SharedPreferences prefs;

    public static class Account {
        public String id;
        public String name;
        public long cents;

        public Account(String id, String name, long cents) {
            this.id = id;
            this.name = name;
            this.cents = cents;
        }
    }

    public static class Tx {
        public String id;
        public long ts;
        public String kind;
        public String from;
        public String to;
        public long cents;
        public String note;
    }

    public Store(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    // أول مرة التطبيق يفتح: بنعمل الحسابين ونحط رصيد البداية
    public void seedIfNeeded(String mainName, String savingsName) {
        if (prefs.contains(K_ACCOUNTS)) return;
        List<Account> list = new ArrayList<>();
        list.add(new Account("main", mainName, 125000L)); // 1250.00
        list.add(new Account("savings", savingsName, 0L));
        saveAccounts(list);
        saveTx(new ArrayList<Tx>());
    }

    public List<Account> accounts() {
        List<Account> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(prefs.getString(K_ACCOUNTS, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                out.add(new Account(o.optString("id"), o.optString("name"), o.optLong("cents")));
            }
        } catch (JSONException ignored) {
        }
        return out;
    }

    public Account account(String id) {
        if (id == null) return null;
        for (Account a : accounts()) {
            if (id.equals(a.id)) return a;
        }
        return null;
    }

    private void saveAccounts(List<Account> list) {
        JSONArray arr = new JSONArray();
        try {
            for (Account a : list) {
                JSONObject o = new JSONObject();
                o.put("id", a.id);
                o.put("name", a.name);
                o.put("cents", a.cents);
                arr.put(o);
            }
        } catch (JSONException ignored) {
        }
        prefs.edit().putString(K_ACCOUNTS, arr.toString()).apply();
    }

    public long total() {
        long sum = 0;
        for (Account a : accounts()) sum += a.cents;
        return sum;
    }

    // الحركات الأحدث الأول
    public List<Tx> transactions() {
        List<Tx> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(prefs.getString(K_TX, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Tx t = new Tx();
                t.id = o.optString("id");
                t.ts = o.optLong("ts");
                t.kind = o.optString("kind");
                t.from = o.isNull("from") ? null : o.optString("from");
                t.to = o.optString("to");
                t.cents = o.optLong("cents");
                t.note = o.optString("note");
                out.add(t);
            }
        } catch (JSONException ignored) {
        }
        return out;
    }

    private void saveTx(List<Tx> list) {
        JSONArray arr = new JSONArray();
        try {
            for (Tx t : list) {
                JSONObject o = new JSONObject();
                o.put("id", t.id);
                o.put("ts", t.ts);
                o.put("kind", t.kind);
                o.put("from", t.from == null ? JSONObject.NULL : t.from);
                o.put("to", t.to);
                o.put("cents", t.cents);
                o.put("note", t.note == null ? "" : t.note);
                arr.put(o);
            }
        } catch (JSONException ignored) {
        }
        prefs.edit().putString(K_TX, arr.toString()).apply();
    }

    // التحويل بيرجع الحركة لو تم، أو null لو المبلغ غلط أو الرصيد مش كافي
    public Tx transfer(String fromId, String toId, long cents, String note) {
        if (fromId == null || toId == null || fromId.equals(toId)) return null;
        if (cents <= 0) return null;
        List<Account> list = accounts();
        Account from = null;
        Account to = null;
        for (Account a : list) {
            if (a.id.equals(fromId)) from = a;
            if (a.id.equals(toId)) to = a;
        }
        if (from == null || to == null || from.cents < cents) return null;

        from.cents -= cents;
        to.cents += cents;
        saveAccounts(list);

        Tx tx = new Tx();
        tx.id = UUID.randomUUID().toString();
        tx.ts = System.currentTimeMillis();
        tx.kind = KIND_TRANSFER;
        tx.from = fromId;
        tx.to = toId;
        tx.cents = cents;
        tx.note = note == null ? "" : note.trim();
        List<Tx> all = transactions();
        all.add(0, tx);
        saveTx(all);
        return tx;
    }

    public Tx deposit(String toId, long cents, String note) {
        if (cents <= 0) return null;
        List<Account> list = accounts();
        Account to = null;
        for (Account a : list) {
            if (a.id.equals(toId)) to = a;
        }
        if (to == null) return null;

        to.cents += cents;
        saveAccounts(list);

        Tx tx = new Tx();
        tx.id = UUID.randomUUID().toString();
        tx.ts = System.currentTimeMillis();
        tx.kind = KIND_DEPOSIT;
        tx.from = null;
        tx.to = toId;
        tx.cents = cents;
        tx.note = note == null ? "" : note.trim();
        List<Tx> all = transactions();
        all.add(0, tx);
        saveTx(all);
        return tx;
    }

    // ==== الرمز السري: بيتخزن مشفّر (SHA-256 مع salt) مش زي ما هو ====

    // مسح كل حاجة (لو المستخدم نسي الرمز السري)
    public void wipe() {
        prefs.edit().clear().apply();
    }

    public boolean hasPin() {
        return prefs.contains(K_HASH) && prefs.contains(K_SALT);
    }

    public void setPin(String pin) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        prefs.edit()
                .putString(K_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
                .putString(K_HASH, hash(salt, pin))
                .apply();
    }

    public boolean checkPin(String pin) {
        String saltB64 = prefs.getString(K_SALT, null);
        String stored = prefs.getString(K_HASH, null);
        if (saltB64 == null || stored == null) return false;
        byte[] salt = Base64.decode(saltB64, Base64.NO_WRAP);
        return stored.equals(hash(salt, pin));
    }

    private static String hash(byte[] salt, String pin) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(salt);
            md.update(pin.getBytes("UTF-8"));
            return Base64.encodeToString(md.digest(), Base64.NO_WRAP);
        } catch (Exception e) {
            return "";
        }
    }
}
