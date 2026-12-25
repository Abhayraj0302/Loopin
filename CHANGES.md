# Performance & Threading Refactor (LoopIn)

## Summary of Changes

This refactor ensures that blocking I/O and CPU-intensive work are moved off the main thread, improving UI responsiveness and preventing jank.

### 1. Dispatcher Abstraction
- Introduced `DispatcherProvider` interface and `DefaultDispatcherProvider` implementation.
- Added `DispatcherModule` (Hilt) to provide `DispatcherProvider` throughout the app.
- This allows for easy testing by swapping real dispatchers with `TestDispatcher`.

### 2. Repository Layer
- **`ChatRepositoryImpl`**:
    - Image compression (`compressImage`) moved to `Dispatchers.Default` (CPU-bound work).
    - Firestore snapshot mapping in `getChats`, `observeChat`, and `getMessages` offloaded to `Dispatchers.Default` using `flowOn`.
- **`UserRepositoryImpl`**:
    - Snapshot mapping in `observeUser` offloaded to `Dispatchers.Default`.

### 3. ViewModel Layer
- **`ChatDetailViewModel`**:
    - Refactored `sendImage` to take a `Uri`.
    - Image file reading (I/O) moved to `Dispatchers.IO` within the ViewModel.
    - Result handling moved back to `Dispatchers.Main` for UI state updates.
- **`ChatListViewModel`**:
    - Offloaded chat list filtering and sorting to `Dispatchers.Default` using `flowOn`.
- **General**: All ViewModels now inject `DispatcherProvider` for better testability.

### 4. Presentation Layer
- **`ChatDetailScreen`**:
    - Passing `Uri` to ViewModel instead of reading bytes on the main thread.
    - Used `remember` for `DateTimeUtils` formatting calls in `MessageBubble` and headers to avoid redundant work during recomposition.
- **`ChatListScreen`**:
    - Used `remember` for `DateTimeUtils` formatting in `ChatRow`.

### 5. Utilities
- **`DateTimeUtils`**:
    - Migrated from `SimpleDateFormat` (non-thread-safe, high allocation) to `java.time` APIs.
    - Enabled core library desugaring in `build.gradle.kts` to support `java.time` on API < 26.

### 6. Monitoring
- Enabled `StrictMode` in `LoopIn` (debug builds) to detect any accidental disk/network work on the main thread.

## Dispatcher Rationale
- **`Dispatchers.IO`**: Used for blocking I/O tasks like reading files from disk.
- **`Dispatchers.Default`**: Used for CPU-intensive tasks like bitmap compression, list sorting, and complex object mapping.
- **`Dispatchers.Main`**: Reserved for UI updates and light state management.
