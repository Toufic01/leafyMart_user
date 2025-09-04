package com.example.leafymartclient.Adapter;

import android.annotation.SuppressLint;
import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;
import androidx.recyclerview.widget.RecyclerView;


import com.example.leafymartclient.Dialogbox.ProductDetailsDialog;
import com.example.leafymartclient.Manager.FavoriteManager;
import com.example.leafymartclient.Model.PlantModel;
import com.example.leafymartclient.R;
import com.example.leafymartclient.Structure.ApiConfig;
import com.squareup.picasso.Picasso;

import java.util.List;

public class PlantAdapter extends RecyclerView.Adapter<PlantAdapter.PlantViewHolder> {

    public interface OnFavoriteChangeListener {
        void onFavoritesChanged();
    }

    public static final int VIEW_TYPE_TRENDING = 0;
    public static final int VIEW_TYPE_FAVORITE = 1;

    private OnFavoriteChangeListener favListener;
    public final Context ctx;
    private List<PlantModel> list;
    private final int viewType;

    public PlantAdapter(Context c, List<PlantModel> l, int viewType) {
        ctx = c;
        list = l;
        this.viewType = viewType;
    }

    public void setOnFavoriteChangeListener(OnFavoriteChangeListener listener) {
        this.favListener = listener;
    }

    @Override
    public int getItemViewType(int position) {
        return viewType;
    }

    @NonNull
    @Override
    public PlantViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(ctx).inflate(
                viewType == VIEW_TYPE_FAVORITE ? R.layout.favorite_item : R.layout.trending_items,
                parent, false);
        return new PlantViewHolder(view, viewType);
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onBindViewHolder(@NonNull PlantViewHolder holder, int position) {
        PlantModel plant = list.get(position);
        if (plant == null) return;

        double available = plant.getAvailable();
        boolean isOutOfStock = available <= 0;

        // Bind basic data
        holder.name.setText(plant.getName());
        holder.price.setText("৳" + plant.getPrice());

        // Handle availability display
        if (holder.available != null) {
            if (isOutOfStock) {
                holder.available.setText("Out of Stock");
                holder.available.setTextColor(ContextCompat.getColor(ctx, R.color.red));
            } else {
                String availableText;
                if (available >= 1000) {
                    availableText = String.format("Available: %.1fk", available / 1000);
                } else if (available == (int) available) {
                    availableText = String.format("Available: %d", (int) available);
                } else {
                    availableText = String.format("Available: %.1f", available);
                }
                holder.available.setText(availableText);
                holder.available.setTextColor(ContextCompat.getColor(ctx, R.color.gray));
            }
            holder.available.setTextSize(isOutOfStock ? 14 : 13);
            holder.available.getPaint().setFakeBoldText(isOutOfStock);
        }

        // Load image with Picasso
        if (isOutOfStock) {
            holder.img.setImageResource(R.drawable.stock_out);
        } else {
            String imgUrl = plant.getImageUrl();
            if (imgUrl == null || imgUrl.trim().isEmpty() || imgUrl.equalsIgnoreCase("null")) {
                holder.img.setImageResource(R.drawable.add_face);
            } else {
                // Replace the Picasso loading code with this:
                String fullUrl = imgUrl.startsWith("http") ? imgUrl : ApiConfig.BASE_URL + imgUrl;

                Picasso.get()
                        .load(fullUrl)  // Use the full URL
                        .placeholder(R.drawable.add_face)
                        .error(R.drawable.baseline_star_16)
                        .fit()
                        .centerCrop()
                        .into(holder.img);

                Log.d("PlantAdapter", "Loading image: " + fullUrl);

            }
        }

        // Sold count
        if (holder.sold != null) {
            holder.sold.setVisibility(plant.getSold() > 0 ? View.VISIBLE : View.GONE);
            holder.sold.setText("• Sold: " + plant.getSold());
        }

        // Item clickability
        holder.itemView.setAlpha(isOutOfStock ? 0.6f : 1.0f);
        holder.itemView.setEnabled(!isOutOfStock);
        holder.itemView.setClickable(!isOutOfStock);

        // Click listeners for available items
        if (!isOutOfStock) {
            holder.itemView.setOnClickListener(v -> {
                if (ctx instanceof FragmentActivity) {
                    ProductDetailsDialog dialog = new ProductDetailsDialog((FragmentActivity) ctx, plant);
                    dialog.show();
                }
            });

            if (holder.favorite != null) {
                updateFavoriteIcon(holder.favorite, plant.getId());
                holder.favorite.setOnClickListener(v -> toggleFavorite(holder, plant));
            }
        } else {
            holder.itemView.setOnClickListener(null);
            if (holder.favorite != null) holder.favorite.setOnClickListener(null);
        }

        // Delete button only in favorites
        if (holder.delete != null) {
            holder.delete.setOnClickListener(v -> deleteFavorite(holder, plant));
        }
    }

    private void toggleFavorite(PlantViewHolder holder, PlantModel plant) {
        int pos = holder.getAdapterPosition();
        if (pos == RecyclerView.NO_POSITION) return;

        FavoriteManager favoriteManager = FavoriteManager.get(ctx);
        boolean isNowFavorite = !favoriteManager.isFav(plant.getId());
        updateFavoriteIcon(holder.favorite, plant.getId(), isNowFavorite);

        if (isNowFavorite) {
            favoriteManager.add(plant);
        } else {
            favoriteManager.remove(plant);
            if (viewType == VIEW_TYPE_FAVORITE) {
                list.remove(pos);
                notifyItemRemoved(pos);
            }
        }

        if (favListener != null) favListener.onFavoritesChanged();
    }

    private void deleteFavorite(PlantViewHolder holder, PlantModel plant) {
        int pos = holder.getAdapterPosition();
        if (pos == RecyclerView.NO_POSITION) return;

        FavoriteManager.get(ctx).remove(plant);
        list.remove(pos);
        notifyItemRemoved(pos);

        if (favListener != null) favListener.onFavoritesChanged();
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    public void update(List<PlantModel> newList) {
        this.list = newList;
        notifyDataSetChanged();
    }

    private void updateFavoriteIcon(ImageView heartIcon, int productId) {
        if (heartIcon == null) return;
        heartIcon.setImageResource(
                FavoriteManager.get(ctx).isFav(productId)
                        ? R.drawable.image_removebg_preview
                        : R.drawable.baseline_favorite_border_24
        );
    }

    private void updateFavoriteIcon(ImageView heartIcon, int productId, boolean isFavorite) {
        if (heartIcon == null) return;
        heartIcon.setImageResource(
                isFavorite
                        ? R.drawable.image_removebg_preview
                        : R.drawable.baseline_favorite_border_24
        );
    }

    static class PlantViewHolder extends RecyclerView.ViewHolder {
        ImageView img, favorite;
        Button delete;
        TextView name, price, available, sold;

        PlantViewHolder(@NonNull View itemView, int viewType) {
            super(itemView);
            if (viewType == VIEW_TYPE_FAVORITE) {
                img = itemView.findViewById(R.id.favorite_item_image);
                favorite = itemView.findViewById(R.id.favorites);
                delete = itemView.findViewById(R.id.favorite_item_delete);
                name = itemView.findViewById(R.id.favorite_item_name);
                price = itemView.findViewById(R.id.favorite_item_price);
                available = itemView.findViewById(R.id.trending_plants_available);
                sold = itemView.findViewById(R.id.trending_plants_sold);
            } else {
                img = itemView.findViewById(R.id.trending_plants_IV);
                favorite = itemView.findViewById(R.id.favorites);
                delete = null;
                name = itemView.findViewById(R.id.trending_plants_name);
                price = itemView.findViewById(R.id.trending_plants_value);
                available = itemView.findViewById(R.id.trending_plants_available);
                sold = itemView.findViewById(R.id.trending_plants_sold);
            }
        }
    }
}
