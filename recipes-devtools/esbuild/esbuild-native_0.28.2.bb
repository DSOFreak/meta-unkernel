SUMMARY = "Bundler for JavaScript and TypeScript"
HOMEPAGE = "https://esbuild.github.io/"
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://src/${GO_IMPORT}/LICENSE.md;md5=46b907b175628fe6d2a5258b252970fa"

GO_IMPORT = "github.com/evanw/esbuild"
GO_INSTALL = "${GO_IMPORT}/cmd/esbuild"

SRC_URI = " \
    git://${GO_IMPORT}.git;protocol=https;nobranch=1;destsuffix=${GO_SRCURI_DESTSUFFIX} \
    gomod://golang.org/x/sys;version=v0.0.0-20220715151400-c0bba94af5f8;sha256sum=3b180937216e93559f16b6076d09baf54a5707378f11b867b6eb914c56b09b91 \
"
SRCREV = "609683d892977362a0f99026cb74b96263d728a9"

inherit go-mod native

do_install() {
    install -d ${D}${bindir}
    install -m 0755 ${B}/bin/esbuild ${D}${bindir}/esbuild
}
