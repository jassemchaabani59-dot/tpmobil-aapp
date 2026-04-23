package com.example.salesmanager;

import android.net.Uri;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.DrawableRes;
import com.airbnb.epoxy.EpoxyAttribute;
import com.airbnb.epoxy.EpoxyModelClass;
import com.airbnb.epoxy.EpoxyModelWithHolder;
import java.io.File;

@EpoxyModelClass
public abstract class ProductItemModel extends EpoxyModelWithHolder<ProductItemModel.Holder> {

    @EpoxyAttribute
    String name;

    @EpoxyAttribute
    String price;

    @EpoxyAttribute
    String stock;

    @EpoxyAttribute
    String imagePath;

    @EpoxyAttribute
    @DrawableRes
    int actionIcon = R.drawable.ic_more_options;

    @EpoxyAttribute(EpoxyAttribute.Option.DoNotHash)
    android.view.View.OnClickListener onActionClick;

    @Override
    protected int getDefaultLayout() {
        return R.layout.item_product;
    }

    @Override
    public void bind(@NonNull Holder holder) {
        holder.name.setText(name);
        holder.price.setText(price);
        holder.instock.setText(stock);
        
        if (imagePath != null && !imagePath.isEmpty()) {
            File imgFile = new File(imagePath);
            if (imgFile.exists()) {
                holder.imageView.setImageURI(Uri.fromFile(imgFile));
            } else {
                holder.imageView.setImageURI(Uri.parse(imagePath));
            }
            holder.imageView.setColorFilter(null);
        } else {
            holder.imageView.setImageResource(R.drawable.ic_launcher_foreground);
            holder.imageView.setColorFilter(android.graphics.Color.parseColor("#111111"));
        }
        
        holder.action.setImageResource(actionIcon);
        
        if (onActionClick != null) {
            holder.action.setVisibility(android.view.View.VISIBLE);
            holder.action.setOnClickListener(onActionClick);
        } else {
            holder.action.setVisibility(android.view.View.GONE);
            holder.action.setOnClickListener(null);
        }
    }

    public static class Holder extends BaseEpoxyHolder {
        TextView name;
        TextView price;
        TextView instock;
        android.widget.ImageButton action;
        android.widget.ImageView imageView;

        @Override
        protected void bindView(@NonNull android.view.View itemView) {
            super.bindView(itemView);
            name = itemView.findViewById(R.id.productName);
            price = itemView.findViewById(R.id.price);
            instock = itemView.findViewById(R.id.inStock);
            action = itemView.findViewById(R.id.action);
            imageView = itemView.findViewById(R.id.imageView);
        }
    }
}
