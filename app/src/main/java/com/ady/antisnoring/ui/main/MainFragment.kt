package com.ady.antisnoring.ui.main

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.ady.antisnoring.R
import com.ady.antisnoring.data.model.Recording
import com.ady.antisnoring.databinding.FragmentMainBinding
import com.ady.antisnoring.service.AudioRecordingService
import com.ady.antisnoring.service.AudioRecordingService.RecordingState
import com.ady.antisnoring.service.RecordingServiceConnection
import com.ady.antisnoring.util.PermissionUtil

class MainFragment : Fragment() {

    private var _binding: FragmentMainBinding? = null
    private val binding get() = _binding!!

    private val viewModel: MainViewModel by viewModels()
    private val serviceConnection = RecordingServiceConnection()
    private var recordingService: AudioRecordingService? = null

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startRecording()
    }

    private lateinit var adapter: RecordingAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMainBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = RecordingAdapter(
            onItemClick = { recording ->
                val action = MainFragmentDirections.actionMainToDetail(recording.id)
                findNavController().navigate(action)
            },
            onDelete = { recording -> viewModel.deleteRecording(recording) },
            onRename = { recording -> showRenameDialog(recording) }
        )

        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        viewModel.recordings.observe(viewLifecycleOwner) { list ->
            adapter.submitList(list)
            binding.emptyView.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
            binding.recyclerView.visibility = if (list.isEmpty()) View.GONE else View.VISIBLE
        }

        serviceConnection.onConnected = { service ->
            recordingService = service
            updateFabState(service.recordingState)
        }
        serviceConnection.onDisconnected = { recordingService = null }

        requireContext().bindService(
            Intent(requireContext(), AudioRecordingService::class.java),
            serviceConnection,
            0
        )

        binding.fabRecord.setOnClickListener { onRecordClicked() }
        binding.fabPause.setOnClickListener { sendServiceAction(AudioRecordingService.ACTION_PAUSE) }
        binding.fabResume.setOnClickListener { sendServiceAction(AudioRecordingService.ACTION_RESUME) }
        binding.fabStop.setOnClickListener { sendServiceAction(AudioRecordingService.ACTION_STOP) }
    }

    private fun onRecordClicked() {
        if (!PermissionUtil.hasRecordPermission(requireContext())) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else {
            startRecording()
        }
    }

    private fun startRecording() {
        val intent = Intent(requireContext(), AudioRecordingService::class.java).apply {
            action = AudioRecordingService.ACTION_START
        }
        requireContext().startForegroundService(intent)
        updateFabState(RecordingState.RECORDING)
    }

    private fun sendServiceAction(action: String) {
        val intent = Intent(requireContext(), AudioRecordingService::class.java).apply {
            this.action = action
        }
        requireContext().startService(intent)
        val newState = when (action) {
            AudioRecordingService.ACTION_PAUSE -> RecordingState.PAUSED
            AudioRecordingService.ACTION_RESUME -> RecordingState.RECORDING
            AudioRecordingService.ACTION_STOP -> RecordingState.IDLE
            else -> RecordingState.IDLE
        }
        updateFabState(newState)
    }

    private fun updateFabState(state: RecordingState) {
        binding.fabRecord.visibility = if (state == RecordingState.IDLE) View.VISIBLE else View.GONE
        binding.fabPause.visibility = if (state == RecordingState.RECORDING) View.VISIBLE else View.GONE
        binding.fabResume.visibility = if (state == RecordingState.PAUSED) View.VISIBLE else View.GONE
        binding.fabStop.visibility = if (state != RecordingState.IDLE) View.VISIBLE else View.GONE
    }

    private fun showRenameDialog(recording: Recording) {
        val view = layoutInflater.inflate(R.layout.dialog_rename, null)
        val editText = view.findViewById<EditText>(R.id.edit_name)
        editText.setText(recording.name)
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.dialog_rename_title)
            .setView(view)
            .setPositiveButton(R.string.dialog_ok) { _, _ ->
                val newName = editText.text.toString().trim()
                if (newName.isNotEmpty()) viewModel.renameRecording(recording, newName)
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        requireContext().unbindService(serviceConnection)
        _binding = null
    }
}
