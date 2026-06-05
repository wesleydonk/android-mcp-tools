package dev.wesleydonk.mcp.sample

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import dev.wesleydonk.mcp.sample.databinding.ActivityMainBinding
import dev.wesleydonk.mcp.server.McpServerConfig

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.portText.text = getString(R.string.port_info, McpServerConfig.DEFAULT_PORT)
    }
}
