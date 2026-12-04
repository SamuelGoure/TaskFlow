package com.estiam.taskflow

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.core.view.isVisible
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.navigateUp
import androidx.navigation.ui.setupActionBarWithNavController
import androidx.navigation.ui.setupWithNavController
import com.estiam.taskflow.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var appBarConfiguration: AppBarConfiguration
    private var bottomNavAllowed = true
    private var keyboardVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        applyWindowInsets()

        val navHost = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHost.navController

        // The three bottom-navigation screens are top-level destinations (no "up" arrow).
        appBarConfiguration = AppBarConfiguration(
            setOf(R.id.taskListFragment, R.id.categoriesFragment, R.id.settingsFragment)
        )
        setupActionBarWithNavController(navController, appBarConfiguration)
        binding.bottomNavigation.setupWithNavController(navController)

        navController.addOnDestinationChangedListener { _, destination, _ ->
            bottomNavAllowed = destination.id != R.id.taskEditFragment
            updateBottomNavVisibility()
            ViewCompat.requestApplyInsets(binding.root)
        }
    }

    /**
     * Android 15 (targetSdk 35) draws the app edge-to-edge: the toolbar is padded below the status bar,
     * and the content is lifted above the keyboard. BottomNavigationView pads itself for the navigation bar.
     */
    private fun applyWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.toolbar) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            view.updatePadding(top = bars.top, left = bars.left, right = bars.right)
            insets
        }
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            val nav = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            keyboardVisible = insets.isVisible(WindowInsetsCompat.Type.ime())
            // Bug fixed: BottomNavigationView adds the keyboard height to its own bottom padding,
            // which left a big empty block above the keyboard. We hide it while the keyboard is open.
            updateBottomNavVisibility()
            // Keyboard open: lift the content above it. Edit screen (no bottom bar): keep clear of the gesture bar.
            view.updatePadding(bottom = if (keyboardVisible) ime.bottom else if (!bottomNavAllowed) nav.bottom else 0)
            insets
        }
    }

    private fun updateBottomNavVisibility() {
        binding.bottomNavigation.isVisible = bottomNavAllowed && !keyboardVisible
    }

    override fun onSupportNavigateUp(): Boolean {
        val navController = (supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment).navController
        return navController.navigateUp(appBarConfiguration) || super.onSupportNavigateUp()
    }
}
