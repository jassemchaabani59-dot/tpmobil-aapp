package com.example.salesmanager;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanner;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class editProduct extends AppCompatActivity {

    private TextInputEditText prodName, prodPrice, prodStock, barcode;
    private ImageView productImageView;
    private MaterialButton updateButton, deleteButton, scanButton;
    private ProductRoom db;
    private Product currentProduct;
    private String imagePath = "";
    private Uri selectedImageUri;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();

    private final ActivityResultLauncher<PickVisualMediaRequest> pickMedia =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    selectedImageUri = uri;
                    productImageView.setImageURI(uri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_product);

        db = ProductRoom.getInstance(this);
        initViews();

        int productId = getIntent().getIntExtra("PRODUCT_ID", -1);
        if (productId != -1) {
            loadProduct(productId);
        } else {
            Toast.makeText(this, "Error loading product", Toast.LENGTH_SHORT).show();
            finish();
        }

        updateButton.setOnClickListener(v -> updateProduct());
        deleteButton.setOnClickListener(v -> deleteProduct());
        scanButton.setOnClickListener(v -> scanBarcode());
        productImageView.setOnClickListener(v -> pickMedia.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build()));
    }

    private void initViews() {
        prodName = findViewById(R.id.editProdName);
        prodPrice = findViewById(R.id.editProdPrice);
        prodStock = findViewById(R.id.editProdStock);
        barcode = findViewById(R.id.editBarcode);
        productImageView = findViewById(R.id.imageViewEdit);
        updateButton = findViewById(R.id.updateButton);
        deleteButton = findViewById(R.id.deleteButton);
        scanButton = findViewById(R.id.editScanCode);
    }

    private void loadProduct(int id) {
        executorService.execute(() -> {
            currentProduct = db.productDao().getProductById(id);
            if (currentProduct != null) {
                runOnUiThread(() -> {
                    prodName.setText(currentProduct.getName());
                    prodPrice.setText(String.valueOf(currentProduct.getPrice()));
                    prodStock.setText(String.valueOf(currentProduct.getStock()));
                    barcode.setText(currentProduct.getBarcode());
                    imagePath = currentProduct.getImagePath();
                    if (imagePath != null && !imagePath.isEmpty()) {
                        File file = new File(imagePath);
                        if (file.exists()) {
                            productImageView.setImageURI(Uri.fromFile(file));
                        } else {
                            productImageView.setImageResource(R.drawable.ic_launcher_foreground);
                        }
                    }
                });
            }
        });
    }

    private String saveImageToInternalStorage(String fileName) {
        if (selectedImageUri == null) return imagePath;
        try {
            InputStream inputStream = getContentResolver().openInputStream(selectedImageUri);
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
            File file = new File(getFilesDir(), fileName + "_" + System.currentTimeMillis() + ".jpg");
            FileOutputStream outputStream = new FileOutputStream(file);
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, outputStream);
            outputStream.close();
            inputStream.close();
            return file.getAbsolutePath();
        } catch (Exception e) {
            e.printStackTrace();
            return imagePath;
        }
    }

    private void updateProduct() {
        if (currentProduct == null) return;

        String name = prodName.getText().toString();
        String priceStr = prodPrice.getText().toString();
        String stockStr = prodStock.getText().toString();
        String barcodeStr = barcode.getText().toString();

        if (name.isEmpty() || priceStr.isEmpty() || stockStr.isEmpty() || barcodeStr.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        executorService.execute(() -> {
            String newImagePath = saveImageToInternalStorage(name);
            
            currentProduct.setName(name);
            currentProduct.setPrice(Double.parseDouble(priceStr));
            currentProduct.setStock(Integer.parseInt(stockStr));
            currentProduct.setBarcode(barcodeStr);
            currentProduct.setImagePath(newImagePath);

            db.productDao().updateProduct(currentProduct);
            runOnUiThread(() -> {
                Toast.makeText(this, "Product updated", Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }

    private void deleteProduct() {
        if (currentProduct == null) return;
        executorService.execute(() -> {
            db.productDao().deleteProduct(currentProduct);
            runOnUiThread(() -> {
                Toast.makeText(this, "Product deleted", Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }

    private void scanBarcode() {
        GmsBarcodeScanner scanner = GmsBarcodeScanning.getClient(this);
        scanner.startScan()
                .addOnSuccessListener(barcodeResult -> barcode.setText(barcodeResult.getRawValue()))
                .addOnFailureListener(e -> Toast.makeText(this, "Scan failed", Toast.LENGTH_SHORT).show());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executorService.shutdown();
    }
}
