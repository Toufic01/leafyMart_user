package com.example.leafymartclient.Adapter;

import android.content.Context;
import android.graphics.Color;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.leafymartclient.Model.PlantModel;
import com.example.leafymartclient.R;
import com.example.leafymartclient.Structure.ApiConfig;
import com.squareup.picasso.Picasso;

import java.util.ArrayList;

public class BuyAdapter extends RecyclerView.Adapter<BuyAdapter.BuyViewHolder> {

    private final Context context;
    private final ArrayList<PlantModel> products;
    private final OnQuantityChangeListener quantityChangeListener;

    public interface OnQuantityChangeListener {
        void onQuantityChanged();
        void onStockExceeded(PlantModel product, int requestedQuantity);
    }

    public BuyAdapter(Context context, ArrayList<PlantModel> products, OnQuantityChangeListener listener) {
        this.context = context;
        this.products = products;
        this.quantityChangeListener = listener;
    }

    @NonNull
    @Override
    public BuyViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_buy_product, parent, false);
        return new BuyViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BuyViewHolder holder, int position) {
        PlantModel product = products.get(position);

        holder.name.setText(product.getName());
        holder.price.setText("৳" + String.format("%.2f", product.getPrice()));
        holder.quantity.setText(String.valueOf(product.getQuantity()));

        // Show available stock
        holder.stock.setText("Available: " + (int) product.getAvailable());

        double subtotal = product.getPrice() * product.getQuantity();
        holder.subtotal.setText("৳" + String.format("%.2f", subtotal));

        // Load product image
        loadProductImage(product, holder.imageView);

        // Update button states based on stock
        updateButtonStates(holder, product);

        // Quantity buttons
        holder.btnDecrease.setOnClickListener(v -> {
            int currentQty = product.getQuantity();
            if (currentQty > 1) {
                product.setQuantity(currentQty - 1);
                updateQuantityViews(holder, product);

                if (quantityChangeListener != null) {
                    quantityChangeListener.onQuantityChanged();
                }
            }
        });

        holder.btnIncrease.setOnClickListener(v -> {
            int currentQty = product.getQuantity();
            int availableStock = (int) product.getAvailable();

            if (currentQty < availableStock) {
                product.setQuantity(currentQty + 1);
                updateQuantityViews(holder, product);

                if (quantityChangeListener != null) {
                    quantityChangeListener.onQuantityChanged();
                }
            } else {
                // Show stock limit message
                Toast.makeText(context, "Only " + availableStock + " items available in stock", Toast.LENGTH_SHORT).show();

                if (quantityChangeListener != null) {
                    quantityChangeListener.onStockExceeded(product, currentQty + 1);
                }
            }
        });
    }

    private void updateQuantityViews(BuyViewHolder holder, PlantModel product) {
        holder.quantity.setText(String.valueOf(product.getQuantity()));

        double subtotal = product.getPrice() * product.getQuantity();
        holder.subtotal.setText("৳" + String.format("%.2f", subtotal));

        // Update button states based on remaining stock
        updateButtonStates(holder, product);
    }

    private void updateButtonStates(BuyViewHolder holder, PlantModel product) {
        int currentQty = product.getQuantity();
        int availableStock = (int) product.getAvailable();

        // Enable/disable decrease button
        holder.btnDecrease.setEnabled(currentQty > 1);
        holder.btnDecrease.setAlpha(currentQty > 1 ? 1f : 0.5f);

        // NEVER disable increase button - just show visual feedback when limit reached
        boolean canIncrease = currentQty < availableStock;
        holder.btnIncrease.setAlpha(canIncrease ? 1f : 0.6f); // Only change opacity, not enabled state

        // Change button color when limit is reached
        if (!canIncrease) {
            holder.btnIncrease.setColorFilter(Color.GRAY); // Gray out when limit reached
        } else {
            holder.btnIncrease.clearColorFilter(); // Remove filter when available
        }
    }

    private void loadProductImage(PlantModel product, ImageView imageView) {
        String imageUrl = product.getImageUrl();

        if (imageUrl == null || imageUrl.isEmpty() || imageUrl.equals("null")) {
            imageView.setImageResource(R.drawable.add_face);
            return;
        }

        if (!imageUrl.startsWith("http")) {
            imageUrl = ApiConfig.BASE_URL + imageUrl;
        }

        try {
            Picasso.get()
                    .load(imageUrl)
                    .placeholder(R.drawable.add_face)
                    .error(R.drawable.add_face)
                    .resize(120, 120)
                    .centerCrop()
                    .into(imageView);
        } catch (Exception e) {
            imageView.setImageResource(R.drawable.add_face);
        }
    }

    @Override
    public int getItemCount() {
        return products.size();
    }

    static class BuyViewHolder extends RecyclerView.ViewHolder {
        ImageView imageView;
        TextView name, price, quantity, subtotal, stock;
        ImageButton btnDecrease, btnIncrease;

        public BuyViewHolder(@NonNull View itemView) {
            super(itemView);
            imageView = itemView.findViewById(R.id.buy_product_image);
            name = itemView.findViewById(R.id.buy_product_name);
            price = itemView.findViewById(R.id.buy_product_price);
            quantity = itemView.findViewById(R.id.buy_product_quantity);
            subtotal = itemView.findViewById(R.id.buy_product_subtotal);
            stock = itemView.findViewById(R.id.buy_product_stock);
            btnDecrease = itemView.findViewById(R.id.btn_decrease);
            btnIncrease = itemView.findViewById(R.id.btn_increase);
        }
    }
}