package com.ady.antisnoring.ui.detail

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.ady.antisnoring.R
import com.ady.antisnoring.databinding.FragmentDetailBinding
import com.ady.antisnoring.util.FormatUtil

class DetailFragment : Fragment() {

    private var _binding: FragmentDetailBinding? = null
    private val binding get() = _binding!!

    private val viewModel: DetailViewModel by viewModels()
    private val args: DetailFragmentArgs by navArgs()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.load(args.recordingId)

        viewModel.recording.observe(viewLifecycleOwner) { recording ->
            if (recording == null) {
                findNavController().popBackStack()
                return@observe
            }
            binding.textDetailName.text = recording.name
            binding.textDetailDate.text = getString(R.string.label_date) + ": " +
                    FormatUtil.formatDate(recording.createdAt)
            binding.textDetailDuration.text = getString(R.string.label_duration) + ": " +
                    FormatUtil.formatDuration(recording.durationMs)
            binding.textDetailFile.text = getString(R.string.label_file) + ": " + recording.filePath

            binding.btnPlay.setOnClickListener {
                viewModel.play(recording.filePath)
                binding.btnPlay.visibility = View.GONE
                binding.btnStopPlay.visibility = View.VISIBLE
            }

            binding.btnDelete.setOnClickListener {
                viewModel.deleteRecording(recording)
                findNavController().popBackStack()
            }

            binding.btnRename.setOnClickListener {
                showRenameDialog(recording.name) { newName ->
                    viewModel.renameRecording(recording, newName)
                }
            }
        }

        viewModel.fftData.observe(viewLifecycleOwner) { magnitudes ->
            binding.spectrumView.setData(magnitudes)
        }

        binding.btnStopPlay.setOnClickListener {
            viewModel.stopPlayback()
            binding.btnPlay.visibility = View.VISIBLE
            binding.btnStopPlay.visibility = View.GONE
        }
    }

    private fun showRenameDialog(currentName: String, onConfirm: (String) -> Unit) {
        val view = layoutInflater.inflate(R.layout.dialog_rename, null)
        val editText = view.findViewById<EditText>(R.id.edit_name)
        editText.setText(currentName)
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.dialog_rename_title)
            .setView(view)
            .setPositiveButton(R.string.dialog_ok) { _, _ ->
                val newName = editText.text.toString().trim()
                if (newName.isNotEmpty()) onConfirm(newName)
            }
            .setNegativeButton(R.string.dialog_cancel, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
