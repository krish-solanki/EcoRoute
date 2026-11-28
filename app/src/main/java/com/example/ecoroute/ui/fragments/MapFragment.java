package com.example.ecoroute.ui.fragments;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.location.Location;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceManager;

import com.example.ecoroute.R;
import com.example.ecoroute.core.constants.DataBaseConstant;
import com.example.ecoroute.core.constants.IndiaCities;
import com.example.ecoroute.core.database.historyTable.RouteHistoryRepository;
import com.example.ecoroute.core.helper.ScreenArrangement;
import com.example.ecoroute.databinding.FragmentMapBinding;
import com.example.ecoroute.databinding.UserLocationSearchDialogBinding;
import com.example.ecoroute.model.map.LocationSuggestion;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import org.json.JSONArray;
import org.json.JSONObject;
import org.osmdroid.config.Configuration;
import org.osmdroid.config.IConfigurationProvider;
import org.osmdroid.tileprovider.tilesource.XYTileSource;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.osmdroid.views.overlay.CopyrightOverlay;

public class MapFragment extends Fragment {
    private static final String TAG = "OSM_TEST";
    private static final String OSM_USER_AGENT =
            "EcoRoute/1.0 (Android; contact: YOUR_SUPPORT_EMAIL)";
    private static final String OSM_TILE_URL = "https://tile.openstreetmap.org/";
    private static final int MAX_SEARCH_RESULTS = 6;
    private static final long SEARCH_DELAY_MS = 1000L;


    private FragmentMapBinding binding;
    private RouteHistoryRepository routeHistoryRepository;
    private UserLocationSearchDialogBinding searchBinding;
    private SharedPreferences sharedPreferences;
    private MapView mapView;
    private double latitude, longitude;
    private FusedLocationProviderClient fusedLocationClient;
    private ActivityResultLauncher<String[]> locationPermissionLauncher;
    private Marker startMarker;
    private Marker destinationMarker;
    private Polyline routePolyline;
    private ArrayList<GeoPoint> activeRoutePoints = new ArrayList<>();
    private Marker navigationMarker;
    private LocationCallback navigationLocationCallback;
    private boolean isNavigating = false;
    private Location previousNavigationLocation;
    private boolean startNavigationAfterPermission = false;
    private BottomSheetDialog searchBottomSheet;
    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService searchExecutor = Executors.newSingleThreadExecutor();
    private Runnable searchRunnable;
    private int searchRequestId = 0;
    private LocationSuggestion selectedStartLocation;
    private LocationSuggestion selectedDestination;
    private boolean searchingStartLocation = true;
    private boolean isViewActive = false;
    private final ExecutorService routingExecutor = Executors.newSingleThreadExecutor();

    private boolean rotationGestureActive = false;
    private float rotationGestureStartAngle = 0f;
    private float rotationGestureStartMapAngle = 0f;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentMapBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        isViewActive = true;
        initializePreferences();
        initializeMap();
        initializeLocationServices();
        ScreenArrangement.adjustStatusBarHeight(binding.viewStatusBarMapFragment);
        binding.btnCurrentLocation.setOnClickListener(v -> openLocationSearch());
        binding.btnGetStarted.setOnClickListener(v -> startNavigation());
        binding.btnCancelNavigation.setOnClickListener(v -> cancelNavigation());
        binding.btnNavigationRecenter.setOnClickListener(v -> recenterOnNavigationMarker());
    }

    private void initializePreferences() {
        sharedPreferences = requireContext().getSharedPreferences(DataBaseConstant.DATABASE_NAME, Context.MODE_PRIVATE);
        routeHistoryRepository = new RouteHistoryRepository(requireContext());
    }

    private void initializeMap() {
        Context context = requireContext();
        IConfigurationProvider configuration = Configuration.getInstance();
        configuration.load(context, PreferenceManager.getDefaultSharedPreferences(context));
        configuration.setUserAgentValue(OSM_USER_AGENT);
        configuration.setDebugMode(false);
        configuration.setDebugMapView(false);
        configuration.setTileDownloadThreads((short) 2);
        configuration.setTileFileSystemThreads((short) 2);

        mapView = binding.osmMap;
        configureMap();
        configureTileSource();
        loadCurrentLocation();

        mapView.setMapOrientation(0f);
        mapView.getController().setZoom(15.0);
        mapView.getController().setCenter(new GeoPoint(latitude, longitude));
        mapView.invalidate();

        addCurrentLocationMarker();
    }

    private void configureMap() {
        mapView.setUseDataConnection(true);
        mapView.setMultiTouchControls(true);
        mapView.setBuiltInZoomControls(false);
        mapView.setMaxZoomLevel(19.0);
        mapView.setMinZoomLevel(4.0);
        mapView.setTilesScaledToDpi(true);
        mapView.setBackgroundColor(android.graphics.Color.WHITE);
        setupTwoFingerRotation();
    }

    private void configureTileSource() {
        mapView.setTileSource(new XYTileSource(
                "OpenStreetMap",
                0,
                19,
                256,
                ".png",
                new String[]{OSM_TILE_URL}
        ));
    }

    private void loadCurrentLocation() {
        latitude = Double.longBitsToDouble(sharedPreferences.getLong(DataBaseConstant.CURRENT_POSITION_LATITUDE, 0));
        longitude = Double.longBitsToDouble(sharedPreferences.getLong(DataBaseConstant.CURRENT_POSITION_LONGITUDE, 0));
        if (!isValidCoordinates(latitude, longitude)) {
            IndiaCities.City defaultCity = IndiaCities.ALL_CITIES.get(0);
            latitude = defaultCity.latitude;
            longitude = defaultCity.longitude;
        }
    }

    private boolean isValidCoordinates(double lat, double lon) {
        return lat >= -90 && lat <= 90 && lon >= -180 && lon <= 180 && !(lat == 0.0 && lon == 0.0);
    }

    private void setMapPosition() {
        mapView.getController().setZoom(15.0);
        mapView.getController().setCenter(new GeoPoint(latitude, longitude));
        mapView.invalidate();
    }

    private void addCurrentLocationMarker() {
        if (mapView == null) return;
        if (startMarker != null) mapView.getOverlays().remove(startMarker);
        if (isValidCoordinates(latitude, longitude)) {
            startMarker = new Marker(mapView);
            startMarker.setPosition(new GeoPoint(latitude, longitude));
            startMarker.setTitle("Current Location");
            startMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            startMarker.setIcon(resizeMarkerIcon(R.drawable.current_location, 32));
            mapView.getOverlays().add(startMarker);
            mapView.invalidate();
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private void setupTwoFingerRotation() {
        if (mapView == null) return;

        rotationGestureActive = false;
        rotationGestureStartAngle = 0f;
        rotationGestureStartMapAngle = 0f;

        mapView.setMapOrientation(0f);

        mapView.setOnTouchListener((view, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_POINTER_DOWN:
                    if (event.getPointerCount() >= 2) {
                        rotationGestureStartAngle = fingerAngle(event);
                        rotationGestureStartMapAngle = mapView.getMapOrientation();
                        rotationGestureActive = true;
                    }
                    break;

                case MotionEvent.ACTION_MOVE:
                    if (rotationGestureActive && event.getPointerCount() >= 2) {
                        float currentAngle = fingerAngle(event);
                        float delta = normalizeAngleDelta(currentAngle - rotationGestureStartAngle);
                        mapView.setMapOrientation(rotationGestureStartMapAngle + delta);
                        mapView.invalidate();
                    }
                    break;

                case MotionEvent.ACTION_POINTER_UP:
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    rotationGestureActive = false;
                    break;
            }
            return false;
        });
    }

    private float fingerAngle(MotionEvent event) {
        float dx = event.getX(1) - event.getX(0);
        float dy = event.getY(1) - event.getY(0);
        return (float) Math.toDegrees(Math.atan2(dy, dx));
    }

    private float normalizeAngleDelta(float angle) {
        while (angle > 180f) angle -= 360f;
        while (angle < -180f) angle += 360f;
        return angle;
    }

    private void addStartMarker(double lat, double lon, String title) {
        if (mapView == null) return;
        if (startMarker != null) mapView.getOverlays().remove(startMarker);
        startMarker = new Marker(mapView);
        startMarker.setPosition(new GeoPoint(lat, lon));
        startMarker.setTitle(title);
        startMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        startMarker.setIcon(resizeMarkerIcon(R.drawable.current_location, 32));
        mapView.getOverlays().add(startMarker);
        mapView.invalidate();
    }

    private void addDestinationMarker(double lat, double lon, String title) {
        if (mapView == null) return;
        if (destinationMarker != null) mapView.getOverlays().remove(destinationMarker);
        destinationMarker = new Marker(mapView);
        destinationMarker.setPosition(new GeoPoint(lat, lon));
        destinationMarker.setTitle(title);
        destinationMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        destinationMarker.setIcon(resizeMarkerIcon(R.drawable.destination_red_dot, 32));
        mapView.getOverlays().add(destinationMarker);
        mapView.invalidate();
    }

    private void initializeLocationServices() {
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity());
        locationPermissionLauncher = registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), permissions -> {
            Boolean fine = permissions.get(Manifest.permission.ACCESS_FINE_LOCATION);
            Boolean coarse = permissions.get(Manifest.permission.ACCESS_COARSE_LOCATION);
            if (Boolean.TRUE.equals(fine) || Boolean.TRUE.equals(coarse)) {
                getCurrentLocation();
                if (startNavigationAfterPermission) {
                    startNavigationAfterPermission = false;
                    startNavigation();
                }
            } else {
                startNavigationAfterPermission = false;
                if (isAdded())
                    Toast.makeText(requireContext(), "Location permission denied", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @SuppressLint({"SetTextI18n", "MissingPermission"})
    private void getCurrentLocation() {
        if (!hasLocationPermission()) {
            locationPermissionLauncher.launch(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION});
            return;
        }
        CancellationTokenSource cancellationTokenSource = new CancellationTokenSource();
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellationTokenSource.getToken())
                .addOnSuccessListener(location -> {
                    if (!isAdded() || binding == null || mapView == null) return;
                    if (location == null) {
                        Toast.makeText(requireContext(), "Unable to get current location", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    double lat = location.getLatitude();
                    double lon = location.getLongitude();
                    selectedStartLocation = new LocationSuggestion("My current location", "Current GPS location", lat, lon);
                    latitude = lat;
                    longitude = lon;
                    sharedPreferences.edit()
                            .putLong(DataBaseConstant.CURRENT_POSITION_LATITUDE, Double.doubleToRawLongBits(lat))
                            .putLong(DataBaseConstant.CURRENT_POSITION_LONGITUDE, Double.doubleToRawLongBits(lon))
                            .apply();
                    mapView.getController().animateTo(new GeoPoint(lat, lon));
                    mapView.getController().setZoom(17.0);
                    addStartMarker(lat, lon, "Current Location");
                    mapView.invalidate();
                    if (searchBottomSheet != null && searchBottomSheet.isShowing() && searchBinding != null) {
                        searchBinding.tvStartLocation.setText("My current location");
                        searchingStartLocation = false;
                        searchBinding.tvSearchTarget.setText("Search destination");
                        searchBinding.etLocationSearch.setText("");
                        searchBinding.etLocationSearch.setHint("Search destination...");
                        searchBinding.tvLocationSearchStatus.setText("Now select your destination");
                        searchBinding.locationSuggestionList.setAdapter(null);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Location error", e);
                    if (isAdded())
                        Toast.makeText(requireContext(), "Failed to get location", Toast.LENGTH_SHORT).show();
                });
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void openLocationSearch() {
        searchBottomSheet = new BottomSheetDialog(requireContext());
        searchBinding = UserLocationSearchDialogBinding.inflate(getLayoutInflater());
        searchBottomSheet.setContentView(searchBinding.getRoot());
        searchBottomSheet.setOnShowListener(dialog -> {
            View sheet = searchBottomSheet.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (sheet != null) {
                sheet.getLayoutParams().height = ViewGroup.LayoutParams.MATCH_PARENT;
                sheet.requestLayout();
                BottomSheetBehavior<View> behavior = BottomSheetBehavior.from(sheet);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
                behavior.setSkipCollapsed(true);
                behavior.setDraggable(false);
                behavior.setHideable(false);
            }
        });
        searchBottomSheet.setOnDismissListener(dialog -> {
            searchBinding = null;
            searchRequestId++;
            if (searchRunnable != null) searchHandler.removeCallbacks(searchRunnable);
        });
        searchBinding.btnCloseSearch.setOnClickListener(v -> searchBottomSheet.dismiss());
        searchBinding.tvUseCurrentLocation.setOnClickListener(v -> getCurrentLocation());
        setupRouteLocationFields();
        setupLocationSearch();
        searchBottomSheet.show();
    }

    private void setupLocationSearch() {
        searchBinding.etLocationSearch.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchLocations(s.toString());
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
            }
        });
    }

    @SuppressLint("SetTextI18n")
    private void searchLocations(String query) {
        if (searchRunnable != null) searchHandler.removeCallbacks(searchRunnable);
        int requestId = ++searchRequestId;
        String searchText = query.trim();
        if (searchText.length() < 3) {
            searchBinding.locationSearchProgress.setVisibility(View.GONE);
            searchBinding.tvLocationSearchStatus.setText("Type at least 3 characters");
            searchBinding.locationSuggestionList.setAdapter(null);
            return;
        }
        searchBinding.locationSearchProgress.setVisibility(View.VISIBLE);
        searchBinding.tvLocationSearchStatus.setText("Searching locations...");
        searchRunnable = () -> fetchLocationSuggestions(searchText, requestId);
        searchHandler.postDelayed(searchRunnable, SEARCH_DELAY_MS);
    }

    private void fetchLocationSuggestions(String query, int requestId) {
        searchExecutor.execute(() -> {
            ArrayList<LocationSuggestion> results = new ArrayList<>();
            HttpURLConnection connection = null;
            try {
                String encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8.name());
                URL url = new URL("https://nominatim.openstreetmap.org/search?format=jsonv2&limit=" + MAX_SEARCH_RESULTS + "&q=" + encodedQuery);
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);
                connection.setRequestProperty("User-Agent", OSM_USER_AGENT);
                connection.setRequestProperty("Accept", "application/json");
                int responseCode = connection.getResponseCode();
                if (responseCode != HttpURLConnection.HTTP_OK)
                    throw new Exception("Nominatim HTTP " + responseCode);
                StringBuilder response = new StringBuilder();
                try (InputStream inputStream = connection.getInputStream();
                     BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) response.append(line);
                }
                JSONArray jsonArray = new JSONArray(response.toString());
                for (int i = 0; i < jsonArray.length(); i++) {
                    JSONObject object = jsonArray.getJSONObject(i);
                    String name = object.optString("name", "");
                    String address = object.optString("display_name", "");
                    double lat = object.optDouble("lat");
                    double lon = object.optDouble("lon");
                    if (name.trim().isEmpty()) name = address.split(",")[0];
                    results.add(new LocationSuggestion(name, address, lat, lon));
                }
            } catch (Exception e) {
                Log.e(TAG, "Location search API error", e);
            } finally {
                if (connection != null) connection.disconnect();
            }
            if (isAdded()) requireActivity().runOnUiThread(() -> {
                if (!isViewActive || searchBinding == null || requestId != searchRequestId) return;
                searchBinding.locationSearchProgress.setVisibility(View.GONE);
                showLocationSuggestions(results);
            });
        });
    }

    private void showLocationSuggestions(ArrayList<LocationSuggestion> results) {
        if (searchBinding == null) return;
        ListView listView = searchBinding.locationSuggestionList;
        BaseAdapter adapter = new BaseAdapter() {
            @Override
            public int getCount() {
                return results.size();
            }

            @Override
            public Object getItem(int position) {
                return results.get(position);
            }

            @Override
            public long getItemId(int position) {
                return position;
            }

            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View row = convertView;
                if (row == null)
                    row = LayoutInflater.from(requireContext()).inflate(R.layout.item_location_suggestion, parent, false);
                LocationSuggestion item = results.get(position);
                TextView name = row.findViewById(R.id.tvSuggestionName);
                TextView address = row.findViewById(R.id.tvSuggestionAddress);
                name.setText(item.getName());
                address.setText(item.getAddress());
                return row;
            }
        };
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((parent, view, position, id) -> selectDestination(results.get(position)));
        searchBinding.tvLocationSearchStatus.setText(results.isEmpty() ? "No locations found" : "Select a location");
    }

    @SuppressLint("SetTextI18n")
    private void selectDestination(LocationSuggestion item) {
        if (searchBinding == null || mapView == null) return;
        if (searchingStartLocation) {
            selectedStartLocation = item;
            searchBinding.tvStartLocation.setText(item.getName());
            addStartMarker(item.getLatitude(), item.getLongitude(), item.getName());
        } else {
            selectedDestination = item;
            searchBinding.tvDestinationLocation.setText(item.getName());
            addDestinationMarker(item.getLatitude(), item.getLongitude(), item.getName());
        }
        searchBinding.etLocationSearch.setText("");
        mapView.getController().animateTo(new GeoPoint(item.getLatitude(), item.getLongitude()));
        mapView.getController().setZoom(17.0);
        mapView.invalidate();
        searchBinding.tvLocationSearchStatus.setText("Location selected");
    }

    @SuppressLint("SetTextI18n")
    private void setupRouteLocationFields() {
        searchBinding.tvStartLocation.setOnClickListener(v -> {
            searchingStartLocation = true;
            searchBinding.tvSearchTarget.setText("Search starting point");
            searchBinding.etLocationSearch.setText("");
            searchBinding.etLocationSearch.setHint("Search starting point...");
            searchBinding.locationSuggestionList.setAdapter(null);
        });
        searchBinding.tvDestinationLocation.setOnClickListener(v -> {
            searchingStartLocation = false;
            searchBinding.tvSearchTarget.setText("Search destination");
            searchBinding.etLocationSearch.setText("");
            searchBinding.etLocationSearch.setHint("Search destination...");
            searchBinding.locationSuggestionList.setAdapter(null);
        });
        searchBinding.btnFindShortestRoute.setOnClickListener(v -> calculateShortestDistance());
    }

    @SuppressLint("SetTextI18n")
    private void calculateShortestDistance() {
        if (selectedStartLocation == null || selectedDestination == null) {
            Toast.makeText(requireContext(), "Select starting point and destination", Toast.LENGTH_SHORT).show();
            return;
        }
        LocationSuggestion start = selectedStartLocation;
        LocationSuggestion destination = selectedDestination;
        double startLat = start.getLatitude();
        double startLon = start.getLongitude();
        double destLat = destination.getLatitude();
        double destLon = destination.getLongitude();
        addStartMarker(startLat, startLon, start.getName());
        addDestinationMarker(destLat, destLon, destination.getName());
        searchBinding.tvRouteDistance.setText("Finding road route...");
        routingExecutor.execute(() -> {
            HttpURLConnection connection = null;
            try {
                String urlString = "https://router.project-osrm.org/route/v1/driving/"
                        + startLon + "," + startLat + ";"
                        + destLon + "," + destLat
                        + "?overview=full&geometries=geojson&steps=true";
                URL url = new URL(urlString);
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);
                connection.setRequestProperty("User-Agent", OSM_USER_AGENT);
                JSONObject route = getJsonObject(connection);
                double distanceMeters = route.getDouble("distance");
                double durationSeconds = route.getDouble("duration");
                long routeId = routeHistoryRepository.saveRoute(start, destination, distanceMeters, durationSeconds);
                Log.d(TAG, "Route saved successfully. ID: " + routeId);
                JSONArray coordinates = route.getJSONObject("geometry").getJSONArray("coordinates");
                ArrayList<GeoPoint> roadPoints = new ArrayList<>();
                for (int i = 0; i < coordinates.length(); i++) {
                    JSONArray point = coordinates.getJSONArray(i);
                    roadPoints.add(new GeoPoint(point.getDouble(1), point.getDouble(0)));
                }
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    if (!isAdded() || mapView == null || searchBinding == null) return;
                    activeRoutePoints = new ArrayList<>(roadPoints);
                    drawRoadRoute(roadPoints);
                    String distance = distanceMeters >= 1000
                            ? String.format(Locale.getDefault(), "%.2f km", distanceMeters / 1000.0)
                            : String.format(Locale.getDefault(), "%.0f m", distanceMeters);
                    String duration = formatDuration(durationSeconds);
                    searchBinding.tvRouteDistance.setText("Road distance: " + distance + "\nEstimated time: " + duration);
                    zoomToRoute(roadPoints);
                    showRouteReadyControls();
                });
            } catch (Exception e) {
                Log.e(TAG, "Routing error", e);
                if (isAdded()) requireActivity().runOnUiThread(() -> {
                    if (searchBinding != null)
                        searchBinding.tvRouteDistance.setText("Unable to find road route");
                    if (isAdded())
                        Toast.makeText(requireContext(), "Route could not be loaded", Toast.LENGTH_SHORT).show();
                });
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    private static JSONObject getJsonObject(HttpURLConnection connection) throws Exception {
        int responseCode = connection.getResponseCode();
        if (responseCode != HttpURLConnection.HTTP_OK)
            throw new Exception("Routing HTTP " + responseCode);
        StringBuilder response = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) response.append(line);
        }
        JSONObject json = new JSONObject(response.toString());
        if (!"Ok".equals(json.optString("code"))) throw new Exception("Route not found");
        return json.getJSONArray("routes").getJSONObject(0);
    }

    private void showRouteReadyControls() {
        if (binding == null) return;
        binding.btnGetStarted.setVisibility(View.VISIBLE);
        binding.navigationControls.setVisibility(View.GONE);
        binding.navigationStatusPanel.setVisibility(View.GONE);
        binding.btnCurrentLocation.setVisibility(View.VISIBLE);
    }

    @SuppressLint({"SetTextI18n", "MissingPermission"})
    private void startNavigation() {
        if (activeRoutePoints == null || activeRoutePoints.size() < 2) {
            Toast.makeText(requireContext(), "Please calculate a route first", Toast.LENGTH_SHORT).show();
            return;
        }
        if (selectedStartLocation == null) {
            Toast.makeText(requireContext(), "Starting location is not selected", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!hasLocationPermission()) {
            startNavigationAfterPermission = true;
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
            return;
        }

        previousNavigationLocation = null;
        isNavigating = true;

        binding.btnGetStarted.setVisibility(View.GONE);
        binding.navigationControls.setVisibility(View.VISIBLE);
        binding.navigationStatusPanel.setVisibility(View.VISIBLE);
        binding.btnCurrentLocation.setVisibility(View.GONE);
        binding.navigationStatusPanel.setText("Starting navigation...");

        // Initially position the navigation arrow at the selected route starting point.
        GeoPoint startPoint = new GeoPoint(
                selectedStartLocation.getLatitude(),
                selectedStartLocation.getLongitude()
        );

        if (navigationMarker != null) {
            mapView.getOverlays().remove(navigationMarker);
        }

        navigationMarker = new Marker(mapView);
        navigationMarker.setPosition(startPoint);
        navigationMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
        navigationMarker.setIcon(resizeMarkerIcon(android.R.drawable.arrow_up_float, 42));
        navigationMarker.setTitle("Selected Starting Location");
        mapView.getOverlays().add(navigationMarker);

        mapView.getController().animateTo(startPoint);
        mapView.invalidate();

        LocationRequest request = new LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY, 1000L
        )
                .setMinUpdateIntervalMillis(500L)
                .setWaitForAccurateLocation(true)
                .build();

        navigationLocationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult result) {
                Location location = result.getLastLocation();
                if (location == null || !isNavigating || mapView == null || !isAdded()) return;
                updateNavigationPosition(location);
            }
        };

        fusedLocationClient.requestLocationUpdates(
                request,
                navigationLocationCallback,
                Looper.getMainLooper()
        );
    }
    @SuppressLint("SetTextI18n")
    private void updateNavigationPosition(Location location) {
        if (!isNavigating || mapView == null || binding == null) return;
        GeoPoint current = new GeoPoint(location.getLatitude(), location.getLongitude());
        if (navigationMarker == null) {
            navigationMarker = new Marker(mapView);
            navigationMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
            navigationMarker.setIcon(resizeMarkerIcon(android.R.drawable.arrow_up_float, 42));
            navigationMarker.setTitle("Your position");
            mapView.getOverlays().add(navigationMarker);
        }
        navigationMarker.setPosition(current);
        float bearing = location.hasBearing() && location.getSpeed() > 0.8f
                ? location.getBearing()
                : (previousNavigationLocation != null ? previousNavigationLocation.bearingTo(location) : Float.NaN);
        if (!Float.isNaN(bearing)) navigationMarker.setRotation(-bearing);
        previousNavigationLocation = new Location(location);
        mapView.getController().animateTo(current);
        mapView.invalidate();
        double remainingMeters = estimateRemainingDistance(current, activeRoutePoints);
        double totalMeters = calculateRouteLength(activeRoutePoints);
        double progress = totalMeters > 0 ? Math.max(0, Math.min(100, 100.0 * (totalMeters - remainingMeters) / totalMeters)) : 0;
        String remainingText = remainingMeters >= 1000
                ? String.format(Locale.getDefault(), "%.1f km remaining", remainingMeters / 1000.0)
                : String.format(Locale.getDefault(), "%.0f m remaining", remainingMeters);
        binding.navigationStatusPanel.setText(String.format(Locale.getDefault(), "%s  %.0f%% complete", remainingText, progress));
        if (destinationMarker != null && current.distanceToAsDouble(destinationMarker.getPosition()) < 35) {
            binding.navigationStatusPanel.setText("You have arrived!");
            Toast.makeText(requireContext(), "Destination reached", Toast.LENGTH_SHORT).show();
            cancelNavigation();
        }
    }

    private double calculateRouteLength(ArrayList<GeoPoint> route) {
        if (route == null || route.size() < 2) return 0;
        double total = 0;
        for (int i = 0; i < route.size() - 1; i++)
            total += route.get(i).distanceToAsDouble(route.get(i + 1));
        return total;
    }

    private double estimateRemainingDistance(GeoPoint current, ArrayList<GeoPoint> route) {
        if (route == null || route.size() < 2) return 0;
        int nearest = 0;
        double nearestDistance = Double.MAX_VALUE;
        for (int i = 0; i < route.size(); i++) {
            double distance = current.distanceToAsDouble(route.get(i));
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = i;
            }
        }
        double remaining = nearestDistance;
        for (int i = nearest; i < route.size() - 1; i++)
            remaining += route.get(i).distanceToAsDouble(route.get(i + 1));
        return Math.min(remaining, calculateRouteLength(route));
    }

    private void cancelNavigation() {
        isNavigating = false;
        startNavigationAfterPermission = false;
        previousNavigationLocation = null;
        if (navigationLocationCallback != null && fusedLocationClient != null) {
            fusedLocationClient.removeLocationUpdates(navigationLocationCallback);
            navigationLocationCallback = null;
        }
        if (mapView != null && navigationMarker != null) {
            mapView.getOverlays().remove(navigationMarker);
            navigationMarker = null;
            mapView.invalidate();
        }
        if (binding != null) {
            binding.navigationControls.setVisibility(View.GONE);
            binding.navigationStatusPanel.setVisibility(View.GONE);
            binding.btnCurrentLocation.setVisibility(View.VISIBLE);
            binding.btnGetStarted.setVisibility(activeRoutePoints != null && activeRoutePoints.size() > 1 ? View.VISIBLE : View.GONE);
        }
    }

    private void recenterOnNavigationMarker() {
        if (mapView != null && navigationMarker != null) {
            mapView.getController().animateTo(navigationMarker.getPosition());
        } else if (mapView != null) {
            getCurrentLocation();
        }
    }

    private void drawRoadRoute(ArrayList<GeoPoint> roadPoints) {
        if (mapView == null || roadPoints == null || roadPoints.isEmpty()) return;
        if (routePolyline != null) mapView.getOverlays().remove(routePolyline);
        activeRoutePoints = new ArrayList<>(roadPoints);
        routePolyline = new Polyline();
        routePolyline.setPoints(roadPoints);
        routePolyline.setWidth(12f);
        routePolyline.setColor(ContextCompat.getColor(requireContext(), R.color.button_primary));
        mapView.getOverlays().add(routePolyline);
        mapView.invalidate();
    }

    private void zoomToRoute(ArrayList<GeoPoint> points) {
        if (mapView == null || points == null || points.isEmpty()) return;
        org.osmdroid.util.BoundingBox box = org.osmdroid.util.BoundingBox.fromGeoPoints(points);
        mapView.post(() -> {
            if (mapView != null) mapView.zoomToBoundingBox(box, true, 100);
        });
    }

    private String formatDuration(double seconds) {
        int totalMinutes = (int) (seconds / 60);
        int hours = totalMinutes / 60;
        int minutes = totalMinutes % 60;
        if (hours > 0) return hours + " hr " + minutes + " min";
        return minutes + " min";
    }

    private Drawable resizeMarkerIcon(int drawableId, int sizeDp) {
        Drawable drawable = ContextCompat.getDrawable(requireContext(), drawableId);
        if (drawable == null) return null;
        int sizePx = (int) (sizeDp * getResources().getDisplayMetrics().density);
        Bitmap bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        drawable.setBounds(0, 0, sizePx, sizePx);
        drawable.draw(canvas);
        return new BitmapDrawable(getResources(), bitmap);
    }

    @Override
    public void onResume() {
        super.onResume();

        if (mapView != null) {
            mapView.onResume();
            mapView.setMapOrientation(0f);
            mapView.invalidate();

            mapView.postDelayed(() -> {
                if (mapView != null && isAdded()) {
                    mapView.invalidate();
                }
            }, 500);
        }
    }

    @Override
    public void onPause() {
        if (mapView != null) mapView.onPause();
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        isViewActive = false;
        cancelNavigation();
        if (searchRunnable != null) searchHandler.removeCallbacks(searchRunnable);
        searchRequestId++;
        if (searchBottomSheet != null) {
            searchBottomSheet.setOnDismissListener(null);
            searchBottomSheet.dismiss();
            searchBottomSheet = null;
        }
        searchBinding = null;
        if (mapView != null) {
            mapView.onDetach();
            mapView = null;
        }
        binding = null;
        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        searchExecutor.shutdownNow();
        routingExecutor.shutdownNow();
        super.onDestroy();
    }
}
