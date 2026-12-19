# device_kernarium_andarium

Android 17 (`android-17.0.0_r1`) device tree for building **MikuUI (Cinderella)** to run inside the **Andarium / Kernarium** User-mode Linux virtual machine runtime on Apple platforms (iOS / macOS).

## Origin

- **Upstream project**: [imxieyi/Kernarium](https://github.com/imxieyi/Kernarium)
- **Original device tree path**: `android/lineage-24/overlay/` (originally targeting LineageOS 24 / `lineage_andarium`)
- **Imported upstream commit**: `25a7873` (`Merge pull request #138 from imxieyi/andarium/arabic-localization`)
- **Target directory in Android source tree**: `device/kernarium/andarium`

The original `lineage_andarium.mk` is kept for reference alongside the MikuUI product definition `miku_andarium.mk`.

## MikuUI Adaptation Changes

Compared to the imported `android/lineage-24/overlay/` tree, this repository applies the following adaptations:

1. **MikuUI product target** (`miku_andarium.mk`, `AndroidProducts.mk`):
   - Inherits `vendor/miku/build/product/miku_product_tab.mk` instead of `vendor/lineage/config/common_full_tablet_wifionly.mk`.
   - Registers `miku_andarium-cp2a-userdebug` and `miku_andarium-cp2a-user`.
   - Sets `TARGET_DISABLE_EPPE := true` and drops the LineageOS-only `init.lineage-updater.rc` exclusion.
   - Temporarily removes `TalkBack` and `eSpeakNG` (which require external source materialization).
2. **Artifact path requirements** (`miku_andarium.mk`):
   - Allows MikuUI's system fonts (`Arvo-*.ttf`), `system/etc/init/init.miku.performance_mode.rc`, and MikuUI system properties (`ro.miku.*`, `dalvik.vm.systemuicompilerfilter`, `debug.sf.enable_transaction_tracing`, `persist.sys.strictmode.disable`).
3. **External kernel handling** (`BoardConfig.mk`):
   - Sets `TARGET_NO_KERNEL := true` to skip `vendor/miku/build/tasks/kernel.mk` (Andarium supplies the mainline `6.18` UML ELF kernel externally).
4. **Recovery compatibility** (`recovery/recovery_ui.cpp`):
   - Uses `PreRecovery()` instead of LineageOS's `InitDevice()` to match MikuUI's AOSP-based `bootable/recovery`.

## Device Architecture Overview

- **Base**: `device/google/cuttlefish/vsoc_arm64_pgagnostic` (overridden to **4 KiB** pages via `TARGET_BOOTS_16K :=`)
- **ABIs**: `arm64-v8a` (`armv8-2a-dotprod`, `cortex-a53`) with `armeabi-v7a` / `armeabi` 32-bit app support (`zygote64_32`)
- **Partitions**: Static GPT system disk with 7 partitions — kernelless boot image v4 (`init_boot`, `recovery`) + 5 read-only compressed EROFS partitions (`system`, `product`, `system_ext`, `vendor`, `odm`); no `super`, no A/B, no AVB
- **Graphics**: Mesa Venus (Vulkan 1.4) + Virgl (GLES 3.2) via `external/mesa3d-venus` and `gralloc.minigbm`
- **Virtual HALs (all built from source in this tree)**: `bluetooth/`, `camera/`, `gnss/`, `thermal/`, `vibrator/`, `sensors/`, `gamepad/`, `clipboard/`, `input/`

## Required External Sources & Patches

In addition to this device tree, a reproducible build requires the following components from [imxieyi/Kernarium](https://github.com/imxieyi/Kernarium):

### 1. `external/mesa3d-venus` (Required)

Provides `vulkan.virtio`, `libEGL_kernarium`, `libGLESv1_CM_kernarium`, and `libGLESv2_kernarium`.

- **Upstream**: `https://gitlab.freedesktop.org/mesa/mesa.git` (`mesa-26.3.1`, commit `fec8830e9c94b1d67f3d8469467d5529fb2978cd`)
- **Patch series**:
  1. `tools/rootfs/vulkan/patches/mesa` (expected tree: `420f4cbf20b32c17ecf7f69569ac308e244eccc3`)
  2. `android/lineage-24/third_party/mesa-venus/series` (expected final tree: `ce981ec4f4f947346e62b6ac1da75f28ff70f744`)
- Exact metadata is defined in `android/lineage-24/third_party/mesa-venus/metadata.env`.

### 2. Upstream Repository Patch Series (`p0001`–`p0037`)

Located in `android/lineage-24/patches/projects.tsv` and `android/lineage-24/patches/projects/`.

**Applied cleanly on MikuUI (Android 17) — 22 repos:**

- `p0001` `device/google/cuttlefish` (7/7) — fixed UBD partitions, built-in UML kernel init, omit unsupported HALs, disable userdata quotas, keep `ro.adb.secure`, on-demand 32-bit zygote
- `p0005` `hardware/interfaces` (9/9)
- `p0006` `system/memory/libmeminfo` (1/1)
- `p0008` `packages/modules/Virtualization` (1/1)
- `p0009` `packages/apps/Settings` (2/2)
- `p0012` `packages/providers/DownloadProvider` (1/1)
- `p0014` `external/minigbm` (15/15)
- `p0017` `external/drm_hwcomposer` (1/1)
- `p0019` `packages/providers/MediaProvider` (1/1)
- `p0023` `external/erofs-utils` (1/1)
- `p0024` `packages/apps/SecureElement` (1/1)
- `p0027` `system/memory/lmkd` (1/1)
- `p0028` `frameworks/av` (2/2)
- `p0029` `packages/modules/NetworkStack` (1/1)
- `p0030` `hardware/google/camera` (9/9)
- `p0031` `packages/apps/Aperture` (3/3)
- `p0032` `system/netd` (1/1)
- `p0033` `frameworks/opt/net/wifi` (1/1)
- `p0034` `packages/providers/TelephonyProvider` (1/1)
- `p0035` `external/scudo` (1/1)
- `p0036` `bionic` (1/1) — allow 32-bit `getdents` in app seccomp allowlist
- `p0037` `system/core` (1/1) — leave secondary zygote of `zygote64_32` for `system_server`

**Partially applied / manually adapted for MikuUI:**

- `p0002` `build/make` (4/5) — skip `build-never-fetch-device-trees-from-lunch.patch` (LineageOS `roomservice.py`); keep `BOARD_DEX2OAT_TARGET_INSTRUCTION_SET_FEATURES` and the other 3 patches
- `p0013` `external/zstd` — manually add `//external/mesa3d-venus:__subpackages__` and `//external/erofs-utils:__subpackages__` to `libzstd` visibility in `Android.bp`
- `p0011` `packages/modules/adb` (4/7) — in `daemon/auth.cpp`, avoid `-Werror,-Wexit-time-destructors` by changing `static const std::string host_key = ...` to `static const std::string& host_key = *new std::string(...)`
- `p0007` `frameworks/base` (7/32) — includes the first 6 clean patches plus `TTS-Scope-stop-and-terminal-dispatch-to-the-synthesis-request.patch` (required by `KernariumSpeech`)
- `p0020` `system/sepolicy` (1/3) — applied `sepolicy-label-ro.lmk.gpu_reclaim-like-lmkd-s-other-settings.patch` (skipped 2 LineageOS SD-card/mediaprovider reverts)
- `p0022` `frameworks/native` (3/4) — skipped `input-keep-virtual-keyboards-orientation-unaware.patch`
- `p0010` `packages/apps/Launcher3` (3/5)
- `p0003` `packages/modules/Connectivity` (1/2)

**Skipped / missing in MikuUI:**

- `p0016` `bootable/recovery` (0/2) — optional touch/density recovery UI tweaks
- `p0018` `external/v4l2_codec2` (0/28) — optional codec adjustments (branch differs from LineageOS)
- `p0021` `device/lineage/sepolicy` — not present in MikuUI
- `p0025` `packages/apps/LineageParts` — not present in MikuUI
- `p0026` `packages/apps/SetupWizard` — not present in MikuUI

### 3. Optional Accessibility Sources

If you want `TalkBack` and `eSpeakNG`, materialize `external/talkback` and `external/espeak-ng` (with `libsonic`) according to `android/lineage-24/third_party/accessibility/metadata.env` and re-enable them in `miku_andarium.mk`.

## Building

1. Place this repository at `device/kernarium/andarium` inside your MikuUI (Android 17) source tree.
2. Materialize `external/mesa3d-venus` and apply the patches listed above.
3. Configure and build the 7 partition images:

```bash
source build/envsetup.sh
lunch miku_andarium-cp2a-userdebug
m -j$(nproc) systemimage systemextimage productimage vendorimage odmimage initbootimage recoveryimage
```

### Portrait status bar on phones

In whole-screen mode, KernariumEdges mirrors the space above a floating cutout below it.
Android 17 SystemBarUtils reads `status_bar_height_default`. The helper sets this and
`status_bar_height_portrait` for the `port` configuration only. A 28–101 px island
on an 804×1748 display yields a 129 px bar. The cutout and touch coordinates stay unchanged.
The helper checks the resolved default height when reusing an overlay after an upgrade.

This change ships in `system_ext` through `KernariumEdges.apk`. It needs no framework patch.
On a rebuilt guest, check the portrait value with `cmd overlay lookup android android:dimen/status_bar_height_default`
and verify icon alignment after rotating to landscape and back.

To run the geometry and upgrade regression test from this repository with a JDK and Bash:

```bash
classes=$(mktemp -d)
javac -d "$classes" edges/src/android/kernarium/edges/Edges{Request,Shape,Verifier}.java edges/tests/IslandBarTest.java
java -cp "$classes" android.kernarium.edges.IslandBarTest
```

## Packaging Static GPT `system.img` & `partition-layout.json`

After building, compose the UML `init_boot.img` (stripping `modprobe` / `snapuserd*` and adding `config/fstab.uml` at `first_stage_ramdisk/system/etc/fstab.uml`) and assemble the static GPT disk using Kernarium's `android/lineage-24/tools/ubd-disk.py`:

```bash
KROOT=/path/to/Kernarium/android/lineage-24
MOUT=out/target/product/andarium
OUTDIR=/path/to/output

"$KROOT/tools/ubd-disk.py" assemble \
    --policy "$KROOT/support/image/disk-policy.json" \
    --images-dir "$MOUT" \
    --image "init_boot=/path/to/composed_init_boot.img" \
    --output-dir "$OUTDIR"

"$KROOT/tools/ubd-disk.py" verify \
    --layout "$OUTDIR/partition-layout.json" \
    --disk "$OUTDIR/system.img" \
    --hash
```

The resulting `system.img` and `partition-layout.json` are paired with Kernarium's separately built `android-6.18` UML kernel artifact to boot inside Andarium.

## License

Licensed under the [Apache License, Version 2.0](LICENSE) (`Apache-2.0`), matching the SPDX headers in the imported `android/lineage-24/overlay/` files from [imxieyi/Kernarium](https://github.com/imxieyi/Kernarium).
