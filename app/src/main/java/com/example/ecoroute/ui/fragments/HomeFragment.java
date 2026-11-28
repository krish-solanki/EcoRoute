package com.example.ecoroute.ui.fragments;

import android.Manifest;
import android.app.AlertDialog;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.ecoroute.R;
import com.example.ecoroute.core.api.getAQI.AQIClient;
import com.example.ecoroute.core.api.getAQI.AQIResponseData;
import com.example.ecoroute.core.constants.IndiaCities;
import com.example.ecoroute.core.database.historyTable.RouteHistoryEntity;
import com.example.ecoroute.core.database.historyTable.RouteHistoryRepository;
import com.example.ecoroute.core.helper.ScreenArrangement;
import com.example.ecoroute.databinding.FragmentHomeBinding;
import com.example.ecoroute.ui.adapter.FavoriteRouteAdapter;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HomeFragment extends Fragment {
    private FragmentHomeBinding binding;
    private double latitude;
    private double longitude;
    private ExecutorService executor;
    private final String TAG = "AQI_API";
    private FusedLocationProviderClient fusedLocationClient;
    private ShimmerFrameLayout skeleton;
    private View skeletonContainer;
    private FavoriteRouteAdapter favoriteRouteAdapter;
    private RouteHistoryRepository routeHistoryRepository;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Bundle args = getArguments();
        if (args != null) {
            latitude = args.getDouble("latitude");
            longitude = args.getDouble("longitude");
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        executor = Executors.newCachedThreadPool();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity());
        routeHistoryRepository = new RouteHistoryRepository(requireContext());
        ScreenArrangement.adjustStatusBarHeight(binding.viewStatusBarHomeFragment);
        skeletonContainer = binding.getRoot().findViewById(R.id.cardViewAqiSkeletonHomeFragment);
        skeleton = (ShimmerFrameLayout) skeletonContainer;
        setupFavoriteRoutesRecyclerView();
        loadFavoriteRoutes();
        if (longitude != 0 && latitude != 0) {
            getAndSetAqi(latitude, longitude);
        } else {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                setCurrentLocation();
            } else {
                IndiaCities.City defaultCity = IndiaCities.ALL_CITIES.get(0);
                latitude = defaultCity.latitude;
                longitude = defaultCity.longitude;
                binding.currentCityStateTextview.setText(defaultCity.toString());
                getAndSetAqi(latitude, longitude);
            }
        }
        getCityName(latitude, longitude);
        binding.locationSelector.setOnClickListener(v -> showCityDialog());
        refreshLayout();
        return binding.getRoot();
    }

    private void setupFavoriteRoutesRecyclerView() {
        favoriteRouteAdapter = new FavoriteRouteAdapter(new ArrayList<>());
        binding.favoriteRoutesRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.VERTICAL, false));
        binding.favoriteRoutesRecyclerView.setAdapter(favoriteRouteAdapter);
        binding.favoriteRoutesRecyclerView.setNestedScrollingEnabled(false);
    }

    private void loadFavoriteRoutes() {
        if (executor == null || executor.isShutdown() || routeHistoryRepository == null) {
            return;
        }
        executor.execute(() -> {
            List<RouteHistoryEntity> favoriteRoutes = routeHistoryRepository.getFavouriteRoutes();
            if (!isAdded()) {
                return;
            }
            requireActivity().runOnUiThread(() -> {
                if (binding != null && favoriteRouteAdapter != null) {
                    favoriteRouteAdapter.updateList(favoriteRoutes);
                }
            });
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadFavoriteRoutes();
    }

    private static String getAqiQuality(int aqi) {
        if (aqi >= 0 && aqi <= 50) {
            return "Good";
        } else if (aqi >= 51 && aqi <= 100) {
            return "Satisfactory";
        } else if (aqi >= 101 && aqi <= 200) {
            return "Moderate";
        } else if (aqi >= 201 && aqi <= 300) {
            return "Poor";
        } else if (aqi >= 301 && aqi <= 400) {
            return "Very Poor";
        } else if (aqi >= 401 && aqi <= 500) {
            return "Severe";
        }
        return "Unknown";
    }

    private void setAqiQuality(int aqi) {
        if (binding == null) {
            return;
        }
        String quality = getAqiQuality(aqi);
        binding.aqiStatusTextview.setText(quality);
        switch (quality) {
            case "Good":
                binding.bgStatusTextview.setBackgroundResource(R.drawable.bg_aqi_good);
                binding.aqiTextview.setTextColor(ContextCompat.getColor(requireContext(), R.color.aqi_category_good));
                break;
            case "Satisfactory":
                binding.bgStatusTextview.setBackgroundResource(R.drawable.bg_aqi_satisfactory);
                binding.aqiTextview.setTextColor(ContextCompat.getColor(requireContext(), R.color.aqi_category_satisfactory));
                break;
            case "Moderate":
                binding.bgStatusTextview.setBackgroundResource(R.drawable.bg_aqi_moderate);
                binding.aqiTextview.setTextColor(ContextCompat.getColor(requireContext(), R.color.aqi_category_moderate));
                break;
            case "Poor":
                binding.bgStatusTextview.setBackgroundResource(R.drawable.bg_aqi_poor);
                binding.aqiTextview.setTextColor(ContextCompat.getColor(requireContext(), R.color.aqi_category_poor));
                break;
            case "Very Poor":
                binding.bgStatusTextview.setBackgroundResource(R.drawable.bg_aqi_very_poor);
                binding.aqiTextview.setTextColor(ContextCompat.getColor(requireContext(), R.color.aqi_category_very_poor));
                break;
            case "Severe":
                binding.bgStatusTextview.setBackgroundResource(R.drawable.bg_aqi_severe);
                binding.aqiTextview.setTextColor(ContextCompat.getColor(requireContext(), R.color.aqi_category_severe));
                break;
            default:
                binding.aqiStatusTextview.setText("Unavailable");
                break;
        }
    }

    private void refreshLayout() {
        binding.swipeRefreshLayoutHomeFragment.setOnRefreshListener(() -> {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                setCurrentLocation();
            } else {
                if (latitude == 0.0 || longitude == 0.0) {
                    IndiaCities.City defaultCity = IndiaCities.ALL_CITIES.get(0);
                    latitude = defaultCity.latitude;
                    longitude = defaultCity.longitude;
                    binding.currentCityStateTextview.setText(defaultCity.toString());
                }
                getAndSetAqi(latitude, longitude);
                getCityName(latitude, longitude);
                binding.swipeRefreshLayoutHomeFragment.setRefreshing(false);
            }
        });
    }

    private void setCurrentLocation() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity());
            fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
                if (binding == null) {
                    return;
                }
                if (location != null) {
                    latitude = location.getLatitude();
                    longitude = location.getLongitude();
                } else if (latitude == 0.0 || longitude == 0.0) {
                    IndiaCities.City defaultCity = IndiaCities.ALL_CITIES.get(0);
                    latitude = defaultCity.latitude;
                    longitude = defaultCity.longitude;
                    binding.currentCityStateTextview.setText(defaultCity.toString());
                }
                getAndSetAqi(latitude, longitude);
                getCityName(latitude, longitude);
                binding.swipeRefreshLayoutHomeFragment.setRefreshing(false);
            }).addOnFailureListener(e -> {
                Log.e(TAG, "Unable to get current location", e);
                if (binding != null) {
                    if (latitude == 0.0 || longitude == 0.0) {
                        IndiaCities.City defaultCity = IndiaCities.ALL_CITIES.get(0);
                        latitude = defaultCity.latitude;
                        longitude = defaultCity.longitude;
                        binding.currentCityStateTextview.setText(defaultCity.toString());
                    }
                    getAndSetAqi(latitude, longitude);
                    binding.swipeRefreshLayoutHomeFragment.setRefreshing(false);
                }
            });
        }
    }
    private void getAndSetAqi(double latitude, double longitude) {
        if (executor == null || executor.isShutdown()) {
            return;
        }
        executor.execute(() -> {
            if (!isAdded()) {
                return;
            }
            requireActivity().runOnUiThread(this::showAqiSkeleton);
            AQIClient.getAQI(requireContext(), latitude, longitude, new AQIClient.AQICallback() {
                @Override
                public void onSuccess(AQIResponseData response) {
                    if (binding == null || !isAdded()) {
                        return;
                    }
                    AQIResponseData.CurrentData current = response.getCurrent();
                    double aqi = current.getUsAqi();
                    String currentDateTime = new SimpleDateFormat("dd MMMM yyyy hh:mm a", Locale.getDefault()).format(new Date());
                    hideAqiSkeleton();
                    binding.aqiTextview.setText(String.valueOf(aqi));
                    setAqiQuality((int) aqi);
                    binding.timeTextview.setText(currentDateTime);
                    binding.PM25DataTextview.setText(String.valueOf(current.getPm25()));
                    binding.PM10DataTextview.setText(String.valueOf(current.getPm10()));
                    binding.NO2DataTextview.setText(String.valueOf(current.getNitrogenDioxide()));
                    binding.O3DataTextview.setText(String.valueOf(current.getOzone()));
                }
                @Override
                public void onError(String error) {
                    Log.e(TAG, error);
                    if (binding != null && isAdded()) {
                        hideAqiSkeleton();
                    }
                }
            });
        });
    }

    private void getCityName(double latitude, double longitude) {
        Geocoder geocoder = new Geocoder(requireContext(), Locale.getDefault());
        if (!Geocoder.isPresent()) {
            Log.e(TAG, "Geocoder is not available");
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            geocoder.getFromLocation(latitude, longitude, 1, addresses -> {
                if (addresses != null && !addresses.isEmpty()) {
                    Address address = addresses.get(0);
                    String city = address.getLocality();
                    String state = address.getAdminArea();
                    String location = (city != null ? city : "") + (state != null ? ", " + state : "");
                    if (getActivity() != null) {
                        requireActivity().runOnUiThread(() -> {
                            if (binding != null) {
                                binding.currentCityStateTextview.setText(location);
                            }
                        });
                    }
                } else {
                    Log.e(TAG, "No address found for coordinates: " + latitude + ", " + longitude);
                }
            });
        } else {
            if (executor == null || executor.isShutdown()) {
                return;
            }
            executor.execute(() -> {
                try {
                    List<Address> addresses = geocoder.getFromLocation(latitude, longitude, 1);
                    if (addresses != null && !addresses.isEmpty()) {
                        Address address = addresses.get(0);
                        String city = address.getLocality();
                        String state = address.getAdminArea();
                        String location = (city != null ? city : "") + (state != null ? ", " + state : "");
                        if (getActivity() != null) {
                            requireActivity().runOnUiThread(() -> {
                                if (binding != null) {
                                    binding.currentCityStateTextview.setText(location);
                                }
                            });
                        }
                    } else {
                        Log.e(TAG, "No address found for coordinates: " + latitude + ", " + longitude);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Geocoder error", e);
                }
            });
        }
    }

    private void showCityDialog() {
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.select_city_dialog, null);
        EditText search = view.findViewById(R.id.search_city);
        ListView listView = view.findViewById(R.id.city_list);
        ArrayAdapter<IndiaCities.City> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_list_item_1, new ArrayList<>(IndiaCities.ALL_CITIES));
        listView.setAdapter(adapter);
        AlertDialog dialog = new AlertDialog.Builder(requireContext()).setView(view).create();
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.getFilter().filter(s);
            }
            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        listView.setOnItemClickListener((parent, itemView, position, id) -> {
            IndiaCities.City selectedCity = adapter.getItem(position);
            if (selectedCity == null) {
                return;
            }
            latitude = selectedCity.latitude;
            longitude = selectedCity.longitude;
            binding.currentCityStateTextview.setText(selectedCity.toString());
            getAndSetAqi(latitude, longitude);
            dialog.dismiss();
        });
        dialog.show();
    }

    private void showAqiSkeleton() {
        if (binding == null) {
            return;
        }
        binding.cardViewAqiHomeFragment.setVisibility(View.GONE);
        skeletonContainer.setVisibility(View.VISIBLE);
        skeleton.startShimmer();
    }

    private void hideAqiSkeleton() {
        if (binding == null) {
            return;
        }
        skeleton.stopShimmer();
        skeletonContainer.setVisibility(View.GONE);
        binding.cardViewAqiHomeFragment.setVisibility(View.VISIBLE);
    }

    @Override
    public void onDestroyView() {
        binding = null;
        favoriteRouteAdapter = null;
        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        if (executor != null && !executor.isShutdown()) {
            executor.shutdown();
        }
        super.onDestroy();
    }
}
