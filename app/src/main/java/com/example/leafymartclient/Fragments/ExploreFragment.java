package com.example.leafymartclient.Fragments;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.android.volley.Request;
import com.android.volley.toolbox.JsonArrayRequest;
import com.example.leafymartclient.Adapter.ImageSliderAdapter;
import com.example.leafymartclient.Adapter.PlantAdapter;
import com.example.leafymartclient.Dialogbox.ProductDetailsDialog;
import com.example.leafymartclient.Dialogbox.SearchSuggestionsDialog;
import com.example.leafymartclient.Model.PlantModel;
import com.example.leafymartclient.R;
import com.example.leafymartclient.Structure.ApiConfig;
import com.example.leafymartclient.Structure.MySingleton;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ExploreFragment extends Fragment {

    private PlantAdapter plantAdapter;
    private final List<PlantModel> plants = new ArrayList<>();
    private ViewPager2 viewPager2;

    CardView indoor, outdoor, seeds, tools;
    EditText searchbar;

    // Handlers for various tasks
    private final Handler searchHandler = new Handler();
    private Handler autoSlideHandler;
    private Handler periodicFetchHandler;

    // Runnables for various tasks
    private Runnable searchRunnable;
    private Runnable autoSlideRunnable;
    private Runnable periodicFetchRunnable;

    private static final long SEARCH_DELAY_MS = 600; // debounce delay
    private static final int AUTO_SLIDE_INTERVAL = 2500;
    private static final int FETCH_INTERVAL = 5000;

    public ExploreFragment() {}

    @Override
    public View onCreateView(LayoutInflater inf, ViewGroup c, Bundle b) {
        return inf.inflate(R.layout.fragment_explore, c, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle s) {
        super.onViewCreated(v, s);

        // Initialize handlers
        autoSlideHandler = new Handler();
        periodicFetchHandler = new Handler();

        // ── Toolbar ───────────────────────────────
        Toolbar tb = v.findViewById(R.id.toolbar);
        ((AppCompatActivity) requireActivity()).setSupportActionBar(tb);
        setHasOptionsMenu(true);

        // ── RecyclerView for Trending plants ──────
        RecyclerView rv = v.findViewById(R.id.trending_plants_recyclerView);
        rv.setLayoutManager(new GridLayoutManager(getContext(), 2));
        plantAdapter = new PlantAdapter(getContext(), plants, PlantAdapter.VIEW_TYPE_TRENDING);
        rv.setAdapter(plantAdapter);

        // ── Image slider ──────────────
        viewPager2 = v.findViewById(R.id.imageSlider);
        List<Integer> imgs = Arrays.asList(
                R.drawable.image_plant1, R.drawable.image_plant2,
                R.drawable.image_plant3, R.drawable.image_plant4);
        viewPager2.setAdapter(new ImageSliderAdapter(requireContext(), imgs));
        startAutoSlide();

        // ── Click "View All" ──────
        v.findViewById(R.id.trending_plants_viewAll_TV).setOnClickListener(btn -> {
            getParentFragmentManager()
                    .beginTransaction()
                    .setCustomAnimations(R.anim.slide_in_right, R.anim.slide_out_left,
                            R.anim.slide_in_left,  R.anim.slide_out_right)
                    .replace(R.id.frame_layout, new View_Tranding())
                    .addToBackStack(null)
                    .commit();
        });

        // ── Fetch trending data ──────────────
        fetchTrending();
        startPeriodicFetch();

        // ── Categories ───────────────────────
        indoor = v.findViewById(R.id.cardview_indoor);
        outdoor = v.findViewById(R.id.cardview_outdoor);
        seeds = v.findViewById(R.id.cardview_seeds);
        tools = v.findViewById(R.id.cardview_tools);

        // ── Search functionality ─────────────
        searchbar = v.findViewById(R.id.search_ET);

        searchbar.setOnEditorActionListener((textView, actionId, keyEvent) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                String query = searchbar.getText().toString().trim();
                if (!query.isEmpty()) {
                    try {
                        performSearch(query);
                    } catch (UnsupportedEncodingException e) {
                        Toast.makeText(getContext(), "Search error", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(getContext(), "Please enter search query", Toast.LENGTH_SHORT).show();
                }
                return true;
            }
            return false;
        });

        searchbar.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(final Editable s) {
                if (searchRunnable != null) {
                    searchHandler.removeCallbacks(searchRunnable);
                }
                searchRunnable = () -> {
                    String query = s.toString().trim();
                    if (!query.isEmpty()) {
                        try {
                            performSearch(query);
                        } catch (UnsupportedEncodingException e) {
                            Toast.makeText(getContext(), "Search error", Toast.LENGTH_SHORT).show();
                        }
                    }
                };
                searchHandler.postDelayed(searchRunnable, SEARCH_DELAY_MS);
            }
        });

        // ── Category click listeners ─────────
        indoor.setOnClickListener(v1 -> navigateToCategory("Indoor"));
        outdoor.setOnClickListener(v2 -> navigateToCategory("Outdoor"));
        seeds.setOnClickListener(v3 -> navigateToCategory("Seeds"));
        tools.setOnClickListener(v4 -> navigateToCategory("Tools"));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // Clean up all handlers to prevent memory leaks
        if (searchHandler != null && searchRunnable != null) {
            searchHandler.removeCallbacks(searchRunnable);
        }
        if (autoSlideHandler != null && autoSlideRunnable != null) {
            autoSlideHandler.removeCallbacks(autoSlideRunnable);
        }
        if (periodicFetchHandler != null && periodicFetchRunnable != null) {
            periodicFetchHandler.removeCallbacks(periodicFetchRunnable);
        }
    }

    private void performSearch(String query) throws UnsupportedEncodingException {
        String url = ApiConfig.BASE_URL + "/products?search=" + URLEncoder.encode(query, "UTF-8");

        JsonArrayRequest searchRequest = new JsonArrayRequest(Request.Method.GET, url, null,
                response -> {
                    List<PlantModel> searchResults = new ArrayList<>();
                    try {
                        for (int i = 0; i < response.length(); i++) {
                            JSONObject obj = response.getJSONObject(i);
                            // In performSearch(), update the PlantModel creation:
                            searchResults.add(new PlantModel(
                                    obj.optInt("id"),
                                    obj.optString("name"),
                                    obj.optDouble("price"),
                                    obj.optString("category", ""), // Add category
                                    obj.optString("image_url"), // Image URL
                                    obj.optString("description", ""), // Description
                                    obj.optDouble("available", 0), // Available stock
                                    obj.optInt("people_rates", 0), // Rating
                                    obj.optInt("sold", 0) // Sold count
                            ));
                        }
                    } catch (Exception e) {
                        Log.e("SearchError", "Error parsing search results", e);
                    }

                    if (searchResults.isEmpty()) {
                        Toast.makeText(getContext(), "No products found for: " + query, Toast.LENGTH_SHORT).show();
                    } else {
                        showSearchSuggestionsDialog(searchResults);
                    }
                },
                error -> {
                    Log.e("SearchError", "Search request failed", error);
                    Toast.makeText(getContext(), "Search error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                }
        );

        MySingleton.get(requireContext()).add(searchRequest);
    }

    private void showSearchSuggestionsDialog(List<PlantModel> searchResults) {
        if (!isAdded()) return;

        SearchSuggestionsDialog dialog = new SearchSuggestionsDialog(requireContext(), searchResults, selectedProduct -> {
            showProductDetailsDialog(selectedProduct);
        });
        dialog.show();
    }

    private void showProductDetailsDialog(PlantModel product) {
        if (!isAdded()) return;

        ProductDetailsDialog detailsDialog = new ProductDetailsDialog((FragmentActivity) requireContext(), product);
        detailsDialog.show();
    }

    private void navigateToCategory(String categoryName) {
        getParentFragmentManager().beginTransaction()
                .setCustomAnimations(
                        R.anim.slide_in_right,
                        R.anim.slide_out_left,
                        R.anim.slide_in_left,
                        R.anim.slide_out_right
                )
                .replace(R.id.frame_layout, categories_viewAll.newInstance(categoryName))
                .addToBackStack(null)
                .commit();
    }

    private void fetchTrending() {
        if (!isAdded() || getContext() == null || isDetached()) {
            return;
        }

        String url = ApiConfig.BASE_URL + "/products/trending";

        JsonArrayRequest req = new JsonArrayRequest(Request.Method.GET, url, null,
                response -> {
                    if (!isAdded()) return;
                    parseJsonArray(response);
                    plantAdapter.notifyDataSetChanged();
                },
                error -> {
                    if (isAdded()) {
                        Log.e("FetchTrending", "Error fetching trending products", error);
                        Toast.makeText(requireContext(), "Load error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                }
        );
        MySingleton.get(requireContext()).add(req);
    }

    // In ExploreFragment, update the parseJsonArray method:
    private void parseJsonArray(JSONArray arr) {
        plants.clear();

        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;

            String imageUrl = o.optString("image_url");
            if (imageUrl == null || imageUrl.trim().isEmpty() || imageUrl.equalsIgnoreCase("null")) {
                imageUrl = null;
            } else if (!imageUrl.startsWith("http")) {
                imageUrl = ApiConfig.BASE_URL + "/" + imageUrl;
            }

            // Extract available field
            double available = 0;
            try {
                if (o.has("available")) {
                    available = o.getDouble("available");
                } else if (o.has("total_item")) {
                    available = o.getDouble("total_item");
                }
            } catch (Exception e) {
                Log.e("ExploreFragment", "Error parsing available field: " + e.getMessage());
            }

            // In ExploreFragment.parseJsonArray(), update the PlantModel creation:
            PlantModel plant = new PlantModel(
                    o.optInt("id"),
                    o.optString("name"),
                    o.optDouble("price"),
                    o.optString("category", ""),
                    imageUrl,
                    o.optString("description", ""),
                    available, // This is the stock quantity
                    o.optInt("people_rates", 0), // Rating field
                    o.optInt("sold", 0)
            );

            Log.d("ExploreFragment", plant.debugStockInfo());
            plants.add(plant);
        }
    }
    private void startAutoSlide() {
        autoSlideRunnable = new Runnable() {
            @Override
            public void run() {
                if (isAdded() && viewPager2.getAdapter() != null && viewPager2.getAdapter().getItemCount() > 0) {
                    int next = (viewPager2.getCurrentItem() + 1) % viewPager2.getAdapter().getItemCount();
                    viewPager2.setCurrentItem(next, true);
                    autoSlideHandler.postDelayed(this, AUTO_SLIDE_INTERVAL);
                }
            }
        };
        autoSlideHandler.postDelayed(autoSlideRunnable, AUTO_SLIDE_INTERVAL);
    }

    private void startPeriodicFetch() {
        periodicFetchRunnable = new Runnable() {
            @Override
            public void run() {
                if (isAdded()) {
                    fetchTrending();
                    periodicFetchHandler.postDelayed(this, FETCH_INTERVAL);
                }
            }
        };
        periodicFetchHandler.postDelayed(periodicFetchRunnable, FETCH_INTERVAL);
    }

    @Override
    public void onCreateOptionsMenu(Menu m, MenuInflater i) {
        i.inflate(R.menu.menu_top, m);
        super.onCreateOptionsMenu(m, i);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.action_logout) {
            logoutUser();
            return true;
        } else if (id == R.id.action_about) {
            showAboutDialog();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    private void showAboutDialog() {
        new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle("About LeafyMart")
                .setMessage("LeafyMart v1.0\n\nDeveloped by Md. Toufic Ahmed.\nAn eCommerce app for plant lovers.")
                .setPositiveButton("OK", null)
                .show();
    }

    private void logoutUser() {
        int userId = com.example.leafymartclient.Manager.SessionManager.getInstance(requireContext()).getUserId();
        if (userId == -1) {
            Toast.makeText(getContext(), "Already logged out", Toast.LENGTH_SHORT).show();
            return;
        }

        String url = ApiConfig.BASE_URL + "/logout?user_id=" + userId;

        com.android.volley.toolbox.StringRequest request = new com.android.volley.toolbox.StringRequest(
                com.android.volley.Request.Method.GET,
                url,
                response -> {
                    com.example.leafymartclient.Manager.SessionManager.getInstance(requireContext()).clear();
                    Toast.makeText(getContext(), "Logged out & cart cleared", Toast.LENGTH_SHORT).show();

                    Intent intent = new Intent(requireActivity(), com.example.leafymartclient.Activities.Login.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    requireActivity().finish();
                },
                error -> Toast.makeText(getContext(), "Logout failed", Toast.LENGTH_SHORT).show()
        );

        com.android.volley.toolbox.Volley.newRequestQueue(requireContext()).add(request);
    }
}