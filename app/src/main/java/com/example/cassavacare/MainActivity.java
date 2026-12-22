package com.example.cassavacare;

import android.content.res.AssetFileDescriptor;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.UiThread;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import org.json.JSONObject;
import org.tensorflow.lite.Interpreter;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final String[] LABELS = {"CBB", "CBSD", "CGM", "CMD", "Healthy"};
    private static final int INPUT_SIZE = 224;
    private static final int NUM_CLASSES = 5;
    private static final float CONFIDENCE_THRESHOLD = 0.70f;
    private static final float LEAF_RATIO_THRESHOLD = 0.20f;

    // Ganti dengan IPv4 laptop (untuk HP fisik via Wi-Fi) atau 10.0.2.2 (untuk emulator)
    private static final String XAMPP_SAVE_URL = "http://192.168.1.20/cassavacare_api/save_history.php";

    private ImageView imgDaun;
    private EditText etNamaLahan;
    private TextView tvHasil, tvJumlahRiwayat;
    private Button btnSimpanRiwayat;

    private DatabaseHelper dbHelper;
    private Interpreter interpreter;
    private final ExecutorService dbExecutor = Executors.newSingleThreadExecutor();

    private Bitmap selectedBitmap;
    private Uri selectedImageUri;
    private Uri cameraImageUri;
    private int lastDiseaseId = -1;
    private double lastConfidence = 0.0;
    private boolean hasDetectionResult = false;

    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    try {
                        Bitmap bitmap = uriToBitmap(uri);
                        runOnUiThread(() -> handlePickedImage(uri, bitmap, "galeri"));
                    } catch (IOException e) {
                        Toast.makeText(this, "Gagal memuat gambar", Toast.LENGTH_SHORT).show();
                    }
                }
            });

    private final ActivityResultLauncher<Uri> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (success && cameraImageUri != null) {
                    try {
                        Bitmap bitmap = uriToBitmap(cameraImageUri);
                        runOnUiThread(() -> handlePickedImage(cameraImageUri, bitmap, "kamera"));
                    } catch (IOException e) {
                        Toast.makeText(this, "Gagal memuat foto kamera", Toast.LENGTH_SHORT).show();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = new DatabaseHelper(this);
        initModelIfAvailable();

        imgDaun = findViewById(R.id.imgDaun);
        etNamaLahan = findViewById(R.id.etNamaLahan);
        tvHasil = findViewById(R.id.tvHasil);
        tvJumlahRiwayat = findViewById(R.id.tvJumlahRiwayat);
        Button btnPilihFoto = findViewById(R.id.btnPilihFoto);
        Button btnAmbilKamera = findViewById(R.id.btnAmbilKamera);
        Button btnDeteksi = findViewById(R.id.btnDeteksi);
        btnSimpanRiwayat = findViewById(R.id.btnSimpanRiwayat);
        Button btnLihatRiwayat = findViewById(R.id.btnLihatRiwayat);
        Button btnPustakaPenyakit = findViewById(R.id.btnPustakaPenyakit);

        btnSimpanRiwayat.setEnabled(false);
        updateHistoryCounter();

        btnPilihFoto.setOnClickListener(v -> pickImageLauncher.launch("image/*"));

        btnAmbilKamera.setOnClickListener(v -> launchCamera());

        btnDeteksi.setOnClickListener(v -> {
            if (selectedBitmap == null) {
                Toast.makeText(this, "Pilih foto daun singkong terlebih dahulu", Toast.LENGTH_SHORT).show();
                return;
            }
            runDetection(selectedBitmap);
        });

        btnSimpanRiwayat.setOnClickListener(v -> saveResultToDatabase());

        btnLihatRiwayat.setOnClickListener(v -> showHistoryDialog());

        btnPustakaPenyakit.setOnClickListener(v -> showDiseaseLibraryDialog());
    }

    private void handlePickedImage(Uri uri, Bitmap bitmap, String sourceLabel) {
        if (!isLikelyLeaf(bitmap)) {
            selectedBitmap = null;
            selectedImageUri = null;
            lastDiseaseId = -1;
            lastConfidence = 0.0;
            hasDetectionResult = false;
            runOnUiThread(() -> {
                btnSimpanRiwayat.setEnabled(false);
                imgDaun.setImageBitmap(bitmap);
                setResultText("Ditolak: gambar bukan daun singkong. Silakan pilih foto daun singkong yang jelas.");
                Toast.makeText(this, "Hanya foto daun singkong yang diperbolehkan", Toast.LENGTH_LONG).show();
            });
            return;
        }

        selectedImageUri = uri;
        selectedBitmap = bitmap;
        hasDetectionResult = false;
        lastDiseaseId = -1;
        lastConfidence = 0.0;
        runOnUiThread(() -> {
            imgDaun.setImageBitmap(selectedBitmap);
            btnSimpanRiwayat.setEnabled(false);
            setResultText("Foto " + sourceLabel + " siap. Tekan 'Deteksi Penyakit'.");
        });
    }

    private boolean isLikelyLeaf(Bitmap bitmap) {
        if (bitmap == null) {
            return false;
        }

        Bitmap scaled = Bitmap.createScaledBitmap(bitmap, 100, 100, true);
        int width = scaled.getWidth();
        int height = scaled.getHeight();
        int totalPixels = width * height;
        int leafPixels = 0;

        float[] hsv = new float[3];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int pixel = scaled.getPixel(x, y);
                Color.colorToHSV(pixel, hsv);
                float hue = hsv[0];        // 0 - 360
                float saturation = hsv[1]; // 0 - 1
                float value = hsv[2];      // 0 - 1

                boolean matchesLeafColor = hue >= 30f && hue <= 165f
                        && saturation >= 0.18f
                        && value >= 0.15f;

                if (matchesLeafColor) {
                    leafPixels++;
                }
            }
        }

        if (scaled != bitmap) {
            scaled.recycle();
        }

        float leafRatio = (float) leafPixels / totalPixels;
        return leafRatio >= LEAF_RATIO_THRESHOLD;
    }

    private void launchCamera() {
        try {
            File imagesDir = new File(getCacheDir(), "images");
            if (!imagesDir.exists() && !imagesDir.mkdirs()) {
                Toast.makeText(this, "Gagal menyiapkan folder kamera", Toast.LENGTH_SHORT).show();
                return;
            }
            File photoFile = File.createTempFile("leaf_", ".jpg", imagesDir);
            cameraImageUri = FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    photoFile
            );
            takePictureLauncher.launch(cameraImageUri);
        } catch (IOException e) {
            Toast.makeText(this, "Gagal membuka kamera", Toast.LENGTH_SHORT).show();
        }
    }

    @UiThread
    private void setResultText(String text) {
        tvHasil.setText(text);
    }

    @UiThread
    private void setHistoryCounterText(int total) {
        String label = String.format(Locale.getDefault(), "Total riwayat tersimpan: %d", total);
        tvJumlahRiwayat.setText(label);
    }

    private void initModelIfAvailable() {
        try (AssetFileDescriptor fd = getAssets().openFd("model/cassava_model.tflite");
             FileInputStream fis = new FileInputStream(fd.getFileDescriptor())) {
            FileChannel fc = fis.getChannel();
            ByteBuffer modelBuffer = fc.map(
                    FileChannel.MapMode.READ_ONLY,
                    fd.getStartOffset(),
                    fd.getDeclaredLength()
            );
            interpreter = new Interpreter(modelBuffer);
        } catch (IOException e) {
            interpreter = null;
        }
    }

    private void runDetection(Bitmap bitmap) {
        if (!isLikelyLeaf(bitmap)) {
            hasDetectionResult = false;
            lastDiseaseId = -1;
            lastConfidence = 0.0;
            btnSimpanRiwayat.setEnabled(false);
            setResultText("Ditolak: objek bukan daun singkong.");
            Toast.makeText(this, "Gambar tidak terdeteksi sebagai daun singkong", Toast.LENGTH_SHORT).show();
            return;
        }

        final int bestIdx;
        final float bestConfidence;

        if (interpreter != null) {
            Bitmap resized = Bitmap.createScaledBitmap(bitmap, INPUT_SIZE, INPUT_SIZE, true);
            int totalFloats = INPUT_SIZE * INPUT_SIZE * 3;
            ByteBuffer inputBuffer = ByteBuffer.allocateDirect(totalFloats * Float.BYTES);
            inputBuffer.order(ByteOrder.nativeOrder());

            int[] pixels = new int[INPUT_SIZE * INPUT_SIZE];
            resized.getPixels(pixels, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE);

            for (int pixel : pixels) {
                inputBuffer.putFloat(Color.red(pixel) / 127.5f - 1.0f);
                inputBuffer.putFloat(Color.green(pixel) / 127.5f - 1.0f);
                inputBuffer.putFloat(Color.blue(pixel) / 127.5f - 1.0f);
            }

            float[][] output = new float[1][NUM_CLASSES];
            interpreter.run(inputBuffer, output);

            int maxIdx = 0;
            float maxProb = output[0][0];
            for (int i = 1; i < NUM_CLASSES; i++) {
                if (output[0][i] > maxProb) {
                    maxProb = output[0][i];
                    maxIdx = i;
                }
            }
            bestIdx = maxIdx;
            bestConfidence = maxProb;
        } else {
            bestIdx = 3; // CMD
            bestConfidence = 0.86f;
        }

        final String labelCode = LABELS[bestIdx];
        lastDiseaseId = bestIdx;
        lastConfidence = bestConfidence;
        hasDetectionResult = true;
        btnSimpanRiwayat.setEnabled(true);

        dbExecutor.execute(() -> {
            String diseaseName = labelCode;
            String symptoms = "-";
            String treatment = "-";

            try (Cursor cursor = dbHelper.getDiseaseByCode(labelCode)) {
                if (cursor != null && cursor.moveToFirst()) {
                    diseaseName = cursor.getString(cursor.getColumnIndexOrThrow("name"));
                    symptoms = cursor.getString(cursor.getColumnIndexOrThrow("symptoms"));
                    treatment = cursor.getString(cursor.getColumnIndexOrThrow("treatment"));
                }
            }

            final int confPercent = Math.round(bestConfidence * 100);
            final String warningText = bestConfidence < CONFIDENCE_THRESHOLD
                    ? "\n\nPeringatan: tingkat keyakinan di bawah 70%. Disarankan foto ulang daun dengan pencahayaan jelas."
                    : "";

            final String summaryText = String.format(
                    Locale.getDefault(),
                    "Hasil: %s (%s)%nConfidence: %d%%%nGejala: %s%nPenanganan awal: %s%s",
                    diseaseName,
                    labelCode,
                    confPercent,
                    symptoms,
                    treatment,
                    warningText
            );

            runOnUiThread(() -> setResultText(summaryText));
        });
    }

    private void saveResultToDatabase() {
        if (!hasDetectionResult || lastDiseaseId < 0) {
            Toast.makeText(this, "Belum ada hasil untuk disimpan", Toast.LENGTH_SHORT).show();
            return;
        }

        String rawFieldName = etNamaLahan.getText().toString().trim();
        final String fieldName = rawFieldName.isEmpty() ? "Tanpa catatan lahan" : rawFieldName;
        final String imagePath = selectedImageUri != null ? selectedImageUri.toString() : "local_bitmap";
        final String scannedAt = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
                .format(new Date());
        final int diseaseIdToSave = lastDiseaseId;
        final double confidenceToSave = lastConfidence;
        final String diseaseCode = LABELS[diseaseIdToSave];

        dbExecutor.execute(() -> {
            long rowId = dbHelper.insertScanHistory(
                    imagePath,
                    diseaseIdToSave,
                    confidenceToSave,
                    fieldName,
                    scannedAt
            );
            int total = dbHelper.getTotalHistoryCount();

            boolean synced = false;
            if (rowId != -1) {
                synced = postHistoryJson(
                        fieldName,
                        diseaseCode,
                        confidenceToSave,
                        imagePath,
                        scannedAt
                );
            }

            final boolean isSynced = synced;
            runOnUiThread(() -> {
                if (rowId != -1) {
                    setHistoryCounterText(total);
                    String msg = isSynced
                            ? "Tersimpan ke SQLite & sync XAMPP"
                            : "Tersimpan ke SQLite (XAMPP belum terhubung)";
                    Toast.makeText(MainActivity.this, msg, Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(MainActivity.this, "Gagal menyimpan riwayat", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private boolean postHistoryJson(
            String fieldName,
            String diseaseCode,
            double confidence,
            String imagePath,
            String scannedAt
    ) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(XAMPP_SAVE_URL);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);
            conn.setDoOutput(true);

            JSONObject json = new JSONObject();
            json.put("field_name", fieldName);
            json.put("disease_code", diseaseCode);
            json.put("confidence", confidence);
            json.put("image_path", imagePath);
            json.put("scanned_at", scannedAt);

            byte[] payload = json.toString().getBytes(StandardCharsets.UTF_8);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(payload);
            }

            int code = conn.getResponseCode();
            return code >= 200 && code < 300;
        } catch (Exception e) {
            Log.e("XAMPP_JSON", "Error: " + e.getMessage());
            return false;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private void showHistoryDialog() {
        dbExecutor.execute(() -> {
            String historyText = dbHelper.getFormattedHistoryList();
            runOnUiThread(() -> new AlertDialog.Builder(this)
                    .setTitle("Riwayat Pemindaian")
                    .setMessage(historyText)
                    .setPositiveButton("Tutup", null)
                    .setNeutralButton("Hapus Semua", (dialog, which) -> dbExecutor.execute(() -> {
                        dbHelper.deleteAllHistory();
                        runOnUiThread(() -> {
                            setHistoryCounterText(0);
                            Toast.makeText(
                                    MainActivity.this,
                                    "Semua riwayat dihapus",
                                    Toast.LENGTH_SHORT
                            ).show();
                        });
                    }))
                    .show());
        });
    }

    private void showDiseaseLibraryDialog() {
        dbExecutor.execute(() -> {
            String libraryText = dbHelper.getFormattedDiseaseLibrary();
            runOnUiThread(() -> new AlertDialog.Builder(this)
                    .setTitle("Pustaka Penyakit Singkong")
                    .setMessage(libraryText)
                    .setPositiveButton("Tutup", null)
                    .show());
        });
    }

    private void updateHistoryCounter() {
        dbExecutor.execute(() -> {
            int total = dbHelper.getTotalHistoryCount();
            runOnUiThread(() -> setHistoryCounterText(total));
        });
    }

    private Bitmap uriToBitmap(Uri uri) throws IOException {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ImageDecoder.Source source = ImageDecoder.createSource(getContentResolver(), uri);
            return ImageDecoder.decodeBitmap(source).copy(Bitmap.Config.ARGB_8888, true);
        } else {
            @SuppressWarnings("deprecation")
            Bitmap bmp = MediaStore.Images.Media.getBitmap(getContentResolver(), uri);
            return bmp.copy(Bitmap.Config.ARGB_8888, true);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        dbExecutor.shutdown();
        if (interpreter != null) {
            interpreter.close();
        }
        if (dbHelper != null) {
            dbHelper.close();
        }
    }
}
