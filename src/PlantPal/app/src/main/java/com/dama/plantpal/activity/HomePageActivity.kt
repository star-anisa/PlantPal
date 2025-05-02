package com.dama.plantpal.activity

import com.dama.plantpal.utils.Config
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.SearchView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.dama.plantpal.R
import com.dama.plantpal.utils.PDFActivity
import com.google.android.material.navigation.NavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import java.util.Locale

class HomePageActivity : AppCompatActivity() {

    private lateinit var adapter: GridAdapter
    private lateinit var drawerLayout: DrawerLayout
    private lateinit var menuIcon: ImageView
    private lateinit var navigationView: NavigationView
    private lateinit var database: DatabaseReference
    private lateinit var auth: FirebaseAuth
    private lateinit var recyclerView: RecyclerView

    private lateinit var allButton: TextView
    private lateinit var favouriteButton: TextView
    private lateinit var indoorButton: TextView
    private lateinit var outdoorButton: TextView
    private lateinit var searchView: SearchView
    private lateinit var nameTextView: TextView

    private val plantList = mutableListOf<GridItem>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home_page)

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance().reference

        drawerLayout = findViewById(R.id.drawer_layout)
        menuIcon = findViewById(R.id.imageView2)
        navigationView = findViewById(R.id.navigation_view)
        recyclerView = findViewById(R.id.gridRecyclerView)
        allButton = findViewById(R.id.all)
        favouriteButton = findViewById(R.id.favourite)
        indoorButton = findViewById(R.id.indoor)
        outdoorButton = findViewById(R.id.outdoor)
        searchView = findViewById(R.id.searchView)
        nameTextView = findViewById(R.id.name)

        val currentUserId = auth.currentUser?.uid
        if (currentUserId != null) {
            database.child("users").child(currentUserId).child("username")
                .addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        val usernameFromDB = snapshot.getValue(String::class.java) ?: "User"
                        val formattedUsername = usernameFromDB.replaceFirstChar {
                            if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
                        }
                        nameTextView.text = formattedUsername
                    }
                    override fun onCancelled(error: DatabaseError) {}
                })
        } else {
            nameTextView.text = "User"
        }

        menuIcon.setOnClickListener {
            drawerLayout.openDrawer(GravityCompat.START)
        }

        findViewById<TextView>(R.id.addPlant).setOnClickListener {
            startActivity(Intent(this, PlantFormActivity::class.java))
        }

        navigationView.setNavigationItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_manual -> {
                    val intent = Intent(this, PDFActivity::class.java)
                    startActivity(intent)
                }
                R.id.nav_logout -> {

                    FirebaseAuth.getInstance().signOut()

                    val intent = Intent(this, LoginActivity::class.java)
                    startActivity(intent)

                    finish()
                }
            }
            drawerLayout.closeDrawer(GravityCompat.START)
            true
        }


        recyclerView.layoutManager = GridLayoutManager(this, Config.HOME_PAGE_GRID_SPAN_COUNT)
        adapter = GridAdapter(plantList, database, auth)
        recyclerView.adapter = adapter

        allButton.setOnClickListener {
            updateFilterUI("All")
            fetchPlants("All")
        }
        favouriteButton.setOnClickListener {
            updateFilterUI("Favorites")
            fetchPlants("Favorites")
        }
        indoorButton.setOnClickListener {
            updateFilterUI("Indoor")
            fetchPlants("Indoor")
        }
        outdoorButton.setOnClickListener {
            updateFilterUI("Outdoor")
            fetchPlants("Outdoor")
        }

        searchView.setOnClickListener { searchView.isIconified = false } // makes entire search bar clickable

        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                return false
            }
            override fun onQueryTextChange(newText: String?): Boolean {
                if (newText.isNullOrEmpty()) {
                    updateFilterUI("All")
                    fetchPlants("All")
                } else {
                    updateFilterUI("")
                    fetchPlantsBySearch(newText)
                }
                return true
            }
        })

        updateFilterUI("All")
        fetchPlants("All")
    }

    override fun onRestart() {
        super.onRestart()
        recreate()
    }

    private fun updateFilterUI(selectedFilter: String) {
        val buttons = listOf(allButton, favouriteButton, indoorButton, outdoorButton)
        val filters = listOf("All", "Favorites", "Indoor", "Outdoor")
        buttons.forEachIndexed { index, button ->
            if (filters[index] == selectedFilter) {
                button.setBackgroundResource(R.drawable.dark_button)
                button.setTextColor(resources.getColor(R.color.white))
            } else {
                button.setBackgroundResource(R.drawable.grey_option)
                button.setTextColor(resources.getColor(R.color.darkG))
            }
        }
    }

    private fun fetchPlants(filter: String) {
        val userId = auth.currentUser?.uid ?: return
        val plantsRef = database.child("users").child(userId).child("plants")
        plantsRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                plantList.clear()
                for (plantSnapshot in snapshot.children) {
                    val name = plantSnapshot.key ?: "Unknown"
                    val image = plantSnapshot.child("image").getValue(String::class.java) ?: "image"
                    val favorite = plantSnapshot.child("favorite").getValue(String::class.java) ?: "no"
                    val type = plantSnapshot.child("type").getValue(String::class.java) ?: "Unknown"
                    val isFavourited = favorite == "yes"
                    val imageUrl = plantSnapshot.child("image").getValue(String::class.java)
                    if ((filter == "Favorites" && !isFavourited) ||
                        (filter == "Indoor" && type != "Indoor") ||
                        (filter == "Outdoor" && type != "Outdoor")
                    ) {
                        continue
                    }
                    plantList.add(GridItem(name, imageUrl, isFavourited))
                }
                adapter.notifyDataSetChanged()
                checkIfEmpty()
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun checkIfEmpty() {
        val noPlantsCard = findViewById<CardView>(R.id.noPlantsCard)
        if (plantList.isEmpty()) {
            noPlantsCard.visibility = View.VISIBLE
            recyclerView.visibility = View.GONE
        } else {
            noPlantsCard.visibility = View.GONE
            recyclerView.visibility = View.VISIBLE
        }
    }

    private fun fetchPlantsBySearch(searchQuery: String) {
        val userId = auth.currentUser?.uid ?: return
        val plantsRef = database.child("users").child(userId).child("plants")
        plantsRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                plantList.clear()
                for (plantSnapshot in snapshot.children) {
                    var includePlant = false
                    if (plantSnapshot.key?.contains(searchQuery, ignoreCase = true) == true) {
                        includePlant = true
                    }
                    for (child in plantSnapshot.children) {
                        val value = child.getValue(Any::class.java)
                        if (value is String && value.contains(searchQuery, ignoreCase = true)) {
                            includePlant = true
                            break
                        }
                    }
                    if (!includePlant) continue
                    val name = plantSnapshot.key ?: "Unknown"
                    val favorite = plantSnapshot.child("favorite").getValue(String::class.java) ?: "no"
                    val isFavourited = favorite == "yes"
                    val imageUrl = plantSnapshot.child("image").getValue(String::class.java)
                    plantList.add(GridItem(name, imageUrl, isFavourited))
                }
                adapter.notifyDataSetChanged()
                checkIfEmpty()
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }
    override fun onBackPressed() {
        if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START)
        } else {
            super.onBackPressed()
        }
    }
}

class GridAdapter(
    private val items: List<GridItem>,
    private val database: DatabaseReference,
    private val auth: FirebaseAuth
) : RecyclerView.Adapter<GridAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val favoriteIcon: ImageView = view.findViewById(R.id.favoriteIcon)
        val image: ImageView = view.findViewById(R.id.itemImage)
        val text: TextView = view.findViewById(R.id.itemText)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.grid_item, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.favoriteIcon.setImageResource(if (item.isFavorited) R.drawable.heart else R.drawable.unheart)
        holder.favoriteIcon.setOnClickListener {
            val userId = auth.currentUser?.uid ?: return@setOnClickListener
            val plantRef = database.child("users").child(userId).child("plants").child(item.title)
            val newFavoriteState = if (item.isFavorited) "no" else "yes"
            plantRef.child("favorite").setValue(newFavoriteState)
            item.isFavorited = !item.isFavorited
            holder.favoriteIcon.setImageResource(if (item.isFavorited) R.drawable.heart else R.drawable.unheart)
        }
        holder.text.text = item.title
        holder.itemView.setOnClickListener {
            val context = holder.itemView.context
            Intent(context, PlantProfileActivity::class.java).apply {
                putExtra("PLANT_NAME", item.title)
                context.startActivity(this)
            }
        }
        Glide.with(holder.itemView.context)
            .load(item.imageRes)
            .placeholder(R.drawable.header)
            .error(R.drawable.login_page_image)
            .into(holder.image)
    }

    override fun getItemCount(): Int = items.size
}

data class GridItem(val title: String, val imageRes: String?, var isFavorited: Boolean = false)



