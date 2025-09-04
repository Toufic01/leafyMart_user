package com.example.leafymartclient.Activities;

import android.annotation.SuppressLint;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.example.leafymartclient.Fragments.CartFragment;
import com.example.leafymartclient.Fragments.ExploreFragment;
import com.example.leafymartclient.Fragments.FavoritesFragment;
import com.example.leafymartclient.Fragments.ProfileFragment;
import com.example.leafymartclient.R;
import com.example.leafymartclient.databinding.ActivityMainBinding;

import java.util.Arrays;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    ActivityMainBinding binding;
    private Fragment currentFragment;

    @SuppressLint("NonConstantResourceId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Force light mode
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        getWindow().setStatusBarColor(getResources().getColor(R.color.light_grey));

        // Handle window insets
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, v.getPaddingBottom());
            return insets;
        });

        // Initialize first fragment
        if (savedInstanceState == null) {
            currentFragment = new ExploreFragment();
            replaceFragment(currentFragment, false, true);
        }

        // Bottom navigation setup
        binding.bottomNavView.setBackground(null);
        binding.bottomNavView.setOnItemSelectedListener(item -> {
            Fragment selectedFragment = null;
            int itemId = item.getItemId();

            if (itemId == R.id.bottom_explore) {
                selectedFragment = new ExploreFragment();
            } else if (itemId == R.id.bottom_favorites) {
                selectedFragment = new FavoritesFragment();
            } else if (itemId == R.id.bottom_cart) {
                selectedFragment = new CartFragment();
            } else if (itemId == R.id.bottom_profile) {
                selectedFragment = new ProfileFragment();
            }

            if (selectedFragment != null && !selectedFragment.getClass().equals(currentFragment.getClass())) {
                boolean isForward = isForwardNavigation(selectedFragment);
                replaceFragment(selectedFragment, true, isForward);
                currentFragment = selectedFragment;
            }
            return true;
        });
    }

    // Replace fragment with animations
    private void replaceFragment(Fragment fragment, boolean addToBackStack, boolean isForward) {
        FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();

        if (isForward) {
            transaction.setCustomAnimations(
                    R.anim.slide_in_right,  // Enter
                    R.anim.slide_out_left   // Exit
            );
        } else {
            transaction.setCustomAnimations(
                    R.anim.slide_in_left,   // Enter
                    R.anim.slide_out_right  // Exit
            );
        }

        transaction.replace(R.id.frame_layout, fragment);

        if (addToBackStack) {
            transaction.addToBackStack(fragment.getClass().getSimpleName());
        }

        transaction.commit();
    }

    // Handle back press with proper animation
    @Override
    public void onBackPressed() {
        if (getSupportFragmentManager().getBackStackEntryCount() > 0) {
            getSupportFragmentManager().popBackStack();
        } else {
            super.onBackPressed();
        }
    }

    // Determine forward/backward navigation
    private boolean isForwardNavigation(Fragment newFragment) {
        List<Class<? extends Fragment>> fragmentOrder = Arrays.asList(
                ExploreFragment.class,
                FavoritesFragment.class,
                CartFragment.class,
                ProfileFragment.class
        );

        int currentIndex = fragmentOrder.indexOf(currentFragment.getClass());
        int newIndex = fragmentOrder.indexOf(newFragment.getClass());

        return newIndex > currentIndex;
    }
}
