#!/usr/bin/env bash
# Builds libvs_omni.so for arm64-v8a and x86_64 from the pinned upstream source
# of ServeurpersoCom/omnivoice.cpp (see pins below). Requires Android NDK
# 27.1.12297006 + CMake 3.22.1 (ANDROID_HOME set).
set -euo pipefail
root="$(cd "$(dirname "$0")" && pwd)"
sdk="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
ndk="$sdk/ndk/27.1.12297006"
cmake="${CMAKE:-$sdk/cmake/3.22.1/bin/cmake}"
if [[ ! -f "$cmake" ]]; then cmake="$(command -v cmake)"; fi
ninja="${NINJA:-$sdk/cmake/3.22.1/bin/ninja}"
if [[ -f "$ninja" ]]; then
  gen_args=(-G Ninja -DCMAKE_MAKE_PROGRAM="$ninja")
else
  gen_args=(-G "Unix Makefiles")
fi
[[ -f "$ndk/build/cmake/android.toolchain.cmake" ]] || { echo 'Install Android NDK 27.1.12297006' >&2; exit 1; }

host_arch="$(uname -m)"
# The pinned r27b darwin zip ships the x86_64 toolchain; Apple Silicon hosts
# run it through Rosetta.
toolchain="$ndk/toolchains/llvm/prebuilt/darwin-x86_64"
[[ -d "$toolchain" ]] || { echo "NDK toolchain missing: $toolchain" >&2; exit 1; }

commit=040c8b344d8c670ce1475194751d119b5ef82c78
source_dir="$root/build/sources/omnivoice.cpp-$commit"
if [[ ! -d "$source_dir" ]]; then
  echo '>> Fetching pinned omnivoice.cpp source...'
  mkdir -p "$root/build/sources"
  archive="$root/build/sources/omnivoice.cpp.tar.gz"
  curl -fsSL -o "$archive" "https://codeload.github.com/ServeurpersoCom/omnivoice.cpp/tar.gz/$commit"
  tar -xzf "$archive" -C "$root/build/sources"
  # The upstream repo vendors ggml as a gitlink; fetch the pinned ggml archive.
  ggml_dir="$source_dir/ggml"
  if [[ ! -d "$ggml_dir" || -z "$(ls -A "$ggml_dir" 2>/dev/null)" ]]; then
    curl -fsSL -o "$root/build/sources/ggml.tar.gz" "https://codeload.github.com/ServeurpersoCom/ggml/tar.gz/d5152bf4348453068aa8de0d479caef40a613b9d"
    mkdir -p "$ggml_dir.extract"
    tar -xzf "$root/build/sources/ggml.tar.gz" -C "$ggml_dir.extract"
    mv "$ggml_dir.extract/ggml-d5152bf4348453068aa8de0d479caef40a613b9d" "$ggml_dir"
    rm -rf "$ggml_dir.extract"
  fi
  cat > "$source_dir/tools/version.cmake" <<'CPP'
file(WRITE "${OUTPUT}" "#pragma once\n#define OMNIVOICE_VERSION \"040c8b344d8c670ce1475194751d119b5ef82c78\"\n")
CPP
fi

for abi in arm64-v8a x86_64; do
  common=("${gen_args[@]}" -DCMAKE_TOOLCHAIN_FILE="$ndk/build/cmake/android.toolchain.cmake" -DANDROID_ABI="$abi" -DANDROID_PLATFORM=android-29 -DANDROID_STL=c++_shared -DCMAKE_BUILD_TYPE=Release -DCMAKE_POSITION_INDEPENDENT_CODE=ON -DBUILD_SHARED_LIBS=OFF -DGGML_NATIVE=OFF -DGGML_OPENMP=OFF -DGGML_LLAMAFILE=OFF -DGGML_CPU_KLEIDIAI=OFF -DGGML_METAL=OFF -DGGML_BLAS=OFF -DCMAKE_SHARED_LINKER_FLAGS=-Wl,-z,max-page-size=16384)
  echo ">>> omnivoice-core ($abi)"
  "$cmake" -S "$source_dir" -B "$root/build/omni-$abi" "${common[@]}" -DOMNIVOICE_SHARED=OFF
  "$cmake" --build "$root/build/omni-$abi" --target omnivoice-core -j 4
  echo ">>> vs_omni ($abi)"
  "$cmake" -S "$root" -B "$root/build/jni-$abi" "${common[@]}" \
    -DOMNI_SOURCE="$source_dir" -DOMNI_BUILD="$root/build/omni-$abi"
  "$cmake" --build "$root/build/jni-$abi" -j 4
  app_jni="$root/../../app/src/main/jniLibs/$abi"
  mkdir -p "$app_jni"
  cp "$root/build/jni-$abi/libvs_omni.so" "$app_jni/libvs_omni.so"
  libdir="$toolchain/sysroot/usr/lib/$([[ "$abi" == arm64-v8a ]] && echo aarch64-linux-android || echo x86_64-linux-android)"
  cp "$libdir/libc++_shared.so" "$app_jni/libc++_shared.so"
done
echo 'Done. See app/src/main/jniLibs/<abi>/{libvs_omni.so,libc++_shared.so}'
