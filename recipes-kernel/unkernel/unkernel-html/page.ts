// SPDX-License-Identifier: MIT
// Boots the kernel and the disk embedded in the page and connects the guest's
// console to a terminal. Page modules, the page side of drivers in the guest,
// draw into a second pane, the IO-DOM.
import { createKernelOn } from "unkernel/core/create-kernel.ts";
import { checkSupport } from "unkernel/core/support.ts";
import { webPlatform } from "unkernel/web/platform.ts";
import { Terminal } from "xterm";
import { FitAddon } from "xterm-fit";
import { setUpSplitter } from "./splitter.ts";

type Machine = Awaited<ReturnType<typeof createKernelOn>>;

/** Where a page module draws: both fill the pane, the windows are on top. */
export interface Pane {
	background: HTMLElement;
	windows: HTMLElement;
}

/** A page module, see the README. */
export interface PageModule {
	/** Called at each boot, with an empty pane. */
	attach(vm: Machine, pane: Pane): void;
}

const $ = (id: string) => document.getElementById(id)!;
const config: { memoryMiB: number; cmdline: string; hint: string } = JSON.parse($("config").textContent!);
let modules: PageModule[] = [];

function showIoDom() {
	if (config.hint) {
		$("hint").querySelector("kbd")!.textContent = config.hint;
		$("hint").hidden = false;
	}
	$("splitter").hidden = false;
	$("io-dom").hidden = false;
	document.querySelector("main")!.classList.remove("terminal-only");
	setUpSplitter(document.querySelector("main")!, $("splitter"));
}

// ---------------------------------------------------------------------------
// Terminal

/** A colour or font of the page's palette (page.html). */
const palette = (name: string) => getComputedStyle(document.documentElement).getPropertyValue(`--io-${name}`).trim();

const term = new Terminal({
	cursorBlink: !matchMedia("(prefers-reduced-motion: reduce)").matches,
	fontFamily: palette("mono"),
	fontSize: innerWidth < 700 ? 12 : 14,
	lineHeight: 1.2,
	scrollback: 5000,
	theme: {
		background: palette("ground"),
		foreground: palette("ink"),
		cursor: palette("accent"),
		cursorAccent: palette("ground"),
		selectionBackground: "#3d4f58",
		scrollbarSliderBackground: palette("line"),
		scrollbarSliderHoverBackground: palette("line-strong"),
		scrollbarSliderActiveBackground: palette("line-strong"),
		black: palette("raised"),
		red: palette("bad"),
		green: palette("good"),
		yellow: palette("accent"),
		blue: "#7aa7c7",
		magenta: "#b795c4",
		cyan: "#79b8b3",
		white: "#cfd3cd",
		brightBlack: palette("soft"),
		brightRed: "#ee8b85",
		brightGreen: "#a9d198",
		brightYellow: "#edc274",
		brightBlue: "#9bc1db",
		brightMagenta: "#cdb0d8",
		brightCyan: "#9bd1cc",
		brightWhite: "#ffffff",
	},
});
const fit = new FitAddon();
term.loadAddon(fit);

/** A message of the page itself, in grey, on a line of its own. */
const say = (text: string) => term.write(`\x1b[0;90m${text}\x1b[0m\r\n`);

// ---------------------------------------------------------------------------
// Machine

/** Decode and decompress the data of an inline element. */
async function embedded(id: string): Promise<Uint8Array> {
	const text = atob($(id).textContent!.trim());
	const packed = new Uint8Array(text.length);
	for (let i = 0; i < text.length; i++) packed[i] = text.charCodeAt(i);
	const stream = new Blob([packed]).stream().pipeThrough(new DecompressionStream("gzip"));
	return new Uint8Array(await new Response(stream).arrayBuffer());
}

/** A disk in memory, filled from the embedded image. */
function memoryDisk(image: Uint8Array) {
	const data = image.slice();
	return {
		size: data.length,
		read(off: number, views: Uint8Array[]) {
			for (const v of views) {
				v.set(data.subarray(off, off + v.length));
				off += v.length;
			}
		},
		write(off: number, views: Uint8Array[]) {
			for (const v of views) {
				data.set(v, off);
				off += v.length;
			}
		},
	};
}

let vm: Machine | undefined;
/** The machine is off: Enter or a click in the terminal starts it. */
let off = false;
let loaded: Promise<[WebAssembly.Module, Uint8Array]> | undefined;
/** Survives a reboot, like a real disk, but not a crash or leaving the page. */
let disk: ReturnType<typeof memoryDisk> | undefined;

async function load(): Promise<[WebAssembly.Module, Uint8Array]> {
	const [kernel, image] = await Promise.all([embedded("kernel"), embedded("disk")]);
	return [await WebAssembly.compile(kernel as BufferSource), image];
}

/** Give the page modules a new, empty IO-DOM. */
function connectIoDom(machine: Machine) {
	if (!modules.length) return;
	const background = document.createElement("div");
	background.className = "background";
	const windows = document.createElement("div");
	windows.className = "windows";
	$("io-dom").replaceChildren(background, $("hint"), windows);

	// When the window with the keyboard closes, the terminal gets it back
	new MutationObserver(() => {
		if (document.activeElement === document.body) term.focus();
	}).observe(windows, { childList: true });

	for (const module of modules) module.attach(machine, { background, windows });
}

/** Run the machine until it is switched off. A reboot starts it again. */
async function run() {
	off = false;
	term.reset();
	try {
		const support = await checkSupport();
		if (!support.ok) {
			throw new Error(`This browser cannot run the kernel: ${support.problems.join(", ")}. ` +
				"Use Chrome or Edge 137, Firefox 153, Safari 27, or newer.");
		}
		say("Unpacking the system");
		const [kernel, image] = await (loaded ??= load());

		for (;;) {
			say("Starting Linux");
			vm = await createKernelOn(webPlatform(new URL("https://unkernel.invalid/")), {
				kernel,
				initrd: null,
				disks: [disk ??= memoryDisk(image)],
				cmdline: config.cmdline,
				memoryMiB: config.memoryMiB,
				consoleSize: { cols: term.cols, rows: term.rows },
				onOutput: (bytes: Uint8Array) => term.write(bytes),
			});
			connectIoDom(vm);
			const end = await vm.exited;
			vm = undefined;
			$("io-dom").replaceChildren($("hint")); // shown again with the next windows
			term.write("\x1b[?25h\r\n");
			if (end.kind !== "halt") {
				disk = undefined; // it may be inconsistent
				say(`Linux stopped: ${end.reason}.`);
				break;
			}
			if (end.code !== 2) { // 2 is a restart, else halt or power-off
				say("The machine is off.");
				break;
			}
			term.reset();
		}
		say("Press Enter or click here to start it again.");
	} catch (error) {
		vm = undefined;
		disk = undefined;
		term.write(`\r\n${error instanceof Error ? error.message : String(error)}\r\n`);
		say("Press Enter or click here to try again.");
	}
	off = true;
}

/** The entry of the page: the script that unkernel-html generates calls it. */
export function start(pageModules: PageModule[]) {
	modules = pageModules;
	if (modules.length) showIoDom();

	term.open($("terminal"));
	fit.fit();
	term.onData((data) => {
		if (off && data === "\r") void run();
		else vm?.write(data);
	});
	$("terminal").addEventListener("click", () => {
		if (off) void run();
	});
	term.onResize(({ cols, rows }) => vm?.resize(cols, rows));
	new ResizeObserver(() => fit.fit()).observe($("terminal"));

	// For the browser's console and the tests
	Object.defineProperty(window, "ioDom", { value: { term, get vm() { return vm; } } });

	term.focus();
	void run();
}
