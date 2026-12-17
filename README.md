# meta-unkernel

Yocto Project / OpenEmbedded BSP layer for [unkernel](https://github.com/pithings/unkernel):
Linux compiled to WebAssembly, which runs unmodified aarch64 programs in
browsers and Node.js. With the machine `unkernel`, any small image becomes one
HTML file that boots without a server.

Try it: <https://dsofreak.github.io/meta-mueller-embedded/>, built with
[meta-mueller-embedded](https://github.com/DSOFreak/meta-mueller-embedded).

This layer is not part of the unkernel project.

## Compatibility

| Branch    | Yocto release        | unkernel            | Linux |
|-----------|----------------------|---------------------|-------|
| `wrynose` | 6.0 "Wrynose" (LTS)  | `v0.3.0` (8c60aa6)  | 7.3.8 |

The only layer dependency is `meta` from
[openembedded-core](https://git.openembedded.org/openembedded-core), branch `wrynose`,
used with BitBake branch `2.18`. The build machine must be x86-64.

## Use

With kas, which needs only Podman and the
[`kas-container`](https://github.com/siemens/kas/blob/master/kas-container) script:

    git clone https://github.com/DSOFreak/meta-unkernel.git
    cd meta-unkernel
    export KAS_CONTAINER_ENGINE=podman
    kas-container build kas/unkernel.yml:kas/sstate-mirror.yml

In an existing build:

    bitbake-layers add-layer /path/to/meta-unkernel
    MACHINE=unkernel bitbake core-image-minimal

The first build compiles LLVM. The result is in `tmp/deploy/images/unkernel/`:

| File                            | Contents                                  |
|---------------------------------|-------------------------------------------|
| `core-image-minimal-unkernel.html` | Kernel, root file system and terminal  |
| `core-image-minimal-unkernel.ext4` | The root file system                   |
| `unkernel.wasm`                 | The kernel, lowered to 32-bit memory, for every engine |
| `unkernel64.wasm`               | The same with 64-bit memory               |
| `unkernel.config`               | Its configuration                         |

Open the HTML file in Chrome or Edge 137, Firefox 153, Safari 27, or newer.
Keep the image small: it is in the file, compressed, and in the browser's memory.

## The machine

- User space is aarch64 with the tune of `qemuarm64`, so packages are shared with
  that machine, also those of the public sstate cache. The kernel has a CPU
  emulator for it.
- `linux-unkernel` provides `virtual/kernel`. All drivers are built in. There are
  no loadable modules, device trees or bootloaders; recipes that build modules
  do not work.
- The console is `hvc0`, the disk `/dev/wda`. The HTML page gives the guest no
  network. Its disk keeps changes over a reboot of Linux, until the page is closed.

## The image type `html`

It embeds the `ext4` file system of the image. The machine switches it on;
elsewhere, add `IMAGE_CLASSES += "image_types_unkernel"`. Set these in an image
recipe or `local.conf`:

| Variable                | Default                           | Meaning              |
|-------------------------|-----------------------------------|----------------------|
| `UNKERNEL_HTML_TITLE`   | `${IMAGE_BASENAME}`               | Title of the page    |
| `UNKERNEL_HTML_MEMORY`  | `256`                             | Memory of the guest in MiB |
| `UNKERNEL_HTML_CMDLINE` | `console=hvc0 root=/dev/wda rw`   | Kernel command line  |
| `UNKERNEL_HTML_MODULES` |                                   | Page modules, see below |
| `UNKERNEL_HTML_HINT`    |                                   | Command to suggest while the pane of the modules is empty |

`unkernel-html --help` in `unkernel-html-native` is the same without BitBake.

## Kernel options and drivers

In a bbappend for `linux-unkernel`:

    # Options, as for other kernel recipes
    SRC_URI += "file://my-options.cfg"

    # Drivers to build in: a directory with sources, headers for include/linux,
    # Kconfig*, Makefile* and the options it needs in *.config
    SRC_URI += "git://example.com/my-driver.git;protocol=https;branch=main;name=my-driver;destsuffix=my-driver"
    SRCREV_my-driver = "..."
    UNKERNEL_EXTRA_DRIVERS += "my-driver"

The build stops if an option did not take effect. `UNKERNEL_VARIANTS = "up smp"`
also builds `unkernel-smp.wasm` for several CPUs, which the page does not use.

## Page modules

A driver can have a page side, connected by vsock. With at least one module, the
page has a second pane beside the terminal. A module `NAME` is a recipe
`NAME-native` that installs `${datadir}/unkernel-html/modules/NAME.ts`:

    export function attach(vm, pane) {
        // Called at each boot. vm is the machine of unkernel, with vm.vsock.
        // pane.background and pane.windows are empty elements that fill the pane.
    }

`recipes-dom/` in meta-mueller-embedded has examples, with
[/dev/dom](https://github.com/DSOFreak/linux-domio) and a
[snow globe](https://github.com/DSOFreak/dom-snowglobe).

## Recipes

| Recipe                 | Purpose                                              |
|------------------------|------------------------------------------------------|
| `linux-unkernel`       | The kernel                                           |
| `unkernel-html-native` | The page, and the command that fills it              |
| `unkernel-llvm-native` | clang and patched `wasm-ld`, apart from the toolchain of openembedded-core |
| `zig-bin-native`       | Zig release binary, builds the CPU emulator          |
| `binaryen-native`      | `wasm-opt`                                           |
| `esbuild-native`       | JavaScript bundler                                   |

To update unkernel, start with `recipes-kernel/unkernel/unkernel-source.inc`.

## Contributing

Send patches as pull requests against the `wrynose` branch:
<https://github.com/DSOFreak/meta-unkernel>

Maintainer: Lucien Müller ([@DSOFreak](https://github.com/DSOFreak))

## License

MIT, see [COPYING.MIT](COPYING.MIT). Software built by the recipes is covered by
the license stated in each recipe. The HTML files contain the Linux kernel
(GPL-2.0-only) and the packages of the image: who distributes one must offer the
sources of these.
