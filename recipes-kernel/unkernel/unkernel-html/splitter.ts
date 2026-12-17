// SPDX-License-Identifier: MIT
// The splitter between the terminal and the IO-DOM. The page's grid takes the
// terminal's share from the CSS variable --split; this sets it.

const MIN = 15; // percent
const MAX = 85;
const START = 50;
const STORED = "io-dom.split";

export function setUpSplitter(main: HTMLElement, splitter: HTMLElement) {
	// Below this width the halves are stacked (the same limit as in page.html)
	const stacked = matchMedia("(max-width: 699px)");
	let share = START;

	function set(percent: number) {
		share = Math.min(MAX, Math.max(MIN, percent));
		main.style.setProperty("--split", `${share}%`);
		splitter.setAttribute("aria-valuenow", String(Math.round(share)));
	}

	function setAndStore(percent: number) {
		set(percent);
		try {
			localStorage.setItem(STORED, String(share));
		} catch {
			// Storage is switched off: the position is not remembered
		}
	}

	function showOrientation() {
		splitter.setAttribute("aria-orientation", stacked.matches ? "horizontal" : "vertical");
	}

	let stored: string | null = null;
	try {
		stored = localStorage.getItem(STORED);
	} catch {}
	set(Number(stored) || START);
	showOrientation();
	stacked.addEventListener("change", showOrientation);

	splitter.addEventListener("pointerdown", (event) => {
		if (event.button !== 0) return;
		splitter.setPointerCapture(event.pointerId);
		splitter.classList.add("dragged");
	});
	splitter.addEventListener("pointermove", (event) => {
		if (!splitter.hasPointerCapture(event.pointerId)) return;
		const box = main.getBoundingClientRect();
		const part = stacked.matches
			? (event.clientY - box.top) / box.height
			: (event.clientX - box.left) / box.width;
		setAndStore(part * 100);
	});
	splitter.addEventListener("lostpointercapture", () => splitter.classList.remove("dragged"));
	splitter.addEventListener("dblclick", () => setAndStore(START));
	splitter.addEventListener("keydown", (event) => {
		const target = {
			ArrowLeft: share - 2,
			ArrowUp: share - 2,
			ArrowRight: share + 2,
			ArrowDown: share + 2,
			Home: MIN,
			End: MAX,
			Enter: START,
		}[event.key];
		if (target === undefined) return;
		event.preventDefault();
		setAndStore(target);
	});
}
