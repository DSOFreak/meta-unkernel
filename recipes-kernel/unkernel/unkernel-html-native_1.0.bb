SUMMARY = "Packs the unkernel Wasm kernel and a root file system into an HTML file"
DESCRIPTION = "The command unkernel-html and the page it fills: the JavaScript \
runtime of unkernel and a terminal. The image type html uses it."
LICENSE = "GPL-2.0-only & MIT"
LIC_FILES_CHKSUM = " \
    file://LICENSE;md5=59530bdf33659b29e73d4adb9f9f6552 \
    file://LICENSE-MIT;md5=7e49bcf097ab4ab35219c6cc3bbcac7a \
    file://${UNPACKDIR}/xterm/package/LICENSE;md5=a6f7d231a2745fd8aaa465e2dd7c7c04 \
    file://${UNPACKDIR}/addon-fit/package/LICENSE;md5=a3f4800475c9254c3fd6abcffbc62d61 \
"

require unkernel-source.inc

XTERM_VERSION = "6.0.0"
XTERM_FIT_VERSION = "0.11.0"
SRC_URI = " \
    ${UNKERNEL_URI} \
    https://registry.npmjs.org/@xterm/xterm/-/xterm-${XTERM_VERSION}.tgz;name=xterm;subdir=xterm \
    https://registry.npmjs.org/@xterm/addon-fit/-/addon-fit-${XTERM_FIT_VERSION}.tgz;name=fit;subdir=addon-fit \
    file://page.html \
    file://page.ts \
    file://splitter.ts \
    file://unkernel-html \
"
SRC_URI[xterm.sha256sum] = "908e66e04af6c8dc6b00dd3b54de088e2e81e5ed866284fd6c2fb3c2d1c7a3f6"
SRC_URI[fit.sha256sum] = "26003b4517a132b64e4ff228fd88a5fda3fff5e606c76093f6dcff772e9ecec0"

S = "${UNKERNEL_DIR}"

DEPENDS = "esbuild-native"
# unkernel-html runs esbuild
RDEPENDS:${PN} = "esbuild-native"

inherit native

do_configure[noexec] = "1"
do_compile[noexec] = "1"

do_install() {
    install -D -m 0755 ${UNPACKDIR}/unkernel-html ${D}${bindir}/unkernel-html

    data=${D}${datadir}/unkernel-html
    install -d $data
    install -m 0644 ${UNPACKDIR}/page.html ${UNPACKDIR}/page.ts ${UNPACKDIR}/splitter.ts $data/
    cp -r --no-preserve=ownership ${S}/js $data/unkernel
    install -m 0644 ${UNPACKDIR}/xterm/package/lib/xterm.mjs $data/
    install -m 0644 ${UNPACKDIR}/xterm/package/css/xterm.css $data/
    install -m 0644 ${UNPACKDIR}/addon-fit/package/lib/addon-fit.mjs $data/
}
