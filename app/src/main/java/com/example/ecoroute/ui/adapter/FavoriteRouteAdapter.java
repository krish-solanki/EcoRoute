package com.example.ecoroute.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.ecoroute.R;
import com.example.ecoroute.core.database.historyTable.RouteHistoryEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class FavoriteRouteAdapter extends RecyclerView.Adapter<FavoriteRouteAdapter.FavoriteRouteViewHolder> {
    private final List<RouteHistoryEntity> favoriteRoutes;

    public FavoriteRouteAdapter(List<RouteHistoryEntity> favoriteRoutes) {
        this.favoriteRoutes = favoriteRoutes != null ? new ArrayList<>(favoriteRoutes) : new ArrayList<>();
    }

    @NonNull
    @Override
    public FavoriteRouteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.favourities_route, parent, false);
        return new FavoriteRouteViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FavoriteRouteViewHolder holder, int position) {
        RouteHistoryEntity route = favoriteRoutes.get(position);
        String startName = route.startName != null ? route.startName : "Unknown location";
        String endName = route.endName != null ? route.endName : "Unknown destination";
        holder.routeTitle.setText(startName + " → " + endName);
        double distanceKm = route.distanceMeters / 1000.0;
        holder.routeDistance.setText(String.format(Locale.getDefault(), "%.1f km", distanceKm));
        long durationMinutes = Math.round(route.durationSeconds / 60.0);
        holder.routeDetails.setText(durationMinutes + " min");
        holder.routeStatus.setVisibility(View.GONE);
        holder.routeIcon.setImageResource(R.drawable.ic_bottom_nav_home);
    }

    @Override
    public int getItemCount() {
        return favoriteRoutes.size();
    }

    public void updateList(List<RouteHistoryEntity> newRoutes) {
        favoriteRoutes.clear();
        if (newRoutes != null) {
            favoriteRoutes.addAll(newRoutes);
        }
        notifyDataSetChanged();
    }

    static class FavoriteRouteViewHolder extends RecyclerView.ViewHolder {
        TextView routeTitle;
        TextView routeDetails;
        TextView routeDistance;
        TextView routeStatus;
        ImageView routeIcon;
        ImageView moreOptions;

        public FavoriteRouteViewHolder(@NonNull View itemView) {
            super(itemView);
            routeTitle = itemView.findViewById(R.id.tvFavoriteRouteTitle);
            routeDetails = itemView.findViewById(R.id.tvFavoriteRouteDetails);
            routeDistance = itemView.findViewById(R.id.tvFavoriteRouteAqi);
            routeStatus = itemView.findViewById(R.id.tvFavoriteRouteStatus);
            routeIcon = itemView.findViewById(R.id.ivFavoriteRouteIcon);
            moreOptions = itemView.findViewById(R.id.ivFavoriteRouteMore);
        }
    }
}
