package io.github.prop4n.cascade.home

import android.app.Activity
import android.os.Bundle
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import io.github.prop4n.cascade.apps.AppRepository

class HomeActivity : Activity() {

    private lateinit var repository: AppRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        repository = AppRepository(this)
        val adapter = AppListAdapter { entry -> repository.launch(entry) }

        val list = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(context)
            this.adapter = adapter
            clipToPadding = false
        }
        ViewCompat.setOnApplyWindowInsetsListener(list) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        setContentView(list)

        repository.addListener { adapter.submit(it) }
        repository.start()
    }

    override fun onDestroy() {
        repository.stop()
        super.onDestroy()
    }
}
