SUMMARY = "Binaryen's wasm-opt, an optimizer for WebAssembly modules"
HOMEPAGE = "https://github.com/WebAssembly/binaryen"
LICENSE = "Apache-2.0"
LIC_FILES_CHKSUM = "file://LICENSE;md5=05d0d46dac54122fe5d835918f47428f"

SRC_URI = "git://github.com/WebAssembly/binaryen.git;protocol=https;nobranch=1"
SRCREV = "fba5005a132d85d578be5bd010e0487ed8e2ce3e"

inherit cmake python3native native

EXTRA_OECMAKE = " \
    -DCMAKE_BUILD_TYPE=Release \
    -DBUILD_SHARED_LIBS=OFF \
    -DBUILD_TESTS=OFF \
    -DENABLE_WERROR=OFF \
"
OECMAKE_TARGET_COMPILE = "wasm-opt"

do_install() {
    install -d ${D}${bindir}
    install -m 0755 ${B}/bin/wasm-opt ${D}${bindir}/wasm-opt
}
