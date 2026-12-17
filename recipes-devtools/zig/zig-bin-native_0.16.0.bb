SUMMARY = "The Zig compiler (release binary)"
DESCRIPTION = "Zig is bootstrapped with its own LLVM build, so this recipe uses \
the statically linked binaries of the Zig project."
HOMEPAGE = "https://ziglang.org/"
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://LICENSE;md5=d934d7758eb646c9c6a2162d88427689"

ZIG_ARCH = "${BUILD_ARCH}"
SRC_URI = "https://ziglang.org/download/${PV}/zig-${ZIG_ARCH}-linux-${PV}.tar.xz;name=${ZIG_ARCH}"
SRC_URI[x86_64.sha256sum] = "70e49664a74374b48b51e6f3fdfbf437f6395d42509050588bd49abe52ba3d00"
SRC_URI[aarch64.sha256sum] = "ea4b09bfb22ec6f6c6ceac57ab63efb6b46e17ab08d21f69f3a48b38e1534f17"

S = "${UNPACKDIR}/zig-${ZIG_ARCH}-linux-${PV}"

inherit native

INHIBIT_SYSROOT_STRIP = "1"

do_configure[noexec] = "1"
do_compile[noexec] = "1"

do_install() {
    # zig finds its lib directory relative to the real path of the binary
    install -d ${D}${bindir} ${D}${libdir}/zig
    install -m 0755 ${S}/zig ${D}${libdir}/zig/zig
    cp -R --no-preserve=ownership ${S}/lib ${D}${libdir}/zig/lib
    ln -s ../lib/zig/zig ${D}${bindir}/zig
}
