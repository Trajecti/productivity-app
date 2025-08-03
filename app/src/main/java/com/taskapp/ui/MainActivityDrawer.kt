package com.taskapp.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.fragment.app.Fragment
import com.google.android.material.navigation.NavigationView
import com.taskapp.R
import com.taskapp.alarms.AlarmScheduler

class MainActivityDrawer : AppCompatActivity(), NavigationView.OnNavigationItemSelectedListener {

    private lateinit var drawer: DrawerLayout
    private lateinit var alarmScheduler: AlarmScheduler
    
    companion object {
        private const val NOTIFICATION_PERMISSION_REQUEST = 1001
        private const val TAG = "MainActivityDrawer"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main_drawer)

        val toolbar: Toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)

        drawer = findViewById(R.id.drawer_layout)
        val navigationView: NavigationView = findViewById(R.id.nav_view)
        navigationView.setNavigationItemSelectedListener(this)

        val toggle = ActionBarDrawerToggle(
            this, drawer, toolbar,
            R.string.navigation_drawer_open,
            R.string.navigation_drawer_close
        )
        drawer.addDrawerListener(toggle)
        toggle.syncState()

        alarmScheduler = AlarmScheduler(this)

        // Load default fragment (Tasks) if no saved instance
        if (savedInstanceState == null) {
            // Check if we should open recurring alarms directly
            val openRecurringAlarms = intent.getBooleanExtra("open_recurring_alarms", false)
            
            if (openRecurringAlarms) {
                supportFragmentManager.beginTransaction()
                    .replace(R.id.fragment_container, RecurringAlarmsFragment.newInstance())
                    .commit()
                navigationView.setCheckedItem(R.id.nav_recurring_alarms)
                supportActionBar?.title = "Recurring Alarms"
            } else {
                supportFragmentManager.beginTransaction()
                    .replace(R.id.fragment_container, TasksFragment.newInstance())
                    .commit()
                navigationView.setCheckedItem(R.id.nav_tasks)
                supportActionBar?.title = "Tasks"
            }
        }

        checkPermissions()
    }

    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        var fragment: Fragment? = null
        var title = ""

        when (item.itemId) {
            R.id.nav_tasks -> {
                fragment = TasksFragment.newInstance()
                title = "Tasks"
            }
            R.id.nav_recurring_alarms -> {
                fragment = RecurringAlarmsFragment.newInstance()
                title = "Recurring Alarms"
            }
            R.id.nav_test_alarm -> {
                testAlarmSound()
                drawer.closeDrawer(GravityCompat.START)
                return true
            }
        }

        fragment?.let {
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, it)
                .commit()
            supportActionBar?.title = title
        }

        drawer.closeDrawer(GravityCompat.START)
        return true
    }

    private fun testAlarmSound() {
        // Get the current fragment and test alarm if it's TasksFragment
        val currentFragment = supportFragmentManager.findFragmentById(R.id.fragment_container)
        if (currentFragment is TasksFragment) {
            currentFragment.testAlarmSound()
        } else {
            // Fallback: show a toast
            Toast.makeText(this, "Switch to Tasks tab to test alarm sound", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onBackPressed() {
        if (drawer.isDrawerOpen(GravityCompat.START)) {
            drawer.closeDrawer(GravityCompat.START)
        } else {
            super.onBackPressed()
        }
    }

    private fun checkPermissions() {
        // Check notification permission (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) 
                != PackageManager.PERMISSION_GRANTED) {
                
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    NOTIFICATION_PERMISSION_REQUEST
                )
            }
        }
        
        // Check exact alarm permission (Android 12+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmScheduler.canScheduleExactAlarms()) {
                Toast.makeText(this, "⚠️ Exact alarm permission needed for precise alarms", Toast.LENGTH_LONG).show()
                Log.w(TAG, "Exact alarm permission not granted")
            } else {
                Log.d(TAG, "Exact alarm permission granted")
            }
        }
        
        Log.d(TAG, "Permissions checked - Notifications: ${hasNotificationPermission()}")
    }
    
    private fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            true // Permission not required on older versions
        }
    }
    
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        
        when (requestCode) {
            NOTIFICATION_PERMISSION_REQUEST -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(this, "✅ Notification permission granted", Toast.LENGTH_SHORT).show()
                    Log.d(TAG, "Notification permission granted")
                } else {
                    Toast.makeText(this, "❌ Notification permission denied - alarms won't show", Toast.LENGTH_LONG).show()
                    Log.w(TAG, "Notification permission denied")
                }
            }
        }
    }
}