# kmpHttp Architecture

`kmpHttp` exposes a coroutine-based OkHttp-shaped API (`Request`, `Response`, `Headers`, `HttpUrl`, `Cookie`, `MediaType`, interceptors) for the Android app. On JVM/Android its public types are `actual typealias` declarations over `okhttp3.*`.

## Modules

- **`:kmpHttp:core`** — public API (`commonMain`) and JVM/Android `OkKmpHttpClient` implementation (`jvmMain`) wrapping `okhttp3.OkHttpClient`.
- **`:kmpHttp:json`** — a non-recursive, suspending `JsonReader(source: BufferedAsyncSource)` that stream-parses chunked input into `kotlinx.serialization` `JsonElement`s and can skip paths via `JsonStructFilter`. Consumes `:kmpCommon`'s `BufferedAsyncSource`.
- **`:kmpHttp:testing`** — shared HTTP test helpers (`jvmMain` / `commonMain`).

## Common Commands

```bash
./gradlew :kmpHttp:core:jvmTest :kmpHttp:json:jvmTest
```

## Key Abstractions (`commonMain`)

- **`AsyncInterceptor`** (`fun interface … { suspend fun intercept(chain): Response }`) + nested `Chain` — suspend analog of OkHttp's `Interceptor`/`Interceptor.Chain`, backed by `internal/AsyncChain.kt`.
- **`AsyncSource` / `BufferedAsyncSource`** (re-exported / migrated to `:kmpCommon`) — suspend Okio-buffered streaming abstraction.
