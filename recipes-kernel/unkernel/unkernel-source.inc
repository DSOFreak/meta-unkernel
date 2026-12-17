# The unkernel sources, shared by the kernel and its linker so that both always
# use the same revision (v0.3.0-261211-8c60aa6). When updating, compare the pins
# in kernel/build.sh (LINUX_BASE, LLVM_TAG, BINARYEN_VERSION) and
# kernel/tools/env.sh (ZIG_VERSION) with the versions of the recipes.
HOMEPAGE = "https://unkernel.dev/"

UNKERNEL_URI = "git://github.com/pithings/unkernel.git;protocol=https;branch=main;name=unkernel;destsuffix=unkernel"
SRCREV_unkernel = "8c60aa603a3e57e385b2abc7217702faf9a6cf81"
SRCREV_FORMAT = "unkernel"

UNKERNEL_DIR = "${UNPACKDIR}/unkernel"
