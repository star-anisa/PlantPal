package com.dama.plantpal

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.navigation.NavigationView

class HomePageActivity : AppCompatActivity() {

    private lateinit var adapter: GridAdapter
    private lateinit var drawerLayout: DrawerLayout
    private lateinit var menuIcon: ImageView
    private lateinit var navigationView: NavigationView


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home_page)


        drawerLayout = findViewById(R.id.drawer_layout)
        menuIcon = findViewById(R.id.imageView2)
        navigationView = findViewById(R.id.navigation_view)

        menuIcon.setOnClickListener {
            drawerLayout.openDrawer(GravityCompat.START)
        }

        findViewById<TextView>(R.id.addPlant).setOnClickListener {
            startActivity(Intent(this, PlantFormActivity::class.java))
            finish()
        }

        //Anisa plis add your ui here
        navigationView.setNavigationItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_guide -> {
                }
                R.id.nav_identify -> {
                }
                R.id.nav_instructions -> {
                }
                R.id.nav_disease -> {

                }
            }
            drawerLayout.closeDrawer(GravityCompat.START)
            true
        }

        val recyclerView = findViewById<RecyclerView>(R.id.gridRecyclerView)
        recyclerView.layoutManager = GridLayoutManager(this, 2)
        adapter = GridAdapter(getSampleData())
        recyclerView.adapter = adapter
    }

    private fun getSampleData(): List<GridItem> {
        return listOf(
            GridItem("Plant 1", R.drawable.header),
            GridItem("Plant 2", R.drawable.login_page_image)
        )
    }

    override fun onBackPressed() {
        if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START)
        } else {
            super.onBackPressed()
        }
    }
}

class GridAdapter(private val items: List<GridItem>) :
    RecyclerView.Adapter<GridAdapter.ViewHolder>() {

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
            item.isFavorited = !item.isFavorited
            holder.favoriteIcon.setImageResource(if (item.isFavorited) R.drawable.heart else R.drawable.unheart)
        }

        holder.text.text = item.title
        holder.image.setImageResource(item.imageRes)
    }

    override fun getItemCount(): Int = items.size
}

data class GridItem(val title: String, val imageRes: Int, var isFavorited: Boolean = false)

