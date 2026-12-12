package com.sprizen.uashoppingcenter.Adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.sprizen.uashoppingcenter.DATA_CLASS.SEARCH
import com.sprizen.uashoppingcenter.R

class ResecntSearhesAdapter(
    private val context: Context,
    private val searchesList: MutableList<SEARCH>,
    private val onItemClickListener: OnSearchItemClickListener
) : RecyclerView.Adapter<ResecntSearhesAdapter.ViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(context)
            .inflate(R.layout.adapter_resent_searches, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val adapterPosition = holder.bindingAdapterPosition
        if (adapterPosition == RecyclerView.NO_POSITION || adapterPosition !in searchesList.indices) {
            return
        }

        holder.searchText.text = searchesList[adapterPosition].recentSearch

        holder.itemView.setOnClickListener {
            val clickPosition = holder.bindingAdapterPosition
            if (clickPosition != RecyclerView.NO_POSITION && clickPosition in searchesList.indices) {
                onItemClickListener.onItemClick(searchesList[clickPosition].recentSearch)
            }
        }
    }

    override fun getItemCount(): Int = searchesList.size

    interface OnSearchItemClickListener {
        fun onItemClick(itemText: String)
    }

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val searchText: TextView = itemView.findViewById(R.id.search_text)
    }
}
