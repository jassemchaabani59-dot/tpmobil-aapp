package com.example.salesmanager;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.airbnb.epoxy.EpoxyRecyclerView;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SaleFragment extends Fragment {
    private double total = 0;
    private EditText barcodeEditText;
    private EditText priceEditText;
    private EditText quantityEditText;
    private TextView totalTextView;
    private EditText receivedMoneyEditText;
    private TextView returnedMoneyEditText;
    private ProductRoom db;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    
    private EpoxyRecyclerView recyclerView;
    private final List<SaleItem> saleItems = new ArrayList<>();

    // Simple class to track items in the current sale
    private static class SaleItem {
        Product product;
        int quantity;
        double totalPrice;

        SaleItem(Product product, int quantity) {
            this.product = product;
            this.quantity = quantity;
            this.totalPrice = product.price * quantity;
        }

        // Constructor for manual items or products not found by barcode
        SaleItem(String name, double price, int quantity) {
            this.product = new Product(name, price, "", 0);
            // Use a negative temporary ID to avoid conflicts with DB IDs
            this.product.id = (int) (System.currentTimeMillis() % 10000) * -1;
            this.quantity = quantity;
            this.totalPrice = price * quantity;
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.activity_new_sale, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        db = ProductRoom.getInstance(requireContext());

        // Initialize Views
        barcodeEditText = view.findViewById(R.id.barcodeSale);
        priceEditText = view.findViewById(R.id.barcode);
        quantityEditText = view.findViewById(R.id.quantity);
        totalTextView = view.findViewById(R.id.totalSale);
        receivedMoneyEditText = view.findViewById(R.id.receivedMoney);
        returnedMoneyEditText = view.findViewById(R.id.moneyToReturn);
        recyclerView = view.findViewById(R.id.recyclerView);

        Button scan = view.findViewById(R.id.scanCode);
        Button add = view.findViewById(R.id.add);
        Button complete = view.findViewById(R.id.completeSale);

        scan.setOnClickListener(v -> startBarcodeScan());

        add.setOnClickListener(v -> {
            try {
                String barcode = barcodeEditText.getText().toString();
                String priceStr = priceEditText.getText().toString();
                String qtyStr = quantityEditText.getText().toString();

                if (priceStr.isEmpty() || qtyStr.isEmpty()) {
                    showMessage("Please enter price and quantity");
                    return;
                }

                double price = Double.parseDouble(priceStr);
                int qty = Integer.parseInt(qtyStr);
                addSale(price, qty, barcode);
            } catch (NumberFormatException e) {
                showMessage("Please enter valid price and quantity");
            }
        });

        quantityEditText.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_ACTION_NEXT) {
                add.performClick();
                return true;
            }
            return false;
        });

        complete.setOnClickListener(v -> completeSale());
        updateRecyclerView();
    }

    private void updateRecyclerView() {
        recyclerView.buildModelsWith(controller -> {
            for (int i = 0; i < saleItems.size(); i++) {
                final int index = i;
                SaleItem item = saleItems.get(i);
                new ProductItemModel_()
                    .id("sale_" + item.product.id + "_" + i)
                    .name(item.product.name)
                    .price(String.format(Locale.getDefault(), "%.2f T", item.totalPrice))
                    .stock("Qty: " + item.quantity)
                    .imagePath(item.product.getImagePath())
                    .actionIcon(R.drawable.ic_delete)
                    .onActionClick(v -> removeItem(index))
                    .addTo(controller);
            }
        });
    }

    private void removeItem(int index) {
        if (index >= 0 && index < saleItems.size()) {
            SaleItem removedItem = saleItems.remove(index);
            total -= removedItem.totalPrice;
            totalTextView.setText(String.format(Locale.getDefault(), "%.2f", total));
            
            // Restock the product in background
            if (removedItem.product.id > 0) {
                executorService.execute(() -> {
                    Product p = db.productDao().getProductById(removedItem.product.id);
                    if (p != null) {
                        p.stock += removedItem.quantity;
                        db.productDao().updateProduct(p);
                    }
                });
            }
            
            updateRecyclerView();
            showMessage("Item removed and restocked");
        }
    }

    private void addSale(double price, int quantity, String barcode) {
        if (price > 0 && quantity > 0) {
            if (barcode.isEmpty()) {
                // Manual entry without barcode
                saleItems.add(new SaleItem("Manual Item", price, quantity));
                this.total += price * quantity;
                updateUIAfterAdding();
            } else {
                executorService.execute(() -> {
                    Product product = db.productDao().getProductByBarcode(barcode);

                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            if (product == null) {
                                // Barcode entered but not found in database
                                saleItems.add(new SaleItem("Product: " + barcode, price, quantity));
                                this.total += price * quantity;
                                updateUIAfterAdding();
                            } else {
                                if (product.stock < quantity) {
                                    showMessage("Not enough stock. Available: " + product.stock);
                                } else {
                                    saleItems.add(new SaleItem(product, quantity));
                                    this.total += price * quantity;
                                    updateUIAfterAdding();
                                    // Update Database in background (deduct stock)
                                    executorService.execute(() -> {
                                        product.stock -= quantity;
                                        db.productDao().updateProduct(product);
                                    });
                                }
                            }
                        });
                    }
                });
            }
        } else {
            showMessage("Missing information");
        }
    }

    private void updateUIAfterAdding() {
        totalTextView.setText(String.format(Locale.getDefault(), "%.2f", total));
        priceEditText.setText("");
        barcodeEditText.setText("");
        quantityEditText.setText("");
        barcodeEditText.requestFocus(); // Focus back to barcode for the next item
        updateRecyclerView();
    }

    private void completeSale() {
        String receivedStr = receivedMoneyEditText.getText().toString();
        if (receivedStr.isEmpty()) {
            showMessage("Enter money received");
            return;
        }

        try {
            double receivedMoney = Double.parseDouble(receivedStr);
            if (total > 0 && receivedMoney >= total) {
                double change = receivedMoney - total;
                returnedMoneyEditText.setText(String.format(Locale.getDefault(), "%.2f", change));
                showMessage("Sale completed successfully!");
                saleItems.clear();
                total = 0;
                totalTextView.setText("0.00");
                updateRecyclerView();
                
            } else if (total <= 0) {
                showMessage("Cart is empty");
            } else {
                showMessage("Insufficient money");
            }
        } catch (NumberFormatException e) {
            showMessage("Invalid amount entered");
        }
    }

    private void showMessage(String message) {
        if (getContext() != null) {
            Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
        }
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
                        barcodeEditText.setText(rawValue);
                        fetchProductFromDb(rawValue);
                    }
                })
                .addOnFailureListener(e -> showMessage("Scan failed: " + e.getMessage()));
    }

    private void fetchProductFromDb(String barcode) {
        executorService.execute(() -> {
            Product product = db.productDao().getProductByBarcode(barcode);
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (product != null) {
                        priceEditText.setText(String.valueOf(product.price));
                        quantityEditText.requestFocus(); // Automatically focus quantity after scan
                    } else {
                        showMessage("Product not found");
                    }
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
