/** The motion of the app, with the same timing. See "Motion" in docs/design/README.md. */

const EASE = "cubic-bezier(0.2, 0.8, 0.2, 1)";
const RIPPLE_REACH = 6;

const isReduced = () => matchMedia("(prefers-reduced-motion: reduce)").matches;

const square = (grid: Element, day: number) => grid.querySelector<SVGRectElement>(`.square[data-day="${day}"]`);

export function grow(grid: Element, day: number, isFirstEntry: boolean) {
    if (isReduced()) return;
    square(grid, day)?.animate(
        [{ scale: isFirstEntry ? 0 : 0.75 }, { scale: 1.2, offset: 0.4 }, { scale: 1 }],
        { duration: 240, easing: EASE },
    );
}

export async function shrink(grid: Element, day: number) {
    if (isReduced()) return;
    await square(grid, day)?.animate([{ scale: 1 }, { scale: 0 }], { duration: 120, fill: "forwards" }).finished;
}

/** Spreads from today when a streak completes another seven days. */
export function ripple(grid: Element, today: number) {
    if (isReduced()) return;
    const row = (today + 3) % 7;
    for (let week = 0; week < RIPPLE_REACH; week++) {
        for (let weekday = 0; weekday < 7; weekday++) {
            const distance = Math.hypot(week, weekday - row);
            if (!distance || distance >= RIPPLE_REACH) continue;
            square(grid, today - week * 7 + weekday - row)?.animate(
                [{ scale: 1 }, { scale: 0.72 + distance * 0.04, offset: 0.4 }, { scale: 1 }],
                { duration: 220, delay: 170 + distance * 38, easing: EASE },
            );
        }
    }
}

/** Shows a new number, which comes from below when it grows and from above when it drops. */
export function roll(element: Element | null, value: string) {
    if (!element || element.textContent === value) return;
    const isUp = parseFloat(value) > parseFloat(element.textContent ?? "");
    element.textContent = value;
    if (isReduced()) return;
    element.animate([{ translate: `0 ${isUp ? 60 : -60}%`, opacity: 0 }, { translate: "0 0", opacity: 1 }], {
        duration: 200,
        easing: EASE,
    });
}
