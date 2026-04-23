package com.example.salesmanager;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.google.android.material.button.MaterialButton;

public class HomeFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Inflate the dashboard layout (previously activity_home or activity_main content)
        return inflater.inflate(R.layout.activity_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        MaterialButton btnInventory = view.findViewById(R.id.btnInventory);
        MaterialButton btnAddProduct = view.findViewById(R.id.btnAddProduct);
        MaterialButton btnNewSale = view.findViewById(R.id.btnNewSale);


        btnInventory.setOnClickListener(v -> 
            Navigation.findNavController(v).navigate(R.id.inventoryFragment)
        );

        btnAddProduct.setOnClickListener(v -> 
            Navigation.findNavController(v).navigate(R.id.addProductFragment)
        );

        btnNewSale.setOnClickListener(v -> 
            Navigation.findNavController(v).navigate(R.id.saleFragment)
        );
    }
}
