package com.reymoto.mylogin;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import org.json.JSONObject;

import java.util.List;


public class BookingAdapter extends RecyclerView.Adapter<BookingAdapter.ViewHolder> {

    private final List<JSONObject> bookings;
    private final Context context;
    private final OnCancelClickListener cancelListener;

    public interface OnCancelClickListener {
        void onCancelRequest(int bookingId);
    }

    public BookingAdapter(Context context, List<JSONObject> bookings, OnCancelClickListener listener) {
        this.context = context;
        this.bookings = bookings;
        this.cancelListener = listener;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvDate, tvStatus, tvServiceName, tvPrice, tvDescription;
        ImageView imgService;
        Button btnCancel;
        public ViewHolder(View v) {
            super(v);
            tvDate = v.findViewById(R.id.tvDate);
            tvStatus = v.findViewById(R.id.tvStatus);
            tvServiceName = v.findViewById(R.id.tvServiceName);
            tvPrice = v.findViewById(R.id.tvPrice);
            tvDescription = v.findViewById(R.id.tvDescription);
            imgService = v.findViewById(R.id.imgService);
            btnCancel = v.findViewById(R.id.btnCancel);
        }
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.booking_item, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        JSONObject booking = bookings.get(position);
        String status = booking.optString("status");
        String date = booking.optString("booking_time", "");
        holder.tvDate.setText(date);
        holder.tvStatus.setText(status.toUpperCase());
        holder.tvServiceName.setText(booking.optString("service_name"));
        holder.tvPrice.setText(booking.optString("price_range"));
        holder.tvDescription.setText(booking.optString("description"));

        Glide.with(context).load(booking.optString("image")).into(holder.imgService);

        if ("pending".equals(status)) {
            holder.btnCancel.setVisibility(View.VISIBLE);
            int bookingId = booking.optInt("id");
            holder.btnCancel.setOnClickListener(v -> cancelListener.onCancelRequest(bookingId));
        } else {
            holder.btnCancel.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return bookings.size();
    }
}

