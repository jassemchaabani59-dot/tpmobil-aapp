package com.example.salesmanager;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanner;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class EditProductFragment extends Fragment {

    private TextInputEditText prodName, prodPrice, prodStock, barcode;
    private ImageView productImageView;
    private MaterialButton updateButton, deleteButton, scanButton;
    private ProductRoom db;
    private Product currentProduct;
    private String imagePath = "";
    private Uri selectedImageUri;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private int productId = -1;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickMedia =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    selectedImageUri = uri;
                    productImageView.setImageURI(uri);
                    productImageView.setColorFilter(null);
                }
            });

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            productId = getArguments().getInt("PRODUCT_ID", -1);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.activity_edit_product, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = ProductRoom.getInstance(requireContext());
        initViews(view);

        if (productId != -1) {
            loadProduct(productId);
        } else {
            Toast.makeText(requireContext(), "Error loading product", Toast.LENGTH_SHORT).show();
            Navigation.findNavController(view).popBackStack();
        }

        updateButton.setOnClickListener(v -> updateProduct());
        deleteButton.setOnClickListener(v -> deleteProduct());
        scanButton.setOnClickListener(v -> scanBarcode());
        productImageView.setOnClickListener(v -> pickMedia.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build()));
    }

    private void initViews(View view) {
        prodName = view.findViewById(R.id.editProdName);
        prodPrice = view.findViewById(R.id.editProdPrice);
        prodStock = view.findViewById(R.id.editProdStock);
        barcode = view.findViewById(R.id.editBarcode);
        productImageView = view.findViewById(R.id.imageViewEdit);
        updateButton = view.findViewById(R.id.updateButton);
        deleteButton = view.findViewById(R.id.deleteButton);
        scanButton = view.findViewById(R.id.editScanCode);
    }

    private void loadProduct(int id) {
        executorService.execute(() -> {
            currentProduct = db.productDao().getProductById(id);
            if (currentProduct != null && isAdded()) {
                requireActivity().runOnUiThread(() -> {
                    prodName.setText(currentProduct.getName());
                    prodPrice.setText(String.valueOf(currentProduct.getPrice()));
                    prodStock.setText(String.valueOf(currentProduct.getStock()));
                    barcode.setText(currentProduct.getBarcode());
                    imagePath = currentProduct.getImagePath();
                    if (imagePath != null && !imagePath.isEmpty()) {
                        File file = new File(imagePath);
                        if (file.exists()) {
                            productImageView.setImageURI(Uri.fromFile(file));
                            productImageView.setColorFilter(null);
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
            InputStream inputStream = requireContext().getContentResolver().openInputStream(selectedImageUri);
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
            File file = new File(requireContext().getFilesDir(), fileName + "_" + System.currentTimeMillis() + ".jpg");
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
            Toast.makeText(requireContext(), "Please fill all fields", Toast.LENGTH_SHORT).show();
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
            if (isAdded()) {
                requireActivity().runOnUiThread(() -> {
                    Toast.makeText(requireContext(), "Product updated", Toast.LENGTH_SHORT).show();
                    Navigation.findNavController(requireView()).popBackStack();
                });
            }
        });
    }

    private void deleteProduct() {
        if (currentProduct == null) return;
        executorService.execute(() -> {
            db.productDao().deleteProduct(currentProduct);
            if (isAdded()) {
                requireActivity().runOnUiThread(() -> {
                    Toast.makeText(requireContext(), "Product deleted", Toast.LENGTH_SHORT).show();
                    Navigation.findNavController(requireView()).popBackStack();
                });
            }
        });
    }

    private void scanBarcode() {
        GmsBarcodeScanner scanner = GmsBarcodeScanning.getClient(requireContext());
        scanner.startScan()
                .addOnSuccessListener(barcodeResult -> barcode.setText(barcodeResult.getRawValue()))
                .addOnFailureListener(e -> Toast.makeText(requireContext(), "Scan failed", Toast.LENGTH_SHORT).show());
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        executorService.shutdown();
    }
}
