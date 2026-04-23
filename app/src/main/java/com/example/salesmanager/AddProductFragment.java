package com.example.salesmanager;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AddProductFragment extends Fragment {

    private EditText prodName, prodPrice, prodBarcode, prodStock;
    private Button addButton, scanButton;
    private ImageView productImageView;
    private ProductRoom db;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private Uri selectedImageUri;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickMedia =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    selectedImageUri = uri;
                    productImageView.setImageURI(uri);
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.activity_add_product, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        db = ProductRoom.getInstance(requireContext());

        prodName = view.findViewById(R.id.prodName);
        prodPrice = view.findViewById(R.id.prodPrice);
        prodBarcode = view.findViewById(R.id.barcode);
        prodStock = view.findViewById(R.id.prodStock);
        addButton = view.findViewById(R.id.addButton);
        scanButton = view.findViewById(R.id.scanCode);
        productImageView = view.findViewById(R.id.imageView3);

        productImageView.setOnClickListener(v -> {
            pickMedia.launch(new PickVisualMediaRequest.Builder()
                    .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                    .build());
        });

        addButton.setOnClickListener(v -> {
            saveProduct();
        });

        scanButton.setOnClickListener(v -> {
            startBarcodeScan();
        });
    }

    private void startBarcodeScan() {
        GmsBarcodeScannerOptions options = new GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
                .enableAutoZoom()
                .build();

        GmsBarcodeScanning.getClient(requireContext(), options).startScan()
                .addOnSuccessListener(barcode -> {
                    String rawValue = barcode.getRawValue();
                    if (rawValue != null) {
                        prodBarcode.setText(rawValue);
                    }
                })
                .addOnFailureListener(
                        e -> Toast.makeText(requireContext(), "Scan failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private String saveImageToInternalStorage(String fileName) {
        if (selectedImageUri == null) return null;
        try {
            InputStream inputStream = requireContext().getContentResolver().openInputStream(selectedImageUri);
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
            File file = new File(requireContext().getFilesDir(), fileName + ".jpg");
            FileOutputStream outputStream = new FileOutputStream(file);
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, outputStream);
            outputStream.close();
            inputStream.close();
            return file.getAbsolutePath();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private void saveProduct() {
        String name = prodName.getText().toString();
        String priceStr = prodPrice.getText().toString();
        String barcode = prodBarcode.getText().toString();
        String stockStr = prodStock.getText().toString();

        if (name.isEmpty() || priceStr.isEmpty() || barcode.isEmpty() || stockStr.isEmpty()) {
            Toast.makeText(requireContext(), "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        double price;
        int stock;
        try {
            price = Double.parseDouble(priceStr);
            stock = Integer.parseInt(stockStr);
        } catch (NumberFormatException e) {
            Toast.makeText(requireContext(), "Invalid price or stock", Toast.LENGTH_SHORT).show();
            return;
        }

        executorService.execute(() -> {
            String imagePath = saveImageToInternalStorage(name);
            Product product = new Product(name, price, barcode, stock, imagePath);
            db.productDao().insertProduct(product);
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    Toast.makeText(requireContext(), "Product added successfully", Toast.LENGTH_SHORT).show();
                    Navigation.findNavController(requireView()).navigateUp();
                });
            }
        });
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        executorService.shutdown();
    }
}
