package com.example.cassavacare;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "cassava_detector.db";
    public static final int DB_VERSION = 1;

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE diseases (" +
                "id INTEGER PRIMARY KEY, " +
                "code TEXT NOT NULL, " +
                "name TEXT NOT NULL, " +
                "symptoms TEXT, " +
                "cause TEXT, " +
                "treatment TEXT, " +
                "prevention TEXT)");

        db.execSQL("CREATE TABLE scan_history (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "image_path TEXT NOT NULL, " +
                "disease_id INTEGER NOT NULL, " +
                "confidence REAL NOT NULL, " +
                "field_name TEXT, " +
                "scanned_at TEXT NOT NULL, " +
                "FOREIGN KEY (disease_id) REFERENCES diseases(id))");

        db.execSQL("CREATE TABLE app_settings (" +
                "\"key\" TEXT PRIMARY KEY, " +
                "\"value\" TEXT)");

        seedDiseases(db);
        seedSettings(db);
    }

    private void seedDiseases(SQLiteDatabase db) {
        insertDisease(db, 0, "CBB", "Cassava Bacterial Blight",
                "Bercak berair bersudut, layu, daun mengering dan rontok",
                "Bakteri Xanthomonas phaseoli pv. manihotis",
                "Pangkas dan musnahkan bagian terinfeksi, sanitasi alat pertanian",
                "Gunakan stek/bibit sehat dan rotasi tanaman");

        insertDisease(db, 1, "CBSD", "Cassava Brown Streak Disease",
                "Klorosis kuning menyerupai garis di sepanjang tulang daun",
                "Virus Cassava brown streak virus (CBSV / UCBSV)",
                "Cabut dan musnahkan tanaman bergejala berat, kendalikan kutu putih",
                "Pilih bibit bebas virus dan varietas tahan");

        insertDisease(db, 2, "CGM", "Cassava Green Mottle",
                "Bercak hijau tua-muda tidak beraturan, daun mengecil",
                "Virus Cassava green mottle virus (CGMV)",
                "Eradikasi tanaman terinfeksi agar tidak menular ke tanaman sekitar",
                "Gunakan bahan tanam sehat dan jaga kebersihan lahan");

        insertDisease(db, 3, "CMD", "Cassava Mosaic Disease",
                "Mosaik kuning-hijau, daun keriting dan cacat bentuk",
                "Begomovirus (ditularkan kutu putih Bemisia tabaci)",
                "Cabut tanaman sakit, kendalikan kutu putih, hindari ambil stek dari pohon sakit",
                "Gunakan varietas tahan dan bibit bersertifikat/sehat");

        insertDisease(db, 4, "Healthy", "Daun Sehat",
                "Warna hijau merata tanpa bercak atau kelainan bentuk",
                "Tidak ada infeksi patogen",
                "Pertahankan pemupukan berimbang, pengairan, dan pemantauan rutin",
                "Lakukan pengecekan berkala pada tanaman di lahan");
    }

    private void insertDisease(SQLiteDatabase db, int id, String code, String name,
                               String symptoms, String cause, String treatment, String prevention) {
        ContentValues cv = new ContentValues();
        cv.put("id", id);
        cv.put("code", code);
        cv.put("name", name);
        cv.put("symptoms", symptoms);
        cv.put("cause", cause);
        cv.put("treatment", treatment);
        cv.put("prevention", prevention);
        db.insert("diseases", null, cv);
    }

    private void seedSettings(SQLiteDatabase db) {
        insertSetting(db, "model_version", "1.0.0");
        insertSetting(db, "confidence_threshold", "0.7");
        insertSetting(db, "language", "id");
    }

    private void insertSetting(SQLiteDatabase db, String key, String value) {
        ContentValues cv = new ContentValues();
        cv.put("key", key);
        cv.put("value", value);
        db.insert("app_settings", null, cv);
    }

    public long insertScanHistory(String imagePath, int diseaseId, double confidence,
                                  String fieldName, String scannedAt) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("image_path", imagePath);
        cv.put("disease_id", diseaseId);
        cv.put("confidence", confidence);
        cv.put("field_name", fieldName);
        cv.put("scanned_at", scannedAt);
        return db.insert("scan_history", null, cv);
    }

    public Cursor getDiseaseByCode(String code) {
        SQLiteDatabase db = getReadableDatabase();
        return db.rawQuery("SELECT * FROM diseases WHERE code = ? LIMIT 1", new String[]{code});
    }

    public String getFormattedDiseaseLibrary() {
        SQLiteDatabase db = getReadableDatabase();
        StringBuilder sb = new StringBuilder();

        try (Cursor c = db.rawQuery(
                "SELECT code, name, symptoms, cause, treatment, prevention " +
                        "FROM diseases ORDER BY id ASC",
                null
        )) {
            while (c.moveToNext()) {
                String code = c.getString(0);
                String name = c.getString(1);
                String symptoms = c.getString(2);
                String cause = c.getString(3);
                String treatment = c.getString(4);
                String prevention = c.getString(5);

                sb.append("[").append(code).append("] ").append(name).append("\n")
                        .append("• Gejala: ").append(symptoms).append("\n")
                        .append("• Penyebab: ").append(cause).append("\n")
                        .append("• Penanganan: ").append(treatment).append("\n")
                        .append("• Pencegahan: ").append(prevention).append("\n\n");
            }
        }

        return sb.length() == 0 ? "Data pustaka penyakit kosong." : sb.toString().trim();
    }

    public int getTotalHistoryCount() {
        SQLiteDatabase db = getReadableDatabase();
        int count = 0;
        try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM scan_history", null)) {
            if (c.moveToFirst()) {
                count = c.getInt(0);
            }
        }
        return count;
    }

    public String getFormattedHistoryList() {
        SQLiteDatabase db = getReadableDatabase();
        StringBuilder sb = new StringBuilder();
        int no = 1;

        try (Cursor c = db.rawQuery(
                "SELECT h.id, d.code, d.name, h.confidence, h.field_name, h.scanned_at " +
                        "FROM scan_history h " +
                        "JOIN diseases d ON d.id = h.disease_id " +
                        "ORDER BY h.id DESC",
                null
        )) {
            while (c.moveToNext()) {
                String code = c.getString(1);
                String name = c.getString(2);
                int conf = Math.round(c.getFloat(3) * 100);
                String field = c.getString(4);
                String date = c.getString(5);

                sb.append(no++).append(". ")
                        .append(code).append(" - ").append(name).append("\n")
                        .append("   Confidence: ").append(conf).append("% | Lahan: ").append(field).append("\n")
                        .append("   Waktu: ").append(date).append("\n\n");
            }
        }

        return sb.length() == 0 ? "Belum ada riwayat pemindaian." : sb.toString().trim();
    }

    public void deleteAllHistory() {
        SQLiteDatabase db = getWritableDatabase();
        db.delete("scan_history", null, null);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS scan_history");
        db.execSQL("DROP TABLE IF EXISTS diseases");
        db.execSQL("DROP TABLE IF EXISTS app_settings");
        onCreate(db);
    }
}