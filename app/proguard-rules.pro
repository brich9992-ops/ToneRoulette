# Keep the background worker and tile (referenced by name from the manifest / WorkManager)
-keep class com.shuffle.tones.ShuffleWorker { *; }
-keep class com.shuffle.tones.ShuffleTileService { *; }
