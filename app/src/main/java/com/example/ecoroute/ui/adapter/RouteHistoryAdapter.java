package com.example.ecoroute.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ecoroute.R;
import com.example.ecoroute.databinding.RouteHistoryLayoutBinding;
import com.example.ecoroute.model.history.RouteHistoryModel;

import java.util.ArrayList;
import java.util.List;

public class RouteHistoryAdapter extends RecyclerView.Adapter<RouteHistoryAdapter.RouteViewHolder> {

    public interface OnRouteClickListener {
        void onRouteClick(RouteHistoryModel item);
    }

    public interface OnRouteLongClickListener {
        void onRouteLongClick(RouteHistoryModel item);
    }

    private final List<RouteHistoryModel> routeList = new ArrayList<>();
    private final OnRouteClickListener clickListener;
    private final OnRouteLongClickListener longClickListener;

    public RouteHistoryAdapter(List<RouteHistoryModel> routeList, OnRouteClickListener clickListener, OnRouteLongClickListener longClickListener) {
        if (routeList != null) this.routeList.addAll(routeList);
        this.clickListener = clickListener;
        this.longClickListener = longClickListener;
    }

    @NonNull
    @Override
    public RouteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        RouteHistoryLayoutBinding binding = RouteHistoryLayoutBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new RouteViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull RouteViewHolder holder, int position) {
        holder.bind(routeList.get(position), clickListener, longClickListener);
    }

    @Override
    public int getItemCount() {
        return routeList.size();
    }

    public void updateList(List<RouteHistoryModel> newList) {
        routeList.clear();
        if (newList != null) routeList.addAll(newList);
        notifyDataSetChanged();
    }

    static class RouteViewHolder extends RecyclerView.ViewHolder {

        private final RouteHistoryLayoutBinding binding;

        RouteViewHolder(RouteHistoryLayoutBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(RouteHistoryModel item, OnRouteClickListener clickListener, OnRouteLongClickListener longClickListener) {

            binding.historyStartLocation.setText(item.getStartLocation());
            binding.historyDestinationLocation.setText(item.getDestination());
            binding.historyRouteStatus.setText(item.getStatus());
            binding.historyRouteDate.setText(item.getDate());
            binding.historyRouteDistance.setText(item.getDistance());

            if ("Started".equalsIgnoreCase(item.getStatus())) {
                binding.historyRouteStatus.setBackgroundResource(R.drawable.status_started_bg);
            } else {
                binding.historyRouteStatus.setBackgroundResource(R.drawable.status_end_bg);
            }

            binding.getRoot().setOnClickListener(v -> {
                if (clickListener != null) clickListener.onRouteClick(item);
            });

            binding.getRoot().setOnLongClickListener(v -> {
                if (longClickListener != null) {
                    longClickListener.onRouteLongClick(item);
                    return true;
                }
                return false;
            });
        }
    }
}
