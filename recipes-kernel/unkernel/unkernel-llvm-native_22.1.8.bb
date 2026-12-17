SUMMARY = "clang and patched wasm-ld for building the unkernel Wasm kernel"
DESCRIPTION = "LLVM with only the WebAssembly backend. wasm-ld carries unkernel's \
patches for GNU ld style linker scripts. It is installed in a directory of its \
own, so it does not affect the toolchain of openembedded-core."
LICENSE = "Apache-2.0-with-LLVM-exception"
LIC_FILES_CHKSUM = "file://llvm/LICENSE.TXT;md5=8a15a0759ef07f2682d2ba4b893c9afe"

require unkernel-source.inc

SRC_URI = " \
    https://github.com/llvm/llvm-project/releases/download/llvmorg-${PV}/llvm-project-${PV}.src.tar.xz;name=llvm \
    ${UNKERNEL_URI} \
"
SRC_URI[llvm.sha256sum] = "922f1817a0df7b1489272d18134ee0087a8b068828f87ac63b9861b1a9965888"

S = "${UNPACKDIR}/llvm-project-${PV}.src"

inherit cmake python3native native

OECMAKE_SOURCEPATH = "${S}/llvm"

# Keep it out of PATH and away from the files of clang-native and lld-native
UNKERNEL_LLVM_PREFIX = "${libdir}/unkernel-llvm"

LLVM_COMPONENTS = "clang;clang-resource-headers;lld;llvm-ar;llvm-nm;llvm-objcopy;llvm-objdump;llvm-ranlib;llvm-readelf;llvm-strip"

EXTRA_OECMAKE = " \
    -DCMAKE_BUILD_TYPE=Release \
    -DCMAKE_INSTALL_PREFIX=${UNKERNEL_LLVM_PREFIX} \
    -DCMAKE_INSTALL_BINDIR=bin \
    -DCMAKE_INSTALL_LIBDIR=lib \
    -DLLVM_ENABLE_PROJECTS='clang;lld' \
    -DLLVM_TARGETS_TO_BUILD=WebAssembly \
    -DLLVM_DISTRIBUTION_COMPONENTS='${LLVM_COMPONENTS}' \
    -DLLVM_APPEND_VC_REV=OFF \
    -DLLVM_ENABLE_BINDINGS=OFF \
    -DLLVM_ENABLE_LIBEDIT=OFF \
    -DLLVM_ENABLE_LIBXML2=OFF \
    -DLLVM_ENABLE_ZLIB=OFF \
    -DLLVM_ENABLE_ZSTD=OFF \
    -DLLVM_INCLUDE_BENCHMARKS=OFF \
    -DLLVM_INCLUDE_EXAMPLES=OFF \
    -DLLVM_INCLUDE_TESTS=OFF \
    -DLLVM_PARALLEL_LINK_JOBS=2 \
    -DCLANG_ENABLE_ARCMT=OFF \
    -DCLANG_ENABLE_STATIC_ANALYZER=OFF \
"
OECMAKE_TARGET_COMPILE = "distribution"
OECMAKE_TARGET_INSTALL = "install-distribution"

apply_unkernel_patches() {
    cd ${S}
    for p in ${UNKERNEL_DIR}/kernel/patches/llvm/*.patch; do
        bbnote "Applying $(basename $p)"
        patch -p1 --forward --fuzz=0 < $p || bbfatal "$(basename $p) does not apply"
    done
}
do_patch[postfuncs] += "apply_unkernel_patches"

# Without the host's backend clang has no usable default target, but Kbuild
# queries the compiler version without --target. An explicit --target wins.
do_install:append() {
    echo "--target=wasm64-unknown-unknown" > ${D}${UNKERNEL_LLVM_PREFIX}/bin/clang.cfg
}
