package com.sprizen.uashoppingcenter.Adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.sprizen.uashoppingcenter.R

class SliderAdapter(private val images: List<Int>) :
    RecyclerView.Adapter<SliderAdapter.SliderViewHolder>() {

    class SliderViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imgShoe: ImageView = view.findViewById(R.id.imgShoe)
        val button: Button = view.findViewById(R.id.btnDiscover)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SliderViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.slider_item, parent, false)
        return SliderViewHolder(view)
    }

    override fun onBindViewHolder(holder: SliderViewHolder, position: Int) {
        if (images.isEmpty()) {
            holder.imgShoe.setImageDrawable(null)
            return
        }
        holder.imgShoe.setImageResource(images[position % images.size])
    }

    // Infinite loop: ViewPager2 positions are mapped back with modulo in onBindViewHolder.
    override fun getItemCount(): Int = if (images.isEmpty()) 0 else Int.MAX_VALUE
}
