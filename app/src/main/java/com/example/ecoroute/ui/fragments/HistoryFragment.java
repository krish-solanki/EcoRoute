package com.example.ecoroute.ui.fragments;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ecoroute.R;
import com.example.ecoroute.core.database.historyTable.RouteHistoryEntity;
import com.example.ecoroute.core.database.historyTable.RouteHistoryRepository;
import com.example.ecoroute.core.helper.ScreenArrangement;
import com.example.ecoroute.model.history.RouteHistoryModel;
import com.example.ecoroute.ui.adapter.RouteHistoryAdapter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HistoryFragment extends Fragment {

    private static final String TAG = "HistoryFragment";

    private View rootView, statusBarHeight;
    private RecyclerView historyRecyclerView;
    private EditText historySearchEditText;
    private TextView historyFilterAll, historyFilterSearched, historyFilterStarted;

    private RouteHistoryAdapter adapter;
    private RouteHistoryRepository routeHistoryRepository;

    private final List<RouteHistoryModel> allRoutes = new ArrayList<>();
    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();

    private String selectedFilter = "All";
    private volatile boolean isViewActive = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        rootView = inflater.inflate(R.layout.fragment_history, container, false);
        return rootView;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        isViewActive = true;
        initializeViews(view);
        routeHistoryRepository = new RouteHistoryRepository(requireContext());
        ScreenArrangement.adjustStatusBarHeight(statusBarHeight);
        setupRecyclerView();
        setupSearch();
        setupFilters();
    }

    private void initializeViews(View view) {
        statusBarHeight = view.findViewById(R.id.viewStatusBarHeightHistoryFragment);
        historyRecyclerView = view.findViewById(R.id.historyRecyclerView);
        historySearchEditText = view.findViewById(R.id.historySearchEditText);
        historyFilterAll = view.findViewById(R.id.historyFilterAll);
        historyFilterSearched = view.findViewById(R.id.historyFilterSearched);
        historyFilterStarted = view.findViewById(R.id.historyFilterStarted);
    }

    private void setupRecyclerView() {
        adapter = new RouteHistoryAdapter(new ArrayList<>(), item -> {
            // Normal click action can be added here.
        }, this::showRouteOptions);

        historyRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        historyRecyclerView.setAdapter(adapter);
        historyRecyclerView.setHasFixedSize(false);
    }

    private void loadRouteHistory() {
        if (routeHistoryRepository == null || !isViewActive || databaseExecutor.isShutdown()) return;

        databaseExecutor.execute(() -> {
            try {
                List<RouteHistoryEntity> databaseRoutes = routeHistoryRepository.getAllRoutes();
                List<RouteHistoryModel> convertedRoutes = new ArrayList<>();

                for (RouteHistoryEntity entity : databaseRoutes) {

                    String startLocation = entity.startName == null ? "Unknown location" : entity.startName;
                    String destination = entity.endName == null ? "Unknown destination" : entity.endName;

                    String date = entity.routeDate + " · " + entity.routeTime;

                    String distance = entity.distanceMeters >= 1000
                            ? String.format(Locale.getDefault(), "%.2f km", entity.distanceMeters / 1000.0)
                            : String.format(Locale.getDefault(), "%.0f m", entity.distanceMeters);

                    String status = entity.status == null ? "Searched" : entity.status;

                    RouteHistoryModel model = new RouteHistoryModel(
                            entity.id,
                            startLocation,
                            destination,
                            status,
                            date,
                            distance,
                            entity.isFavourite
                    );

                    convertedRoutes.add(model);
                }

                if (isAdded() && isViewActive) {
                    requireActivity().runOnUiThread(() -> {
                        if (!isViewActive || adapter == null || historyRecyclerView == null) return;
                        allRoutes.clear();
                        allRoutes.addAll(convertedRoutes);
                        applyFilters();
                    });
                }

            } catch (Exception e) {
                Log.e(TAG, "Failed to load route history", e);
            }
        });
    }

    private void showRouteOptions(RouteHistoryModel item) {

        String favouriteOption = item.isFavourite()
                ? "Remove from favourites"
                : "Add to favourites";

        String[] options = {"Delete", favouriteOption};

        new AlertDialog.Builder(requireContext())
                .setTitle("Route Options")
                .setItems(options, (dialog, which) -> {

                    if (which == 0) {
                        confirmDeleteRoute(item);
                    } else if (which == 1) {
                        if (item.isFavourite()) {
                            removeFromFavourites(item);
                        } else {
                            addToFavourites(item);
                        }
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void confirmDeleteRoute(RouteHistoryModel item) {

        new AlertDialog.Builder(requireContext())
                .setTitle("Delete Route")
                .setMessage("Are you sure you want to delete this route?")
                .setPositiveButton("Delete", (dialog, which) -> deleteRoute(item))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteRoute(RouteHistoryModel item) {

        databaseExecutor.execute(() -> {
            try {
                routeHistoryRepository.deleteRoute(item.getId());

                if (isAdded() && isViewActive) {
                    requireActivity().runOnUiThread(() -> {
                        if (isViewActive) loadRouteHistory();
                    });
                }

            } catch (Exception e) {
                Log.e(TAG, "Failed to delete route", e);
            }
        });
    }

    private void addToFavourites(RouteHistoryModel item) {

        databaseExecutor.execute(() -> {
            try {
                routeHistoryRepository.addToFavourite(item.getId());

                if (isAdded() && isViewActive) {
                    requireActivity().runOnUiThread(() -> {
                        if (isViewActive) loadRouteHistory();
                    });
                }

            } catch (Exception e) {
                Log.e(TAG, "Failed to add route to favourites", e);
            }
        });
    }

    private void removeFromFavourites(RouteHistoryModel item) {

        databaseExecutor.execute(() -> {
            try {
                routeHistoryRepository.removeFromFavourite(item.getId());

                if (isAdded() && isViewActive) {
                    requireActivity().runOnUiThread(() -> {
                        if (isViewActive) loadRouteHistory();
                    });
                }

            } catch (Exception e) {
                Log.e(TAG, "Failed to remove route from favourites", e);
            }
        });
    }

    private void setupSearch() {
        historySearchEditText.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void setupFilters() {
        historyFilterAll.setOnClickListener(v -> selectFilter("All"));
        historyFilterSearched.setOnClickListener(v -> selectFilter("Searched"));
        historyFilterStarted.setOnClickListener(v -> selectFilter("Started"));
    }

    private void selectFilter(String filter) {
        selectedFilter = filter;

        historyFilterAll.setBackgroundResource(filter.equals("All") ? R.drawable.history_filter_selected : R.drawable.history_filter_unselected);
        historyFilterSearched.setBackgroundResource(filter.equals("Searched") ? R.drawable.history_filter_selected : R.drawable.history_filter_unselected);
        historyFilterStarted.setBackgroundResource(filter.equals("Started") ? R.drawable.history_filter_selected : R.drawable.history_filter_unselected);

        historyFilterAll.setTextColor(getResources().getColor(filter.equals("All") ? R.color.white : R.color.text_primary));
        historyFilterSearched.setTextColor(getResources().getColor(filter.equals("Searched") ? R.color.white : R.color.text_primary));
        historyFilterStarted.setTextColor(getResources().getColor(filter.equals("Started") ? R.color.white : R.color.text_primary));

        applyFilters();
    }

    private void applyFilters() {
        if (adapter == null || historySearchEditText == null) return;

        String query = historySearchEditText.getText().toString().trim().toLowerCase(Locale.ROOT);
        List<RouteHistoryModel> filtered = new ArrayList<>();

        for (RouteHistoryModel item : allRoutes) {

            String start = item.getStartLocation() == null ? "" : item.getStartLocation().toLowerCase(Locale.ROOT);
            String destination = item.getDestination() == null ? "" : item.getDestination().toLowerCase(Locale.ROOT);
            String status = item.getStatus() == null ? "Searched" : item.getStatus();

            boolean matchesFilter = selectedFilter.equals("All") || status.equalsIgnoreCase(selectedFilter);
            boolean matchesSearch = start.contains(query) || destination.contains(query);

            if (matchesFilter && matchesSearch) filtered.add(item);
        }

        adapter.updateList(filtered);
    }

    @Override
    public void onResume() {
        super.onResume();
        loadRouteHistory();
    }

    @Override
    public void onDestroyView() {
        isViewActive = false;
        historyRecyclerView = null;
        historySearchEditText = null;
        historyFilterAll = null;
        historyFilterSearched = null;
        historyFilterStarted = null;
        statusBarHeight = null;
        rootView = null;
        adapter = null;
        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        databaseExecutor.shutdown();
        super.onDestroy();
    }
}
