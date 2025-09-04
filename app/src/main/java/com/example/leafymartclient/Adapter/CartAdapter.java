package com.example.leafymartclient.Adapter;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.RequestOptions;
import com.bumptech.glide.request.target.Target;
import com.example.leafymartclient.Manager.CartManager;
import com.example.leafymartclient.Model.PlantModel;
import com.example.leafymartclient.R;
import com.example.leafymartclient.Structure.ApiConfig;
import com.example.leafymartclient.Structure.CartHelper;
import com.squareup.picasso.Picasso;

import org.json.JSONObject;

import java.util.List;

public class CartAdapter extends RecyclerView.Adapter<CartAdapter.CartViewHolder> {

    private final List<PlantModel> cartList;
    private final Context context;
    private final int userId;

    public CartAdapter(Context context, List<PlantModel> cartList, int userId) {
        this.context = context;
        this.cartList = cartList;
        this.userId = userId;
    }

    @NonNull
    @Override
    public CartViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_cart, parent, false);
        return new CartViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CartViewHolder holder, @SuppressLint("RecyclerView") int position) {
        PlantModel item = cartList.get(position);

        // Bind basic item info
        holder.name.setText(item.getName());
        holder.price.setText(String.format("৳%.2f", item.getPrice()));

        // Load product image with Glide
        loadProductImage(item, holder.imageView);

        // Set SeekBar max based on available quantity
        int availableQty = (int) item.getAvailable(); // available is a double, cast to int
        if (availableQty < 1) availableQty = 1; // minimum 1
        holder.quantitySeekBar.setMax(availableQty);


        // Quantity controls
        int quantity = item.getQuantity();
        holder.quantityText.setText(String.valueOf(quantity));
        holder.quantitySeekBar.setProgress(quantity);

        holder.quantitySeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int availableQty = seekBar.getMax();

                if (progress < 1) {
                    seekBar.setProgress(1);
                    return;
                } else if (progress > availableQty) {
                    seekBar.setProgress(availableQty);
                    return;
                }
                if (availableQty == 0) {
                    holder.quantitySeekBar.setEnabled(false);
                    holder.quantityText.setText("0");
                }
                holder.quantityText.setText(String.valueOf(progress));
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                int newQty = seekBar.getProgress();
                updateCartQuantity(item, newQty, position);
            }
        });

        // Delete button
        holder.deleteButton.setOnClickListener(v -> {
            new AlertDialog.Builder(context)
                    .setTitle("Remove Item")
                    .setMessage("Are you sure you want to remove this item?")
                    .setPositiveButton("Remove", (dialog, which) -> {
                        removeItem(item.getCartItemId(), position);
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }

    private void removeItem(int cartItemId, int position) {
        CartHelper.deleteCartItem(context, cartItemId, userId,
                new CartHelper.CartOperationCallback() {
                    @Override
                    public void onSuccess(JSONObject response) {
                        // Remove item from list and update UI
                        cartList.remove(position);
                        notifyItemRemoved(position);
                        Toast.makeText(context, "Item removed", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onError(String error, String detailedError) {
                        Toast.makeText(context, "Error: " + error, Toast.LENGTH_SHORT).show();
                    }
                }
        );
    }

    private void loadProductImage(PlantModel product, ImageView imageView) {
        String imageUrl = product.getImageUrl();

        Log.d("CartImage", "Original image URL: " + imageUrl);

        if (imageUrl == null || imageUrl.isEmpty() || imageUrl.equals("null")) {
            imageView.setImageResource(R.drawable.add_face);
            return;
        }

        // Ensure URL is properly formatted
        if (!imageUrl.startsWith("http")) {
            imageUrl = ApiConfig.BASE_URL + imageUrl;
            Log.d("CartImage", "Formatted URL: " + imageUrl);
        }

        // Use Picasso instead of Glide
        try {
            Picasso.get()
                    .load(imageUrl)
                    .placeholder(R.drawable.add_face)
                    .error(R.drawable.add_face)
                    .resize(300, 300)
                    .centerCrop()
                    .into(imageView);
        } catch (Exception e) {
            Log.e("CartImage", "Picasso exception: " + e.getMessage());
            imageView.setImageResource(R.drawable.add_face);
        }
    }

    private void updateCartQuantity(PlantModel item, int newQuantity, int position) {
        int oldQuantity = item.getQuantity();
        item.setQuantity(newQuantity);
        notifyItemChanged(position);

        CartManager.getInstance(context).updateQuantity(
                userId,
                item.getCartItemId(),
                newQuantity,
                new CartManager.CartCallback() {
                    @Override
                    public void onSuccess() {
                        Log.d("CartUpdate", "Quantity updated successfully");
                    }

                    @Override
                    public void onFailure(String error) {
                        item.setQuantity(oldQuantity);
                        notifyItemChanged(position);
                        Toast.makeText(context, "Update failed: " + error, Toast.LENGTH_SHORT).show();
                        Log.e("CartUpdate", "Error updating quantity", new Exception(error));
                    }
                }
        );
    }

    @Override
    public int getItemCount() {
        return cartList.size();
    }

    static class CartViewHolder extends RecyclerView.ViewHolder {
        ImageView imageView;
        TextView name, price, quantityText;
        SeekBar quantitySeekBar;
        ImageButton deleteButton;

        public CartViewHolder(@NonNull View itemView) {
            super(itemView);
            imageView = itemView.findViewById(R.id.cart_item_image);
            name = itemView.findViewById(R.id.cart_item_name);
            price = itemView.findViewById(R.id.cart_item_price);
            quantityText = itemView.findViewById(R.id.cart_item_quantity_text);
            quantitySeekBar = itemView.findViewById(R.id.cart_item_quantity_seekbar);
            deleteButton = itemView.findViewById(R.id.cart_item_delete);
        }
    }
}