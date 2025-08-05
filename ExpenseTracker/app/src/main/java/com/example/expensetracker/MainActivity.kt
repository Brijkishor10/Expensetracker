// MainActivity.kt
package com.example.expensetracker

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.setupActionBarWithNavController
import androidx.navigation.ui.setupWithNavController
import com.example.expensetracker.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var navController: NavController
    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)

        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navController = navHostFragment.navController

        // Define which top-level destinations do NOT show an Up button.
        // The startDestination is now groupListFragment
        val appBarConfiguration = AppBarConfiguration(
            setOf(
                R.id.groupListFragment // This is now the main start destination
                // R.id.expenseListFragment, // Removed as it's now group-specific
                // R.id.balanceFragment // Removed as it's now group-specific
            )
        )
        setupActionBarWithNavController(navController, appBarConfiguration)

        // The bottom navigation bar will now be connected to GroupList, ExpenseList (for a group), and Balance (for a group).
        // If you still want bottom nav, the items should reflect the new top-level destinations.
        // For this refactor, we're simplifying bottom nav to focus on the group list as home.
        // If you desire bottom nav, reconsider what its top-level destinations would be.
        // For now, removing direct setupWithNavController for bottomNav, as the home is GroupListFragment.
        // binding.bottomNav.setupWithNavController(navController)
    }

    override fun onSupportNavigateUp(): Boolean {
        return navController.navigateUp() || super.onSupportNavigateUp()
    }
}