package com.ae.apps.tripmeter.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.net.toUri
import com.ae.apps.lib.common.utils.DialogUtils
import com.ae.apps.tripmeter.R

class AboutActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_about)
        setSupportActionBar(findViewById<Toolbar>(R.id.toolbar))
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        findViewById<Button>(R.id.viewSourceCode).setOnClickListener {
            startActivity(Intent(Intent.ACTION_VIEW, getString(R.string.github_source_url).toUri()))
        }
        findViewById<Button>(R.id.viewLicense).setOnClickListener {
            DialogUtils.showMaterialInfoDialog(
                this,
                R.string.menu_license,
                R.string.str_license,
                android.R.string.ok
            )
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
