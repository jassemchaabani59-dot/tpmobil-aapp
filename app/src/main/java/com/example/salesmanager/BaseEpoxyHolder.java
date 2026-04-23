package com.example.salesmanager;

import android.view.View;
import androidx.annotation.CallSuper;
import androidx.annotation.NonNull;
import com.airbnb.epoxy.EpoxyHolder;

public abstract class BaseEpoxyHolder extends EpoxyHolder {
    @CallSuper
    @Override
    protected void bindView(@NonNull View itemView) {
    }
}
