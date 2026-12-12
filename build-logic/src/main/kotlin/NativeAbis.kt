import org.gradle.api.Project
import org.gradle.api.provider.Property

/** arm64-v8a: every phone/tablet target and the Apple-Silicon emulator. */
const val ABI_ARM64 = "arm64-v8a"

/** armeabi-v7a: 32-bit-userspace devices, notably Google TV boxes. */
const val ABI_ARMV7 = "armeabi-v7a"

/**
 * 64-bit x86, which no shipping device uses — it is what the Android emulator runs on an
 * x86_64 host.
 *
 * No app should package this: `arm64-v8a` covers every phone and tablet, and on Apple
 * Silicon the emulator is arm64 too. It exists so a native module can be *tested* in an
 * emulator on an x86_64 host, where the alternative is a full-system QEMU translation of an
 * arm64 image. Opt in per module through `rustNativeLib`'s `extraAbis`, and gate it on a
 * Gradle property so release builds never carry it.
 */
const val ABI_X86_64 = "x86_64"

/**
 * Per-app ABI opt-in, consumed by `common-conventions-app`. Apps stay arm64-only
 * unless they declare otherwise:
 *
 * ```
 * nativeAbis { armv7 = true }
 * ```
 */
interface NativeAbisExtension {
    /**
     * Also package [ABI_ARMV7]. Needed by apps that must run on 32-bit-userspace
     * devices: the onn 4K Streaming Box and most Google TV hardware report only
     * `armeabi-v7a,armeabi` in `ro.product.cpu.abilist`, so an arm64-only APK is
     * rejected at install with "Could not find build of variant which supports
     * density N and an ABI in armeabi-v7a, armeabi".
     *
     * Native (Rust) dependencies must opt in separately via `rustNativeLib`'s
     * `extraAbis`, since `abiFilters` only filters what was built - it cannot
     * conjure an .so for an ABI that was never cross-compiled.
     */
    val armv7: Property<Boolean>
}

/**
 * `-Pmodernapps.abis=armv7` (or `arm64,armv7`): build for only the ABIs named here.
 *
 * A full build carries every ABI an app opted into, which for a 32-bit device means
 * cross-compiling a 64-bit .so it can never load — the slowest part of a native build for
 * nothing. Naming the ABIs narrows both sides of it: `abiFilters` packages only these
 * directories, and `rustNativeLib` cross-compiles only these, so an armv7-only APK takes one
 * cargo build instead of two. Unset means "every ABI this module was set up for", which is
 * what every release build does.
 */
const val ABIS_PROPERTY = "modernapps.abis"

/** Spelled-out ABI names, so `armv7`, `armeabi-v7a` and `armv7a` all mean the same thing. */
private fun normalizeAbiToken(token: String): String = when (val name = token.trim().lowercase()) {
    "armv7", "armv7a", "armeabi", "armeabi-v7a" -> ABI_ARMV7
    "arm64", "arm64-v8a", "aarch64" -> ABI_ARM64
    "x86_64", "x86-64", "emulator" -> ABI_X86_64
    else -> name
}

/**
 * The ABIs `-Pmodernapps.abis=…` asks for, or null when the build takes every one it was set
 * up for. Read straight from providers so it stays configuration-cache safe.
 */
fun Project.requestedAbis(): List<String>? = providers.gradleProperty(ABIS_PROPERTY).orNull
    ?.split(',')
    ?.map(::normalizeAbiToken)
    ?.filter { it.isNotEmpty() }
    ?.distinct()
    ?.takeIf { it.isNotEmpty() }
