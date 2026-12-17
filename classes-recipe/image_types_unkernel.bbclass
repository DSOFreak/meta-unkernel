# SPDX-License-Identifier: MIT
#
# The image type "html": the Wasm kernel, the ext4 file system of the image and
# a terminal in one HTML file that runs in a browser without a server.

# Title of the page
UNKERNEL_HTML_TITLE ?= "${IMAGE_BASENAME}"
# Memory of the guest in MiB
UNKERNEL_HTML_MEMORY ?= "256"
# Command line of the kernel
UNKERNEL_HTML_CMDLINE ?= "console=hvc0 root=/dev/wda rw"
# Page side of drivers that draw into the page. A recipe NAME-native installs
# each as ${datadir}/unkernel-html/modules/NAME.ts
UNKERNEL_HTML_MODULES ?= ""
# A command to suggest while the pane of these modules is empty
UNKERNEL_HTML_HINT ?= ""

IMAGE_TYPES += "html"
IMAGE_TYPEDEP:html = "ext4"

do_image_html[depends] += " \
    unkernel-html-native:do_populate_sysroot \
    virtual/kernel:do_deploy \
    ${@' '.join(m + '-native:do_populate_sysroot' for m in d.getVar('UNKERNEL_HTML_MODULES').split())} \
"

IMAGE_CMD:html () {
    unkernel-html \
        --title "${UNKERNEL_HTML_TITLE}" \
        --memory ${UNKERNEL_HTML_MEMORY} \
        --cmdline "${UNKERNEL_HTML_CMDLINE}" \
        --hint "${UNKERNEL_HTML_HINT}" \
        --modules "${UNKERNEL_HTML_MODULES}" \
        ${DEPLOY_DIR_IMAGE}/unkernel.wasm \
        ${IMGDEPLOYDIR}/${IMAGE_NAME}.ext4 \
        ${IMGDEPLOYDIR}/${IMAGE_NAME}.html
}
