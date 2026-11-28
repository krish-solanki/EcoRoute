
package com.example.ecoroute.ui.activity;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

import com.example.ecoroute.R;
import com.example.ecoroute.databinding.ActivityBottomNavMenuBinding;
import com.example.ecoroute.ui.adapter.BottomNavigationAdapter;

public class BottomNavMenu extends AppCompatActivity {
    private ActivityBottomNavMenuBinding binding;
    private BottomNavigationAdapter adapter;
    private int currentPage = 0;
    private boolean updatingSelection = false;
    private boolean dialogShowing = false;
    private double latitude;
    private double longitude;

    private final ViewPager2.OnPageChangeCallback pageChangeCallback =
            new ViewPager2.OnPageChangeCallback() {
                @Override
                public void onPageSelected(int position) {
                    super.onPageSelected(position);
                    currentPage = position;
                    updateSelectedMenu(position);
                }
            };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        latitude = getIntent().getDoubleExtra("latitude", 0.0);
        longitude = getIntent().getDoubleExtra("longitude", 0.0);

        binding = ActivityBottomNavMenuBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        adapter = new BottomNavigationAdapter(this, latitude, longitude);
        binding.viewPagerBottomNavView.setAdapter(adapter);
        binding.viewPagerBottomNavView.setUserInputEnabled(false);
        binding.viewPagerBottomNavView.setOffscreenPageLimit(1);

        binding.viewPagerBottomNavView.registerOnPageChangeCallback(pageChangeCallback);

        binding.bottomNavigationView.setSelectedItemId(R.id.home_menu);

        binding.bottomNavigationView.setOnItemSelectedListener(item -> {
            if (updatingSelection) return true;

            int targetPage = getPageFromMenuId(item.getItemId());

            if (targetPage == -1) return false;
            if (targetPage == currentPage) return true;
            if (dialogShowing) return false;

            // Show confirmation only when leaving Map.
            if (currentPage == 1) {
                showMapExitDialog(targetPage);
            } else {
                // Home and History navigation works normally.
                binding.viewPagerBottomNavView.setCurrentItem(targetPage, false);
            }

            return true;
        });
    }

    private int getPageFromMenuId(int menuId) {
        if (menuId == R.id.home_menu) return 0;
        if (menuId == R.id.map_menu) return 1;
        if (menuId == R.id.history_menu) return 2;
        return -1;
    }

    private int getMenuIdFromPage(int position) {
        switch (position) {
            case 0:
                return R.id.home_menu;
            case 1:
                return R.id.map_menu;
            case 2:
                return R.id.history_menu;
            default:
                return R.id.home_menu;
        }
    }

    private void updateSelectedMenu(int position) {
        if (binding == null) return;

        updatingSelection = true;
        binding.bottomNavigationView.setSelectedItemId(getMenuIdFromPage(position));
        updatingSelection = false;
    }

    private void showMapExitDialog(int targetPage) {
        if (dialogShowing || isFinishing() || isDestroyed()) return;

        String pageName = targetPage == 0 ? "Home" : "History";
        dialogShowing = true;

        new AlertDialog.Builder(this)
                .setTitle("Leave Map?")
                .setMessage("Do you want to leave the Map and open " + pageName + "?")
                .setPositiveButton("Yes", (dialog, which) -> {
                    dialogShowing = false;

                    // Recreate the Map fragment to clear its temporary state.
                    adapter.recreatePages(1);

                    binding.viewPagerBottomNavView.setCurrentItem(targetPage, false);
                })
                .setNegativeButton("No", (dialog, which) -> {
                    dialogShowing = false;
                    updateSelectedMenu(1);
                })
                .setOnCancelListener(dialog -> {
                    dialogShowing = false;
                    updateSelectedMenu(1);
                })
                .show();
    }

    @Override
    protected void onDestroy() {
        if (binding != null) {
            binding.viewPagerBottomNavView.unregisterOnPageChangeCallback(pageChangeCallback);
        }
        super.onDestroy();
    }
}
