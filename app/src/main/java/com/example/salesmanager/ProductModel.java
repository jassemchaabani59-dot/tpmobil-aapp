package com.example.salesmanager;

import android.widget.TextView;
import androidx.annotation.NonNull;
import com.airbnb.epoxy.EpoxyAttribute;
import com.airbnb.epoxy.EpoxyModelClass;
import com.airbnb.epoxy.EpoxyModelWithHolder;

@EpoxyModelClass
public abstract class ProductModel extends EpoxyModelWithHolder<ProductModel.Holder> {
    
    @EpoxyAttribute
    String title;

    @Override
    protected int getDefaultLayout() {
        return R.layout.view_header;
    }

    @Override
    public void bind(@NonNull Holder holder) {
        holder.header.setText(title);
    }

    public static class Holder extends BaseEpoxyHolder {
        TextView header;

        @Override
        protected void bindView(@NonNull android.view.View itemView) {
            super.bindView(itemView);
            header = itemView.findViewById(R.id.headerTitle);
        }
    }
}
