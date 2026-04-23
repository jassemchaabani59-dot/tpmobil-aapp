package com.example.salesmanager;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.airbnb.epoxy.EpoxyRecyclerView;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class InventoryFragment extends Fragment {

    private View btnaddProduct;
    private ProductRoom db;
    private EpoxyRecyclerView recyclerView;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.activity_inventory, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        db = ProductRoom.getInstance(requireContext());
        recyclerView = view.findViewById(R.id.productsRecyclerView);

        btnaddProduct = view.findViewById(R.id.floatingActionButton7);
        btnaddProduct.setOnClickListener(v -> {
            Navigation.findNavController(v).navigate(R.id.addProductFragment);
        });

        // observer la liste des produits
        db.productDao().getAllProducts().observe(getViewLifecycleOwner(), products -> {
            renderProducts(products);
        });
    }

    private void renderProducts(List<Product> products) {
        recyclerView.buildModelsWith(controller -> {
            for (Product product : products) {
                new ProductItemModel_()
                        .id(product.id)
                        .name(product.name)
                        .price(String.valueOf(product.price) + " T")
                        .stock("Qty: " + product.stock)
                        .imagePath(product.getImagePath())
                        .onActionClick(v -> {
                            PopupMenu popupMenu = new PopupMenu(requireContext(), v);
                            popupMenu.getMenu().add(Menu.NONE, 1, 1, "Edit");
                            popupMenu.getMenu().add(Menu.NONE, 2, 2, "Delete");
                            popupMenu.setOnMenuItemClickListener(item -> {
                                if (item.getItemId() == 1) {
                                    // Use requireContext() as fragments are not Contexts themselves
                                    Intent intent = new Intent(requireContext(), editProduct.class);
                                    intent.putExtra("PRODUCT_ID", product.id);
                                    startActivity(intent);
                                }
                                else if (item.getItemId() == 2) {
                                    executorService.execute(() -> {
                                        db.productDao().deleteProduct(product);
                                    });
                                }
                                return true;
                            });
                            popupMenu.show();
                        })
                        .addTo(controller);
            }
        });
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        executorService.shutdown();
    }
}
