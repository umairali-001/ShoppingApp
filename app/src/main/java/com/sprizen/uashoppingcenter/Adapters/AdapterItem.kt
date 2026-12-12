package com.sprizen.uashoppingcenter.Adapters

import android.content.Context
import android.content.Intent
import com.bumptech.glide.load.engine.DiskCacheStrategy
import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.sprizen.uashoppingcenter.Activities.ProductDetailsActivity
import com.sprizen.uashoppingcenter.DATA_CLASS.CartSQ
import com.sprizen.uashoppingcenter.DATA_CLASS.PRODUCT
import com.sprizen.uashoppingcenter.DataBase
import com.sprizen.uashoppingcenter.R

class AdapterItem(
    private val context: Context,
    private val itemList: MutableList<PRODUCT>,
    private val onAddToCartClick: (ImageView) -> Unit
) : RecyclerView.Adapter<AdapterItem.ViewHolder>() {

    private val dataBase: DataBase = DataBase(context)

    var productCarted = mutableListOf<CartSQ>()


    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int):ViewHolder {

        return ViewHolder(LayoutInflater.from(context).inflate(R.layout.item_adapter, parent, false))
    }

    override fun onBindViewHolder(binding: ViewHolder, position: Int) {

        val adapterPosition = binding.bindingAdapterPosition
        if (adapterPosition == RecyclerView.NO_POSITION || adapterPosition !in itemList.indices) {
            return
        }
        val product = itemList[adapterPosition]

        // First Cloudinary image
        val imageUrl = product.imagesUrls.firstOrNull()
        val optimizedImageUrl = imageUrl?.replace(
            "/upload/",
            "/upload/w_600,h_600,c_fill,q_auto,f_auto/"
        )

        Glide.with(context)
            .load(optimizedImageUrl)
            .skipMemoryCache(true)
            .override(600,600)
            .diskCacheStrategy(DiskCacheStrategy.NONE)
            .centerCrop()
            .placeholder(R.drawable.placeholder)
            .into(binding.imageUrl)

        // Product name

        binding.itemName.text = product.productName

        // Selling price
        binding.itemPrice.text = "${product.productPriceSelling}"

        // Listing Price
        binding.listingPrice.text = "Rs:${product.productPriceActual}"

        // Rating
        binding.itemRatting.text = "${product.rating} ★★★★★"

        // Description
        binding.itemDes.text = product.productDescription

        // Off Percentage
        var discountps = (product.productPriceSelling - product.productPriceActual) / product
            .productPriceActual * 100
        binding.itemOffPercentage.text = "${discountps.toInt()}%"



        // Open Product Details
        binding.itemView.setOnClickListener {

            context.startActivity(
                Intent(context, ProductDetailsActivity::class.java)
                    .putExtra("productId", product.productId)
            )
        }

        // Favorite Button Logic. Reset recycled state first so a reused
        // ViewHolder never shows the previous product's favorite styling.
        binding.favBg.setBackgroundDrawable(
            ContextCompat.getDrawable(
                context,
                R.drawable.bg_profile_body_curve
            )
        )
        binding.favBtn.imageTintList = ColorStateList.valueOf(Color.parseColor("#767B81"))
        var isColorChange = false
        binding.favBtn.setOnClickListener {
            if (isColorChange) {
                binding.favBg.setBackgroundDrawable(
                    ContextCompat.getDrawable(
                        context,
                        R.drawable.bg_profile_body_curve
                    )
                )
                binding.favBtn.imageTintList = ColorStateList.valueOf(Color.GRAY)
                isColorChange = false
            } else {
                binding.favBg.setBackgroundDrawable(
                    ContextCompat.getDrawable(
                        context,
                        R.drawable.dot_active
                    )
                )
                binding.favBtn.imageTintList = ColorStateList.valueOf(Color.WHITE)
                isColorChange = true
            }
        }

        //Check product Carted or not
        productCarted = dataBase.getCatProduct()

        if(productCarted.any{it.productId==product.productId}){
            binding.addToCatBtn.isEnabled = false

            binding.addToCatBtn.setBackgroundDrawable(
                ContextCompat.getDrawable(
                    context,
                    R.drawable.button_click_background
                )
            )
            binding.cartBtnText.setTextColor(Color.GRAY)
            binding.cartBtnImage.imageTintList = ColorStateList.valueOf(Color.GRAY)
            binding.cartBtnText.setText("Cart Added")
        }
        else{
            binding.addToCatBtn.isEnabled = true
            binding.addToCatBtn.setBackgroundDrawable(
                ContextCompat.getDrawable(
                    context,
                    R.drawable.bg_button_rectangle
                )
            )
            // Reset recycled "Cart Added" styling for products not in the cart.
            binding.cartBtnText.setTextColor(Color.WHITE)
            binding.cartBtnImage.imageTintList = ColorStateList.valueOf(Color.WHITE)
            binding.cartBtnText.setText("Add to Cart")
        }





        //Cart Button Logic
        binding.addToCatBtn.setOnClickListener{

            onAddToCartClick(binding.imageUrl)


            var result = dataBase.insertCartProduct(product.productId)
            binding.addToCatBtn.setBackgroundDrawable(
                ContextCompat.getDrawable(
                    context,
                    R.drawable.button_click_background
                )
            )

            binding.cartBtnText.setTextColor(Color.GRAY)
            binding.cartBtnImage.imageTintList = ColorStateList.valueOf(Color.GRAY)
            binding.cartBtnText.setText("Cart Added")
            binding.addToCatBtn.isEnabled = false



        }
    }


    override fun getItemCount(): Int {
        return itemList.size
    }


    fun PriceDetail(){





    }




    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        val imageUrl: ImageView = itemView.findViewById(R.id.item_image_adapter)

        val itemName: TextView = itemView.findViewById(R.id.item_name_adapter)

        val itemPrice: TextView = itemView.findViewById(R.id.item_price_adapter)

        val itemRatting: TextView = itemView.findViewById(R.id.item_ratting_adapter)
        val listingPrice: TextView = itemView.findViewById(R.id.item_Listing_adapter)
        val itemDes: TextView = itemView.findViewById(R.id.item_description_adapter)
        val itemOffPercentage: TextView = itemView.findViewById(R.id.item_percentage_adapter)
        val favBtn: ImageView = itemView.findViewById(R.id.item_favBtn_adapter)
        val favBg: LinearLayout = itemView.findViewById(R.id.fav_background)
        val addToCatBtn: LinearLayout = itemView.findViewById(R.id.item_addToCart_adapter)

        val cartBtnText: TextView = itemView.findViewById(R.id.cart_btn_text)
        val cartBtnImage: ImageView = itemView.findViewById(R.id.cart_btn_image)
        val ProductCard: CardView = itemView.findViewById(R.id.item_full_card_adapter)


    }

}