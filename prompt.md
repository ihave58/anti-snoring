**Prompt:**

Design and implement an Android application using the latest SDK that incorporates the following specifications:

1. **Architecture:**
    - Utilize a Model-View-ViewModel (MVVM) architecture to separate concerns between the UI and the business logic.
    - Implement a background service for audio recording that ensures functionality even when the app is not in the foreground.

2. **User Interface:**
    - Create a user-friendly interface that includes:
        - A main screen with buttons for "Record," "Pause," and "Resume" audio capturing.
        - A RecyclerView to display a list of all recorded audio files, including their names and timestamps.
        - A navigation component to transition to a details page for each audio recording.

3. **Audio Capturing:**
    - Implement functionality to capture audio from the device's microphone using the AudioRecord class.
    - Allow the user to pause and resume audio capturing through the UI, ensuring that the current recording state is accurately reflected in the interface.

4. **Audio File Management:**
    - Store recorded audio files in a designated directory with unique filenames.
    - Implement functionality to delete and rename audio recordings within the list.
    - Ensure that the list of recorded audio files is updated in real-time as the user makes changes (e.g., after deletion or renaming).

5. **Recording Details Page:**
    - Create a details page for each audio recording that displays:
        - Basic metadata (filename, duration, date recorded).
        - An FFT (Fast Fourier Transform) spectrum visualization of the audio recording using a suitable library for audio analysis.
        - Options for playback of the audio file and buttons for deletion and renaming.

6. **Permissions:**
    - Request and manage necessary permissions for microphone access and file storage in compliance with Android's permission model.

7. **Testing:**
    - Develop unit tests for key functionalities such as audio capturing, file management, and UI interactions to ensure reliability and performance.

8. **Documentation:**
    - Provide comprehensive documentation that includes setup instructions, code comments, and an overview of the application's features and architecture.

Make sure to adhere to best practices in Android development for performance, security, and user experience.