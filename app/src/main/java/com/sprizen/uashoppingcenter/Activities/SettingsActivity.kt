package com.sprizen.uashoppingcenter.Activities

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.database.FirebaseDatabase
import com.sprizen.uashoppingcenter.R
import com.sprizen.uashoppingcenter.databinding.ActivitySettingsBinding
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.Response
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val client = OkHttpClient()

    private var userId: String = ""
    private var selectedImageUri: Uri? = null
    private var existingImageUrl: String = ""

    private val pickImage =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                selectedImageUri = uri
                Glide.with(this)
                    .load(uri)
                    .placeholder(R.drawable.placeholder)
                    .centerCrop()
                    .into(binding.ivSettingsProfile)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val currentUser = auth.currentUser
        if (currentUser == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        userId = currentUser.uid

        binding.etSettingsEmail.setText(currentUser.email ?: "")
        currentUser.displayName?.takeIf { it.isNotBlank() }?.let {
            binding.etSettingsName.setText(it)
        }

        binding.backIcon.setOnClickListener { finish() }
        binding.ivSettingsProfile.setOnClickListener {
            pickImage.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
        binding.btnSaveSettings.setOnClickListener { saveSettings() }

        loadProfile()
    }

    private fun loadProfile() {
        FirebaseDatabase.getInstance().getReference("Users").child(userId)
            .get()
            .addOnSuccessListener { snapshot ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                if (!snapshot.exists()) return@addOnSuccessListener

                snapshot.child("name").getValue(String::class.java)
                    ?.takeIf { it.isNotBlank() }
                    ?.let { binding.etSettingsName.setText(it) }
                snapshot.child("phone").getValue(String::class.java)
                    ?.let { binding.etSettingsPhone.setText(it) }
                snapshot.child("address").getValue(String::class.java)
                    ?.let { binding.etSettingsAddress.setText(it) }

                existingImageUrl =
                    snapshot.child("profileImageUrl").getValue(String::class.java) ?: ""
                if (existingImageUrl.isNotBlank() && selectedImageUri == null) {
                    Glide.with(this)
                        .load(existingImageUrl)
                        .placeholder(R.drawable.placeholder)
                        .error(R.drawable.placeholder)
                        .centerCrop()
                        .into(binding.ivSettingsProfile)
                }
            }
            .addOnFailureListener { error ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                Toast.makeText(
                    this,
                    "Could not load profile: ${error.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }

    private fun saveSettings() {
        val name = binding.etSettingsName.text.toString().trim()
        val phone = binding.etSettingsPhone.text.toString().trim()
        val address = binding.etSettingsAddress.text.toString().trim()

        if (name.isEmpty()) {
            binding.etSettingsName.error = "Full name is required"
            binding.etSettingsName.requestFocus()
            return
        }
        if (phone.isNotEmpty() && phone.count { it.isDigit() } < 7) {
            binding.etSettingsPhone.error = "Enter a valid phone number"
            binding.etSettingsPhone.requestFocus()
            return
        }

        setSaving(true)

        val imageUri = selectedImageUri
        if (imageUri == null) {
            writeProfile(name, phone, address, existingImageUrl)
        } else {
            uploadProfileImage(imageUri) { uploadedUrl ->
                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    if (uploadedUrl == null) {
                        setSaving(false)
                        Toast.makeText(
                            this,
                            "Profile picture upload failed. Please try again.",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        writeProfile(name, phone, address, uploadedUrl)
                    }
                }
            }
        }
    }

    private fun writeProfile(name: String, phone: String, address: String, imageUrl: String) {
        val updates = mapOf<String, Any>(
            "name" to name,
            "phone" to phone,
            "address" to address,
            "profileImageUrl" to imageUrl,
            "email" to (auth.currentUser?.email ?: "")
        )

        FirebaseDatabase.getInstance().getReference("Users").child(userId)
            .updateChildren(updates)
            .addOnSuccessListener {
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                // Keep the Auth display name in sync so Checkout can prefill it.
                val profileUpdates = UserProfileChangeRequest.Builder()
                    .setDisplayName(name)
                    .apply {
                        if (imageUrl.isNotBlank()) setPhotoUri(Uri.parse(imageUrl))
                    }
                    .build()
                auth.currentUser?.updateProfile(profileUpdates)

                setSaving(false)
                Toast.makeText(this, "Profile updated", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { error ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                setSaving(false)
                Toast.makeText(
                    this,
                    "Could not save profile: ${error.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun setSaving(saving: Boolean) {
        binding.btnSaveSettings.isEnabled = !saving
        binding.btnSaveSettings.text = if (saving) "Saving..." else "Save Changes"
    }

    private fun uploadProfileImage(uri: Uri, callback: (String?) -> Unit) {
        // File conversion is disk I/O, so keep it off the main thread.
        Thread {
            val imageFile = try {
                copyUriToCacheFile(uri)
            } catch (e: Exception) {
                callback(null)
                return@Thread
            }

            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("upload_preset", CLOUDINARY_UPLOAD_PRESET)
                .addFormDataPart(
                    "file",
                    imageFile.name,
                    imageFile.asRequestBody("image/*".toMediaTypeOrNull())
                )
                .build()

            val request = Request.Builder()
                .url("https://api.cloudinary.com/v1_1/$CLOUDINARY_CLOUD_NAME/image/upload")
                .post(requestBody)
                .build()

            client.newCall(request).enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    imageFile.delete()
                    callback(null)
                }

                override fun onResponse(call: Call, response: Response) {
                    imageFile.delete()
                    val url = response.use {
                        if (!it.isSuccessful) {
                            null
                        } else {
                            try {
                                JSONObject(it.body?.string() ?: "")
                                    .optString("secure_url")
                                    .takeIf { value -> value.isNotBlank() }
                            } catch (e: Exception) {
                                null
                            }
                        }
                    }
                    callback(url)
                }
            })
        }.start()
    }

    private fun copyUriToCacheFile(uri: Uri): File {
        val file = File(cacheDir, "profile_${System.currentTimeMillis()}.jpg")
        contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(file).use { output -> input.copyTo(output) }
        } ?: throw IOException("Could not open selected image")
        return file
    }

    companion object {
        // Same unsigned preset already used for product image uploads.
        private const val CLOUDINARY_CLOUD_NAME = "q3pn4aap"
        private const val CLOUDINARY_UPLOAD_PRESET = "shopping_app"
    }
}
